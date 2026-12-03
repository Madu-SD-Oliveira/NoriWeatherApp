package com.thebugbusters.noriweatherapp.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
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
    val label: String,
    val icon: ImageVector,
)

val topLevelDestinations = listOf(
    TopLevelDestination(
        route = WeatherRoute.Home,
        label = "Home",
        icon = Icons.Default.WbSunny,
    ),
    TopLevelDestination(
        route = WeatherRoute.Search,
        label = "Search",
        icon = Icons.Default.Search,
    ),
    TopLevelDestination(
        route = WeatherRoute.Favorites,
        label = "Favorites",
        icon = Icons.Default.Bookmark,
    ),
    TopLevelDestination(
        route = WeatherRoute.AiChat,
        label = "Chat IA",
        icon = Icons.Default.ChatBubbleOutline,
    ),
)