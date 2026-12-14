package com.thebugbusters.noriweatherapp.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.ai.AiAssistant
import com.thebugbusters.noriweatherapp.ai.AiPreferences
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.ai.WeatherContextBuilder
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.domain.city.ActiveCityResolver
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TextSize
import com.thebugbusters.noriweatherapp.domain.model.UserPreferences
import com.thebugbusters.noriweatherapp.domain.repository.ApiKeyRepository
import com.thebugbusters.noriweatherapp.domain.repository.ApiKeyValidator
import com.thebugbusters.noriweatherapp.domain.repository.ChatHistoryRepository
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.domain.rules.RAIN_LIKELY_PROBABILITY
import com.thebugbusters.noriweatherapp.domain.rules.UnitConverter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * O que o diálogo de configurações do chat edita (a chave da API tem ações próprias).
 * [language] é o mesmo idioma das configurações gerais: muda o app inteiro e as respostas da IA.
 */
data class ChatSettings(
    val interests: Set<AiInterest>,
    val showQuickPrompts: Boolean,
    val textSize: TextSize,
    val language: AppLanguage = AppLanguage.PORTUGUESE,
)

/** Situação do teste/salvamento da chave do Gemini, mostrada no diálogo. */
enum class ApiKeyStatus { IDLE, TESTING, CONNECTED, FAILED, SAVED }

class ChatViewModel(
    private val assistant: AiAssistant,
    private val weatherRepository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
    private val contextBuilder: WeatherContextBuilder,
    private val activeCityResolver: ActiveCityResolver,
    private val chatHistory: ChatHistoryRepository,
    private val apiKeys: ApiKeyRepository,
    private val apiKeyValidator: ApiKeyValidator,
) : ViewModel() {

    /** Resposta que está chegando em streaming; só vai para o banco quando termina. */
    private val streamingReply = MutableStateFlow<ChatMessage?>(null)

    private val responding = MutableStateFlow(false)
    val isResponding: StateFlow<Boolean> = responding.asStateFlow()

    private val failure = MutableStateFlow<ErrorType?>(null)
    val lastError: StateFlow<ErrorType?> = failure.asStateFlow()

    private val historyRetries = MutableStateFlow(0)

    /** Histórico salvo (tabela `chat_message`) mais a resposta em andamento. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<List<ChatMessage>>> = historyRetries
        .flatMapLatest {
            chatHistory.observeMessages()
                .combine<List<ChatMessage>, ChatMessage?, UiState<List<ChatMessage>>>(streamingReply) { saved, streaming ->
                    // A resposta já salva pode chegar do Room antes de a bolha temporária sair: sem duplicar.
                    val alreadySaved = saved.lastOrNull()?.let { it.role == ChatRole.ASSISTANT && it.text == streaming?.text } == true
                    val messages = if (streaming == null || alreadySaved) saved else saved + streaming
                    if (messages.isEmpty()) UiState.Empty else UiState.Success(messages)
                }
                .onStart { emit(UiState.Loading) }
                .catch { emit(UiState.Error(ErrorType.Unknown)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun retryHistory() {
        historyRetries.value++
    }

    /** `null` até o DataStore responder. */
    val settings: StateFlow<ChatSettings?> = settingsRepository.preferences
        .map { ChatSettings(it.aiInterests, it.showQuickPrompts, it.textSize, it.language) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val _apiKey = MutableStateFlow<String?>(null)

    /** Chave do Gemini salva pela pessoa neste aparelho (`null` = nenhuma). */
    val apiKey: StateFlow<String?> = _apiKey.asStateFlow()

    private val _apiKeyStatus = MutableStateFlow(ApiKeyStatus.IDLE)
    val apiKeyStatus: StateFlow<ApiKeyStatus> = _apiKeyStatus.asStateFlow()

    private var apiKeyJob: Job? = null

    init {
        viewModelScope.launch {
            _apiKey.value = runCatchingNonCancel { apiKeys.get() }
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
        .combine(settingsRepository.preferences.map { it.unit to it.toAiPreferences() }.distinctUntilChanged()) { weather, prefs ->
            weather?.let { it to prefs }
        }
        // Trocar a chave pode trocar a fonte do resumo (regras ↔ Gemini): refaz o resumo.
        .combine(_apiKey.map { !it.isNullOrBlank() }.distinctUntilChanged()) { data, _ -> data }
        .mapLatest { data ->
            if (data == null) return@mapLatest null
            val (weather, prefs) = data
            val (unit, aiPreferences) = prefs
            val ctx = contextBuilder.build(weather)
            val tips = assistant.dailyTips(ctx, aiPreferences).getOrNull()
            val temperature = UnitConverter.formatTemperature(weather.current.temperature, unit)
            val hour = HOUR_PATTERN.find(ctx.localTime)?.groupValues?.get(1)?.toIntOrNull()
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

    fun updateSettings(settings: ChatSettings) {
        viewModelScope.launch {
            try {
                settingsRepository.setAiInterests(settings.interests)
                settingsRepository.setShowQuickPrompts(settings.showQuickPrompts)
                settingsRepository.setTextSize(settings.textSize)
                // Por último: trocar o idioma recria a Activity.
                if (settingsRepository.preferences.first().language != settings.language) {
                    settingsRepository.setLanguage(settings.language.tag)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure.value = ErrorType.Unknown
            }
        }
    }

    /** Testa a chave sem salvar. */
    fun testApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return
        runApiKeyAction {
            _apiKeyStatus.value = ApiKeyStatus.TESTING
            val ok = runCatchingNonCancel { apiKeyValidator.isValid(trimmed) } == true
            _apiKeyStatus.value = if (ok) ApiKeyStatus.CONNECTED else ApiKeyStatus.FAILED
        }
    }

    /** Salva a chave neste aparelho; o Gemini passa a usá-la na próxima pergunta. */
    fun saveApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty() || trimmed == _apiKey.value) return
        runApiKeyAction {
            try {
                apiKeys.save(trimmed)
                _apiKey.value = trimmed
                _apiKeyStatus.value = ApiKeyStatus.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure.value = ErrorType.Unknown
            }
        }
    }

    /** Remove a chave salva: o app volta à chave do build ou às regras offline. */
    fun deleteApiKey() {
        runApiKeyAction {
            try {
                apiKeys.delete()
                _apiKey.value = null
                _apiKeyStatus.value = ApiKeyStatus.IDLE
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure.value = ErrorType.Unknown
            }
        }
    }

    /** Limpa o aviso do teste/salvamento (ao fechar o diálogo ou editar a chave). */
    fun resetApiKeyStatus() {
        if (_apiKeyStatus.value != ApiKeyStatus.TESTING) _apiKeyStatus.value = ApiKeyStatus.IDLE
    }

    /** Apaga o histórico salvo. Ignorado enquanto uma resposta está chegando. */
    fun clearHistory() {
        if (responding.value) return
        viewModelScope.launch {
            try {
                chatHistory.clear()
                failure.value = null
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
        responding.value = true

        viewModelScope.launch {
            var reply = ""
            try {
                val saved = chatHistory.add(ChatRole.USER, question)
                // O histórico enviado inclui a pergunta, mesmo que o Room ainda não a tenha emitido.
                val history = (uiState.value.messagesOrEmpty().filter { it.id != saved.id } + saved)
                val city = activeCityResolver.current()
                val weather = when (val result = weatherRepository.observeWeather(city).first()) {
                    is DataResult.Success -> result
                    is DataResult.Failure -> {
                        failure.value = result.error
                        return@launch
                    }
                }
                val prefs = settingsRepository.preferences.first().toAiPreferences()
                val context = contextBuilder.build(weather.data)
                val startedAt = System.currentTimeMillis()
                assistant.chat(history, context, prefs).collect { chunk ->
                    reply += chunk.text
                    if (reply.isNotEmpty()) {
                        streamingReply.value = ChatMessage(STREAMING_ID, ChatRole.ASSISTANT, reply, startedAt)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure.value = ErrorType.Unknown
            } finally {
                // Salva o que chegou (inteiro ou até a falha) e troca a bolha temporária pela salva.
                if (reply.isNotBlank()) {
                    runCatching { chatHistory.add(ChatRole.ASSISTANT, reply) }
                }
                streamingReply.value = null
                responding.value = false
            }
        }
    }

    /** Uma ação de chave por vez: um teste antigo não sobrescreve o resultado de um novo. */
    private fun runApiKeyAction(block: suspend () -> Unit) {
        apiKeyJob?.cancel()
        apiKeyJob = viewModelScope.launch { block() }
    }

    private suspend fun <T> runCatchingNonCancel(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun UiState<List<ChatMessage>>.messagesOrEmpty(): List<ChatMessage> =
        (this as? UiState.Success)?.data.orEmpty().filter { it.id != STREAMING_ID }

    private fun UserPreferences.toAiPreferences() = AiPreferences(aiInterests, language, unit)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L

        /** Id da bolha em streaming: o Room gera ids positivos, então não colide. */
        const val STREAMING_ID = -1L

        /** Limite de entrada do cliente (seção 11.4). */
        const val MAX_INPUT_LENGTH = 500

        val HOUR_PATTERN = Regex("(\\d{1,2}):\\d{2}")
    }
}
