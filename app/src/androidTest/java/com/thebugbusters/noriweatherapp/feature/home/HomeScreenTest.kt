package com.thebugbusters.noriweatherapp.feature.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.onNodeWithContentDescription

class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeContent_clickSeeDetails_callsCallback() {
        var detailsClicked = false

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                HomeContent(
                    state = HomeSampleData.state,
                    isDarkTheme = false,
                    selectedPeriod = DayPeriod.AFTERNOON,
                    onSelectPeriod = {},
                    selectedAdvice = AdviceCategory.CLOTHING,
                    onSelectAdvice = {},
                    selectedHour = 14,
                    onSelectHour = {},
                    onToggleTheme = {},
                    onOpenSettings = {},
                    onOpenWeatherDetails = {
                        detailsClicked = true
                    }
                )
            }
        }

        val context =
            InstrumentationRegistry.getInstrumentation().targetContext

        val detailsButtonText =
            context.getString(R.string.home_see_details)

        composeTestRule
            .onNodeWithText(detailsButtonText)
            .assertIsDisplayed()
            .performClick()

        assertTrue(detailsClicked)
    }


    @Test
    fun homeContent_displaysCityAndTemperature() {
        composeTestRule.setContent {
            NoriWeatherAppTheme {
                HomeContent(
                    state = HomeSampleData.state,
                    isDarkTheme = false,
                    selectedPeriod = DayPeriod.AFTERNOON,
                    onSelectPeriod = {},
                    selectedAdvice = AdviceCategory.CLOTHING,
                    onSelectAdvice = {},
                    selectedHour = 14,
                    onSelectHour = {},
                    onToggleTheme = {},
                    onOpenSettings = {},
                    onOpenWeatherDetails = {}
                )
            }
        }

        val context =
            InstrumentationRegistry.getInstrumentation().targetContext

        // Verifica a cidade e o horário.
        val locationDescription = context.getString(
            R.string.home_location_description,
            "São Paulo",
            "14:20"
        )

        composeTestRule
            .onNodeWithContentDescription(locationDescription)
            .assertIsDisplayed()

        // Verifica a temperatura atual.
        val temperatureDescription = context.getString(
            R.string.home_current_temperature_description,
            HomeSampleData.state
                .conditionsByPeriod
                .getValue(DayPeriod.AFTERNOON)
                .temperature
        )

        composeTestRule
            .onNodeWithContentDescription(temperatureDescription)
            .assertIsDisplayed()
    }


    @Test
    fun homeContent_selectNightPeriod_callsCorrectCallback() {
        var selectedPeriod: DayPeriod? = null

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                HomeContent(
                    state = HomeSampleData.state,
                    isDarkTheme = false,
                    selectedPeriod = DayPeriod.AFTERNOON,
                    onSelectPeriod = { period ->
                        selectedPeriod = period
                    },
                    selectedAdvice = AdviceCategory.CLOTHING,
                    onSelectAdvice = {},
                    selectedHour = 14,
                    onSelectHour = {},
                    onToggleTheme = {},
                    onOpenSettings = {},
                    onOpenWeatherDetails = {}
                )
            }
        }

        val context =
            InstrumentationRegistry.getInstrumentation().targetContext

        val nightText = context.getString(R.string.period_night)

        composeTestRule
            .onNodeWithText(nightText)
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(selectedPeriod == DayPeriod.NIGHT)
        }
    }
}
