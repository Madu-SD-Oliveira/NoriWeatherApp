package com.thebugbusters.noriweatherapp.feature.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.common.UiText
import com.thebugbusters.noriweatherapp.core.common.toUiState
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.model.SuggestedCities
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import com.thebugbusters.noriweatherapp.domain.repository.GeocodingRepository
import com.thebugbusters.noriweatherapp.domain.repository.LocationRepository
import com.thebugbusters.noriweatherapp.domain.repository.SettingsRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.home.dayPeriodForHour
import com.thebugbusters.noriweatherapp.feature.home.toSkyCondition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val locationRepository: LocationRepository,
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val query: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    /** Fica fora do [uiState] para o chip não voltar a «Todas» durante o carregamento. */
    val selectedFilter: StateFlow<SearchFilter> = savedStateHandle.getStateFlow(KEY_FILTER, SearchFilter.ALL)

    /** Chip «Local atual» ligado: a cidade do aparelho fica no topo da lista. */
    val isCurrentLocationSelected: StateFlow<Boolean> = savedStateHandle.getStateFlow(KEY_LOCATION, false)

    private val currentCity = MutableStateFlow<City?>(null)

    private val locationMessages = MutableStateFlow<LocationMessage?>(null)
    val locationMessage: StateFlow<LocationMessage?> = locationMessages.asStateFlow()

    private val retryRequests = MutableStateFlow(0)

    /**
     * Últimas condições conhecidas por cidade. Ao ligar o «Local atual» ou voltar para as
     * sugestões, os cartões já mostram o valor anterior enquanto a requisição não responde.
     */
    private var knownSnapshots: Map<Long, CurrentSnapshot> = emptyMap()

    private var locationJob: Job? = null

    init {
        // Recriado depois que o Android encerrou o app: o chip estava ligado, busca a cidade de novo.
        if (isCurrentLocationSelected.value) loadCurrentCity()
    }

    /** Texto curto conta como campo vazio: mostra as sugestões em vez de buscar. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val baseCities: Flow<UiState<CityList>> =
        combine(
            query.map { it.trim().takeIf { q -> q.length >= MIN_QUERY_LENGTH }.orEmpty() }
                .distinctUntilChanged()
                .debounce(DEBOUNCE_MS),
            retryRequests,
        ) { q, _ -> q }
            .flatMapLatest { q ->
                if (q.isEmpty()) {
                    flowOf<UiState<CityList>>(UiState.Success(CityList(SuggestedCities, isSuggestion = true)))
                } else {
                    flow<UiState<CityList>> {
                        emit(UiState.Loading)
                        val result = geocodingRepository.search(q).toUiState(isEmpty = { it.isEmpty() })
                        emit(if (result is UiState.Success) UiState.Success(CityList(result.data, isSuggestion = false), result.isStale) else result.withoutData())
                    }
                }
            }

    /** A cidade do aparelho, se o chip estiver ligado, entra no topo sem repetir. */
    private val cities: Flow<UiState<CityList>> =
        combine(baseCities, currentCity, isCurrentLocationSelected) { result, here, selected ->
            if (result is UiState.Success && selected && here != null) {
                val others = result.data.cities.filterNot { it.id == here.id }
                UiState.Success(result.data.copy(cities = listOf(here) + others), result.isStale)
            } else {
                result
            }
        }.distinctUntilChanged()

    /**
     * Cidades e as condições atuais de cada uma. Depende só da lista de cidades:
     * salvar ou remover uma favorita não refaz a requisição nem apaga as temperaturas.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val citiesWithConditions: Flow<UiState<CitiesWithConditions>> =
        cities.flatMapLatest { result ->
            when (result) {
                is UiState.Success -> flow<UiState<CitiesWithConditions>> {
                    // As cidades aparecem logo, com o que já se sabe; a previsão chega em seguida.
                    emit(UiState.Success(CitiesWithConditions(result.data, knownSnapshots), result.isStale))
                    val snapshots = loadConditions(result.data.cities)
                    if (snapshots.isNotEmpty()) {
                        knownSnapshots = knownSnapshots + snapshots
                        emit(UiState.Success(CitiesWithConditions(result.data, knownSnapshots), result.isStale))
                    }
                }
                UiState.Loading -> flowOf(UiState.Loading)
                UiState.Empty -> flowOf(UiState.Empty)
                is UiState.Error -> flowOf(result)
            }
        }

    val uiState: StateFlow<UiState<SearchUiState>> =
        combine(
            citiesWithConditions,
            favoritesRepository.observeFavorites(),
            selectedFilter,
            currentCity,
        ) { result, favorites, filter, here ->
            when (result) {
                is UiState.Success -> {
                    val (list, snapshots) = result.data
                    val favoriteIds = favorites.mapTo(mutableSetOf()) { it.id }
                    val items = list.cities.map { city ->
                        city.toItem(
                            snapshot = snapshots[city.id],
                            isFavorite = city.id in favoriteIds,
                            isCurrentLocation = city.id == here?.id,
                            // Na busca há homônimos pelo mundo (Lisboa, Portugal e Lisboa, Brasil):
                            // o lugar diferencia. As capitais sugeridas seguem o protótipo, sem ele.
                            showPlace = !list.isSuggestion,
                        )
                    }
                    val matches = items.filter { filter.matches(it.condition) }
                    if (matches.isEmpty()) UiState.Empty else UiState.Success(SearchUiState(matches), result.isStale)
                }
                UiState.Loading -> UiState.Loading
                UiState.Empty -> UiState.Empty
                is UiState.Error -> result
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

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

    /** Liga ou desliga o «Local atual». A tela pede a permissão antes de ligar. */
    fun toggleCurrentLocation() {
        if (isCurrentLocationSelected.value) {
            locationJob?.cancel()
            savedStateHandle[KEY_LOCATION] = false
        } else {
            savedStateHandle[KEY_LOCATION] = true
            loadCurrentCity()
        }
    }

    fun onLocationPermissionDenied() {
        savedStateHandle[KEY_LOCATION] = false
        locationMessages.value = LocationMessage.PERMISSION_DENIED
    }

    fun onLocationMessageShown() {
        locationMessages.value = null
    }

    private fun loadCurrentCity() {
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            val city = try {
                locationRepository.currentCity()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (city == null) {
                savedStateHandle[KEY_LOCATION] = false
                locationMessages.value = LocationMessage.UNAVAILABLE
            } else {
                currentCity.value = city
            }
        }
    }

    fun retry() {
        retryRequests.value++
    }

    /**
     * Torna [item] a cidade da tela Clima. A do «Local atual» volta ao automático, para a tela
     * seguir o aparelho quando ele mudar de cidade.
     */
    fun selectCity(item: CitySearchItem) {
        viewModelScope.launch {
            settingsRepository.setSelectedCity(if (item.isCurrentLocation) null else item.city)
        }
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
        const val KEY_LOCATION = "current_location"
        const val DEBOUNCE_MS = 300L
        const val MIN_QUERY_LENGTH = 2
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/** Cidades da lista e se são as capitais sugeridas (campo vazio) ou o resultado de uma busca. */
private data class CityList(val cities: List<City>, val isSuggestion: Boolean)

private data class CitiesWithConditions(val list: CityList, val snapshots: Map<Long, CurrentSnapshot>)

/** Loading, Empty e Error não carregam dados: muda só o tipo. */
private fun <T> UiState<*>.withoutData(): UiState<T> = when (this) {
    UiState.Loading -> UiState.Loading
    UiState.Empty -> UiState.Empty
    is UiState.Error -> this
    is UiState.Success -> error("Success tem dados")
}

private fun City.toItem(
    snapshot: CurrentSnapshot?,
    isFavorite: Boolean,
    isCurrentLocation: Boolean,
    showPlace: Boolean,
) = CitySearchItem(
    city = this,
    place = if (showPlace) listOfNotNull(region, country).distinct().joinToString(", ").ifBlank { null } else null,
    condition = snapshot?.condition?.toSkyCondition(),
    isNight = snapshot?.isDay == false,
    period = snapshot?.localTime?.let { dayPeriodForHour(it.hour) },
    summary = snapshot?.summary(),
    temperature = snapshot?.temperature?.takeIf { it.isFinite() }?.roundToInt(),
    isFavorite = isFavorite,
    isCurrentLocation = isCurrentLocation,
)

/** Uma linha sobre o tempo: chuva (agora ou mais tarde) vem antes da condição do céu. */
internal fun CurrentSnapshot.summary(): UiText {
    val hour = localTime?.hour
    return when {
        condition == WeatherCondition.THUNDERSTORM -> uiText(R.string.search_summary_storm)
        condition == WeatherCondition.RAIN || condition == WeatherCondition.DRIZZLE ->
            uiText(R.string.search_summary_raining)
        rainStartHour != null && rainStartHour == hour -> uiText(R.string.search_summary_rain_now)
        rainStartHour != null -> uiText(R.string.search_summary_rain_at, rainStartHour)
        else -> when (condition) {
            WeatherCondition.CLEAR -> uiText(R.string.search_summary_clear)
            WeatherCondition.PARTLY_CLOUDY -> uiText(R.string.search_summary_partly_cloudy)
            WeatherCondition.FOG -> uiText(R.string.search_summary_fog)
            WeatherCondition.SNOW -> uiText(R.string.search_summary_snow)
            else -> uiText(R.string.search_summary_cloudy)
        }
    }
}

/** Sem condição (ainda carregando ou fora da resposta), a cidade só aparece em «Todas». */
internal fun SearchFilter.matches(condition: SkyCondition?): Boolean = when (this) {
    SearchFilter.ALL -> true
    SearchFilter.SUNNY -> condition == SkyCondition.SUNNY
    SearchFilter.CLOUDY -> condition == SkyCondition.PARTLY_CLOUDY || condition == SkyCondition.CLOUDY
    SearchFilter.RAIN -> condition == SkyCondition.RAIN || condition == SkyCondition.STORM
}
