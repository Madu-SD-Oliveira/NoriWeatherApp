package com.thebugbusters.noriweatherapp.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.map
import com.thebugbusters.noriweatherapp.core.common.toUiState
import com.thebugbusters.noriweatherapp.domain.city.ActiveCityResolver
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.stateIn
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime

class HomeViewModel(
    private val weatherRepository: WeatherRepository,
    private val activeCityResolver: ActiveCityResolver,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** Cada valor novo dispara uma nova coleta do repositório (refresh). */
    private val refreshRequests = MutableStateFlow(0)

    private val refreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = refreshing.asStateFlow()

    /** Cidade do clima exibido agora; os Detalhes abrem para ela. `null` até o primeiro dado. */
    private val shownCity = MutableStateFlow<City?>(null)
    val detailsCity: City? get() = shownCity.value

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<HomeUiState>> =
        // Trocar de cidade ou atualizar resolve a cidade de novo (no automático, a
        // localização pode ter mudado) e refaz a coleta da previsão.
        combine(activeCityResolver.selectedCity, refreshRequests) { selected, _ -> selected }
        .mapLatest { selected -> activeCityResolver.resolve(selected) }
        .flatMapLatest { city ->
            weatherRepository.observeWeather(city)
                // O repositório emite o cache antes da rede: o indicador só para quando
                // a coleta termina (rede respondeu ou falhou). Cancelada por um novo
                // refresh, não mexe no indicador, que pertence à coleta seguinte.
                .onCompletion { cause ->
                    if (cause !is CancellationException) refreshing.value = false
                }
        }
        .map { result ->
            when (result) {
            is DataResult.Success -> {
                shownCity.value = result.data.city
                val minutesAgo = Duration.between(result.data.fetchedAt, Instant.now())
                    .toMinutes()
                    .coerceAtLeast(1)
                    .toInt()
                val showAge = result.isStale || result.refreshFailed
                UiState.Success(
                    result.data.toHomeUiState().copy(
                        isStale = result.isStale,
                        refreshFailed = result.refreshFailed,
                        minutesSinceUpdate = if (showAge) minutesAgo else null,
                    ),
                )
            }
            is DataResult.Failure -> UiState.Error(result.error)
        }
        }
        .onCompletion { refreshing.value = false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // Seleções da tela sobrevivem à rotação e à morte do processo.
    /** `null` até o usuário escolher: a tela usa o período atual da cidade ([HomeUiState.currentPeriod]). */
    val selectedPeriod: StateFlow<DayPeriod?> =
        savedStateHandle.getStateFlow<DayPeriod?>(KEY_PERIOD, null)
    val selectedAdvice: StateFlow<AdviceCategory> =
        savedStateHandle.getStateFlow(KEY_ADVICE, AdviceCategory.CLOTHING)
    /**
     * Hora escolhida na lista de próximas horas (ISO, ex.: `2026-12-08T17:00`), ou `null` para «Agora».
     * Guarda a hora e não a posição: depois de uma atualização a lista começa em outra hora.
     */
    val selectedHour: StateFlow<String?> = savedStateHandle.getStateFlow<String?>(KEY_HOUR, null)

    fun selectPeriod(period: DayPeriod) {
        savedStateHandle[KEY_PERIOD] = period
    }

    fun selectAdvice(category: AdviceCategory) {
        savedStateHandle[KEY_ADVICE] = category
    }

    fun selectHour(time: LocalDateTime) {
        savedStateHandle[KEY_HOUR] = time.toString()
    }

    /** Pull to refresh e «Tentar de novo». */
    fun refresh() {
        refreshing.value = true
        refreshRequests.value++
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val KEY_PERIOD = "period"
        const val KEY_ADVICE = "advice"
        const val KEY_HOUR = "hour"
    }
}
