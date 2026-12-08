package com.thebugbusters.noriweatherapp.feature.search

import androidx.annotation.StringRes
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.R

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

data class CitySearchItem(
    val city: City,
    val condition: SkyCondition = SkyCondition.SUNNY,
    val periodLabel: String? = null,      // ex.: "Tarde", "Manhã", "Noite"
    val summary: String? = null,          // ex.: "Chuva às 17h"
    val temperature: Int? = null,         // null enquanto carrega
    val isFavorite: Boolean = false,
)

data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilter = SearchFilter.ALL,
    val isCurrentLocationSelected: Boolean = false,
    val results: List<CitySearchItem> = emptyList(),
)