package com.example.cyclea.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.navArgument
import com.example.cyclea.ui.calendar.CalendarScreen
import com.example.cyclea.ui.insights.InsightsScreen
import com.example.cyclea.ui.log.LogScreen
import com.example.cyclea.ui.settings.SettingsScreen
import com.example.cyclea.ui.today.TodayScreen

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Today("today", "Today", Icons.Filled.Home),
    Calendar("calendar", "Calendar", Icons.Filled.CalendarMonth),
    Insights("insights", "Insights", Icons.Filled.Insights),
    Settings("settings", "Settings", Icons.Filled.Settings),
}

private const val LOG_ROUTE = "log/{epochDay}"
private fun logRoute(epochDay: Long) = "log/$epochDay"

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Scaffold(
        bottomBar = {
            if (Tab.entries.any { it.route == route }) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.Today.route, modifier = Modifier.padding(padding)) {
            composable(Tab.Today.route) {
                TodayScreen(onLog = { nav.navigate(logRoute(it.toEpochDay())) })
            }
            composable(Tab.Calendar.route) {
                CalendarScreen(onDay = { nav.navigate(logRoute(it.toEpochDay())) })
            }
            composable(Tab.Insights.route) { InsightsScreen() }
            composable(Tab.Settings.route) { SettingsScreen() }
            composable(LOG_ROUTE, arguments = listOf(navArgument("epochDay") { type = NavType.LongType })) {
                LogScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}
