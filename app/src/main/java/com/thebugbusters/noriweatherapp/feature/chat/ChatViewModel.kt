package com.thebugbusters.noriweatherapp.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.ai.AiAssistant
import com.thebugbusters.noriweatherapp.ai.AiPreferences
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.ai.WeatherContextBuilder
import com.thebugbusters.noriweatherapp.ai.gemini.AndroidAppIdentity
import com.thebugbusters.noriweatherapp.auth.SessionManager
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.data.local.dao.ApiKeyDao
import com.thebugbusters.noriweatherapp.data.local.entity.ApiKeyEntity
import com.thebugbusters.noriweatherapp.domain.city.ActiveCityResolver
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.TextSize
import com.thebugbusters.noriweatherapp.domain.model.UserPreferences
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.domain.rules.RAIN_LIKELY_PROBABILITY
import com.thebugbusters.noriweatherapp.domain.rules.UnitConverter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

class ChatViewModel(
    private val assistant: AiAssistant,
    private val weatherRepository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
    private val contextBuilder: WeatherContextBuilder,
    private val activeCityResolver: ActiveCityResolver,
    private val apiKeyDao: ApiKeyDao,
    private val sessionManager: SessionManager,
    private val appIdentity: AndroidAppIdentity,
    val okHttpClient: OkHttpClient,
) : ViewModel() {

    val appHeaders: Map<String, String> get() = appIdentity.headers

    private val messages = MutableStateFlow<List<ChatMessage>>(emptyList())

    private val responding = MutableStateFlow(false)
    val isResponding: StateFlow<Boolean> = responding.asStateFlow()

    private val failure = MutableStateFlow<ErrorType?>(null)
    val lastError: StateFlow<ErrorType?> = failure.asStateFlow()

    val uiState: StateFlow<UiState<List<ChatMessage>>> = messages
        .map { if (it.isEmpty()) UiState.Empty else UiState.Success(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Empty)

    val userPreferences: StateFlow<UserPreferences> = settingsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserPreferences())

    val interests: StateFlow<Set<AiInterest>?> = settingsRepository.preferences
        .map { it.aiInterests }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val _apiKey = MutableStateFlow<String?>(null)
    val apiKey: StateFlow<String?> = _apiKey.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val owner = sessionManager.currentOwnerId()
                _apiKey.value = apiKeyDao.getKey(owner)
            } catch (_: Exception) {}
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val overview: StateFlow<ChatOverview?> = activeCityResolver.selectedCity
        .mapLatest(activeCityResolver::resolve)
        .flatMapLatest { city ->
            weatherRepository.observeWeather(city)
                .map { (it as? DataResult.Success)?.data }
                .onStart { emit(null) }
        }
        .combine(
            settingsRepository.preferences
                .map { Triple(it.unit, it.aiInterests, it.languageTag) }
                .distinctUntilChanged(),
        ) { weather, prefs -> weather?.let { it to prefs } }
        .combine(_apiKey.map { !it.isNullOrBlank() }.distinctUntilChanged()) { data, _ -> data }
        .mapLatest { data ->
            if (data == null) return@mapLatest null
            val (weather, prefs) = data
            val (unit, activeInterests, languageTag) = prefs
            val ctx = contextBuilder.build(weather)
            val tips = assistant.dailyTips(ctx, AiPreferences(activeInterests, languageTag)).getOrNull()
            val temperature = UnitConverter.formatTemperature(weather.current.temperature, unit)
            val hour = Regex("(\\d{1,2}):\\d{2}").find(ctx.localTime)?.groupValues?.get(1)?.toIntOrNull()
            ChatOverview(
                location = "${weather.city.name}, $temperature",
                summary = tips?.let { (listOf(it.summary) + it.tips.take(1)).joinToString(" ") },
                city = weather.city.name,
                temperature = temperature,
                period = hour?.let(DayPeriod::fromHour),
                rainHour = ctx.rainChanceByHour.entries
                    .firstOrNull { it.value >= RAIN_LIKELY_PROBABILITY }?.key,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun updateInterests(interests: Set<AiInterest>) {
        viewModelScope.launch {
            try {
                settingsRepository.setAiInterests(interests)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure.value = ErrorType.Unknown
            }
        }
    }

    fun updateSettings(interests: Set<AiInterest>, textSize: TextSize, languageTag: String) {
        viewModelScope.launch {
            try {
                settingsRepository.setAiInterests(interests)
                settingsRepository.setTextSize(textSize)
                settingsRepository.setLanguage(languageTag)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure.value = ErrorType.Unknown
            }
        }
    }

    fun saveApiKey(key: String) {
        viewModelScope.launch {
            try {
                val owner = sessionManager.currentOwnerId()
                apiKeyDao.upsert(ApiKeyEntity(owner, key))
                _apiKey.value = key
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure.value = ErrorType.Unknown
            }
        }
    }

    fun deleteApiKey() {
        viewModelScope.launch {
            try {
                val owner = sessionManager.currentOwnerId()
                apiKeyDao.delete(owner)
                _apiKey.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure.value = ErrorType.Unknown
            }
        }
    }

    fun send(text: String) {
        val question = text.trim().take(MAX_INPUT_LENGTH)
        if (question.isEmpty() || responding.value) return
        failure.value = null
        messages.update { it + message(ChatRole.USER, question) }
        responding.value = true

        viewModelScope.launch {
            try {
                val city = activeCityResolver.current()
                val weather = when (val result = weatherRepository.observeWeather(city).first()) {
                    is DataResult.Success -> result
                    is DataResult.Failure -> {
                        failure.value = result.error
                        return@launch
                    }
                }
                val settings = settingsRepository.preferences.first()
                val prefs = AiPreferences(settings.aiInterests, settings.languageTag)
                val context = contextBuilder.build(weather.data)
                val replyId = nextId()
                assistant.chat(messages.value, context, prefs).collect { chunk ->
                    messages.update { current -> current.appendToReply(replyId, chunk.text) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure.value = ErrorType.Unknown
            } finally {
                responding.value = false
            }
        }
    }

    private fun List<ChatMessage>.appendToReply(replyId: Long, text: String): List<ChatMessage> {
        val existing = firstOrNull { it.id == replyId }
        return if (existing == null) {
            this + ChatMessage(replyId, ChatRole.ASSISTANT, text, System.currentTimeMillis())
        } else {
            map { if (it.id == replyId) it.copy(text = it.text + text) else it }
        }
    }

    private var lastId = 0L

    private fun nextId(): Long = ++lastId

    private fun message(role: ChatRole, text: String) =
        ChatMessage(nextId(), role, text, System.currentTimeMillis())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L

        /** Limite de entrada do cliente (seção 11.4). */
        const val MAX_INPUT_LENGTH = 500
    }
}
