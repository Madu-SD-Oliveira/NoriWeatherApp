package com.thebugbusters.noriweatherapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.isDarkTheme
import com.thebugbusters.noriweatherapp.navigation.AppNavHost
import org.koin.compose.viewmodel.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appViewModel: AppViewModel = koinViewModel()
            // Tema salvo no DataStore: sobrevive ao fechar o app.
            val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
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
                AppNavHost(
                    isDarkTheme = isDark,
                    onToggleTheme = { appViewModel.setDarkTheme(!isDark) },
                )
            }
        }
    }
}
