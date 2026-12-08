package com.thebugbusters.noriweatherapp.feature.favorites

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thebugbusters.noriweatherapp.core.common.DataResult
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.domain.model.CurrentSnapshot
import com.thebugbusters.noriweatherapp.domain.repository.FavoritesRepository
import com.thebugbusters.noriweatherapp.domain.repository.WeatherRepository
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.feature.home.toSkyCondition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Immutable
data class FavoriteItem(
    val city: City,
    /** `null` enquanto carrega ou se a cidade não veio na resposta: a lista aparece mesmo assim. */
    val temperature: Int?,
    val condition: SkyCondition?,
)

@Immutable
data class FavoritesUiState(
    val items: List<FavoriteItem>,
    /** A última atualização falhou: os valores mostrados são os anteriores (ou nenhum). */
    val refreshFailed: Boolean = false,
)

class FavoritesViewModel(
    private val favoritesRepository: FavoritesRepository,
    private val weatherRepository: WeatherRepository,
) : ViewModel() {

    /** Cada valor novo busca de novo a previsão de todas as favoritas. */
    private val refreshRequests = MutableStateFlow(0)

    private val refreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = refreshing.asStateFlow()

    /**
     * Últimas condições conhecidas. Ao salvar ou remover uma cidade, as outras continuam
     * com o valor que já tinham enquanto a nova requisição não responde.
     */
    private var lastSnapshots: Map<Long, CurrentSnapshot> = emptyMap()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<FavoritesUiState>> =
        combine(favoritesRepository.observeFavorites(), refreshRequests) { cities, _ -> cities }
            .flatMapLatest { cities ->
                if (cities.isEmpty()) {
                    refreshing.value = false
                    flowOf(UiState.Empty)
                } else {
                    loadConditions(cities)
                        // Só a coleta que terminou desliga o indicador; uma cancelada
                        // por outro refresh deixa para a seguinte.
                        .onCompletion { cause -> if (cause !is CancellationException) refreshing.value = false }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private fun loadConditions(cities: List<City>): Flow<UiState<FavoritesUiState>> = flow {
        emit(UiState.Success(FavoritesUiState(cities.toItems(lastSnapshots))))
        when (val result = weatherRepository.currentConditions(cities)) {
            is DataResult.Success -> {
                lastSnapshots = lastSnapshots + result.data
                emit(UiState.Success(FavoritesUiState(cities.toItems(lastSnapshots))))
            }
            is DataResult.Failure ->
                emit(UiState.Success(FavoritesUiState(cities.toItems(lastSnapshots), refreshFailed = true)))
        }
    }

    /** Pull to refresh. */
    fun refresh() {
        refreshing.value = true
        refreshRequests.value++
    }

    fun remove(cityId: Long) {
        viewModelScope.launch { favoritesRepository.remove(cityId) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun List<City>.toItems(snapshots: Map<Long, CurrentSnapshot>): List<FavoriteItem> = map { city ->
    val snapshot = snapshots[city.id]
    FavoriteItem(
        city = city,
        temperature = snapshot?.temperature?.roundToInt(),
        condition = snapshot?.condition?.toSkyCondition(),
    )
}
