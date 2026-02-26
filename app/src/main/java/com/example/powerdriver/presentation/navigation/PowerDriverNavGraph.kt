package com.example.powerdriver.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.powerdriver.presentation.components.NavTab
import com.example.powerdriver.presentation.components.PowerDriverBottomNav
import com.example.powerdriver.presentation.dashboard.DashboardScreen
import com.example.powerdriver.presentation.data.DataScreen
import com.example.powerdriver.presentation.settings.SettingsScreen
import com.example.powerdriver.presentation.profiles.ProfilesScreen
import com.example.powerdriver.presentation.sensors.AllSensorsScreen
import com.example.powerdriver.presentation.settings.ShiftSettingsScreen
import com.example.powerdriver.presentation.track.TrackScreen
import com.example.powerdriver.presentation.track.TripDetailScreen
import com.example.powerdriver.ui.theme.DarkBackground

object Routes {
    const val DASHBOARD = "dashboard"
    const val DATA = "data"
    const val TRACK = "track"
    const val SETTINGS = "settings"
    const val SHIFT_SETTINGS = "shift_settings"
    const val CAR_PROFILES = "car_profiles"
    const val ALL_SENSORS = "all_sensors"
    const val TRIP_DETAIL = "trip_detail/{tripId}"

    fun tripDetail(tripId: Long) = "trip_detail/$tripId"
}

@Composable
fun PowerDriverNavGraph(
    navController: NavHostController = rememberNavController(),
) {
    var currentTab by rememberSaveable { mutableStateOf(NavTab.DASH) }

    Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
            PowerDriverBottomNav(
                currentTab = currentTab,
                onTabSelected = { tab ->
                    currentTab = tab
                    val route = when (tab) {
                        NavTab.DASH -> Routes.DASHBOARD
                        NavTab.DATA -> Routes.DATA
                        NavTab.TRACK -> Routes.TRACK
                        NavTab.TUNE -> Routes.SETTINGS
                    }
                    navController.navigate(route) {
                        popUpTo(Routes.DASHBOARD) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.DASHBOARD) {
                currentTab = NavTab.DASH
                DashboardScreen(
                    onNavigateToSettings = {
                        currentTab = NavTab.TUNE
                        navController.navigate(Routes.SETTINGS) {
                            popUpTo(Routes.DASHBOARD)
                        }
                    },
                )
            }
            composable(Routes.DATA) {
                currentTab = NavTab.DATA
                DataScreen(
                    onNavigateToAllSensors = {
                        navController.navigate(Routes.ALL_SENSORS)
                    },
                )
            }
            composable(Routes.ALL_SENSORS) {
                AllSensorsScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(Routes.TRACK) {
                currentTab = NavTab.TRACK
                TrackScreen(
                    onNavigateToTripDetail = { tripId ->
                        navController.navigate(Routes.tripDetail(tripId))
                    },
                )
            }
            composable(
                route = Routes.TRIP_DETAIL,
                arguments = listOf(navArgument("tripId") { type = NavType.LongType }),
            ) {
                TripDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(Routes.SETTINGS) {
                currentTab = NavTab.TUNE
                SettingsScreen(
                    onNavigateBack = {
                        currentTab = NavTab.DASH
                        navController.popBackStack()
                    },
                    onNavigateToShiftSettings = {
                        navController.navigate(Routes.SHIFT_SETTINGS)
                    },
                )
            }
            composable(Routes.SHIFT_SETTINGS) {
                ShiftSettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToProfiles = {
                        navController.navigate(Routes.CAR_PROFILES)
                    },
                )
            }
            composable(Routes.CAR_PROFILES) {
                ProfilesScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }
}
