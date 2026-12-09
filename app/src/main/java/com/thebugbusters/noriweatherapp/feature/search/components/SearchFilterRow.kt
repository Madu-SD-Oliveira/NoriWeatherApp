package com.thebugbusters.noriweatherapp.feature.search.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.feature.search.SearchFilter
import com.thebugbusters.noriweatherapp.feature.search.labelRes

/**
 * «Local atual» e os filtros de clima. As pílulas têm 28dp como no protótipo, centradas numa
 * área de toque de 48dp: a linha ocupa 48dp de altura.
 */
@Composable
fun SearchFilterRow(
    selectedFilter: SearchFilter,
    isCurrentLocationSelected: Boolean,
    onToggleCurrentLocation: () -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val colors = NoriTheme.colors

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = spacing.pageMargin),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "current_location") {
            Surface(
                checked = isCurrentLocationSelected,
                onCheckedChange = { onToggleCurrentLocation() },
                shape = CircleShape,
                color = if (isCurrentLocationSelected) colors.onAccentContainer else colors.accentContainer,
                contentColor = if (isCurrentLocationSelected) colors.accentContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(ChipHeight),
            ) {
                PillContent {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(colors.liveIndicator, CircleShape),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(stringResource(R.string.search_filter_current_location), style = ChipTextStyle)
                }
            }
        }
        items(SearchFilter.entries, key = { it.name }) { filter ->
            val selected = filter == selectedFilter
            Surface(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                shape = CircleShape,
                color = if (selected) colors.heroSegmentSelected else colors.cardContainer,
                contentColor = if (selected) colors.onHeroSegmentSelected else MaterialTheme.colorScheme.onSurfaceVariant,
                border = if (selected) null else BorderStroke(1.dp, colors.cardBorder.copy(alpha = 0.5f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(ChipHeight),
            ) {
                PillContent { Text(stringResource(filter.labelRes()), style = ChipTextStyle) }
            }
        }
    }
}

@Composable
private fun PillContent(content: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 14.dp),
    ) { content() }
}

private val ChipHeight = 28.dp

private val ChipTextStyle
    @Composable get() = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 16.sp)

@Preview(name = "SearchFilterRow — claro", showBackground = true, backgroundColor = 0xFFF3F3F1)
@Preview(
    name = "SearchFilterRow — escuro",
    showBackground = true,
    backgroundColor = 0xFF343740,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SearchFilterRowPreview() {
    NoriWeatherAppTheme {
        var selectedFilter by remember { mutableStateOf(SearchFilter.ALL) }
        var currentLocation by remember { mutableStateOf(false) }
        SearchFilterRow(
            selectedFilter = selectedFilter,
            isCurrentLocationSelected = currentLocation,
            onToggleCurrentLocation = { currentLocation = !currentLocation },
            onSelectFilter = { selectedFilter = it },
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}
