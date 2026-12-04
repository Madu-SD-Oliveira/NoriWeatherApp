package com.thebugbusters.noriweatherapp.feature.favorites

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular
import org.koin.compose.viewmodel.koinViewModel

/**
 * Cidades favoritas (esqueleto funcional da fase 1).
 * O visual do protótipo e o Room entram na fase 3.
 */
@Composable
fun FavoritesScreen(
    contentPadding: PaddingValues,
    onSearchCities: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = NoriTheme.spacing
    val screenModifier = modifier
        .fillMaxSize()
        .padding(contentPadding)

    when (val state = uiState) {
        UiState.Loading -> Row(screenModifier, verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.padding(spacing.pageMargin))
        }
        UiState.Empty -> EmptyState(
            message = stringResource(R.string.favorites_empty),
            actionLabel = stringResource(R.string.favorites_empty_action),
            onAction = onSearchCities,
            modifier = screenModifier,
        )
        is UiState.Error -> ErrorState(type = state.type, onRetry = viewModel::refresh, modifier = screenModifier)
        is UiState.Success -> LazyColumn(
            modifier = screenModifier,
            contentPadding = PaddingValues(vertical = spacing.gutterMd),
        ) {
            item {
                Text(
                    text = stringResource(R.string.nav_favorites),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
                        .semantics { heading() },
                )
            }
            items(state.data, key = { it.city.id }) { item ->
                FavoriteRow(item = item, onRemove = { viewModel.remove(item.city.id) })
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = spacing.pageMargin),
                )
            }
        }
    }
}

@Composable
private fun FavoriteRow(
    item: FavoriteItem,
    onRemove: () -> Unit,
) {
    ListItem(
        supportingContent = {
            Text(listOfNotNull(item.city.region, item.city.country).joinToString(", "))
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.temperature?.let { stringResource(R.string.temperature_value, it) } ?: "—",
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onRemove) {
                    Icon(
                        painter = painterResource(R.drawable.ic_bookmark_fill1),
                        contentDescription = stringResource(R.string.favorite_remove, item.city.name),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.padding(horizontal = NoriTheme.spacing.gutterSm),
    ) {
        Text(item.city.name)
    }
}
