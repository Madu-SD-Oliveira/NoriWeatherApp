package com.thebugbusters.noriweatherapp.ui.home.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FilterDrama
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.ui.home.AdviceIcon
import com.thebugbusters.noriweatherapp.ui.home.SkyCondition
import com.thebugbusters.noriweatherapp.ui.theme.NoriTheme

val SkyCondition.icon: ImageVector
    get() = when (this) {
        SkyCondition.SUNNY -> Icons.Outlined.WbSunny
        SkyCondition.PARTLY_CLOUDY -> Icons.Outlined.FilterDrama
        SkyCondition.CLOUDY -> Icons.Outlined.Cloud
        SkyCondition.RAIN -> Icons.Outlined.Umbrella
        SkyCondition.STORM -> Icons.Outlined.Thunderstorm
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

val AdviceIcon.icon: ImageVector
    get() = when (this) {
        AdviceIcon.UMBRELLA -> Icons.Outlined.Umbrella
        AdviceIcon.WALK -> Icons.AutoMirrored.Outlined.DirectionsWalk
        AdviceIcon.SUN -> Icons.Outlined.WbSunny
    }

/**
 * Brilho atmosférico do topo da Home: dois halos radiais (pêssego e lavanda)
 * que se dissolvem no fundo do tema.
 */
@Composable
fun AtmosphereBackground(modifier: Modifier = Modifier) {
    val colors = NoriTheme.colors
    Canvas(modifier = modifier) {
        val warmCenter = if (colors.isDark) {
            Offset(size.width * 0.85f, size.height * 0.18f)
        } else {
            Offset(size.width * 0.28f, size.height * 0.05f)
        }
        val coolCenter = if (colors.isDark) {
            Offset(size.width * 0.3f, size.height * 0.05f)
        } else {
            Offset(size.width * 1.0f, size.height * 0.3f)
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(colors.atmosphereCool, Color.Transparent),
                center = coolCenter,
                radius = size.width * 0.75f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(colors.atmosphereWarm, colors.atmosphereWarm.copy(alpha = 0f)),
                center = warmCenter,
                radius = size.width * 0.9f,
            ),
        )
    }
}
