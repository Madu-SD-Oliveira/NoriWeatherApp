package com.thebugbusters.noriweatherapp.feature.details.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.text.asString
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyApricot
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SunsetOrange
import com.thebugbusters.noriweatherapp.feature.details.AirQualityDetails

@Composable
fun AirQualityCard(
    airQuality: AirQualityDetails,
    modifier: Modifier = Modifier,
) {
    NoriCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .semantics(mergeDescendants = true) {}
                .padding(NoriTheme.spacing.gutterLg),
            verticalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterMd),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.details_air_quality),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = airQuality.label.asString(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            AqiBar(
                fraction = airQuality.fraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )
            Text(
                text = airQuality.advice.asString(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AqiBar(fraction: Float, modifier: Modifier = Modifier) {
    val track = NoriTheme.colors.rangeTrack
    Canvas(modifier = modifier) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(color = track, cornerRadius = radius)
        val width = (size.width * fraction).coerceAtLeast(size.height)
        // Em idiomas da direita para a esquerda, a barra enche a partir da direita.
        val rtl = layoutDirection == LayoutDirection.Rtl
        val startX = if (rtl) size.width - width else 0f
        val colors = listOf(SunsetOrange, SkyApricot)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = if (rtl) colors.reversed() else colors,
                startX = startX,
                endX = startX + width,
            ),
            topLeft = Offset(startX, 0f),
            size = Size(width, size.height),
            cornerRadius = radius,
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "AirQualityCard — Claro", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "AirQualityCard — Escuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AirQualityCardPreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        AirQualityCard(
            airQuality = com.thebugbusters.noriweatherapp.feature.details.WeatherDetailsSampleData.state.airQuality!!,
        )
    }
}
