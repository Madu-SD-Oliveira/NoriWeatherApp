package com.thebugbusters.noriweatherapp.feature.chat

import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.ai.RuleBasedAssistant
import com.thebugbusters.noriweatherapp.ai.WeatherContextBuilder
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.data.fake.FakeApiKeyRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeChatHistoryRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeLocationRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeWeatherRepository
import com.thebugbusters.noriweatherapp.domain.city.ActiveCityResolver
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TextSize
import com.thebugbusters.noriweatherapp.domain.repository.ApiKeyValidator
import com.thebugbusters.noriweatherapp.domain.repository.ChatHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val settings = FakeSettingsRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `pergunta e resposta ficam salvas no historico`() = runTest(dispatcher) {
        val history = FakeChatHistoryRepository()
        val viewModel = chatViewModel(history)
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.send("Vai chover?")
        advanceUntilIdle()

        val saved = history.observeMessages().first()
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), saved.map { it.role })
        assertEquals("Vai chover?", saved.first().text)
        assertFalse(viewModel.isResponding.value)
        // A bolha temporária do streaming some: a tela mostra só as mensagens salvas.
        assertEquals(saved, (viewModel.uiState.value as UiState.Success).data)
    }

    @Test
    fun `falha ao carregar o historico pode ser recuperada`() = runTest(dispatcher) {
        val saved = FakeChatHistoryRepository(listOf(ChatMessage(1L, ChatRole.USER, "Oi", 0L)))
        var fail = true
        val history = object : ChatHistoryRepository by saved {
            override fun observeMessages() = flow {
                check(!fail) { "Falha ao ler o histórico" }
                saved.observeMessages().collect { emit(it) }
            }
        }
        val viewModel = chatViewModel(history)
        assertEquals(UiState.Loading, viewModel.uiState.value)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(UiState.Error(ErrorType.Unknown), viewModel.uiState.value)

        fail = false
        viewModel.retryHistory()
        advanceUntilIdle()
        assertEquals(UiState.Success(saved.observeMessages().first()), viewModel.uiState.value)
    }

    @Test
    fun `historico salvo aparece ao abrir o chat`() = runTest(dispatcher) {
        val previous = listOf(ChatMessage(1L, ChatRole.USER, "Oi", 0L), ChatMessage(2L, ChatRole.ASSISTANT, "Olá!", 1L))
        val viewModel = chatViewModel(FakeChatHistoryRepository(previous))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(previous, (viewModel.uiState.value as UiState.Success).data)
    }

    @Test
    fun `apagar a conversa limpa o historico`() = runTest(dispatcher) {
        val history = FakeChatHistoryRepository(listOf(ChatMessage(1L, ChatRole.USER, "Oi", 0L)))
        val viewModel = chatViewModel(history)
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.clearHistory()
        advanceUntilIdle()

        assertTrue(history.observeMessages().first().isEmpty())
        assertEquals(UiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `preferencias do chat sao salvas juntas`() = runTest(dispatcher) {
        val viewModel = chatViewModel(FakeChatHistoryRepository())
        backgroundScope.launch { viewModel.settings.collect {} }

        viewModel.updateSettings(ChatSettings(setOf(AiInterest.BIKE), showQuickPrompts = false, TextSize.LARGE))
        advanceUntilIdle()

        val prefs = settings.preferences.first()
        assertEquals(setOf(AiInterest.BIKE), prefs.aiInterests)
        assertFalse(prefs.showQuickPrompts)
        assertEquals(TextSize.LARGE, prefs.textSize)
        assertEquals(ChatSettings(setOf(AiInterest.BIKE), false, TextSize.LARGE), viewModel.settings.value)
    }

    @Test
    fun `idioma escolhido no chat muda o idioma do app`() = runTest(dispatcher) {
        val viewModel = chatViewModel(FakeChatHistoryRepository())
        backgroundScope.launch { viewModel.settings.collect {} }

        viewModel.updateSettings(ChatSettings(emptySet(), true, TextSize.MEDIUM, AppLanguage.SPANISH))
        advanceUntilIdle()

        assertEquals(AppLanguage.SPANISH, settings.preferences.first().language)
        assertEquals(AppLanguage.SPANISH, viewModel.settings.value?.language)
    }

    @Test
    fun `chave da API e carregada, salva e removida`() = runTest(dispatcher) {
        val keys = FakeApiKeyRepository("antiga")
        val viewModel = chatViewModel(FakeChatHistoryRepository(), keys)
        advanceUntilIdle()
        assertEquals("antiga", viewModel.apiKey.value)

        viewModel.saveApiKey("  nova  ")
        advanceUntilIdle()
        assertEquals("nova", keys.get())
        assertEquals("nova", viewModel.apiKey.value)
        assertEquals(ApiKeyStatus.SAVED, viewModel.apiKeyStatus.value)

        viewModel.deleteApiKey()
        advanceUntilIdle()
        assertNull(keys.get())
        assertNull(viewModel.apiKey.value)
        assertEquals(ApiKeyStatus.IDLE, viewModel.apiKeyStatus.value)
    }

    @Test
    fun `testar a chave mostra o resultado sem salvar`() = runTest(dispatcher) {
        val keys = FakeApiKeyRepository()
        val viewModel = chatViewModel(FakeChatHistoryRepository(), keys) { it == "boa" }

        viewModel.testApiKey("ruim")
        advanceUntilIdle()
        assertEquals(ApiKeyStatus.FAILED, viewModel.apiKeyStatus.value)

        viewModel.testApiKey("boa")
        advanceUntilIdle()
        assertEquals(ApiKeyStatus.CONNECTED, viewModel.apiKeyStatus.value)
        assertNull(keys.get())

        viewModel.resetApiKeyStatus()
        assertEquals(ApiKeyStatus.IDLE, viewModel.apiKeyStatus.value)
    }

    private fun chatViewModel(
        history: ChatHistoryRepository,
        apiKeys: FakeApiKeyRepository = FakeApiKeyRepository(),
        validator: ApiKeyValidator = ApiKeyValidator { false },
    ) = ChatViewModel(
        assistant = RuleBasedAssistant(),
        weatherRepository = FakeWeatherRepository(),
        settingsRepository = settings,
        contextBuilder = WeatherContextBuilder(),
        activeCityResolver = ActiveCityResolver(settings, FakeLocationRepository(null)),
        chatHistory = history,
        apiKeys = apiKeys,
        apiKeyValidator = validator,
    )
}
