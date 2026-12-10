package com.thebugbusters.noriweatherapp.feature.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.map
import com.thebugbusters.noriweatherapp.core.common.toUiState
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take

/**
 * Detalhes da [city] que a tela Clima está mostrando (vem da rota).
 *
 * Usa só a primeira emissão do repositório: o cache que a tela Clima acabou de gravar,
 * para os Detalhes mostrarem os mesmos dados sem outra requisição. Sem cache, essa
 * primeira emissão já é o resultado da rede.
 */
class WeatherDetailsViewModel(
    city: City,
    weatherRepository: WeatherRepository,
    /** Emite a cada virada de minuto, para a hora do cabeçalho não ficar parada. */
    minuteTicks: Flow<Unit> = minuteTicks(),
) : ViewModel() {

    private val retries = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<WeatherDetailsUiState>> =
        retries
            .flatMapLatest { weatherRepository.observeWeather(city).take(1) }
            .combine(minuteTicks) { result, _ -> result.map { it.toWeatherDetailsUiState() }.toUiState() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun retry() {
        retries.value++
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private const val MINUTE_MS = 60_000L

private fun minuteTicks(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(MINUTE_MS - System.currentTimeMillis() % MINUTE_MS)
    }
}
