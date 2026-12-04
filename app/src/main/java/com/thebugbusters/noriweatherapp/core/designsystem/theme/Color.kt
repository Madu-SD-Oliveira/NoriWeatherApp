package com.thebugbusters.noriweatherapp.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// Paleta atmosférica do design system
val SkyPeriwinkle = Color(0xFF8EA7D6)
val SkyLavender = Color(0xFFB9B2D8)
val SkyApricot = Color(0xFFF2BA85)
val SunsetOrange = Color(0xFFEE7B46)
val SkyBlue = Color(0xFF93B9F0)
val DeepBlue = Color(0xFF14557C)

// Cores base dos gradientes climáticos
val WeatherSunStart = Color(0xFFF2BA85)
val WeatherSunEnd = Color(0xFFEE7B46)

val WeatherCloudyStart = Color(0xFF8EA7D6)
val WeatherCloudyEnd = Color(0xFF5F7396)

val WeatherRainStart = Color(0xFF14557C)
val WeatherRainEnd = Color(0xFF4B6A9E)

val WeatherNightStart = Color(0xFF16181D)
val WeatherNightEnd = Color(0xFF2B3548)

val WeatherStormStart = Color(0xFF1A2336)
val WeatherStormEnd = Color(0xFF49466E)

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
    background = Color(0xFF343740),
    onBackground = Color(0xFFF1F2F5),
    surface = Color(0xFF343740),
    surfaceContainerLowest = Color(0xFF24272E),
    surfaceContainerLow = Color(0xFF2B2E37),
    surfaceContainer = Color(0xFF2A2D35),
    surfaceContainerHigh = Color(0xFF3D404B),
    surfaceContainerHighest = Color(0xFF474B57),
    onSurface = Color(0xFFF1F2F5),
    onSurfaceVariant = Color(0xFFC9CDD8),
    outline = Color(0xFF94A0C2),
    outlineVariant = Color(0xFF4A4E5A),
)

/**
 * Tokens de cor que o Material 3 não cobre: superfícies translúcidas sobre o gradiente,
 * controles segmentados, cartões, linha do tempo e escala de temperatura da Home.
 */
@Immutable
data class NoriColors(
    val isDark: Boolean,
    val cardContainer: Color,
    val cardBorder: Color,
    val glassContainer: Color,
    val glassBorder: Color,
    val heroSegmentTrack: Color,
    val heroSegmentSelected: Color,
    val onHeroSegmentSelected: Color,
    val cardSegmentTrack: Color,
    val cardSegmentSelected: Color,
    val atmosphereWarm: Color,
    val atmosphereCool: Color,
    val liveIndicator: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val selectedItemContainer: Color,
    val badgeContainer: Color,
    val onBadgeContainer: Color,
    val rangeTrack: Color,
    val rangeMarker: Color,
    val rangeMarkerBorder: Color,
    val temperatureCool: Color,
    val temperatureMild: Color,
    val temperatureWarm: Color,
    val sunAccent: Color,
    val chartLineStart: Color,
    val chartLineEnd: Color,
    val chartPoint: Color,
    val dryStart: Color,
    val dryEnd: Color,
    val wetStart: Color,
    val wetEnd: Color,
    val laterTrack: Color,
)

val LightNoriColors = NoriColors(
    isDark = false,
    cardContainer = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE4E4E0),
    glassContainer = Color(0xFFFFFFFF).copy(alpha = 0.55f),
    glassBorder = Color(0xFFFFFFFF).copy(alpha = 0.75f),
    heroSegmentTrack = Color(0xFFFFFFFF).copy(alpha = 0.45f),
    heroSegmentSelected = Color(0xFF141517),
    onHeroSegmentSelected = Color(0xFFFFFFFF),
    cardSegmentTrack = Color(0xFFF3F3F1),
    cardSegmentSelected = Color(0xFFFFFFFF),
    atmosphereWarm = SkyApricot.copy(alpha = 0.9f),
    atmosphereCool = SkyLavender.copy(alpha = 0.7f),
    liveIndicator = SunsetOrange,
    accentContainer = Color(0xFFDCE6F7),
    onAccentContainer = DeepBlue,
    selectedItemContainer = Color(0xFFDCE6F7),
    badgeContainer = Color(0xFFFDE6D8),
    onBadgeContainer = Color(0xFFB85322),
    rangeTrack = Color(0xFFECECE9),
    rangeMarker = Color(0xFFFFFFFF),
    rangeMarkerBorder = Color(0xFF141517),
    temperatureCool = SkyPeriwinkle,
    temperatureMild = SkyApricot,
    temperatureWarm = SunsetOrange,
    sunAccent = SunsetOrange,
    chartLineStart = SunsetOrange,
    chartLineEnd = WeatherRainEnd,
    chartPoint = Color(0xFFB4BCC8),
    dryStart = SkyApricot,
    dryEnd = SunsetOrange,
    wetStart = SkyBlue,
    wetEnd = DeepBlue,
    laterTrack = Color(0xFFB4BCC8),
)

val DarkNoriColors = NoriColors(
    isDark = true,
    cardContainer = Color(0xFF2A2D35),
    cardBorder = Color(0xFFFFFFFF).copy(alpha = 0.06f),
    glassContainer = Color(0xFF24272E).copy(alpha = 0.75f),
    glassBorder = Color(0xFFFFFFFF).copy(alpha = 0.10f),
    heroSegmentTrack = Color(0xFF24272E).copy(alpha = 0.6f),
    heroSegmentSelected = Color(0xFFF1F2F5),
    onHeroSegmentSelected = Color(0xFF141517),
    cardSegmentTrack = Color.Transparent,
    cardSegmentSelected = Color(0xFF3D404B),
    atmosphereWarm = SunsetOrange.copy(alpha = 0.16f),
    atmosphereCool = SkyPeriwinkle.copy(alpha = 0.24f),
    liveIndicator = SunsetOrange,
    accentContainer = DeepBlue,
    onAccentContainer = Color(0xFFDCE6F7),
    selectedItemContainer = Color(0xFF1D3B55),
    badgeContainer = Color(0xFF3D404B),
    onBadgeContainer = Color(0xFFC9CDD8),
    rangeTrack = Color(0xFF3D404B),
    rangeMarker = Color(0xFFFFFFFF),
    rangeMarkerBorder = Color(0xFF141517),
    temperatureCool = SkyPeriwinkle,
    temperatureMild = SkyApricot,
    temperatureWarm = SunsetOrange,
    sunAccent = SkyApricot,
    chartLineStart = SkyApricot,
    chartLineEnd = SkyBlue,
    chartPoint = Color(0xFF8E96A8),
    dryStart = SkyApricot,
    dryEnd = Color(0xFFC8693A),
    wetStart = SkyBlue,
    wetEnd = Color(0xFF2E5E8C),
    laterTrack = Color(0xFF4A4E5A),
)

val LocalNoriColors = staticCompositionLocalOf { LightNoriColors }

/** Cor da escala de temperatura: frio (azul) → ameno (pêssego) → quente (laranja). */
fun NoriColors.temperatureColor(
    celsius: Int,
    coldest: Int = 10,
    hottest: Int = 32,
): Color {
    val fraction = ((celsius - coldest).toFloat() / (hottest - coldest)).coerceIn(0f, 1f)
    return if (fraction < 0.5f) {
        lerp(temperatureCool, temperatureMild, fraction * 2f)
    } else {
        lerp(temperatureMild, temperatureWarm, (fraction - 0.5f) * 2f)
    }
}
