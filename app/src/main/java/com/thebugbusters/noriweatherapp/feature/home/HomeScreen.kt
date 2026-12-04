package com.thebugbusters.noriweatherapp.feature.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.feature.home.components.AdviceCard
import com.thebugbusters.noriweatherapp.feature.home.components.AtmosphereBackground
import com.thebugbusters.noriweatherapp.feature.home.components.CurrentWeatherHero
import com.thebugbusters.noriweatherapp.feature.home.components.DryWindowCard
import com.thebugbusters.noriweatherapp.feature.home.components.HomeTopBar
import com.thebugbusters.noriweatherapp.feature.home.components.HourlyForecastSection
import com.thebugbusters.noriweatherapp.feature.home.components.WeeklyForecastSection
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme

/** Home ("Clima"). Por enquanto usa [HomeSampleData]; a API entra num passo seguinte. */
@Composable
fun HomeScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeekDetails: (city: String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val state = remember { HomeSampleData.state }
    var period by rememberSaveable { mutableStateOf(DayPeriod.AFTERNOON) }
    var adviceCategory by rememberSaveable { mutableStateOf(AdviceCategory.CLOTHING) }
    var selectedHour by rememberSaveable { mutableIntStateOf(0) }

    HomeContent(
        state = state,
        isDarkTheme = isDarkTheme,
        selectedPeriod = period,
        onSelectPeriod = { period = it },
        selectedAdvice = adviceCategory,
        onSelectAdvice = { adviceCategory = it },
        selectedHour = selectedHour,
        onSelectHour = { selectedHour = it },
        onToggleTheme = onToggleTheme,
        onOpenSettings = onOpenSettings,
        onOpenWeekDetails = { onOpenWeekDetails(state.city) },
        contentPadding = contentPadding,
        modifier = modifier,
    )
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
    onSelectHour: (Int) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeekDetails: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val spacing = NoriTheme.spacing
    val sectionGap = spacing.sectionMargin - spacing.gutterLg

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val listState = rememberLazyListState()
        val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val background = MaterialTheme.colorScheme.background

        // O brilho acompanha o topo da lista; lido em graphicsLayer para não recompor ao rolar.
        AtmosphereBackground(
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
                    CurrentWeatherHero(
                        conditions = state.conditionsByPeriod.getValue(selectedPeriod),
                        selectedPeriod = selectedPeriod,
                        onSelectPeriod = onSelectPeriod,
                        modifier = Modifier.padding(bottom = sectionGap),
                    )
                }
            }
            item(key = "advice") {
                AdviceCard(
                    adviceByCategory = state.adviceByCategory,
                    selectedCategory = selectedAdvice,
                    onSelectCategory = onSelectAdvice,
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
                    onSeeDetails = onOpenWeekDetails,
                    modifier = Modifier.padding(top = sectionGap),
                )
            }
        }

        // Scrim da status bar: aparece conforme o conteúdo rola por baixo dela.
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
            onOpenWeekDetails = {},
        )
    }
}
