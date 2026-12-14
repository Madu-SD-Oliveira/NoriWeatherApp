package com.thebugbusters.noriweatherapp.feature.favorites

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.data.fake.FakeFavoritesRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeSettingsRepository
import com.thebugbusters.noriweatherapp.data.fake.FakeWeatherRepository
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.Weather
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FavoritesScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun favoritesScreen_displaysEmptyState() {
        val viewModel = FavoritesViewModel(
            favoritesRepository = FakeFavoritesRepository(emptyList()),
            weatherRepository = FakeWeatherRepository(),
            settingsRepository = FakeSettingsRepository()
        )

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val emptyMessage = context.getString(R.string.favorites_empty)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                FavoritesScreen(
                    contentPadding = PaddingValues(),
                    onSearchCities = {},
                    onCitySelected = {},
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithText(emptyMessage)
            .assertIsDisplayed()
    }

    @Test
    fun favoritesScreen_displaysFavoriteCity() {
        val viewModel = FavoritesViewModel(
            favoritesRepository = FakeFavoritesRepository(),
            weatherRepository = FakeWeatherRepository(),
            settingsRepository = FakeSettingsRepository()
        )

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                FavoritesScreen(
                    contentPadding = PaddingValues(),
                    onSearchCities = {},
                    onCitySelected = {},
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(
                "São Paulo",
                substring = true
            )
            .assertIsDisplayed()

    }

    @Test
    fun favoritesScreen_clickFavorite_callsOnCitySelected() {
        var citySelected = false

        val viewModel = FavoritesViewModel(
            favoritesRepository = FakeFavoritesRepository(),
            weatherRepository = FakeWeatherRepository(),
            settingsRepository = FakeSettingsRepository()
        )

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                FavoritesScreen(
                    contentPadding = PaddingValues(),
                    onSearchCities = {},
                    onCitySelected = { citySelected = true },
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription("São Paulo", substring = true)
            .performClick()

        composeTestRule.runOnIdle {
            org.junit.Assert.assertTrue(citySelected)
        }
    }

    @Test
    fun favoritesScreen_clickAddFavorite_callsOnSearchCities() {
        var searchOpened = false

        val viewModel = FavoritesViewModel(
            favoritesRepository = FakeFavoritesRepository(),
            weatherRepository = FakeWeatherRepository(),
            settingsRepository = FakeSettingsRepository()
        )

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val addLabel = context.getString(R.string.favorites_add)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                FavoritesScreen(
                    contentPadding = PaddingValues(),
                    onSearchCities = { searchOpened = true },
                    onCitySelected = {},
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(addLabel)
            .performClick()

        composeTestRule.runOnIdle {
            org.junit.Assert.assertTrue(searchOpened)
        }
    }

    @Test
    fun favoritesScreen_refreshFailure_keepsFavoritesAndDisplaysMessage() {
        val weatherRepository = object : WeatherRepository {

            override fun observeWeather(city: City): Flow<DataResult<Weather>> {
                return emptyFlow()
            }

            override suspend fun currentConditions(
                cities: List<City>
            ): DataResult<Map<Long, CurrentSnapshot>> {
                return DataResult.Failure(ErrorType.NoInternet)
            }
        }

        val viewModel = FavoritesViewModel(
            favoritesRepository = FakeFavoritesRepository(),
            weatherRepository = weatherRepository,
            settingsRepository = FakeSettingsRepository()
        )

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val errorMessage = context.getString(R.string.favorites_refresh_failed)

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                FavoritesScreen(
                    contentPadding = PaddingValues(),
                    onSearchCities = {},
                    onCitySelected = {},
                    viewModel = viewModel
                )
            }
        }

        composeTestRule
            .onNodeWithText(errorMessage)
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithContentDescription("São Paulo", substring = true)
            .assertIsDisplayed()
    }

}
