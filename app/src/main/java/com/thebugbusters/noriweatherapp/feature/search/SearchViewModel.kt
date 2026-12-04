package com.thebugbusters.noriweatherapp.feature.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.toUiState
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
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

data class CitySearchItem(
    val city: City,
    val isFavorite: Boolean,
)

class SearchViewModel(
    private val geocodingRepository: GeocodingRepository,
    private val favoritesRepository: FavoritesRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val query: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    private val retryRequests = MutableStateFlow(0)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val results: Flow<UiState<List<City>>> =
        combine(query.map { it.trim() }.distinctUntilChanged().debounce(DEBOUNCE_MS), retryRequests) { q, _ -> q }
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

    /** [UiState.Empty] cobre «busca vazia» e «sem resultados»; a tela diferencia pela [query]. */
    val uiState: StateFlow<UiState<List<CitySearchItem>>> =
        combine(results, favoritesRepository.observeFavorites()) { result, favorites ->
            val favoriteIds = favorites.mapTo(mutableSetOf()) { it.id }
            when (result) {
                is UiState.Success -> UiState.Success(
                    result.data.map { CitySearchItem(it, it.id in favoriteIds) },
                    result.isStale,
                )
                UiState.Loading -> UiState.Loading
                UiState.Empty -> UiState.Empty
                is UiState.Error -> result
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Empty)

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun retry() {
        retryRequests.value++
    }

    fun toggleFavorite(item: CitySearchItem) {
        viewModelScope.launch {
            if (item.isFavorite) favoritesRepository.remove(item.city.id) else favoritesRepository.add(item.city)
        }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val DEBOUNCE_MS = 300L
        const val MIN_QUERY_LENGTH = 2
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
