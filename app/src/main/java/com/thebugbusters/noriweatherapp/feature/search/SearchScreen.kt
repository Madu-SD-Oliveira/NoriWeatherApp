package com.thebugbusters.noriweatherapp.feature.search

import CitySearchCard
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.component.SkeletonBlock
import androidx.compose.ui.semantics.contentDescription
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.search.components.SearchBarField
import com.thebugbusters.noriweatherapp.feature.search.components.SearchFilterRow
import com.thebugbusters.noriweatherapp.feature.search.components.SearchHeader
import org.koin.androidx.compose.koinViewModel

@Composable
fun SearchScreen(
    contentPadding: PaddingValues,
    onSelectCity: (City) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchContent(
        query = query,
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onSelectFilter = viewModel::selectFilter,
        onSelectCurrentLocation = viewModel::selectCurrentLocation,
        onOpenFilters = viewModel::openFilters,
        onToggleFavorite = viewModel::toggleFavorite,
        onSelectCity = onSelectCity,
        onRetry = viewModel::retry,
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun SearchContent(
    query: String,
    uiState: UiState<SearchUiState>,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onSelectCurrentLocation: () -> Unit,
    onOpenFilters: () -> Unit,
    onToggleFavorite: (CitySearchItem) -> Unit,
    onSelectCity: (City) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val spacing = NoriTheme.spacing
    val currentState = (uiState as? UiState.Success)?.data ?: SearchUiState(query = query)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            NoriTheme.colors.dryStart.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding() + spacing.gutterMd),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            SearchHeader(
                onOpenFilters = onOpenFilters,
                modifier = Modifier
                    .padding(horizontal = spacing.pageMargin)
                    .semantics { heading() },
            )

            SearchBarField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.padding(horizontal = spacing.pageMargin),
            )

            SearchFilterRow(
                selectedFilter = currentState.selectedFilter,
                isCurrentLocationSelected = currentState.isCurrentLocationSelected,
                onSelectCurrentLocation = onSelectCurrentLocation,
                onSelectFilter = onSelectFilter,
            )

            when (val state = uiState) {
                UiState.Loading -> SearchSkeleton(
                    modifier = Modifier.padding(horizontal = spacing.pageMargin),
                )
                UiState.Empty -> EmptyState(
                    message = stringResource(
                        if (query.isBlank()) R.string.search_empty_query else R.string.search_no_results,
                    ),
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
                )
                is UiState.Error -> ErrorState(
                    type = state.type,
                    onRetry = onRetry,
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
                )
                is UiState.Success -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin,
                        top = spacing.gutterXs,
                        bottom = contentPadding.calculateBottomPadding() + spacing.gutterXl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
                ) {
                    items(state.data.results, key = { it.city.id }) { item ->
                        CitySearchCard(
                            item = item,
                            onClick = { onSelectCity(item.city) },
                            onToggleFavorite = { onToggleFavorite(item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchSkeleton(modifier: Modifier = Modifier) {
    val spacing = NoriTheme.spacing
    val loadingDescription = stringResource(R.string.loading)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = loadingDescription },
        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
    ) {
        repeat(4) {
            SkeletonBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                shape = MaterialTheme.shapes.extraLarge,
            )
        }
    }
}

@Preview(name = "SearchSkeleton — Light", showBackground = true)
@Preview(
    name = "SearchSkeleton — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SearchSkeletonPreview() {
    NoriWeatherAppTheme {
        SearchSkeleton(modifier = Modifier.padding(16.dp))
    }
}

@Preview(name = "Buscar — claro", showBackground = true, heightDp = 880)
@Preview(
    name = "Buscar — escuro",
    showBackground = true,
    heightDp = 880,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SearchContentPreview() {
    NoriWeatherAppTheme {
        SearchContent(
            query = "São",
            uiState = UiState.Success(
                SearchUiState(
                    query = "São",
                    selectedFilter = SearchFilter.ALL,
                    isCurrentLocationSelected = false,
                    results = listOf(
                        CitySearchItem(
                            city = City(
                                id = 1L,
                                name = "São Paulo",
                                region = "SP",
                                country = "Brasil",
                                latitude = -23.5505,
                                longitude = -46.6333,
                            ),
                            isFavorite = true,
                            condition = SkyCondition.RAIN,
                            periodLabel = "Tarde",
                            summary = "Chuva às 17h",
                            temperature = 18,
                        ),
                        CitySearchItem(
                            city = City(
                                id = 2L,
                                name = "Rio de Janeiro",
                                region = "RJ",
                                country = "Brasil",
                                latitude = -22.9068,
                                longitude = -43.1729,
                            ),
                            isFavorite = false,
                            condition = SkyCondition.SUNNY,
                            periodLabel = "Tarde",
                            summary = "Sol forte • UV alto",
                            temperature = 29,
                        ),
                    ),
                ),
            ),
            onQueryChange = {},
            onSelectFilter = {},
            onSelectCurrentLocation = {},
            onOpenFilters = {},
            onToggleFavorite = {},
            onSelectCity = {},
            onRetry = {},
        )
    }
}