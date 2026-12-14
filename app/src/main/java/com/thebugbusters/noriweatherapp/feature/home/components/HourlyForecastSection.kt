package com.thebugbusters.noriweatherapp.feature.home.components

import com.thebugbusters.noriweatherapp.core.designsystem.text.inDisplayUnit
import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.component.SectionHeader
import com.thebugbusters.noriweatherapp.feature.home.HomeSampleData
import com.thebugbusters.noriweatherapp.feature.home.HourlyItem
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriMotion
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular
import java.time.LocalDateTime

private val HourItemWidth = 56.dp
private val HourItemGap = 4.dp

@Composable
fun HourlyForecastSection(
    hours: List<HourlyItem>,
    selectedIndex: Int,
    onSelectHour: (LocalDateTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = hours.getOrNull(selectedIndex) ?: hours.firstOrNull()
    Column(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.hourly_title),
            trailing = {
                selected?.let {
                    Text(
                        text = stringResource(
                            R.string.hourly_summary,
                            hourLabel(it),
                            it.temperature.inDisplayUnit(),
                            stringResource(it.condition.labelRes(it.isNight)),
                        ),
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )
        Spacer(Modifier.height(NoriTheme.spacing.gutterMd))
        NoriCard {
            // Curva e horas rolam juntas: cada ponto fica sobre a coluna da sua hora.
            // Com fonte grande, a coluna cresce junto para a hora e a temperatura não quebrarem.
            val itemWidth = HourItemWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val rowWidth = itemWidth * hours.size + HourItemGap * (hours.size - 1).coerceAtLeast(0)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 16.dp),
            ) {
                TemperatureCurve(
                    temperatures = hours.map { it.temperature },
                    highlightedIndex = selectedIndex,
                    itemWidth = itemWidth,
                    itemGap = HourItemGap,
                    modifier = Modifier
                        .width(rowWidth)
                        .height(72.dp)
                        .clearAndSetSemantics { },
                )
                Spacer(Modifier.height(NoriTheme.spacing.gutterSm))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HourItemGap),
                    modifier = Modifier.selectableGroup(),
                ) {
                    hours.forEachIndexed { index, hour ->
                        HourItem(
                            hour = hour,
                            selected = index == selectedIndex,
                            onClick = { onSelectHour(hour.time) },
                            modifier = Modifier.width(itemWidth),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HourItem(
    hour: HourlyItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container by animateColorAsState(
        targetValue = if (selected) NoriTheme.colors.selectedItemContainer else Color.Transparent,
        animationSpec = NoriMotion.stateChange(),
        label = "hourContainer",
    )
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(container)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = hourLabel(hour),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Text(
            text = stringResource(R.string.temperature_value, hour.temperature.inDisplayUnit()),
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Curva suave de temperatura. Cada ponto fica no centro da coluna correspondente,
 * com colunas de [itemWidth] separadas por [itemGap] (as mesmas medidas da linha de horas).
 */
@Composable
private fun TemperatureCurve(
    temperatures: List<Int>,
    highlightedIndex: Int,
    itemWidth: Dp,
    itemGap: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = NoriTheme.colors
    Canvas(modifier = modifier) {
        if (temperatures.size < 2) return@Canvas
        val itemPx = itemWidth.toPx()
        val step = itemPx + itemGap.toPx()
        val minTemp = temperatures.min()
        val range = (temperatures.max() - minTemp).coerceAtLeast(1)
        val topPadding = 8.dp.toPx()
        val bottomPadding = 20.dp.toPx()
        val usableHeight = size.height - topPadding - bottomPadding

        val points = temperatures.mapIndexed { index, temperature ->
            Offset(
                x = step * index + itemPx / 2f,
                y = topPadding + (1f - (temperature - minTemp).toFloat() / range) * usableHeight,
            )
        }

        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val previous = points[i - 1]
                val current = points[i]
                val midX = (previous.x + current.x) / 2f
                cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
            }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = area,
            brush = Brush.verticalGradient(
                listOf(colors.chartLineStart.copy(alpha = 0.16f), Color.Transparent),
            ),
        )
        drawPath(
            path = line,
            brush = Brush.horizontalGradient(
                listOf(colors.chartLineStart, colors.chartLineEnd),
                startX = points.first().x,
                endX = points.last().x,
            ),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )

        points.forEachIndexed { index, point ->
            if (index == highlightedIndex) {
                drawCircle(colors.cardContainer, radius = 6.dp.toPx(), center = point)
                drawCircle(colors.liveIndicator, radius = 4.dp.toPx(), center = point)
            } else {
                drawCircle(colors.chartPoint, radius = 3.dp.toPx(), center = point)
            }
        }
    }
}

@Composable
private fun hourLabel(item: HourlyItem): String =
    if (item.isNow) stringResource(R.string.hourly_now) else stringResource(R.string.hour_short, item.time.hour)

@Preview(name = "HourlyForecastSection — Light", showBackground = true)
@Preview(
    name = "HourlyForecastSection — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun HourlyForecastSectionPreview() {
    NoriWeatherAppTheme {
        HourlyForecastSection(
            hours = HomeSampleData.state.hourly,
            selectedIndex = 0,
            onSelectHour = {},
        )
    }
}
