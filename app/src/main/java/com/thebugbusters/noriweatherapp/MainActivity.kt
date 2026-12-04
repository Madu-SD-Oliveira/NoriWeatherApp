package com.thebugbusters.noriweatherapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.thebugbusters.noriweatherapp.ui.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.ui.theme.ThemeMode
import com.thebugbusters.noriweatherapp.ui.theme.isDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // TODO: persistir a preferência (DataStore) quando a tela de Configurações existir.
            var themeMode by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM) }
            val isDark = themeMode.isDarkTheme()

            // Ícones da status bar acompanham o tema escolhido no app, não só o do sistema.
            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
                )
                onDispose {}
            }

            NoriWeatherAppTheme(themeMode = themeMode) {
                NoriApp(
                    isDarkTheme = isDark,
                    onToggleTheme = {
                        themeMode = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                    },
                )
            }
        }
    }
}
