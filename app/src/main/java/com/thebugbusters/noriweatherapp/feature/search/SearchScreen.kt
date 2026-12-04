package com.thebugbusters.noriweatherapp.feature.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * Busca de cidades (esqueleto funcional da fase 1).
 * O visual final do protótipo entra na fase 2 com o Dev Funcionalidades.
 */
@Composable
fun SearchScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = NoriTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(top = spacing.gutterMd),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            label = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin),
        )
        when (val state = uiState) {
            UiState.Loading -> LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterLg),
            )
            UiState.Empty -> EmptyState(
                message = stringResource(
                    if (query.isBlank()) R.string.search_empty_query else R.string.search_no_results,
                ),
            )
            is UiState.Error -> ErrorState(type = state.type, onRetry = viewModel::retry)
            is UiState.Success -> LazyColumn(
                contentPadding = PaddingValues(vertical = spacing.gutterMd),
            ) {
                items(state.data, key = { it.city.id }) { item ->
                    SearchResultRow(item = item, onToggleFavorite = { viewModel.toggleFavorite(item) })
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = spacing.pageMargin),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    item: CitySearchItem,
    onToggleFavorite: () -> Unit,
) {
    ListItem(
        supportingContent = {
            Text(listOfNotNull(item.city.region, item.city.country).joinToString(", "))
        },
        trailingContent = {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    painter = painterResource(
                        if (item.isFavorite) R.drawable.ic_bookmark_fill1 else R.drawable.ic_bookmark,
                    ),
                    contentDescription = stringResource(
                        if (item.isFavorite) R.string.favorite_remove else R.string.favorite_add,
                        item.city.name,
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.padding(horizontal = NoriTheme.spacing.gutterSm),
    ) {
        Text(item.city.name)
    }
}
