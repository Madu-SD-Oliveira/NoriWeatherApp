package com.thebugbusters.noriweatherapp.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.map
import com.thebugbusters.noriweatherapp.core.common.toUiState
import com.thebugbusters.noriweatherapp.domain.model.DefaultCity
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

class HomeViewModel(
    private val weatherRepository: WeatherRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** Cada valor novo dispara uma nova coleta do repositório (refresh). */
    private val refreshRequests = MutableStateFlow(0)

    private val refreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = refreshing.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<HomeUiState>> = refreshRequests
        .flatMapLatest {
            // TODO(fase 4): cidade escolhida (DataStore) ou localização do aparelho.
            weatherRepository.observeWeather(DefaultCity)
        }
        .map { result ->
            when (result) {
            is DataResult.Success -> {
                val minutesAgo = Duration.between(result.data.fetchedAt, Instant.now())
                    .toMinutes()
                    .coerceAtLeast(1)
                    .toInt()
                UiState.Success(
                    result.data.toHomeUiState().copy(
                        isStale = result.isStale,
                        minutesSinceUpdate = if (result.isStale) minutesAgo else null,
                    ),
                )
            }
            is DataResult.Failure -> UiState.Error(result.error)
        }
        }
        .onEach { refreshing.value = false }
        .onCompletion { refreshing.value = false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // Seleções da tela sobrevivem à rotação e à morte do processo.
    val selectedPeriod: StateFlow<DayPeriod> =
        savedStateHandle.getStateFlow(KEY_PERIOD, dayPeriodForHour(LocalTime.now().hour))
    val selectedAdvice: StateFlow<AdviceCategory> =
        savedStateHandle.getStateFlow(KEY_ADVICE, AdviceCategory.CLOTHING)
    val selectedHour: StateFlow<Int> = savedStateHandle.getStateFlow(KEY_HOUR, 0)

    fun selectPeriod(period: DayPeriod) {
        savedStateHandle[KEY_PERIOD] = period
    }

    fun selectAdvice(category: AdviceCategory) {
        savedStateHandle[KEY_ADVICE] = category
    }

    fun selectHour(index: Int) {
        savedStateHandle[KEY_HOUR] = index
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
