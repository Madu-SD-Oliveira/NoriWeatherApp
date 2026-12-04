package com.thebugbusters.noriweatherapp.feature.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.feature.home.DryWindow
import com.thebugbusters.noriweatherapp.feature.home.TimelineMarker
import com.thebugbusters.noriweatherapp.feature.home.TimelineSegment
import com.thebugbusters.noriweatherapp.feature.home.TimelineSegmentKind
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular

@Composable
fun DryWindowCard(
    dryWindow: DryWindow,
    modifier: Modifier = Modifier,
) {
    val colors = NoriTheme.colors
    val spacing = NoriTheme.spacing
    NoriCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .padding(spacing.gutterLg)
                .semantics(mergeDescendants = true) {},
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dry_window_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = dryWindow.badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onBadgeContainer,
                    modifier = Modifier
                        .background(colors.badgeContainer, MaterialTheme.shapes.large)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }

            Spacer(Modifier.height(spacing.gutterMd))

            TimelineBar(
                segments = dryWindow.segments,
                indicatorFraction = dryWindow.bestUntilFraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
            )

            Spacer(Modifier.height(spacing.gutterSm))

            TimelineLabels(markers = dryWindow.markers)
        }
    }
}

@Composable
private fun TimelineBar(
    segments: List<TimelineSegment>,
    indicatorFraction: Float,
    modifier: Modifier = Modifier,
) {
    val colors = NoriTheme.colors
    val indicatorStroke = MaterialTheme.colorScheme.primary
    val indicatorFill = colors.cardContainer
    Canvas(modifier = modifier) {
        val barHeight = 8.dp.toPx()
        val gap = 2.dp.toPx()
        val radius = CornerRadius(barHeight / 2f)
        val top = (size.height - barHeight) / 2f
        val totalWeight = segments.sumOf { it.weight.toDouble() }.toFloat()
        val drawableWidth = size.width - gap * (segments.size - 1)

        var x = 0f
        segments.forEach { segment ->
            val width = drawableWidth * (segment.weight / totalWeight)
            val (start, end) = when (segment.kind) {
                TimelineSegmentKind.DRY -> colors.dryStart to colors.dryEnd
                TimelineSegmentKind.RAIN -> colors.wetStart to colors.wetEnd
                TimelineSegmentKind.LATER -> colors.laterTrack to colors.laterTrack
            }
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(start, end), startX = x, endX = x + width),
                topLeft = Offset(x, top),
                size = Size(width, barHeight),
                cornerRadius = radius,
            )
            x += width + gap
        }

        val indicatorSize = Size(12.dp.toPx(), size.height - 2.dp.toPx())
        val indicatorTopLeft = Offset(
            x = (size.width * indicatorFraction - indicatorSize.width / 2f)
                .coerceIn(0f, size.width - indicatorSize.width),
            y = (size.height - indicatorSize.height) / 2f,
        )
        val indicatorRadius = CornerRadius(indicatorSize.width / 2f)
        drawRoundRect(indicatorFill, indicatorTopLeft, indicatorSize, indicatorRadius)
        drawRoundRect(
            color = indicatorStroke,
            topLeft = indicatorTopLeft,
            size = indicatorSize,
            cornerRadius = indicatorRadius,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

/** Rótulos posicionados pela fração da linha do tempo, sem sair das bordas. */
@Composable
private fun TimelineLabels(markers: List<TimelineMarker>) {
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            markers.forEach { marker ->
                Text(
                    text = marker.label,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = if (marker.highlighted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val width = constraints.maxWidth
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val center = (markers[index].fraction * width).toInt()
                val x = (center - placeable.width / 2).coerceIn(0, (width - placeable.width).coerceAtLeast(0))
                placeable.placeRelative(x, 0)
            }
        }
    }
}
