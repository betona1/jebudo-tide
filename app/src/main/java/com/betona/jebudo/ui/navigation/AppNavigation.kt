package com.betona.jebudo.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.betona.jebudo.ui.alarmdesk.AlarmDeskScreen
import com.betona.jebudo.ui.calendar.CalendarScreen
import com.betona.jebudo.ui.home.HomeScreen
import com.betona.jebudo.ui.info.InfoScreen
import com.betona.jebudo.ui.restaurant.RestaurantScreen
import com.betona.jebudo.ui.settings.SettingsScreen

sealed class BottomNavItem(val route: String, val label: String, val icon: ImageVector) {
    data object Home : BottomNavItem("home", "홈", Icons.Filled.Home)
    data object Alarm : BottomNavItem("alarm", "알람", Icons.Filled.Alarm)
    data object Calendar : BottomNavItem("calendar", "캘린더", Icons.Filled.CalendarMonth)
    data object Restaurant : BottomNavItem("restaurant", "맛집", Icons.Filled.Restaurant)
    data object Info : BottomNavItem("info", "관광", Icons.Filled.Place)
    data object Settings : BottomNavItem("settings", "설정", Icons.Filled.Settings)
}

private val navItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Alarm,
    BottomNavItem.Calendar,
    BottomNavItem.Restaurant,
    BottomNavItem.Info,
    BottomNavItem.Settings
)

@Composable
fun JebudoNavHost() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                navItems.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") { HomeScreen() }
            composable("alarm") { AlarmDeskScreen() }
            composable("calendar") { CalendarScreen() }
            composable("restaurant") { RestaurantScreen() }
            composable("info") { InfoScreen() }
            composable("settings") { SettingsScreen() }
        }
    }
}
