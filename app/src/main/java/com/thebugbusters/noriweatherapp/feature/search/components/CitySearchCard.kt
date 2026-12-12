package com.thebugbusters.noriweatherapp.feature.search.components

import com.thebugbusters.noriweatherapp.core.designsystem.text.inDisplayUnit
import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.core.designsystem.text.asString
import com.thebugbusters.noriweatherapp.core.designsystem.theme.HeroTemperatureStyle
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyApricot
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyLavender
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyPeriwinkle
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherCloudyEnd
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherCloudyStart
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherNightEnd
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherNightStart
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherRainEnd
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherRainStart
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherStormEnd
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherStormStart
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherSunEnd
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherSunStart
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.home.DayPeriod
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.home.components.iconRes
import com.thebugbusters.noriweatherapp.feature.search.CitySearchItem

/** Temperatura do cartão: a mesma Poppins Light da Home, no tamanho do protótipo. */
private val CardTemperatureStyle = HeroTemperatureStyle.copy(
    fontSize = 28.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.5).sp,
)

/** Paleta do cartão pela condição: ícone, gradiente do ícone e brilho à direita. */
private data class CardStyle(
    @param:DrawableRes val icon: Int?,
    val tile: List<Color>,
    val glow: Color,
)

private fun CitySearchItem.cardStyle(isDark: Boolean): CardStyle {
    val glowAlpha = if (isDark) 0.16f else 0.24f
    val night = isNight && (condition == SkyCondition.SUNNY || condition == SkyCondition.PARTLY_CLOUDY)
    return when {
        condition == null -> CardStyle(icon = null, tile = listOf(Color.Transparent, Color.Transparent), glow = Color.Transparent)
        night -> CardStyle(
            icon = R.drawable.ic_dark_mode,
            tile = listOf(WeatherNightEnd, WeatherNightStart),
            glow = WeatherNightEnd.copy(alpha = if (isDark) 0.3f else 0.2f),
        )
        else -> when (condition) {
            SkyCondition.SUNNY -> CardStyle(condition.iconRes, listOf(WeatherSunStart, WeatherSunEnd), SkyApricot.copy(alpha = glowAlpha))
            SkyCondition.PARTLY_CLOUDY ->
                CardStyle(condition.iconRes, listOf(WeatherCloudyStart, WeatherCloudyEnd), SkyPeriwinkle.copy(alpha = glowAlpha))
            SkyCondition.CLOUDY ->
                CardStyle(condition.iconRes, listOf(WeatherCloudyStart, WeatherCloudyEnd), SkyLavender.copy(alpha = glowAlpha))
            SkyCondition.RAIN ->
                CardStyle(condition.iconRes, listOf(WeatherRainStart, WeatherRainEnd), SkyPeriwinkle.copy(alpha = glowAlpha))
            SkyCondition.STORM ->
                CardStyle(condition.iconRes, listOf(WeatherStormStart, WeatherStormEnd), SkyLavender.copy(alpha = glowAlpha))
        }
    }
}

/** Sol à tarde é o pico de calor: o selo do período fica em pêssego, como no protótipo. */
private val CitySearchItem.isWarmBadge: Boolean
    get() = condition == SkyCondition.SUNNY && !isNight && period == DayPeriod.AFTERNOON

@Composable
fun CitySearchCard(
    item: CitySearchItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val noriColors = NoriTheme.colors
    val style = item.cardStyle(noriColors.isDark)
    val currentLocationLabel = stringResource(R.string.search_filter_current_location)

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = noriColors.cardContainer,
        border = BorderStroke(1.dp, noriColors.cardBorder.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(0.55f to Color.Transparent, 1f to style.glow))
                .padding(start = CardInset, top = CardInset, bottom = CardInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(TileSize)
                    .background(
                        if (style.icon == null) {
                            Brush.linearGradient(listOf(noriColors.rangeTrack, noriColors.rangeTrack))
                        } else {
                            Brush.linearGradient(style.tile)
                        },
                        MaterialTheme.shapes.large,
                    ),
            ) {
                // Sem ícone enquanto a condição carrega, para não sugerir um tempo que não sabemos.
                style.icon?.let { icon ->
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.isCurrentLocation) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(noriColors.liveIndicator, CircleShape)
                                .semantics { contentDescription = currentLocationLabel },
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = item.city.name,
                        style = MaterialTheme.typography.titleMedium.copy(lineHeight = 20.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    item.period?.let { period ->
                        Spacer(Modifier.width(8.dp))
                        PeriodBadge(label = stringResource(period.labelRes), warm = item.isWarmBadge)
                    }
                }
                // Na busca, o lugar vem antes: é ele que diferencia cidades com o mesmo nome, e se
                // a linha for cortada o ícone ainda mostra a condição.
                val subtitle = listOfNotNull(item.place, item.summary?.asString()).joinToString(" • ")
                    .ifBlank { listOfNotNull(item.city.region, item.city.country).joinToString(", ") }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = item.temperature?.let { stringResource(R.string.temperature_value, it.inDisplayUnit()) } ?: "—",
                style = CardTemperatureStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(onClick = onToggleFavorite, modifier = Modifier.layoutHeight(TileSize)) {
                Icon(
                    painter = painterResource(
                        if (item.isFavorite) R.drawable.ic_bookmark_fill1 else R.drawable.ic_bookmark_add,
                    ),
                    contentDescription = stringResource(
                        if (item.isFavorite) R.string.favorite_remove else R.string.favorite_add,
                        item.city.name,
                    ),
                    tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private val TileSize = 40.dp

/** Margem interna do protótipo, contando a borda de 1dp. */
private val CardInset = 17.dp

/**
 * Ocupa só [height] no layout, centrado, sem encolher o que desenha: o botão mantém os 48dp
 * de toque e o cartão fica com a altura do protótipo (ícone de 40dp + [CardInset] em cima e embaixo).
 */
private fun Modifier.layoutHeight(height: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0))
    val reported = minOf(placeable.height, height.roundToPx())
    layout(placeable.width, reported) {
        placeable.place(0, (reported - placeable.height) / 2)
    }
}

@Composable
private fun PeriodBadge(label: String, warm: Boolean) {
    val colors = NoriTheme.colors
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.sp),
        color = if (warm) colors.onBadgeContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier
            .background(
                if (warm) colors.badgeContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                CircleShape,
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

private val DayPeriod.labelRes: Int
    get() = when (this) {
        DayPeriod.MORNING -> R.string.period_morning
        DayPeriod.AFTERNOON -> R.string.period_afternoon
        DayPeriod.NIGHT -> R.string.period_night
    }

private fun previewCity(id: Long, name: String) = City(id, name, null, "Brasil", 0.0, 0.0)

@Preview(name = "CitySearchCard — claro", showBackground = true, backgroundColor = 0xFFF3F3F1)
@Preview(
    name = "CitySearchCard — escuro",
    showBackground = true,
    backgroundColor = 0xFF343740,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun CitySearchCardPreview() {
    NoriWeatherAppTheme {
        var favorite by remember { mutableStateOf(true) }
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CitySearchCard(
                item = CitySearchItem(
                    city = previewCity(1, "São Paulo"),
                    condition = SkyCondition.RAIN,
                    period = DayPeriod.AFTERNOON,
                    summary = uiText(R.string.search_summary_rain_at, 17),
                    temperature = 18,
                    isFavorite = favorite,
                    isCurrentLocation = true,
                ),
                onClick = {},
                onToggleFavorite = { favorite = !favorite },
            )
            CitySearchCard(
                item = CitySearchItem(
                    city = previewCity(2, "Rio de Janeiro"),
                    condition = SkyCondition.SUNNY,
                    period = DayPeriod.AFTERNOON,
                    summary = uiText(R.string.search_summary_clear),
                    temperature = 29,
                ),
                onClick = {},
                onToggleFavorite = {},
            )
            CitySearchCard(
                item = CitySearchItem(
                    city = previewCity(3, "Florianópolis"),
                    condition = SkyCondition.SUNNY,
                    isNight = true,
                    period = DayPeriod.NIGHT,
                    summary = uiText(R.string.search_summary_clear),
                    temperature = 21,
                ),
                onClick = {},
                onToggleFavorite = {},
            )
            CitySearchCard(
                item = CitySearchItem(city = previewCity(4, "Curitiba")),
                onClick = {},
                onToggleFavorite = {},
            )
        }
    }
}
