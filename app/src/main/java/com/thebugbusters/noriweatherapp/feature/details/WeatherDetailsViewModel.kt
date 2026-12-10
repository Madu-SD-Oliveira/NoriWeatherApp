package com.thebugbusters.noriweatherapp.feature.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.map
import com.thebugbusters.noriweatherapp.core.common.toUiState
import com.thebugbusters.noriweatherapp.domain.city.ActiveCityResolver
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

class WeatherDetailsViewModel(
    weatherRepository: WeatherRepository,
    activeCityResolver: ActiveCityResolver,
) : ViewModel() {

    private val retries = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<WeatherDetailsUiState>> =
        combine(activeCityResolver.selectedCity, retries) { selected, _ -> selected }
            .mapLatest(activeCityResolver::resolve)
            .flatMapLatest(weatherRepository::observeWeather)
            .map { result -> result.map { it.toWeatherDetailsUiState() }.toUiState() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun retry() {
        retries.value++
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
