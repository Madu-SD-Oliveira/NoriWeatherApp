package com.thebugbusters.noriweatherapp

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.core.designsystem.text.LocalTemperatureUnit
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.isDarkTheme
import com.thebugbusters.noriweatherapp.core.locale.AppLocale
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import com.thebugbusters.noriweatherapp.navigation.AppNavHost
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.context.GlobalContext
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    /** Idioma com que os recursos desta Activity foram criados. */
    private var appliedLanguage: AppLanguage = AppLanguage.PORTUGUESE

    private val appViewModel: AppViewModel by viewModel()

    override fun attachBaseContext(newBase: Context) {
        appliedLanguage = storedLanguage()
        super.attachBaseContext(AppLocale.wrap(newBase, appliedLanguage))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Antes do super.onCreate: troca o tema de abertura pelo do app.
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // A splash fica até o DataStore responder (o idioma deixa de ser null), para a primeira
        // tela já abrir com o tema escolhido, sem piscar o tema do sistema.
        splashScreen.setKeepOnScreenCondition { appViewModel.language.value == null }
        enableEdgeToEdge()
        setContent {
            // Tema salvo no DataStore: sobrevive ao fechar o app.
            val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
            val temperatureUnit by appViewModel.temperatureUnit.collectAsStateWithLifecycle()
            val language by appViewModel.language.collectAsStateWithLifecycle()
            val isDark = themeMode.isDarkTheme()

            // Idioma trocado nas Configurações: recria a Activity com os textos do novo idioma.
            // O estado salvo (aba, diálogo aberto, rolagem) volta depois da recriação.
            LaunchedEffect(language) {
                val chosen = language ?: return@LaunchedEffect
                if (chosen != appliedLanguage) recreate()
            }

            // Ícones da status bar acompanham o tema escolhido no app, não só o do sistema.
            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
                )
                onDispose {}
            }

            NoriWeatherAppTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalTemperatureUnit provides temperatureUnit) {
                    AppNavHost(
                        isDarkTheme = isDark,
                        onToggleTheme = { appViewModel.setDarkTheme(!isDark) },
                    )
                }
            }
        }
    }

    /**
     * Idioma salvo no DataStore, lido antes de a Activity criar os recursos. É uma leitura
     * pequena e local; sem Koin ou com erro de leitura, fica o português.
     */
    private fun storedLanguage(): AppLanguage {
        val settings = GlobalContext.getOrNull()?.getOrNull<SettingsRepository>() ?: return AppLanguage.PORTUGUESE
        return runCatching { runBlocking { settings.preferences.first().language } }
            .getOrDefault(AppLanguage.PORTUGUESE)
    }
}
