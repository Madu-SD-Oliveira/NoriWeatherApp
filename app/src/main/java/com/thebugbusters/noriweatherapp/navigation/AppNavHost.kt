package com.thebugbusters.noriweatherapp.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.feature.chat.ChatScreen
import com.thebugbusters.noriweatherapp.feature.favorites.FavoritesScreen
import com.thebugbusters.noriweatherapp.feature.home.HomeScreen
import com.thebugbusters.noriweatherapp.feature.search.SearchScreen

/** Raiz da UI: Scaffold com a barra inferior e o grafo de navegação. */
@Composable
fun AppNavHost(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
        this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true

    val showBottomBar = topLevelDestinations.any { currentDestination.isOn(it) }

    fun navigateToTopLevel(route: WeatherRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NoriBottomBar(
                    destinations = topLevelDestinations,
                    isSelected = { currentDestination.isOn(it) },
                    onNavigate = { destination -> navigateToTopLevel(destination.route) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = WeatherRoute.Home,
        ) {
            composable<WeatherRoute.Home> {
                HomeScreen(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = { navController.navigate(WeatherRoute.Settings) },
                    onOpenWeekDetails = { city ->
                        navController.navigate(WeatherRoute.WeatherDetails(locationName = city))
                    },
                    contentPadding = innerPadding,
                )
            }
            composable<WeatherRoute.Search> {
                SearchScreen(
                    contentPadding = innerPadding,
                    onSelectCity = { city ->
                        navController.navigate(WeatherRoute.WeatherDetails(locationName = city.name))
                    },
                )
            }
            composable<WeatherRoute.Favorites> {
                FavoritesScreen(
                    contentPadding = innerPadding,
                    onSearchCities = { navigateToTopLevel(WeatherRoute.Search) },
                )
            }
            composable<WeatherRoute.AiChat> { ChatScreen(contentPadding = innerPadding) }
            composable<WeatherRoute.Settings> { ComingSoon(stringResource(R.string.settings_title)) }
            composable<WeatherRoute.WeatherDetails> { entry ->
                ComingSoon(entry.toRoute<WeatherRoute.WeatherDetails>().locationName)
            }
        }
    }
}

/** Placeholder das telas que ainda não foram construídas. */
@Composable
private fun ComingSoon(title: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$title · ${stringResource(R.string.coming_soon)}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
