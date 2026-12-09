package com.thebugbusters.noriweatherapp.feature.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.toUiState
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt


/*data class CitySearchItem(
    val city: City,
    val isFavorite: Boolean,
)*/

class SearchViewModel(
    private val geocodingRepository: GeocodingRepository,
    private val weatherRepository: WeatherRepository,
    private val favoritesRepository: FavoritesRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val query: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    private val retryRequests = MutableStateFlow(0)
    private val selectedFilter = MutableStateFlow(SearchFilter.ALL)
    private val currentLocationSelected = MutableStateFlow(false)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val searchResults: Flow<UiState<List<City>>> =
        combine(
            query.map { it.trim() }.distinctUntilChanged().debounce(DEBOUNCE_MS),
            retryRequests,
        ) { q, _ -> q }
            .flatMapLatest { q ->
                if (q.length < MIN_QUERY_LENGTH) {
                    flowOf<UiState<List<City>>>(UiState.Empty)
                } else {
                    flow<UiState<List<City>>> {
                        emit(UiState.Loading)
                        emit(geocodingRepository.search(q).toUiState(isEmpty = { it.isEmpty() }))
                    }
                }
            }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val enrichedResults: Flow<UiState<List<CitySearchItem>>> =
        combine(searchResults, favoritesRepository.observeFavorites()) { result, favorites ->
            result to favorites.mapTo(mutableSetOf()) { it.id }
        }.flatMapLatest { (result, favoriteIds) ->
            when (result) {
                is UiState.Success -> flow<UiState<List<CitySearchItem>>> {
                    // Emite imediatamente as cidades (temperatura = null enquanto carrega)
                    emit(
                        UiState.Success(
                            result.data.map { CitySearchItem(city = it, isFavorite = it.id in favoriteIds) },
                            result.isStale,
                        ),
                    )
                    // Busca temperaturas atuais em lote e atualiza os cards
                    val temps = (weatherRepository.currentTemperatures(result.data) as? DataResult.Success)?.data
                    if (temps != null) {
                        emit(
                            UiState.Success(
                                result.data.map { city ->
                                    CitySearchItem(
                                        city = city,
                                        isFavorite = city.id in favoriteIds,
                                        temperature = temps[city.id]?.takeIf { it.isFinite() }?.roundToInt(),
                                    )
                                },
                                result.isStale,
                            ),
                        )
                    }
                }
                UiState.Loading -> flowOf(UiState.Loading)
                UiState.Empty -> flowOf(UiState.Empty)
                is UiState.Error -> flowOf(result)
            }
        }

    val uiState: StateFlow<UiState<SearchUiState>> =
        combine(
            enrichedResults,
            selectedFilter,
            currentLocationSelected,
        ) { result, filter, isCurrentLocation ->
            when (result) {
                is UiState.Success -> {
                    val filtered = result.data.filter { item ->
                        when (filter) {
                            SearchFilter.ALL -> true
                            SearchFilter.SUNNY -> item.condition == SkyCondition.SUNNY
                            SearchFilter.RAIN -> item.condition == SkyCondition.RAIN
                            SearchFilter.CLOUDY -> item.condition == SkyCondition.CLOUDY
                        }
                    }
                    UiState.Success(
                        SearchUiState(
                            query = query.value,
                            selectedFilter = filter,
                            isCurrentLocationSelected = isCurrentLocation,
                            results = filtered,
                        ),
                        result.isStale,
                    )
                }
                UiState.Loading -> UiState.Loading
                UiState.Empty -> UiState.Empty
                is UiState.Error -> result
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Empty)

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun selectFilter(filter: SearchFilter) {
        selectedFilter.value = filter
    }

    fun selectCurrentLocation() {
        currentLocationSelected.value = !currentLocationSelected.value
    }

    fun openFilters() {
        // TODO: abrir bottom sheet de filtros avanÃ§ados
    }

    fun retry() {
        retryRequests.value++
    }

    fun toggleFavorite(item: CitySearchItem) {
        viewModelScope.launch {
            if (item.isFavorite) {
                favoritesRepository.remove(item.city.id)
            } else {
                favoritesRepository.add(item.city)
            }
        }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val DEBOUNCE_MS = 300L
        const val MIN_QUERY_LENGTH = 2
        const val STOP_TIMEOUT_MS = 5_000L
    }
}