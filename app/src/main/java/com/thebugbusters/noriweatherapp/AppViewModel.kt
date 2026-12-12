package com.thebugbusters.noriweatherapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.designsystem.theme.ThemeMode
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.AppTheme
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado global da Activity, salvo no DataStore: tema, unidade de temperatura e idioma. */
class AppViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.preferences
        .map { it.theme.toThemeMode() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val temperatureUnit: StateFlow<TemperatureUnit> = settingsRepository.preferences
        .map { it.unit }
        .stateIn(viewModelScope, SharingStarted.Eagerly, TemperatureUnit.CELSIUS)

    /** `null` até o DataStore responder: a Activity só compara com o idioma aplicado depois disso. */
    val language: StateFlow<AppLanguage?> = settingsRepository.preferences
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTheme(if (dark) AppTheme.DARK else AppTheme.LIGHT)
        }
    }

    private fun AppTheme.toThemeMode(): ThemeMode = when (this) {
        AppTheme.SYSTEM -> ThemeMode.SYSTEM
        AppTheme.LIGHT -> ThemeMode.LIGHT
        AppTheme.DARK -> ThemeMode.DARK
    }
}
