
package com.thebugbusters.noriweatherapp.feature.details

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue

class WeatherDetailsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun weatherDetailsContent_displaysMainInformation() {

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                WeatherDetailsContent(
                    state = WeatherDetailsSampleData.state,
                    onBack = {}
                )
            }
        }

        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val title = context.getString(R.string.details_title)

        composeTestRule
            .onNodeWithText(title)
            .assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "São Paulo",
            substring = true
        ).assertIsDisplayed()

        composeTestRule
            .onNodeWithText("14:20", substring = true)
            .assertIsDisplayed()
    }
    @Test
    fun weatherDetailsContent_backButton_callsOnBack() {
        var backClicked = false

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                WeatherDetailsContent(
                    state = WeatherDetailsSampleData.state,
                    onBack = { backClicked = true }
                )
            }
        }

        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val backDescription = context.getString(R.string.details_back)

        composeTestRule
            .onNodeWithContentDescription(backDescription)
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(backClicked)
        }
    }
    @Test
    fun weatherDetailsContent_displaysWeatherMetrics() {
        composeTestRule.setContent {
            NoriWeatherAppTheme {
                WeatherDetailsContent(
                    state = WeatherDetailsSampleData.state,
                    onBack = {}
                )
            }
        }

        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val metrics = listOf(
            R.string.details_humidity,
            R.string.details_wind,
            R.string.details_pressure,
            R.string.details_visibility
        )

        metrics.forEach { metricRes ->
            val metricLabel = context.getString(metricRes).uppercase()

            composeTestRule
                .onNodeWithText(metricLabel)
                .assertIsDisplayed()
        }
    }
    @Test
    fun weatherDetailsContent_displaysAirQuality() {
        composeTestRule.setContent {
            NoriWeatherAppTheme {
                WeatherDetailsContent(
                    state = WeatherDetailsSampleData.state,
                    onBack = {}
                )
            }
        }

        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val airQualityLabel = context.getString(R.string.aqi_good_advice)

        composeTestRule
            .onNodeWithText(airQualityLabel)
            .assertIsDisplayed()
    }
    @Test
    fun weatherDetailsContent_displaysSunriseAndSunset() {
        composeTestRule.setContent {
            NoriWeatherAppTheme {
                WeatherDetailsContent(
                    state = WeatherDetailsSampleData.state,
                    onBack = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("06:14")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("18:42")
            .assertIsDisplayed()
    }
}
