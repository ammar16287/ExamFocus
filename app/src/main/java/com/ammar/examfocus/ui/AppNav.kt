package com.ammar.examfocus.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ammar.examfocus.ui.screens.AboutScreen
import com.ammar.examfocus.ui.screens.BlockedAppsScreen
import com.ammar.examfocus.ui.screens.ExamsScreen
import com.ammar.examfocus.ui.screens.FocusScreen
import com.ammar.examfocus.ui.screens.FriendsScreen
import com.ammar.examfocus.ui.screens.HomeScreen
import com.ammar.examfocus.ui.screens.InstructionsScreen
import com.ammar.examfocus.ui.screens.SettingsScreen

object Routes {
    const val HOME = "home"
    const val FOCUS = "focus"
    const val FRIENDS = "friends"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val HELP = "help"
    const val EXAMS = "exams"
    const val BLOCKED = "blocked_apps"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Rounded.Home),
    Tab(Routes.FOCUS, "Focus", Icons.Rounded.Timer),
    Tab(Routes.FRIENDS, "Buddies", Icons.Rounded.Group),
    Tab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings),
)

fun NavHostController.goToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNav(vm: MainViewModel, pendingRoute: String?, onRouteConsumed: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val tabRoutes = tabs.map { it.route }

    LaunchedEffect(pendingRoute) {
        if (pendingRoute != null) {
            if (pendingRoute in tabRoutes) nav.goToTab(pendingRoute) else nav.navigate(pendingRoute)
            onRouteConsumed()
        }
    }

    val navigate: (String) -> Unit = { route ->
        if (route in tabRoutes) nav.goToTab(route) else nav.navigate(route) { launchSingleTop = true }
    }
    val back: () -> Unit = { nav.popBackStack() }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (current == null || current in tabRoutes) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = { nav.goToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            composable(Routes.HOME) { HomeScreen(vm, navigate) }
            composable(Routes.FOCUS) { FocusScreen(vm, navigate) }
            composable(Routes.FRIENDS) { FriendsScreen(vm) }
            composable(Routes.SETTINGS) { SettingsScreen(vm, navigate) }
            composable(Routes.ABOUT) { AboutScreen(onBack = back) }
            composable(Routes.HELP) { InstructionsScreen(onBack = back) }
            composable(Routes.EXAMS) { ExamsScreen(vm, onBack = back) }
            composable(Routes.BLOCKED) { BlockedAppsScreen(vm, onBack = back) }
        }
    }
}
