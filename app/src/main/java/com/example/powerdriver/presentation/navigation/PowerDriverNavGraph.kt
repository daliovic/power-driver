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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.powerdriver.presentation.components.NavTab
import com.example.powerdriver.presentation.components.PowerDriverBottomNav
import com.example.powerdriver.presentation.dashboard.DashboardScreen
import com.example.powerdriver.presentation.settings.SettingsScreen
import com.example.powerdriver.ui.theme.DarkBackground

object Routes {
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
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
                    when (tab) {
                        NavTab.DASH -> {
                            navController.navigate(Routes.DASHBOARD) {
                                popUpTo(Routes.DASHBOARD) { inclusive = true }
                            }
                        }
                        NavTab.TUNE -> {
                            navController.navigate(Routes.SETTINGS) {
                                popUpTo(Routes.DASHBOARD)
                            }
                        }
                        else -> { /* Data and Track: not yet implemented */ }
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
            composable(Routes.SETTINGS) {
                currentTab = NavTab.TUNE
                SettingsScreen(
                    onNavigateBack = {
                        currentTab = NavTab.DASH
                        navController.popBackStack()
                    },
                )
            }
        }
    }
}
