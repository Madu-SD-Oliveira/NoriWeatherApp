package com.thebugbusters.noriweatherapp.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** O que o diálogo de Configurações edita. */
data class GeneralSettings(
    val language: AppLanguage,
    val unit: TemperatureUnit,
)

/** Configurações gerais do app: idioma e unidade de temperatura, salvos no DataStore. */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    /** `null` até o DataStore responder: o diálogo só abre com os valores salvos. */
    val settings: StateFlow<GeneralSettings?> = settingsRepository.preferences
        .map { GeneralSettings(it.language, it.unit) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /**
     * Salva as escolhas. Um idioma novo faz a Activity se recriar com os textos dele
     * ([com.thebugbusters.noriweatherapp.MainActivity]); a unidade vale na hora em todas as telas.
     */
    fun save(settings: GeneralSettings) {
        viewModelScope.launch {
            try {
                settingsRepository.setUnit(settings.unit)
                settingsRepository.setLanguage(settings.language.tag)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Falha de disco: as preferências continuam as anteriores, que o diálogo mostra ao reabrir.
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
