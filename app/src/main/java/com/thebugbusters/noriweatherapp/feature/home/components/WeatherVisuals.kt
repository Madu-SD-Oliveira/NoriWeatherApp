package com.thebugbusters.noriweatherapp.feature.home.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.feature.home.AdviceIcon
import com.thebugbusters.noriweatherapp.feature.home.DayPeriod
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriMotion
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.TimeOfDay
import com.thebugbusters.noriweatherapp.core.designsystem.theme.WeatherCondition as GradientCondition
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

@DrawableRes
fun SkyCondition.iconRes(isNight: Boolean): Int =
    if (isNight && (this == SkyCondition.SUNNY || this == SkyCondition.PARTLY_CLOUDY)) {
        R.drawable.ic_dark_mode
    } else {
        iconRes
    }

@StringRes
fun SkyCondition.labelRes(isNight: Boolean = false): Int = when (this) {
    SkyCondition.SUNNY -> if (isNight) R.string.condition_clear_sky else R.string.condition_sunny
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
 * Fundo do topo da Home, com as paletas do design system: a condição do tempo escolhe
 * a paleta e o período do dia a tonalidade. O gradiente termina na cor de fundo do tema.
 */
@Composable
fun AtmosphereBackground(
    modifier: Modifier = Modifier,
    condition: SkyCondition = SkyCondition.SUNNY,
    period: DayPeriod = DayPeriod.AFTERNOON,
) {
    val gradients = NoriTheme.weatherGradients
    // Com «remover animações» ligado, o Compose zera a duração e a troca é imediata.
    Crossfade(
        targetState = condition.toGradientCondition() to period.toTimeOfDay(),
        animationSpec = tween(NoriMotion.SURFACE_ENTER_MILLIS, easing = NoriMotion.EaseOut),
        label = "atmosphere",
    ) { (gradientCondition, timeOfDay) ->
        val brush = gradients.brushFor(gradientCondition, timeOfDay)
        Canvas(modifier = modifier) { drawRect(brush) }
    }
}

/** O design system tem quatro paletas; parcialmente nublado usa a de sol. */
private fun SkyCondition.toGradientCondition(): GradientCondition = when (this) {
    SkyCondition.SUNNY, SkyCondition.PARTLY_CLOUDY -> GradientCondition.SUN
    SkyCondition.CLOUDY -> GradientCondition.CLOUDY
    SkyCondition.RAIN -> GradientCondition.RAIN
    SkyCondition.STORM -> GradientCondition.STORM
}

/** Manhã usa a tonalidade de amanhecer, Tarde a de dia e Noite a de noite. */
private fun DayPeriod.toTimeOfDay(): TimeOfDay = when (this) {
    DayPeriod.MORNING -> TimeOfDay.DUSK_DAWN
    DayPeriod.AFTERNOON -> TimeOfDay.DAY
    DayPeriod.NIGHT -> TimeOfDay.NIGHT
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
