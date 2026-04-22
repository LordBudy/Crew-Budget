package com.ucepro.crewbudget.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ucepro.crewbudget.core.presentation.screens.archive.ArchiveScreen
import com.ucepro.crewbudget.core.presentation.screens.main.MainScreen
import org.koin.androidx.compose.koinViewModel

@Composable
fun AppNav() {
    val navController = rememberNavController()

    // ---- определяем текущий маршрут ----
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val destination = navBackStackEntry?.destination
    val isMainRoute = destination?.hierarchy?.any { it.route == Route.Main.value } == true

    // ---- хелперы навигации ----
    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // ---- scaffold ----
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            AppBottomBar(
                isMainSelected = isMainRoute,
                isArchiveSelected = !isMainRoute,
                onMainClick = { navigateTopLevel(Route.Main.value) },
                onArchiveClick = { navigateTopLevel(Route.Archive.value) }
            )
        }
    ) { padding ->

        NavHost(
            navController = navController,
            startDestination = Route.Main.value,
            modifier = Modifier.padding(padding),
        ) {
            composable(Route.Main.value) {
                MainScreen(
                    viewModel = koinViewModel(),
                    onOpenArchive = { navController.navigate(Route.Archive.value) }
                )
            }
            //   Архив
            composable(Route.Archive.value) {
                ArchiveScreen(
                    viewModel = koinViewModel(),
                    onBack = { navController.popBackStack() },

                )
            }

        }
    }
}