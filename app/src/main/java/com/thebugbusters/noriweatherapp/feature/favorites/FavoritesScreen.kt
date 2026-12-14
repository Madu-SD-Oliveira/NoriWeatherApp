package com.thebugbusters.noriweatherapp.feature.favorites

import com.thebugbusters.noriweatherapp.core.designsystem.text.inDisplayUnit
import android.content.res.Configuration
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.text.asString
import com.thebugbusters.noriweatherapp.core.designsystem.theme.HeroTemperatureStyle
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyApricot
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyBlue
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyLavender
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyPeriwinkle
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherCloudyEnd
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherRainStart
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherSunEnd
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherSunStart
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular
import com.thebugbusters.noriweatherapp.data.fake.FakeCities
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.home.DayPeriod
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.home.components.labelRes
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private val CityTemperatureStyle = HeroTemperatureStyle.copy(
    fontSize = 48.sp,
    lineHeight = 52.sp,
    letterSpacing = (-1).sp,
)

/** Cidades favoritas com a condição de agora de cada uma, salvas no Room. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    contentPadding: PaddingValues,
    onSearchCities: () -> Unit,
    onCitySelected: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    val onRemove: (City) -> Unit = { city ->
        viewModel.remove(city.id)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.favorite_removed, city.name),
                actionLabel = resources.getString(R.string.action_undo),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(city)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            val screenModifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
            when (val state = uiState) {
                UiState.Loading -> Box(screenModifier, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                UiState.Empty -> EmptyState(
                    message = stringResource(R.string.favorites_empty),
                    actionLabel = stringResource(R.string.favorites_empty_action),
                    onAction = onSearchCities,
                    modifier = screenModifier.verticalScroll(rememberScrollState()),
                )
                is UiState.Error -> ErrorState(
                    type = state.type,
                    onRetry = viewModel::refresh,
                    modifier = screenModifier.verticalScroll(rememberScrollState()),
                )
                is UiState.Success -> FavoritesList(
                    state = state.data,
                    onAdd = onSearchCities,
                    onOpen = { city ->
                        viewModel.select(city)
                        onCitySelected()
                    },
                    onRemove = onRemove,
                    contentPadding = contentPadding,
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            snackbar = { data ->
                // Ação no azul claro do design system, legível sobre o fundo escuro da snackbar.
                Snackbar(snackbarData = data, actionColor = SkyBlue, shape = MaterialTheme.shapes.medium)
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(contentPadding)
                .padding(NoriTheme.spacing.gutterMd),
        )
    }
}

@Composable
private fun FavoritesList(
    state: FavoritesUiState,
    onAdd: () -> Unit,
    onOpen: (City) -> Unit,
    onRemove: (City) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    // Todas as barras usam a mesma escala, para dar para comparar as cidades.
    val scaleMin = state.items.mapNotNull { it.min }.minOrNull()
    val scaleMax = state.items.mapNotNull { it.max }.maxOrNull()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = spacing.pageMargin,
            end = spacing.pageMargin,
            top = contentPadding.calculateTopPadding() + spacing.gutterMd,
            bottom = contentPadding.calculateBottomPadding() + spacing.gutterLg,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
    ) {
        item(key = "header") {
            FavoritesHeader(count = state.items.size, onAdd = onAdd)
        }
        if (state.refreshFailed) {
            item(key = "refreshFailed") {
                Text(
                    text = stringResource(R.string.favorites_refresh_failed),
                    style = MaterialTheme.typography.labelLarge,
                    color = NoriTheme.colors.onBadgeContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NoriTheme.colors.badgeContainer, MaterialTheme.shapes.medium)
                        .padding(horizontal = spacing.gutterMd, vertical = spacing.gutterSm),
                )
            }
        }
        items(state.items, key = { it.city.id }) { item ->
            SwipeToRemove(
                onRemove = { onRemove(item.city) },
                modifier = Modifier.animateItem(),
            ) {
                FavoriteCard(
                    item = item,
                    scaleMin = scaleMin,
                    scaleMax = scaleMax,
                    onOpen = { onOpen(item.city) },
                    onRemove = { onRemove(item.city) },
                )
            }
        }
    }
}

@Composable
private fun FavoritesHeader(
    count: Int,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = NoriTheme.spacing.gutterXs),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.nav_favorites),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = pluralStringResource(R.plurals.favorites_subtitle, count, count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            onClick = onAdd,
            shape = CircleShape,
            color = NoriTheme.colors.cardContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.favorites_add),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Arrastar o cartão para a esquerda remove a cidade (com «Desfazer» na snackbar). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToRemove(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        onDismiss = { onRemove() },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.large)
                    .padding(horizontal = NoriTheme.spacing.gutterLg),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = stringResource(R.string.favorite_swipe_remove),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
        modifier = modifier,
    ) {
        content()
    }
}

@Composable
private fun FavoriteCard(
    item: FavoriteItem,
    scaleMin: Int?,
    scaleMax: Int?,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val conditionLabel = item.condition?.let { stringResource(it.labelRes(item.isNight)) }
    val periodLabel = item.period?.let { stringResource(it.labelRes) }
    val tip = item.tip?.asString()
    val description = if (item.temperature != null && conditionLabel != null) {
        listOfNotNull(
            stringResource(R.string.favorite_row_description, item.city.name, item.temperature.inDisplayUnit(), conditionLabel),
            tip,
        ).joinToString(". ")
    } else {
        stringResource(R.string.favorite_row_loading_description, item.city.name)
    }
    val removeLabel = stringResource(R.string.favorite_remove, item.city.name)
    val openLabel = stringResource(R.string.favorite_open)
    val glow = item.condition.glowColor()

    NoriCard(
        onClick = onOpen,
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            // clearAndSetSemantics apaga o clique do cartão: o leitor de tela recebe de novo aqui.
            onClick(label = openLabel) { onOpen(); true }
            customActions = listOf(CustomAccessibilityAction(removeLabel) { onRemove(); true })
        },
    ) {
        Column(
            modifier = Modifier
                .drawBehind {
                    // Brilho suave da condição no canto superior direito, como no protótipo.
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(glow, Color.Transparent),
                            center = Offset(size.width * 0.9f, size.height * 0.15f),
                            radius = size.width * 0.55f,
                        ),
                    )
                }
                .padding(horizontal = spacing.gutterLg, vertical = spacing.gutterMd),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f).padding(top = spacing.gutterXs)) {
                    val overline = listOfNotNull(periodLabel, conditionLabel)
                    if (overline.isNotEmpty()) {
                        Text(
                            text = overline.joinToString(" • ").uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = item.condition.overlineColor(),
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = item.city.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (tip != null) {
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = item.temperature?.let { stringResource(R.string.temperature_value, it.inDisplayUnit()) } ?: "—",
                    style = CityTemperatureStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (item.min != null && item.max != null && scaleMin != null && scaleMax != null) {
                Spacer(Modifier.height(spacing.gutterMd))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.temperature_value, item.min.inDisplayUnit()),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RangeBar(
                        min = item.min,
                        max = item.max,
                        scaleMin = scaleMin,
                        scaleMax = scaleMax,
                        colors = item.condition.rangeColors(),
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .padding(horizontal = spacing.gutterMd),
                    )
                    Text(
                        text = stringResource(R.string.temperature_value, item.max.inDisplayUnit()),
                        style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun RangeBar(
    min: Int,
    max: Int,
    scaleMin: Int,
    scaleMax: Int,
    colors: Pair<Color, Color>,
    modifier: Modifier = Modifier,
) {
    val track = NoriTheme.colors.rangeTrack
    Canvas(modifier = modifier) {
        val barHeight = 4.dp.toPx()
        val top = (size.height - barHeight) / 2f
        val radius = CornerRadius(barHeight / 2f)
        val span = (scaleMax - scaleMin).coerceAtLeast(1).toFloat()
        fun xFor(value: Int) = size.width * ((value - scaleMin) / span).coerceIn(0f, 1f)

        drawRoundRect(track, Offset(0f, top), Size(size.width, barHeight), radius)
        val startX = xFor(min)
        val endX = xFor(max).coerceAtLeast(startX + barHeight)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(colors.first, colors.second), startX = startX, endX = endX),
            topLeft = Offset(startX, top),
            size = Size(endX - startX, barHeight),
            cornerRadius = radius,
        )
    }
}

/** Paletas do design system: sol em laranja, nublado em lavanda, chuva em azul. */
private fun SkyCondition?.rangeColors(): Pair<Color, Color> = when (this) {
    SkyCondition.SUNNY, SkyCondition.PARTLY_CLOUDY -> WeatherSunStart to WeatherSunEnd
    SkyCondition.CLOUDY -> WeatherCloudyEnd to SkyLavender
    SkyCondition.RAIN, SkyCondition.STORM, null -> WeatherRainStart to SkyPeriwinkle
}

@Composable
private fun SkyCondition?.glowColor(): Color {
    val alpha = if (NoriTheme.colors.isDark) 0.14f else 0.32f
    return when (this) {
        SkyCondition.SUNNY, SkyCondition.PARTLY_CLOUDY -> SkyApricot
        SkyCondition.CLOUDY -> SkyLavender
        SkyCondition.RAIN, SkyCondition.STORM -> SkyPeriwinkle
        null -> Color.Transparent
    }.copy(alpha = alpha)
}

@Composable
private fun SkyCondition?.overlineColor(): Color = when (this) {
    SkyCondition.SUNNY, SkyCondition.PARTLY_CLOUDY -> NoriTheme.colors.onBadgeContainer
    SkyCondition.RAIN, SkyCondition.STORM -> MaterialTheme.colorScheme.primary
    SkyCondition.CLOUDY, null -> MaterialTheme.colorScheme.onSurfaceVariant
}

private val DayPeriod.labelRes: Int
    get() = when (this) {
        DayPeriod.MORNING -> R.string.period_morning
        DayPeriod.AFTERNOON -> R.string.period_afternoon
        DayPeriod.NIGHT -> R.string.period_night
    }

@Preview(name = "Favoritas — Light", showBackground = true, backgroundColor = 0xFFF3F3F1)
@Preview(
    name = "Favoritas — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun FavoritesListPreview() {
    NoriWeatherAppTheme {
        FavoritesList(
            state = FavoritesUiState(
                items = listOf(
                    FavoriteItem(
                        FakeCities.SaoPaulo, 18, SkyCondition.RAIN, DayPeriod.AFTERNOON, 16, 22,
                        uiText(R.string.favorite_tip_rain_at, 17),
                    ),
                    FavoriteItem(
                        FakeCities.all[2], 14, SkyCondition.CLOUDY, DayPeriod.MORNING, 10, 18,
                        uiText(R.string.favorite_tip_cool),
                    ),
                    FavoriteItem(
                        FakeCities.all[1], 29, SkyCondition.SUNNY, DayPeriod.AFTERNOON, 23, 32,
                        uiText(R.string.favorite_tip_hot),
                    ),
                ),
            ),
            onAdd = {},
            onOpen = {},
            onRemove = {},
            contentPadding = PaddingValues(),
        )
    }
}
