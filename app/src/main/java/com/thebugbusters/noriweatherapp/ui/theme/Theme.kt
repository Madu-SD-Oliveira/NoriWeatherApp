package com.thebugbusters.noriweatherapp.ui.theme

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun NoriWeatherAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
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
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = WeatherShapes,
            content = content,
        )
    }
}