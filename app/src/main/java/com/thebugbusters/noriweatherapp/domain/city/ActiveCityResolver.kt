package com.thebugbusters.noriweatherapp.domain.city

import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.repository.LocationRepository
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Qual cidade as telas Clima e Clima IA mostram, nesta ordem:
 * 1. a escolhida pelo usuário (Busca ou Favoritas), salva no DataStore;
 * 2. a localização do aparelho, se a permissão já foi dada;
 * 3. [DefaultCity] (São Paulo), quando não há nenhuma das duas.
 */
class ActiveCityResolver(
    private val settingsRepository: SettingsRepository,
    private val locationRepository: LocationRepository,
) {
    /** A escolha salva; `null` é o automático. Muda só quando o usuário escolhe outra. */
    val selectedCity: Flow<City?> = settingsRepository.preferences
        .map { it.selectedCity }
        .distinctUntilChanged()

    /** Cidade para a escolha [selected]: sem escolha, tenta a localização e depois a padrão. */
    suspend fun resolve(selected: City?): City = selected ?: deviceCity() ?: DefaultCity

    suspend fun current(): City = resolve(selectedCity.first())

    private suspend fun deviceCity(): City? = try {
        locationRepository.currentCity()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
