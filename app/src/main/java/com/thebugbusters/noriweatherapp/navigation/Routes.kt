package com.thebugbusters.noriweatherapp.ui.nav

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterDrama
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.graphics.vector.ImageVector
import com.thebugbusters.noriweatherapp.R
import kotlinx.serialization.Serializable

sealed interface WeatherRoute {
    @Serializable
    data object Home : WeatherRoute

    @Serializable
    data object Search : WeatherRoute

    @Serializable
    data object Favorites : WeatherRoute

    @Serializable
    data object AiChat : WeatherRoute

    @Serializable
    data class WeatherDetails(
        val locationName: String,
    ) : WeatherRoute

    @Serializable
    data object Settings : WeatherRoute
}

data class TopLevelDestination(
    val route: WeatherRoute,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
)

val topLevelDestinations = listOf(
    TopLevelDestination(
        route = WeatherRoute.Home,
        labelRes = R.string.nav_weather,
        icon = Icons.Filled.FilterDrama,
    ),
    TopLevelDestination(
        route = WeatherRoute.Search,
        labelRes = R.string.nav_search,
        icon = Icons.Outlined.Search,
    ),
    TopLevelDestination(
        route = WeatherRoute.Favorites,
        labelRes = R.string.nav_favorites,
        icon = Icons.Outlined.BookmarkBorder,
    ),
    TopLevelDestination(
        route = WeatherRoute.AiChat,
        labelRes = R.string.nav_ai_chat,
        icon = Icons.Outlined.Forum,
    ),
)
