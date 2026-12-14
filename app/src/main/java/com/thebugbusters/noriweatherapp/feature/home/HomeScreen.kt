package com.thebugbusters.noriweatherapp.feature.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.AnimatedUiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.component.WeatherUpdateBanner
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.home.components.AdviceCard
import com.thebugbusters.noriweatherapp.feature.home.components.AtmosphereBackground
import com.thebugbusters.noriweatherapp.feature.home.components.CurrentWeatherHero
import com.thebugbusters.noriweatherapp.feature.home.components.DryWindowCard
import com.thebugbusters.noriweatherapp.feature.home.components.HomeSkeleton
import com.thebugbusters.noriweatherapp.feature.home.components.HomeTopBar
import com.thebugbusters.noriweatherapp.feature.home.components.HourlyForecastSection
import com.thebugbusters.noriweatherapp.feature.home.components.WeeklyForecastSection
import com.thebugbusters.noriweatherapp.feature.settings.SettingsDialog
import org.koin.compose.viewmodel.koinViewModel
import java.time.LocalDateTime

/** Home ("Clima"). Observa o [HomeViewModel] e escolhe o que exibir para cada estado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenWeatherDetails: (City) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: HomeViewModel = koinViewModel(),
) {
    // Salvo: depois de trocar o idioma a Activity se recria e o diálogo não deve reabrir sozinho.
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val period by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val advice by viewModel.selectedAdvice.collectAsStateWithLifecycle()
    val hour by viewModel.selectedHour.collectAsStateWithLifecycle()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        modifier = modifier.fillMaxSize(),
    ) {
        AnimatedUiState(uiState) { state ->
            when (state) {
                UiState.Loading -> HomeSkeleton(contentPadding = contentPadding)
                is UiState.Error -> ErrorState(
                    type = state.type,
                    onRetry = viewModel::refresh,
                    modifier = Modifier.padding(contentPadding),
                )
                UiState.Empty -> EmptyState(
                    message = stringResource(R.string.weather_empty),
                    actionLabel = stringResource(R.string.action_refresh),
                    onAction = viewModel::refresh,
                    icon = R.drawable.ic_cloud,
                    modifier = Modifier.padding(contentPadding),
                )
                is UiState.Success -> HomeContent(
                    state = state.data,
                    isDarkTheme = isDarkTheme,
                    selectedPeriod = period ?: state.data.currentPeriod,
                    onSelectPeriod = viewModel::selectPeriod,
                    selectedAdvice = advice,
                    onSelectAdvice = viewModel::selectAdvice,
                    selectedHour = state.data.hourly.indexOfHour(hour),
                    onSelectHour = viewModel::selectHour,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = { showSettings = true },
                    onOpenWeatherDetails = { viewModel.detailsCity?.let(onOpenWeatherDetails) },
                    contentPadding = contentPadding,
                )
            }
        }
    }

    if (showSettings) {
        SettingsDialog(onDismiss = { showSettings = false })
    }
}

@Composable
fun HomeContent(
    state: HomeUiState,
    isDarkTheme: Boolean,
    selectedPeriod: DayPeriod,
    onSelectPeriod: (DayPeriod) -> Unit,
    selectedAdvice: AdviceCategory,
    onSelectAdvice: (AdviceCategory) -> Unit,
    selectedHour: Int,
    onSelectHour: (LocalDateTime) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeatherDetails: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val spacing = NoriTheme.spacing
    val sectionGap = spacing.sectionMargin - spacing.gutterLg
    val currentConditions = state.conditionsByPeriod[selectedPeriod]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Cidade nova começa do topo; na mesma cidade, a posição volta (troca de aba, rotação).
        val listState = rememberSaveable(state.city, saver = LazyListState.Saver) { LazyListState() }
        val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val background = MaterialTheme.colorScheme.background

        AtmosphereBackground(
            condition = currentConditions?.condition ?: SkyCondition.SUNNY,
            period = selectedPeriod,
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .graphicsLayer {
                    translationY = if (listState.firstVisibleItemIndex == 0) {
                        -listState.firstVisibleItemScrollOffset.toFloat()
                    } else {
                        -size.height
                    }
                },
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = spacing.pageMargin,
                end = spacing.pageMargin,
                top = contentPadding.calculateTopPadding() + spacing.gutterMd,
                bottom = contentPadding.calculateBottomPadding() + spacing.gutterXl,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterLg),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)) {
                    HomeTopBar(
                        city = state.city,
                        localTime = state.localTime,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        onOpenSettings = onOpenSettings,
                    )
                    val minutesAgo = state.minutesSinceUpdate
                    if ((state.isStale || state.refreshFailed) && minutesAgo != null) {
                        val messageId = if (state.refreshFailed) R.plurals.refresh_failed_minutes_ago else R.plurals.updated_minutes_ago
                        WeatherUpdateBanner(message = pluralStringResource(messageId, minutesAgo, minutesAgo))
                    }
                    currentConditions?.let {
                        CurrentWeatherHero(
                            conditions = it,
                            selectedPeriod = selectedPeriod,
                            onSelectPeriod = onSelectPeriod,
                            onSeeDetails = onOpenWeatherDetails,
                        )
                    }
                }
            }
            item(key = "advice") {
                AdviceCard(
                    adviceByCategory = state.adviceByCategory,
                    selectedCategory = selectedAdvice,
                    onSelectCategory = onSelectAdvice,
                    isAiAdvice = state.isAiAdvice,
                )
            }
            item(key = "dryWindow") {
                DryWindowCard(dryWindow = state.dryWindow)
            }
            item(key = "hourly") {
                HourlyForecastSection(
                    hours = state.hourly,
                    selectedIndex = selectedHour,
                    onSelectHour = onSelectHour,
                    modifier = Modifier.padding(top = sectionGap),
                )
            }
            item(key = "weekly") {
                WeeklyForecastSection(
                    days = state.daily,
                    modifier = Modifier.padding(top = sectionGap),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarHeight + spacing.gutterSm)
                .graphicsLayer {
                    alpha = if (listState.firstVisibleItemIndex == 0) {
                        (listState.firstVisibleItemScrollOffset / 120f).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                }
                .background(
                    Brush.verticalGradient(
                        0.7f to background,
                        1f to background.copy(alpha = 0f),
                    ),
                ),
        )
    }
}

@Preview(name = "Clima — claro", showBackground = true, heightDp = 1280)
@Preview(
    name = "Clima — escuro",
    showBackground = true,
    heightDp = 1280,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun HomeContentPreview() {
    NoriWeatherAppTheme {
        val isDark = NoriTheme.colors.isDark
        HomeContent(
            state = HomeSampleData.state,
            isDarkTheme = isDark,
            selectedPeriod = DayPeriod.AFTERNOON,
            onSelectPeriod = {},
            selectedAdvice = AdviceCategory.CLOTHING,
            onSelectAdvice = {},
            selectedHour = 0,
            onSelectHour = {},
            onToggleTheme = {},
            onOpenSettings = {},
            onOpenWeatherDetails = {},
        )
    }
}
