package com.thebugbusters.noriweatherapp.feature.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.toUiState
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.home.toSkyCondition
import kotlinx.coroutines.CancellationException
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

class SearchViewModel(
    private val geocodingRepository: GeocodingRepository,
    private val weatherRepository: WeatherRepository,
    private val favoritesRepository: FavoritesRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val query: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    /** Fica fora do [uiState] para o chip não voltar a «Todas» durante o carregamento. */
    val selectedFilter: StateFlow<SearchFilter> = savedStateHandle.getStateFlow(KEY_FILTER, SearchFilter.ALL)

    private val retryRequests = MutableStateFlow(0)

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

    /**
     * Cidades encontradas e as condições atuais de cada uma. Depende só do resultado da busca:
     * salvar ou remover uma favorita não refaz a requisição nem apaga as temperaturas.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val resultsWithConditions: Flow<UiState<CitiesWithConditions>> =
        searchResults.flatMapLatest { result ->
            when (result) {
                is UiState.Success -> flow<UiState<CitiesWithConditions>> {
                    // As cidades aparecem logo; temperatura e condição chegam em seguida.
                    emit(UiState.Success(result.data to emptyMap(), result.isStale))
                    val snapshots = loadConditions(result.data)
                    if (snapshots.isNotEmpty()) emit(UiState.Success(result.data to snapshots, result.isStale))
                }
                UiState.Loading -> flowOf(UiState.Loading)
                UiState.Empty -> flowOf(UiState.Empty)
                is UiState.Error -> flowOf(result)
            }
        }

    val uiState: StateFlow<UiState<SearchUiState>> =
        combine(
            resultsWithConditions,
            favoritesRepository.observeFavorites(),
            selectedFilter,
        ) { result, favorites, filter ->
            when (result) {
                is UiState.Success -> {
                    val (cities, snapshots) = result.data
                    val favoriteIds = favorites.mapTo(mutableSetOf()) { it.id }
                    val items = cities.map { city -> city.toItem(snapshots[city.id], city.id in favoriteIds) }
                    UiState.Success(SearchUiState(items.filter { filter.matches(it.condition) }), result.isStale)
                }
                UiState.Loading -> UiState.Loading
                UiState.Empty -> UiState.Empty
                is UiState.Error -> result
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Empty)

    /** Falha ou exceção na previsão não derruba a busca: as cidades aparecem sem temperatura. */
    private suspend fun loadConditions(cities: List<City>): Map<Long, CurrentSnapshot> = try {
        (weatherRepository.currentConditions(cities) as? DataResult.Success)?.data.orEmpty()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyMap()
    }

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun selectFilter(filter: SearchFilter) {
        savedStateHandle[KEY_FILTER] = filter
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
        const val KEY_FILTER = "filter"
        const val DEBOUNCE_MS = 300L
        const val MIN_QUERY_LENGTH = 2
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private typealias CitiesWithConditions = Pair<List<City>, Map<Long, CurrentSnapshot>>

private fun City.toItem(snapshot: CurrentSnapshot?, isFavorite: Boolean) = CitySearchItem(
    city = this,
    condition = snapshot?.condition?.toSkyCondition(),
    temperature = snapshot?.temperature?.takeIf { it.isFinite() }?.roundToInt(),
    isFavorite = isFavorite,
)

/** Sem condição (ainda carregando ou fora da resposta), a cidade só aparece em «Todas». */
internal fun SearchFilter.matches(condition: SkyCondition?): Boolean = when (this) {
    SearchFilter.ALL -> true
    SearchFilter.SUNNY -> condition == SkyCondition.SUNNY
    SearchFilter.CLOUDY -> condition == SkyCondition.PARTLY_CLOUDY || condition == SkyCondition.CLOUDY
    SearchFilter.RAIN -> condition == SkyCondition.RAIN || condition == SkyCondition.STORM
}
