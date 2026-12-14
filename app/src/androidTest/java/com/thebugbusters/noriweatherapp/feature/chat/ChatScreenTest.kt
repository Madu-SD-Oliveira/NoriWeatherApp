package com.thebugbusters.noriweatherapp.feature.chat

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.ai.RuleBasedAssistant
import com.thebugbusters.noriweatherapp.ai.WeatherContextBuilder
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.data.fake.FakeApiKeyRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeChatHistoryRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeLocationRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeWeatherRepository
import com.thebugbusters.noriweatherapp.domain.city.ActiveCityResolver
import com.thebugbusters.noriweatherapp.domain.repository.ApiKeyValidator
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.performScrollTo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class ChatScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createChatViewModel(
        history: FakeChatHistoryRepository = FakeChatHistoryRepository()
    ): ChatViewModel {
        val settings = FakeSettingsRepository()

        return ChatViewModel(
            assistant = RuleBasedAssistant(),
            weatherRepository = FakeWeatherRepository(),
            settingsRepository = settings,
            contextBuilder = WeatherContextBuilder(),
            activeCityResolver = ActiveCityResolver(
                settings,
                FakeLocationRepository(null)
            ),
            chatHistory = history,
            apiKeys = FakeApiKeyRepository(),
            apiKeyValidator = ApiKeyValidator { false }
        )
    }

    @Test
    fun chatScreen_displaysMainElements() {
        val viewModel = createChatViewModel()

        val context =
            InstrumentationRegistry.getInstrumentation().targetContext

        val chatTitle = context.getString(R.string.chat_title)
        val inputHint = context.getString(R.string.chat_input_hint)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithText(chatTitle)
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText(inputHint)
            .assertIsDisplayed()
    }

    @Test
    fun chatScreen_displaysPreviousMessages() {
        val history = FakeChatHistoryRepository(
            listOf(
                ChatMessage(1L, ChatRole.USER, "Vai chover hoje?", 0L),
                ChatMessage(2L, ChatRole.ASSISTANT, "Sim, existe possibilidade de chuva.", 1L)
            )
        )

        val settings = FakeSettingsRepository()

        val viewModel = ChatViewModel(
            assistant = RuleBasedAssistant(),
            weatherRepository = FakeWeatherRepository(),
            settingsRepository = settings,
            contextBuilder = WeatherContextBuilder(),
            activeCityResolver = ActiveCityResolver(
                settings,
                FakeLocationRepository(null)
            ),
            chatHistory = history,
            apiKeys = FakeApiKeyRepository(),
            apiKeyValidator = ApiKeyValidator { false }
        )

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithText("Vai chover hoje?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Sim, existe possibilidade de chuva.")
            .assertIsDisplayed()
    }

    @Test
    fun chatScreen_sendingMessage_displaysUserMessage() {
        val viewModel = createChatViewModel()
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val inputHint = context.getString(R.string.chat_input_hint)
        val sendDescription = context.getString(R.string.chat_send)
        val message = "What should I wear today?"

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithText(inputHint)
            .performTextInput(message)

        composeTestRule
            .onNodeWithContentDescription(sendDescription)
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText(message)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule
            .onNodeWithText(message)
            .assertIsDisplayed()
    }

    @Test
    fun chatScreen_clickPreferences_opensSettingsDialog() {
        val viewModel = createChatViewModel()
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val preferencesDescription =
            context.getString(R.string.chat_preferences)

        val settingsTitle =
            context.getString(R.string.chat_preferences)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(preferencesDescription)
            .performClick()

        composeTestRule
            .onNodeWithText(settingsTitle)
            .assertIsDisplayed()
    }


    @Test
    fun chatScreen_clickClosePreferences_closesDialog() {
        val viewModel = createChatViewModel()
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val preferencesDescription =
            context.getString(R.string.chat_preferences)

        val cancelDescription =
            context.getString(R.string.chat_cancel)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(preferencesDescription)
            .performClick()

        composeTestRule
            .onNodeWithContentDescription(cancelDescription)
            .performClick()

        composeTestRule
            .onNodeWithContentDescription(preferencesDescription)
            .assertIsDisplayed()
    }


    @Test
    fun chatScreen_preferencesDialog_displaysSettingsSections() {
        val viewModel = createChatViewModel()
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val preferencesDescription =
            context.getString(R.string.chat_preferences)

        val focusTitle =
            context.getString(R.string.chat_focus_title)

        val readingTitle =
            context.getString(R.string.chat_reading_title)

        val apiTitle =
            context.getString(R.string.chat_api_title)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(preferencesDescription)
            .performClick()

        composeTestRule.onNodeWithText(focusTitle).assertIsDisplayed()
        composeTestRule.onNodeWithText(readingTitle).assertIsDisplayed()
        composeTestRule.onNodeWithText(apiTitle).assertIsDisplayed()
    }


    @Test
    fun chatScreen_preferencesDialog_displaysLanguageOptions() {
        val viewModel = createChatViewModel()
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val preferencesDescription =
            context.getString(R.string.chat_preferences)

        val portuguese =
            context.getString(R.string.language_portuguese)

        val english =
            context.getString(R.string.language_english)

        val spanish =
            context.getString(R.string.language_spanish)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(preferencesDescription)
            .performClick()

        composeTestRule.onNodeWithText(portuguese).assertIsDisplayed()
        composeTestRule.onNodeWithText(english).assertIsDisplayed()
        composeTestRule.onNodeWithText(spanish).assertIsDisplayed()
    }

    @Test
    fun chatScreen_preferencesDialog_selectEnglish() {
        val viewModel = createChatViewModel()
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val preferencesDescription =
            context.getString(R.string.chat_preferences)

        val english =
            context.getString(R.string.language_english)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(preferencesDescription)
            .performClick()

        composeTestRule
            .onNodeWithText(english)
            .performClick()

        composeTestRule
            .onNodeWithText(english)
            .assertIsDisplayed()
    }

    @Test
    fun chatScreen_preferencesDialog_displaysTextSizeOptions() {
        val viewModel = createChatViewModel()
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val preferencesDescription =
            context.getString(R.string.chat_preferences)

        val small =
            context.getString(R.string.chat_text_size_small)

        val medium =
            context.getString(R.string.chat_text_size_medium)

        val large =
            context.getString(R.string.chat_text_size_large)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(preferencesDescription)
            .performClick()

        composeTestRule.onAllNodesWithText(small)
            .onFirst()
            .assertIsDisplayed()

        composeTestRule.onAllNodesWithText(medium)
            .onFirst()
            .assertIsDisplayed()

        composeTestRule.onAllNodesWithText(large)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun chatScreen_preferencesDialog_displaysSaveButton() {
        val viewModel = createChatViewModel()
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val preferencesDescription =
            context.getString(R.string.chat_preferences)

        val saveButton =
            context.getString(R.string.chat_save_preferences)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(preferencesDescription)
            .performClick()

        composeTestRule.onNodeWithText(saveButton)
            .performScrollTo()
            .assertIsDisplayed()


    }

    @Test
    fun chatScreen_preferencesDialog_displaysClearHistoryButton() {
        val history = FakeChatHistoryRepository(
            initial = listOf(
                ChatMessage(
                    id = 1L,
                    role = ChatRole.USER,
                    text = "Como está o tempo hoje?",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        )

        val viewModel = createChatViewModel(history = history)

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferencesDescription = context.getString(R.string.chat_preferences)
        val clearHistoryButton = context.getString(R.string.chat_clear_history)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule.onNodeWithContentDescription(preferencesDescription)
            .performClick()

        composeTestRule.onNodeWithText(clearHistoryButton)
            .performScrollTo()
            .assertIsDisplayed()
    }
    @Test
    fun chatScreen_preferencesDialog_clearHistory_removesMessages() {
        val history = FakeChatHistoryRepository(
            initial = listOf(
                ChatMessage(
                    id = 1L,
                    role = ChatRole.USER,
                    text = "Como está o tempo hoje?",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        )

        val viewModel = createChatViewModel(history = history)

        val context = InstrumentationRegistry.getInstrumentation().targetContext

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                ChatScreen(
                    contentPadding = PaddingValues(),
                    viewModel = viewModel
                )
            }
        }

        composeTestRule.onNodeWithContentDescription(
            context.getString(R.string.chat_preferences)
        ).performClick()

        composeTestRule.onNodeWithText(
            context.getString(R.string.chat_clear_history)
        ).performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking {
                history.observeMessages().first().isEmpty()
            }
        }
    }
}