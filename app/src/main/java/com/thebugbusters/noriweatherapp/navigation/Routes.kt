package com.thebugbusters.noriweatherapp.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.domain.model.City
import kotlinx.serialization.Serializable

sealed interface WeatherRoute {
    @Serializable
    data object WeatherGraph : WeatherRoute

    @Serializable
    data object Home : WeatherRoute

    @Serializable
    data object Search : WeatherRoute

    @Serializable
    data object Favorites : WeatherRoute

    @Serializable
    data object AiChat : WeatherRoute

    /**
     * Detalhes da cidade que a tela Clima está mostrando. A cidade vai na rota para os
     * Detalhes não resolverem outra por conta própria (no automático, a localização pode mudar).
     */
    @Serializable
    data class WeatherDetails(
        val cityId: Long,
        val name: String,
        val region: String?,
        val country: String?,
        val latitude: Double,
        val longitude: Double,
        val timezone: String?,
    ) : WeatherRoute {
        constructor(city: City) : this(
            cityId = city.id,
            name = city.name,
            region = city.region,
            country = city.country,
            latitude = city.latitude,
            longitude = city.longitude,
            timezone = city.timezone,
        )

        fun toCity() = City(cityId, name, region, country, latitude, longitude, timezone)
    }

    @Serializable
    data object Settings : WeatherRoute
}

data class TopLevelDestination(
    val route: WeatherRoute,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
)

val topLevelDestinations = listOf(
    TopLevelDestination(
        route = WeatherRoute.WeatherGraph,
        labelRes = R.string.nav_weather,
        iconRes = R.drawable.ic_partly_cloudy_day_fill1,
    ),
    TopLevelDestination(
        route = WeatherRoute.Search,
        labelRes = R.string.nav_search,
        iconRes = R.drawable.ic_search,
    ),
    TopLevelDestination(
        route = WeatherRoute.Favorites,
        labelRes = R.string.nav_favorites,
        iconRes = R.drawable.ic_bookmark,
    ),
    TopLevelDestination(
        route = WeatherRoute.AiChat,
        labelRes = R.string.nav_ai_chat,
        iconRes = R.drawable.ic_forum,
    ),
)
