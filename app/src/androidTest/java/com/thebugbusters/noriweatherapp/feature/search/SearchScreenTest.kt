package com.thebugbusters.noriweatherapp.feature.search

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.domain.model.City
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import com.thebugbusters.noriweatherapp.R
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.junit.Assert.assertEquals


class SearchScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun searchContent_displaysCityResults() {

        val saoPaulo = City(
            id = 1,
            name = "São Paulo",
            region = null,
            country = "Brasil",
            latitude = 0.0,
            longitude = 0.0
        )

        val rioDeJaneiro = City(
            id = 2,
            name = "Rio de Janeiro",
            region = null,
            country = "Brasil",
            latitude = 0.0,
            longitude = 0.0
        )

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                SearchContent(
                    query = "",
                    selectedFilter = SearchFilter.ALL,
                    isCurrentLocationSelected = false,
                    uiState = UiState.Success(
                        SearchUiState(
                            results = listOf(
                                CitySearchItem(city = saoPaulo),
                                CitySearchItem(city = rioDeJaneiro)
                            )
                        )
                    ),
                    onQueryChange = {},
                    onSelectFilter = {},
                    onToggleCurrentLocation = {},
                    onToggleFavorite = {},
                    onSelectCity = {},
                    onRetry = {}
                )
            }
        }

        composeTestRule.onNodeWithText("São Paulo")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Rio de Janeiro")
            .assertIsDisplayed()
    }

    @Test
    fun searchContent_typingInSearchField_callsQueryChange() {

        var enteredQuery by mutableStateOf("")

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                SearchContent(
                    query = enteredQuery,
                    selectedFilter = SearchFilter.ALL,
                    isCurrentLocationSelected = false,
                    uiState = UiState.Empty,
                    onQueryChange = { enteredQuery = it },
                    onSelectFilter = {},
                    onToggleCurrentLocation = {},
                    onToggleFavorite = {},
                    onSelectCity = {},
                    onRetry = {}
                )
            }
        }

        val context = androidx.test.platform.app.InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val searchHint = context.getString(R.string.search_hint)

        composeTestRule
            .onNodeWithContentDescription(searchHint)
            .performTextInput("Dublin")

        composeTestRule.runOnIdle {
            assertEquals("Dublin", enteredQuery)
        }
    }


    @Test
    fun searchContent_clickCity_callsSelectCityCallback() {

        val saoPaulo = City(
            id = 1,
            name = "São Paulo",
            region = null,
            country = "Brasil",
            latitude = 0.0,
            longitude = 0.0
        )

        var selectedCityName: String? = null

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                SearchContent(
                    query = "",
                    selectedFilter = SearchFilter.ALL,
                    isCurrentLocationSelected = false,
                    uiState = UiState.Success(
                        SearchUiState(
                            results = listOf(
                                CitySearchItem(city = saoPaulo)
                            )
                        )
                    ),
                    onQueryChange = {},
                    onSelectFilter = {},
                    onToggleCurrentLocation = {},
                    onToggleFavorite = {},
                    onSelectCity = { selectedCityName = it.city.name },
                    onRetry = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("São Paulo")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals("São Paulo", selectedCityName)
        }
    }

    @Test
    fun searchContent_clickingCity_callsSelectCity() {

        val saoPaulo = City(
            id = 1,
            name = "São Paulo",
            region = null,
            country = "Brasil",
            latitude = 0.0,
            longitude = 0.0
        )

        val selectedItem = CitySearchItem(city = saoPaulo)
        var selectedCity: CitySearchItem? = null

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                SearchContent(
                    query = "",
                    selectedFilter = SearchFilter.ALL,
                    isCurrentLocationSelected = false,
                    uiState = UiState.Success(
                        SearchUiState(
                            results = listOf(selectedItem)
                        )
                    ),
                    onQueryChange = {},
                    onSelectFilter = {},
                    onToggleCurrentLocation = {},
                    onToggleFavorite = {},
                    onSelectCity = { selectedCity = it },
                    onRetry = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("São Paulo")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(selectedCity == selectedItem)
        }
    }

    @Test
    fun searchContent_clickFavorite_callsToggleFavorite() {

        val saoPaulo = City(
            id = 1,
            name = "São Paulo",
            region = null,
            country = "Brasil",
            latitude = 0.0,
            longitude = 0.0
        )

        var favoriteClicked = false

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                SearchContent(
                    query = "",
                    selectedFilter = SearchFilter.ALL,
                    isCurrentLocationSelected = false,
                    uiState = UiState.Success(
                        SearchUiState(
                            results = listOf(
                                CitySearchItem(
                                    city = saoPaulo,
                                    isFavorite = false
                                )
                            )
                        )
                    ),
                    onQueryChange = {},
                    onSelectFilter = {},
                    onToggleCurrentLocation = {},
                    onToggleFavorite = { favoriteClicked = true },
                    onSelectCity = {},
                    onRetry = {}
                )
            }
        }

        val context = androidx.test.platform.app.InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val favoriteDescription = context.getString(
            R.string.favorite_add,
            "São Paulo"
        )

        composeTestRule
            .onNodeWithContentDescription(favoriteDescription)
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(favoriteClicked)
        }
    }

    @Test
    fun searchContent_selectingRainFilter_callsSelectFilter() {

        var selectedFilter = SearchFilter.ALL

        composeTestRule.setContent {
            NoriWeatherAppTheme {
                SearchContent(
                    query = "",
                    selectedFilter = selectedFilter,
                    isCurrentLocationSelected = false,
                    uiState = UiState.Empty,
                    onQueryChange = {},
                    onSelectFilter = { selectedFilter = it },
                    onToggleCurrentLocation = {},
                    onToggleFavorite = {},
                    onSelectCity = {},
                    onRetry = {}
                )
            }
        }

        val context = androidx.test.platform.app.InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        val rainLabel = context.getString(R.string.search_filter_rain)

        composeTestRule
            .onNodeWithText(rainLabel)
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(SearchFilter.RAIN, selectedFilter)
        }
    }

}
