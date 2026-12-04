package com.thebugbusters.noriweatherapp.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class FavoriteItem(
    val city: City,
    /** `null` enquanto carrega ou se a requisição falhar: a lista aparece mesmo assim. */
    val temperature: Int?,
)

class FavoritesViewModel(
    private val favoritesRepository: FavoritesRepository,
    private val weatherRepository: WeatherRepository,
) : ViewModel() {

    private val refreshRequests = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<List<FavoriteItem>>> =
        combine(favoritesRepository.observeFavorites(), refreshRequests) { cities, _ -> cities }
        .flatMapLatest { cities ->
            if (cities.isEmpty()) {
                flowOf<UiState<List<FavoriteItem>>>(UiState.Empty)
            } else {
                flow<UiState<List<FavoriteItem>>> {
                    emit(UiState.Success(cities.map { FavoriteItem(it, temperature = null) }))
                    val temperatures = (weatherRepository.currentTemperatures(cities) as? DataResult.Success)?.data
                    emit(
                        UiState.Success(
                            cities.map { FavoriteItem(it, temperatures?.get(it.id)?.roundToInt()) },
                        ),
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    /** Recarrega as temperaturas (pull to refresh na fase 3). */
    fun refresh() {
        refreshRequests.value++
    }

    fun remove(cityId: Long) {
        viewModelScope.launch { favoritesRepository.remove(cityId) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
