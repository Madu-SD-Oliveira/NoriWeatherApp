package com.thebugbusters.noriweatherapp.core.designsystem.theme

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/** Resolve o modo escolhido pelo usuário em claro/escuro efetivo. */
@Composable
fun ThemeMode.isDarkTheme(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun NoriWeatherAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = themeMode.isDarkTheme()

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val noriColors = if (darkTheme) DarkNoriColors else LightNoriColors
    val gradientContentColors = remember(darkTheme) {
        createGradientContentColors(isDark = darkTheme)
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val spacing = remember(screenWidthDp) { spacingForWidth(screenWidthDp) }
    val gradients = remember(colorScheme.background, darkTheme) {
        createWeatherGradients(
            backgroundColor = colorScheme.background,
            isDark = darkTheme,
        )
    }

    CompositionLocalProvider(
        LocalWeatherGradients provides gradients,
        LocalGradientContentColors provides gradientContentColors,
        LocalWeatherSpacing provides spacing,
        LocalNoriColors provides noriColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = WeatherShapes,
            content = content,
        )
    }
}

/** Atalho para os tokens próprios do Nori, ao lado de MaterialTheme. */
object NoriTheme {
    val colors: NoriColors
        @Composable @ReadOnlyComposable get() = LocalNoriColors.current

    val spacing: WeatherSpacing
        @Composable @ReadOnlyComposable get() = LocalWeatherSpacing.current

    val gradientContent: GradientContentColors
        @Composable @ReadOnlyComposable get() = LocalGradientContentColors.current

    /** Gradientes por condição do tempo e período do dia. */
    val weatherGradients: WeatherGradients
        @Composable @ReadOnlyComposable get() = LocalWeatherGradients.current
}
