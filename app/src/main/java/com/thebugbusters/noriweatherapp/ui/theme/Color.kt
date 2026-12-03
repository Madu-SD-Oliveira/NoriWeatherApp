package com.thebugbusters.noriweatherapp.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// Cores base dos gradientes climáticos
val WeatherSunStart = Color(0xFF94BAF0)
val WeatherSunEnd = Color(0xFFF3F3F1)

val WeatherCloudyStart = Color(0xFF8FA8D6)
val WeatherCloudyEnd = Color(0xFF607497)

val WeatherRainStart = Color(0xFF4B6CB7)
val WeatherRainEnd = Color(0xFF182848)

val WeatherNightStart = Color(0xFF0F2027)
val WeatherNightEnd = Color(0xFF2C5364)

val WeatherStormStart = Color(0xFF2C3E50)
val WeatherStormEnd = Color(0xFF4B3F72)

//referencia visual cores atardecer
val DuskTopTarget = Color(0xFFBDCAE1)
val DuskWarmTarget = Color(0xFFF2DECB)

enum class WeatherCondition {
    SUN,
    CLOUDY,
    RAIN,
    STORM,
}

enum class TimeOfDay {
    DAY,
    DUSK_DAWN,
    NIGHT,
}

@Immutable
data class WeatherPeriodGradients(
    val day: Brush,
    val duskDawn: Brush,
    val night: Brush,
)

@Immutable
data class WeatherGradients(
    val sun: WeatherPeriodGradients,
    val cloudy: WeatherPeriodGradients,
    val rain: WeatherPeriodGradients,
    val storm: WeatherPeriodGradients,
) {
    fun brushFor(condition: WeatherCondition, period: TimeOfDay): Brush {
        val group = when (condition) {
            WeatherCondition.SUN -> sun
            WeatherCondition.CLOUDY -> cloudy
            WeatherCondition.RAIN -> rain
            WeatherCondition.STORM -> storm
        }
        return when (period) {
            TimeOfDay.DAY -> group.day
            TimeOfDay.DUSK_DAWN -> group.duskDawn
            TimeOfDay.NIGHT -> group.night
        }
    }
}

@Immutable
data class GradientContentColors(
    val onGradient: Color,
    val onGradientMuted: Color,
)

val LocalWeatherGradients = staticCompositionLocalOf<WeatherGradients> {
    error("LocalWeatherGradients não foi fornecido no tema")
}

val LocalGradientContentColors = staticCompositionLocalOf<GradientContentColors> {
    error("LocalGradientContentColors não foi fornecido no tema")
}

fun createGradientContentColors(isDark: Boolean): GradientContentColors =
    if (isDark) {
        GradientContentColors(
            onGradient = Color(0xFFFFFFFF),
            onGradientMuted = Color(0xFFF3F3F1),
        )
    } else {
        GradientContentColors(
            onGradient = Color(0xFF161719),
            onGradientMuted = Color(0xFF4A4E57),
        )
    }

fun createWeatherGradients(
    backgroundColor: Color,
    isDark: Boolean,
    endY: Float = 950f,
): WeatherGradients {
    fun makeBrush(
        start: Color,
        mid: Color,
        topAlpha: Float,
        midAlpha: Float,
    ): Brush = Brush.verticalGradient(
        0.0f to start.copy(alpha = topAlpha),
        0.48f to mid.copy(alpha = midAlpha),
        1.0f to backgroundColor,
        startY = 0f,
        endY = endY,
    )

    fun periodSet(
        baseStart: Color,
        baseEnd: Color,
        duskBlendAmount: Float = 0.75f,
    ): WeatherPeriodGradients {
        val dayTop = if (isDark) 0.90f else 0.72f
        val dayMid = if (isDark) 0.32f else 0.22f

        val duskStart = lerp(baseStart, DuskTopTarget, duskBlendAmount)
        val duskMid = lerp(baseEnd, DuskWarmTarget, duskBlendAmount)
        val duskTop = if (isDark) 0.85f else 0.78f
        val duskMidAlpha = if (isDark) 0.55f else 0.52f

        val nightTop = if (isDark) 1.0f else 0.80f
        val nightMid = if (isDark) 0.70f else 0.50f

        return WeatherPeriodGradients(
            day = makeBrush(baseStart, baseEnd, dayTop, dayMid),
            duskDawn = makeBrush(duskStart, duskMid, duskTop, duskMidAlpha),
            night = makeBrush(WeatherNightStart, WeatherNightEnd, nightTop, nightMid),
        )
    }

    return WeatherGradients(
        sun = periodSet(WeatherSunStart, WeatherSunEnd, duskBlendAmount = 0.95f),
        cloudy = periodSet(WeatherCloudyStart, WeatherCloudyEnd, duskBlendAmount = 0.65f),
        rain = periodSet(WeatherRainStart, WeatherRainEnd, duskBlendAmount = 0.55f),
        storm = periodSet(WeatherStormStart, WeatherStormEnd, duskBlendAmount = 0.50f),
    )
}

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF14557C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE6F7),
    onPrimaryContainer = Color(0xFF0F2244),
    secondary = Color(0xFF526382),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4E9F2),
    onSecondaryContainer = Color(0xFF1E2A3E),
    tertiary = Color(0xFFB85322),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFDE6D8),
    onTertiaryContainer = Color(0xFF4A1C05),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3F3F1),
    onBackground = Color(0xFF141517),
    surface = Color(0xFFF3F3F1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECECE9),
    surfaceContainer = Color(0xFFE4E4E0),
    surfaceContainerHigh = Color(0xFFDCDCD7),
    surfaceContainerHighest = Color(0xFFD4D4CE),
    onSurface = Color(0xFF141517),
    onSurfaceVariant = Color(0xFF52565E),
    outline = Color(0xFF7A7E87),
    outlineVariant = Color(0xFFD0D2D8),
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF93B9F0),
    onPrimary = Color(0xFF0E2447),
    primaryContainer = Color(0xFF14557C),
    onPrimaryContainer = Color(0xFFDCE6F7),
    secondary = Color(0xFFB4C4E0),
    onSecondary = Color(0xFF1B283D),
    secondaryContainer = Color(0xFF2D3B54),
    onSecondaryContainer = Color(0xFFDCE6F7),
    tertiary = Color(0xFF94A0C2),
    onTertiary = Color(0xFF161B29),
    tertiaryContainer = Color(0xFF434A5E),
    onTertiaryContainer = Color(0xFFE6E9F2),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF363941),
    onBackground = Color(0xFFF1F2F5),
    surface = Color(0xFF16181D),
    surfaceContainerLowest = Color(0xFF1C1F26),
    surfaceContainerLow = Color(0xFF222630),
    surfaceContainer = Color(0xFF282D39),
    surfaceContainerHigh = Color(0xFF323847),
    surfaceContainerHighest = Color(0xFF3E4557),
    onSurface = Color(0xFFF1F2F5),
    onSurfaceVariant = Color(0xFFC9CDD8),
    outline = Color(0xFF94A0C2),
    outlineVariant = Color(0xFF4A4E5A),
)