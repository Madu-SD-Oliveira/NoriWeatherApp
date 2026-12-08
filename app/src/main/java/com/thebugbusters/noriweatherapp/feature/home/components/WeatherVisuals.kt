package com.thebugbusters.noriweatherapp.feature.home.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.feature.home.AdviceIcon
import com.thebugbusters.noriweatherapp.feature.home.DayPeriod
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme

@get:DrawableRes
val SkyCondition.iconRes: Int
    get() = when (this) {
        SkyCondition.SUNNY -> R.drawable.ic_sunny
        SkyCondition.PARTLY_CLOUDY -> R.drawable.ic_partly_cloudy_day
        SkyCondition.CLOUDY -> R.drawable.ic_cloud
        SkyCondition.RAIN -> R.drawable.ic_rainy
        SkyCondition.STORM -> R.drawable.ic_thunderstorm
    }

@get:StringRes
val SkyCondition.labelRes: Int
    get() = when (this) {
        SkyCondition.SUNNY -> R.string.condition_sunny
        SkyCondition.PARTLY_CLOUDY -> R.string.condition_partly_cloudy
        SkyCondition.CLOUDY -> R.string.condition_cloudy
        SkyCondition.RAIN -> R.string.condition_rain
        SkyCondition.STORM -> R.string.condition_storm
    }

@Composable
fun SkyCondition.tint(): Color = when (this) {
    SkyCondition.SUNNY -> NoriTheme.colors.sunAccent
    SkyCondition.RAIN, SkyCondition.STORM -> MaterialTheme.colorScheme.primary
    SkyCondition.PARTLY_CLOUDY, SkyCondition.CLOUDY -> MaterialTheme.colorScheme.onSurfaceVariant
}

@get:DrawableRes
val AdviceIcon.iconRes: Int
    get() = when (this) {
        AdviceIcon.UMBRELLA -> R.drawable.ic_umbrella
        AdviceIcon.WALK -> R.drawable.ic_directions_walk
        AdviceIcon.SUN -> R.drawable.ic_sunny
    }

/**
 * Brilho atmosférico do topo da Home: dois halos radiais
 * que se dissolvem no fundo do tema conforme a condição do tempo e período.
 */
@Composable
fun AtmosphereBackground(
    modifier: Modifier = Modifier,
    condition: SkyCondition = SkyCondition.SUNNY,
    period: DayPeriod = DayPeriod.AFTERNOON,
) {
    val colors = NoriTheme.colors
    val warmColor = when {
        period == DayPeriod.NIGHT -> Color(0xFF1E293B).copy(alpha = 0.5f)
        condition == SkyCondition.RAIN || condition == SkyCondition.STORM -> Color(0xFF334155).copy(alpha = 0.4f)
        period == DayPeriod.MORNING -> Color(0xFFFDBA74).copy(alpha = 0.35f)
        else -> colors.atmosphereWarm
    }
    val coolColor = when {
        period == DayPeriod.NIGHT -> Color(0xFF312E81).copy(alpha = 0.4f)
        condition == SkyCondition.RAIN || condition == SkyCondition.STORM -> Color(0xFF475569).copy(alpha = 0.4f)
        else -> colors.atmosphereCool
    }

    Canvas(modifier = modifier) {
        val warmCenter = if (colors.isDark || period == DayPeriod.NIGHT) {
            Offset(size.width * 0.85f, size.height * 0.18f)
        } else {
            Offset(size.width * 0.28f, size.height * 0.05f)
        }
        val coolCenter = if (colors.isDark || period == DayPeriod.NIGHT) {
            Offset(size.width * 0.3f, size.height * 0.05f)
        } else {
            Offset(size.width * 1.0f, size.height * 0.3f)
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(coolColor, Color.Transparent),
                center = coolCenter,
                radius = size.width * 0.75f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(warmColor, warmColor.copy(alpha = 0f)),
                center = warmCenter,
                radius = size.width * 0.9f,
            ),
        )
    }
}

@Preview(name = "AtmosphereBackground — Light", showBackground = true, widthDp = 360, heightDp = 200)
@Preview(
    name = "AtmosphereBackground — Dark",
    showBackground = true,
    widthDp = 360,
    heightDp = 200,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun AtmosphereBackgroundPreview() {
    NoriWeatherAppTheme {
        AtmosphereBackground(modifier = Modifier.fillMaxSize())
    }
}
