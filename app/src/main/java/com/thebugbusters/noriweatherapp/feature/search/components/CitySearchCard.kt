package com.thebugbusters.noriweatherapp.feature.search.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherCloudyEnd
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherCloudyStart
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherSunStart
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.home.components.iconRes
import com.thebugbusters.noriweatherapp.feature.search.CitySearchItem

private data class CardConditionStyle(
    val tileColor: Color,
    val glowColor: Color,
)

@Composable
private fun rememberCardConditionStyle(condition: SkyCondition?): CardConditionStyle {
    val noriColors = NoriTheme.colors
    return remember(condition, noriColors) {
        when (condition) {
            SkyCondition.SUNNY -> CardConditionStyle(
                tileColor = noriColors.sunAccent,
                glowColor = WeatherSunStart,
            )
            SkyCondition.RAIN -> CardConditionStyle(
                tileColor = noriColors.wetStart,
                glowColor = noriColors.wetEnd,
            )
            SkyCondition.CLOUDY -> CardConditionStyle(
                tileColor = WeatherCloudyEnd,
                glowColor = WeatherCloudyStart,
            )
            else -> CardConditionStyle(
                tileColor = noriColors.liveIndicator,
                glowColor = noriColors.temperatureWarm,
            )
        }
    }
}

@Composable
fun CitySearchCard(
    item: CitySearchItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val noriColors = NoriTheme.colors
    val style = rememberCardConditionStyle(item.condition)

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = noriColors.cardContainer,
        border = BorderStroke(1.dp, noriColors.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        0.55f to Color.Transparent,
                        1.0f to style.glowColor.copy(alpha = if (noriColors.isDark) 0.22f else 0.16f),
                    ),
                )
                .padding(horizontal = spacing.gutterLg, vertical = spacing.gutterMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(style.tileColor, MaterialTheme.shapes.large),
            ) {
                // Sem ícone enquanto a condição carrega, para não sugerir um tempo que não sabemos.
                item.condition?.let { condition ->
                    Icon(
                        painter = painterResource(condition.iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterXs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                ) {
                    Text(
                        text = item.city.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    item.periodLabel?.let { period ->
                        Text(
                            text = period,
                            style = MaterialTheme.typography.labelSmall,
                            color = noriColors.onBadgeContainer,
                            modifier = Modifier
                                .background(noriColors.badgeContainer, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                val subtitle = item.summary
                    ?: listOfNotNull(item.city.region, item.city.country).joinToString(", ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs),
            ) {
                Text(
                    text = item.temperature?.let { stringResource(R.string.temperature_value, it) } ?: "—",
                    style = MaterialTheme.typography.headlineMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        painter = painterResource(
                            if (item.isFavorite) R.drawable.ic_bookmark_fill1 else R.drawable.ic_bookmark,
                        ),
                        contentDescription = stringResource(
                            if (item.isFavorite) R.string.favorite_remove else R.string.favorite_add,
                            item.city.name,
                        ),
                        tint = if (item.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Preview(
    name = "CitySearchCard — claro",
    showBackground = true,
)
@Preview(
    name = "CitySearchCard — escuro",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun CitySearchCardPreview() {
    NoriWeatherAppTheme {
        var isFavoriteFirst by remember { mutableStateOf(true) }
        var isFavoriteSecond by remember { mutableStateOf(false) }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CitySearchCard(
                    item = CitySearchItem(
                        city = City(
                            id = 1L,
                            name = "São Paulo",
                            region = "SP",
                            country = "Brasil",
                            latitude = -23.5505,
                            longitude = -46.6333,
                        ),
                        condition = SkyCondition.SUNNY,
                        temperature = 27,
                        summary = "Céu limpo e brisa leve",
                        periodLabel = "Agora",
                        isFavorite = isFavoriteFirst,
                    ),
                    onClick = {},
                    onToggleFavorite = { isFavoriteFirst = !isFavoriteFirst },
                )

                CitySearchCard(
                    item = CitySearchItem(
                        city = City(
                            id = 2L,
                            name = "Campos do Jordão",
                            region = "SP",
                            country = "Brasil",
                            latitude = -22.7394,
                            longitude = -45.5913,
                        ),
                        condition = SkyCondition.RAIN,
                        temperature = 14,
                        summary = null,
                        periodLabel = null,
                        isFavorite = isFavoriteSecond,
                    ),
                    onClick = {},
                    onToggleFavorite = { isFavoriteSecond = !isFavoriteSecond },
                )
            }
        }
    }
}