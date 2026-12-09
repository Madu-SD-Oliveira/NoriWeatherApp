package com.thebugbusters.noriweatherapp.feature.search

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiText
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.home.DayPeriod
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition

enum class SearchFilter {
    ALL,
    SUNNY,
    RAIN,
    CLOUDY,
}

@StringRes
fun SearchFilter.labelRes(): Int = when (this) {
    SearchFilter.ALL -> R.string.search_filter_all
    SearchFilter.SUNNY -> R.string.search_filter_sunny
    SearchFilter.RAIN -> R.string.search_filter_rain
    SearchFilter.CLOUDY -> R.string.search_filter_cloudy
}

/** Aviso de uma vez só sobre o chip «Local atual». */
enum class LocationMessage { PERMISSION_DENIED, UNAVAILABLE }

/** Um cartão da lista. Os campos de previsão ficam `null` enquanto carregam. */
@Immutable
data class CitySearchItem(
    val city: City,
    val condition: SkyCondition? = null,
    /** Noite na cidade: céu limpo vira lua e o cartão usa a paleta da noite. */
    val isNight: Boolean = false,
    /** Período do dia na hora local da cidade. */
    val period: DayPeriod? = null,
    /** Ex.: «Chuva às 17h», «Parcialmente nublado». */
    val summary: UiText? = null,
    /** Região e país, nos resultados da busca, para diferenciar cidades com o mesmo nome. */
    val place: String? = null,
    val temperature: Int? = null,
    val isFavorite: Boolean = false,
    val isCurrentLocation: Boolean = false,
)

/**
 * Resultados já filtrados: as capitais sugeridas com o campo vazio, senão o que a busca achou.
 * Lista vazia: há cidades, mas nenhuma passa no filtro.
 */
@Immutable
data class SearchUiState(
    val results: List<CitySearchItem> = emptyList(),
)
