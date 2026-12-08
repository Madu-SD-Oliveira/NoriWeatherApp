package com.thebugbusters.noriweatherapp.feature.home.components

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.component.SectionHeader
import com.thebugbusters.noriweatherapp.feature.home.DailyItem
import com.thebugbusters.noriweatherapp.feature.home.HomeSampleData
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular
import com.thebugbusters.noriweatherapp.core.designsystem.theme.temperatureColor

private const val HIGH_RAIN_CHANCE = 50

@Composable
fun WeeklyForecastSection(
    days: List<DailyItem>,
    onSeeDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val weekMin = days.minOf { it.min }
    val weekMax = days.maxOf { it.max }
    Column(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.weekly_title),
            trailing = {
                Row(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button, onClick = onSeeDetails)
                        .padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.weekly_see_details),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
        )
        Spacer(Modifier.height(NoriTheme.spacing.gutterMd))
        NoriCard {
            Column(modifier = Modifier.padding(horizontal = NoriTheme.spacing.gutterLg)) {
                days.forEachIndexed { index, day ->
                    DayRow(
                        day = day,
                        isToday = day.dayOffset == 0,
                        weekMin = weekMin,
                        weekMax = weekMax,
                    )
                    if (index < days.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayRow(
    day: DailyItem,
    isToday: Boolean,
    weekMin: Int,
    weekMax: Int,
) {
    val description = stringResource(
        R.string.weekly_row_description,
        dayLabel(day),
        stringResource(day.condition.labelRes),
        day.rainChance,
        day.min,
        day.max,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dayLabel(day),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isToday) FontWeight.Medium else FontWeight.Normal,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.width(84.dp),
        )
        Row(
            modifier = Modifier.width(60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(day.condition.iconRes),
                contentDescription = null,
                tint = day.condition.tint(),
                modifier = Modifier.size(20.dp),
            )
            if (day.rainChance > 0) {
                Text(
                    text = stringResource(R.string.rain_chance, day.rainChance),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = if (day.rainChance >= HIGH_RAIN_CHANCE) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        Text(
            text = stringResource(R.string.temperature_value, day.min),
            style = MaterialTheme.typography.bodyLarge.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(36.dp),
        )
        TemperatureRangeBar(
            min = day.min,
            max = day.max,
            current = day.current,
            weekMin = weekMin,
            weekMax = weekMax,
            modifier = Modifier
                .weight(1f)
                .height(12.dp)
                .padding(horizontal = 12.dp),
        )
        Text(
            text = stringResource(R.string.temperature_value, day.max),
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(36.dp),
        )
    }
}

@Composable
private fun TemperatureRangeBar(
    min: Int,
    max: Int,
    current: Int?,
    weekMin: Int,
    weekMax: Int,
    modifier: Modifier = Modifier,
) {
    val colors = NoriTheme.colors
    val startColor = colors.temperatureColor(min)
    val endColor = colors.temperatureColor(max)
    Canvas(modifier = modifier) {
        val trackHeight = 6.dp.toPx()
        val top = (size.height - trackHeight) / 2f
        val radius = CornerRadius(trackHeight / 2f)
        val span = (weekMax - weekMin).coerceAtLeast(1).toFloat()
        fun xFor(value: Int) = size.width * ((value - weekMin) / span).coerceIn(0f, 1f)

        drawRoundRect(
            color = colors.rangeTrack,
            topLeft = Offset(0f, top),
            size = Size(size.width, trackHeight),
            cornerRadius = radius,
        )
        val startX = xFor(min)
        val endX = xFor(max).coerceAtLeast(startX + trackHeight)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(startColor, endColor), startX = startX, endX = endX),
            topLeft = Offset(startX, top),
            size = Size(endX - startX, trackHeight),
            cornerRadius = radius,
        )
        if (current != null) {
            val center = Offset(xFor(current), size.height / 2f)
            val markerRadius = 4.dp.toPx()
            drawCircle(colors.rangeMarker, markerRadius, center)
            drawCircle(colors.rangeMarkerBorder, markerRadius, center, style = Stroke(1.5.dp.toPx()))
        }
    }
}

@Composable
private fun dayLabel(day: DailyItem): String = when (day.dayOffset) {
    0 -> stringResource(R.string.day_today)
    1 -> stringResource(R.string.day_tomorrow)
    else -> stringArrayResource(R.array.weekday_names)[day.dayOfWeek.value - 1]
}

@Preview(name = "WeeklyForecastSection — Light", showBackground = true)
@Preview(
    name = "WeeklyForecastSection — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun WeeklyForecastSectionPreview() {
    NoriWeatherAppTheme {
        WeeklyForecastSection(
            days = HomeSampleData.state.daily,
            onSeeDetails = {},
        )
    }
}

