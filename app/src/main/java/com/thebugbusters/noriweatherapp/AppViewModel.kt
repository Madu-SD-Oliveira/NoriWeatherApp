package com.thebugbusters.noriweatherapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.designsystem.theme.ThemeMode
import com.thebugbusters.noriweatherapp.domain.model.AppTheme
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado global da Activity: por enquanto, o tema salvo no DataStore. */
class AppViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.preferences
        .map { it.theme.toThemeMode() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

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
