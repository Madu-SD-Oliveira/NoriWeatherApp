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
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Chat Clima IA (esqueleto da fase 1). O histórico em Room, os chips rápidos e o Gemini
 * entram na fase 5; a tela já conversa com o [AiAssistant] configurado no Koin.
 */
class ChatViewModel(
    private val assistant: AiAssistant,
    private val weatherRepository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
    private val contextBuilder: WeatherContextBuilder,
    private val activeCityResolver: ActiveCityResolver,
) : ViewModel() {

    private val messages = MutableStateFlow<List<ChatMessage>>(emptyList())

    private val responding = MutableStateFlow(false)
    val isResponding: StateFlow<Boolean> = responding.asStateFlow()

    private val failure = MutableStateFlow<ErrorType?>(null)
    val lastError: StateFlow<ErrorType?> = failure.asStateFlow()

    val uiState: StateFlow<UiState<List<ChatMessage>>> = messages
        .map { if (it.isEmpty()) UiState.Empty else UiState.Success(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Empty)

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
                val prefs = AiPreferences(settingsRepository.preferences.first().aiInterests)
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
