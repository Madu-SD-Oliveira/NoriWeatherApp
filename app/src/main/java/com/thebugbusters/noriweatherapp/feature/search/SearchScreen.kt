package com.thebugbusters.noriweatherapp.feature.search

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.core.designsystem.component.AnimatedUiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.component.SkeletonBlock
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyApricot
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyPeriwinkle
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.home.DayPeriod
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.search.components.CitySearchCard
import com.thebugbusters.noriweatherapp.feature.search.components.SearchBarField
import com.thebugbusters.noriweatherapp.feature.search.components.SearchFilterRow
import com.thebugbusters.noriweatherapp.feature.search.components.SearchHeader
import org.koin.androidx.compose.koinViewModel

@Composable
fun SearchScreen(
    contentPadding: PaddingValues,
    onCitySelected: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val query by viewModel.query.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isCurrentLocationSelected by viewModel.isCurrentLocationSelected.collectAsStateWithLifecycle()
    val locationMessage by viewModel.locationMessage.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.toggleCurrentLocation() else viewModel.onLocationPermissionDenied()
    }
    val onToggleCurrentLocation = {
        val granted = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        // Desligar não precisa de permissão; ligar pede antes, se ainda não foi dada.
        if (isCurrentLocationSelected || granted) {
            viewModel.toggleCurrentLocation()
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = locationMessage?.let {
        stringResource(
            when (it) {
                LocationMessage.PERMISSION_DENIED -> R.string.search_location_permission_denied
                LocationMessage.UNAVAILABLE -> R.string.search_location_unavailable
            },
        )
    }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.onLocationMessageShown()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        SearchContent(
            query = query,
            selectedFilter = selectedFilter,
            isCurrentLocationSelected = isCurrentLocationSelected,
            uiState = uiState,
            onQueryChange = viewModel::onQueryChange,
            onSelectFilter = viewModel::selectFilter,
            onToggleCurrentLocation = onToggleCurrentLocation,
            onToggleFavorite = viewModel::toggleFavorite,
            onSelectCity = { item ->
                viewModel.selectCity(item)
                onCitySelected()
            },
            onRetry = viewModel::retry,
            contentPadding = contentPadding,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding())
                .padding(NoriTheme.spacing.gutterMd),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchContent(
    query: String,
    selectedFilter: SearchFilter,
    isCurrentLocationSelected: Boolean,
    uiState: UiState<SearchUiState>,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onToggleCurrentLocation: () -> Unit,
    onToggleFavorite: (CitySearchItem) -> Unit,
    onSelectCity: (CitySearchItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val spacing = NoriTheme.spacing
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SearchAtmosphere(topInset = contentPadding.calculateTopPadding())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding() + spacing.gutterMd),
        ) {
            SearchHeader(
                onOpenFilters = { showFilters = true },
                modifier = Modifier.padding(horizontal = spacing.pageMargin),
            )
            Spacer(Modifier.height(14.dp))
            SearchBarField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.padding(horizontal = spacing.pageMargin),
            )
            // A linha de chips tem 48dp de toque e 28dp de desenho: 8dp aqui + 10dp de folga
            // do toque dão os 18dp do protótipo entre o campo e os chips.
            Spacer(Modifier.height(8.dp))
            SearchFilterRow(
                selectedFilter = selectedFilter,
                isCurrentLocationSelected = isCurrentLocationSelected,
                onToggleCurrentLocation = onToggleCurrentLocation,
                onSelectFilter = onSelectFilter,
            )

            AnimatedUiState(uiState, modifier = Modifier.weight(1f)) { state ->
                val statePadding = Modifier.padding(bottom = contentPadding.calculateBottomPadding())
                when (state) {
                    UiState.Loading -> SearchSkeleton(
                        modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = 15.dp),
                    )
                    UiState.Empty -> {
                        val hasFilter = selectedFilter != SearchFilter.ALL
                        EmptyState(
                            message = stringResource(if (hasFilter) R.string.search_no_filter_results else R.string.search_no_results),
                            actionLabel = if (hasFilter) stringResource(R.string.search_clear_filter) else null,
                            onAction = { onSelectFilter(SearchFilter.ALL) },
                            icon = R.drawable.ic_search,
                            modifier = statePadding,
                        )
                    }
                    is UiState.Error -> ErrorState(type = state.type, onRetry = onRetry, modifier = statePadding)
                    is UiState.Success -> {
                        // Uma nova primeira cidade (local atual, filtro ou busca) volta ao topo.
                        LaunchedEffect(state.data.results.firstOrNull()?.city?.id) { listState.scrollToItem(0) }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = spacing.pageMargin,
                                end = spacing.pageMargin,
                                top = 15.dp,
                                bottom = contentPadding.calculateBottomPadding() + spacing.gutterXl,
                            ),
                            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
                        ) {
                            items(state.data.results, key = { it.city.id }) { item ->
                                CitySearchCard(
                                    item = item,
                                    onClick = { onSelectCity(item) },
                                    onToggleFavorite = { onToggleFavorite(item) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            FilterSheetContent(
                selectedFilter = selectedFilter,
                onSelectFilter = { filter ->
                    onSelectFilter(filter)
                    showFilters = false
                },
            )
        }
    }
}

/**
 * Brilhos suaves atrás do cabeçalho, como no protótipo: azul à esquerda e pêssego no centro,
 * descendo pela borda esquerda. [topInset] é a barra de status: o desenho começa abaixo dela.
 */
@Composable
private fun SearchAtmosphere(topInset: Dp) {
    val strength = if (NoriTheme.colors.isDark) 0.4f else 1f
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(topInset + 280.dp),
    ) {
        val top = topInset.toPx()
        fun glow(color: Color, alpha: Float, x: Float, y: Float, radius: Float) = drawRect(
            Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha * strength), Color.Transparent),
                center = Offset(x.dp.toPx(), top + y.dp.toPx()),
                radius = radius.dp.toPx(),
            ),
        )
        glow(SkyApricot, alpha = 0.34f, x = 210f, y = 20f, radius = 210f)
        glow(SkyApricot, alpha = 0.22f, x = 0f, y = 130f, radius = 130f)
        glow(SkyPeriwinkle, alpha = 0.38f, x = 95f, y = 0f, radius = 150f)
    }
}

@Composable
private fun FilterSheetContent(
    selectedFilter: SearchFilter,
    onSelectFilter: (SearchFilter) -> Unit,
) {
    val spacing = NoriTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = spacing.gutterXl),
    ) {
        Text(
            text = stringResource(R.string.search_filters_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
        )
        Column(modifier = Modifier.selectableGroup()) {
            SearchFilter.entries.forEach { filter ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = filter == selectedFilter,
                            role = Role.RadioButton,
                            onClick = { onSelectFilter(filter) },
                        )
                        .padding(horizontal = spacing.pageMargin - 12.dp),
                ) {
                    RadioButton(selected = filter == selectedFilter, onClick = null, modifier = Modifier.padding(12.dp))
                    Text(
                        text = stringResource(filter.labelRes()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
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
                    .height(74.dp),
                shape = MaterialTheme.shapes.extraLarge,
            )
        }
    }
}

@Preview(name = "SearchSkeleton — claro", showBackground = true)
@Preview(
    name = "SearchSkeleton — escuro",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SearchSkeletonPreview() {
    NoriWeatherAppTheme {
        SearchSkeleton(modifier = Modifier.padding(16.dp))
    }
}

private fun previewItem(
    id: Long,
    name: String,
    condition: SkyCondition,
    period: DayPeriod,
    summary: Int,
    temperature: Int,
    isFavorite: Boolean = false,
    isNight: Boolean = false,
) = CitySearchItem(
    city = City(id, name, null, "Brasil", 0.0, 0.0),
    condition = condition,
    isNight = isNight,
    period = period,
    summary = uiText(summary),
    temperature = temperature,
    isFavorite = isFavorite,
)

@Preview(name = "Buscar — claro", showBackground = true, widthDp = 390, heightDp = 890)
@Preview(
    name = "Buscar — escuro",
    showBackground = true,
    widthDp = 390,
    heightDp = 890,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SearchContentPreview() {
    NoriWeatherAppTheme {
        SearchContent(
            query = "",
            selectedFilter = SearchFilter.ALL,
            isCurrentLocationSelected = false,
            uiState = UiState.Success(
                SearchUiState(
                    results = listOf(
                        previewItem(1, "São Paulo", SkyCondition.RAIN, DayPeriod.AFTERNOON, R.string.search_summary_raining, 18, isFavorite = true),
                        previewItem(2, "Rio de Janeiro", SkyCondition.SUNNY, DayPeriod.AFTERNOON, R.string.search_summary_clear, 29),
                        previewItem(3, "Curitiba", SkyCondition.PARTLY_CLOUDY, DayPeriod.MORNING, R.string.search_summary_partly_cloudy, 14, isFavorite = true),
                        previewItem(4, "Belo Horizonte", SkyCondition.SUNNY, DayPeriod.MORNING, R.string.search_summary_clear, 24),
                        previewItem(5, "Florianópolis", SkyCondition.SUNNY, DayPeriod.NIGHT, R.string.search_summary_clear, 21, isNight = true),
                    ),
                ),
            ),
            onQueryChange = {},
            onSelectFilter = {},
            onToggleCurrentLocation = {},
            onToggleFavorite = {},
            onSelectCity = {},
            onRetry = {},
        )
    }
}
