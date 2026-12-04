package com.thebugbusters.noriweatherapp.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Estrutura imutável de espaçamentos para o app.
 */
@Immutable
data class WeatherSpacing(
    val gutterXs: Dp = 4.dp,
    val gutterSm: Dp = 8.dp,
    val gutterMd: Dp = 12.dp,
    val gutterLg: Dp = 16.dp,
    val gutterXl: Dp = 24.dp,
    val pageMargin: Dp = 20.dp,
    val sectionMargin: Dp = 28.dp,
)

/**
 * Calcula dinamicamente o WeatherSpacing de acordo com a largura atual da tela (Window Width Breakpoints).
 */
fun spacingForWidth(width: Dp): WeatherSpacing = when {
    width < 360.dp -> WeatherSpacing(
        gutterXs = 4.dp,
        gutterSm = 6.dp,
        gutterMd = 10.dp,
        gutterLg = 12.dp,
        gutterXl = 16.dp,
        pageMargin = 16.dp,
        sectionMargin = 20.dp,
    )

    width < 600.dp -> WeatherSpacing(
        gutterXs = 4.dp,
        gutterSm = 8.dp,
        gutterMd = 12.dp,
        gutterLg = 16.dp,
        gutterXl = 24.dp,
        pageMargin = 20.dp,
        sectionMargin = 28.dp,
    )

    else -> WeatherSpacing(
        gutterXs = 6.dp,
        gutterSm = 12.dp,
        gutterMd = 16.dp,
        gutterLg = 20.dp,
        gutterXl = 28.dp,
        pageMargin = 32.dp,
        sectionMargin = 36.dp,
    )
}

val LocalWeatherSpacing = staticCompositionLocalOf { WeatherSpacing() }
