package com.thebugbusters.noriweatherapp.feature.search.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.feature.search.SearchFilter
import com.thebugbusters.noriweatherapp.feature.search.labelRes

@Composable
fun SearchFilterRow(
    selectedFilter: SearchFilter,
    isCurrentLocationSelected: Boolean,
    onSelectCurrentLocation: () -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val colors = NoriTheme.colors

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = spacing.pageMargin),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
    ) {
        item(key = "current_location") {
            FilterChip(
                selected = isCurrentLocationSelected,
                onClick = onSelectCurrentLocation,
                shape = CircleShape,
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(colors.dryStart, CircleShape),
                    )
                },
                label = { Text(stringResource(R.string.search_filter_current_location)) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                border = null,
            )
        }
        items(SearchFilter.entries, key = { it.name }) { filter ->
            val selected = filter == selectedFilter
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                shape = CircleShape,
                label = { Text(stringResource(filter.labelRes())) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.cardContainer,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                    selectedLabelColor = MaterialTheme.colorScheme.inverseOnSurface,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
        }
    }
}

@Preview(
    name = "SearchFilterRow — claro",
    showBackground = true,
)
@Preview(
    name = "SearchFilterRow — escuro",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SearchFilterRowPreview() {
    NoriWeatherAppTheme {
        val isDark = NoriTheme.colors.isDark
        var selectedFilter by remember {
            mutableStateOf(SearchFilter.entries.first())
        }
        var isCurrentLocationSelected by remember {
            mutableStateOf(true)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            ) {
                SearchFilterRow(
                    selectedFilter = selectedFilter,
                    isCurrentLocationSelected = isCurrentLocationSelected,
                    onSelectCurrentLocation = {
                        isCurrentLocationSelected = !isCurrentLocationSelected
                    },
                    onSelectFilter = { filter ->
                        selectedFilter = filter
                    },
                )
            }
        }
    }
}