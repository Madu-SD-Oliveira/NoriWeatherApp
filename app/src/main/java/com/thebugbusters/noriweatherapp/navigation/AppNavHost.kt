package com.thebugbusters.noriweatherapp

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
import com.thebugbusters.noriweatherapp.ui.home.HomeScreen
import com.thebugbusters.noriweatherapp.ui.nav.NoriBottomBar
import com.thebugbusters.noriweatherapp.ui.nav.TopLevelDestination
import com.thebugbusters.noriweatherapp.ui.nav.WeatherRoute
import com.thebugbusters.noriweatherapp.ui.nav.topLevelDestinations

@Composable
fun NoriApp(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
        this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true

    val showBottomBar = topLevelDestinations.any { currentDestination.isOn(it) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NoriBottomBar(
                    destinations = topLevelDestinations,
                    isSelected = { currentDestination.isOn(it) },
                    onNavigate = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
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
            composable<WeatherRoute.Search> { ComingSoon(stringResource(R.string.nav_search)) }
            composable<WeatherRoute.Favorites> { ComingSoon(stringResource(R.string.nav_favorites)) }
            composable<WeatherRoute.AiChat> { ComingSoon(stringResource(R.string.nav_ai_chat)) }
            composable<WeatherRoute.Settings> { ComingSoon("Configurações") }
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
