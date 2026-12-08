package com.thebugbusters.noriweatherapp.feature.favorites

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular
import com.thebugbusters.noriweatherapp.data.fake.FakeCities
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.home.components.iconRes
import com.thebugbusters.noriweatherapp.feature.home.components.labelRes
import com.thebugbusters.noriweatherapp.feature.home.components.tint
import org.koin.compose.viewmodel.koinViewModel

/** Cidades favoritas com a condição de agora de cada uma, salvas no Room. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    contentPadding: PaddingValues,
    onSearchCities: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        modifier = modifier.fillMaxSize(),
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
                onRemove = viewModel::remove,
                contentPadding = contentPadding,
            )
        }
    }
}

@Composable
private fun FavoritesList(
    state: FavoritesUiState,
    onRemove: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = spacing.pageMargin,
            end = spacing.pageMargin,
            top = contentPadding.calculateTopPadding() + spacing.gutterMd,
            bottom = contentPadding.calculateBottomPadding() + spacing.gutterLg,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
    ) {
        item(key = "title") {
            Text(
                text = stringResource(R.string.nav_favorites),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(bottom = spacing.gutterSm)
                    .semantics { heading() },
            )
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
            FavoriteCard(
                item = item,
                onRemove = { onRemove(item.city.id) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun FavoriteCard(
    item: FavoriteItem,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val place = listOfNotNull(item.city.region, item.city.country).joinToString(", ")
    val conditionLabel = item.condition?.let { stringResource(it.labelRes) }
    val description = if (item.temperature != null && conditionLabel != null) {
        stringResource(R.string.favorite_row_description, item.city.name, item.temperature, conditionLabel)
    } else {
        stringResource(R.string.favorite_row_loading_description, item.city.name)
    }
    NoriCard(modifier = modifier) {
        Row(
            modifier = Modifier.padding(start = spacing.gutterLg, top = spacing.gutterMd, bottom = spacing.gutterMd, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
            ) {
                ConditionIcon(item.condition)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.city.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(conditionLabel, place.ifEmpty { null }).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = item.temperature?.let { stringResource(R.string.temperature_value, it) } ?: "—",
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(R.drawable.ic_bookmark_fill1),
                    contentDescription = stringResource(R.string.favorite_remove, item.city.name),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ConditionIcon(condition: SkyCondition?) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(NoriTheme.colors.accentContainer, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) {
        if (condition != null) {
            Icon(
                painter = painterResource(condition.iconRes),
                contentDescription = null,
                tint = condition.tint(),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Preview(name = "Favoritas — Light", showBackground = true)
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
                    FavoriteItem(FakeCities.SaoPaulo, 24, SkyCondition.PARTLY_CLOUDY),
                    FavoriteItem(FakeCities.all[1], 31, SkyCondition.SUNNY),
                    FavoriteItem(FakeCities.all[2], null, null),
                ),
                refreshFailed = true,
            ),
            onRemove = {},
            contentPadding = PaddingValues(),
        )
    }
}
