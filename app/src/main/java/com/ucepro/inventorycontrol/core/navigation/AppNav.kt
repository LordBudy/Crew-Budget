package com.ucepro.inventorycontrol.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ucepro.inventorycontrol.core.presentation.inactivityTimer.IdleTimer
import com.ucepro.inventorycontrol.core.presentation.screens.archive.ArchiveScreen
import com.ucepro.inventorycontrol.core.presentation.screens.title.TitleScreen
import com.ucepro.inventorycontrol.core.presentation.screens.analytics.AnalyticsScreen
import com.ucepro.inventorycontrol.core.presentation.screens.analytics.AnalyticsViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.detail.DetailScreen
import com.ucepro.inventorycontrol.core.presentation.screens.detail.DetailViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.main.MainScreen
import com.ucepro.inventorycontrol.core.presentation.screens.main.MainViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.report.PDFScreen
import com.ucepro.inventorycontrol.core.presentation.screens.report.PdfPreviewScreen
import com.ucepro.inventorycontrol.core.presentation.screens.report.ReportScreen
import com.ucepro.inventorycontrol.core.presentation.screens.report.ReportViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.salary.SalaryScreen
import com.ucepro.inventorycontrol.core.presentation.screens.salary.SalaryViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.settings.SettingsScreen
import com.ucepro.inventorycontrol.core.presentation.screens.settings.SettingsViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNav() {
    val navController = rememberNavController()

    // ---- определяем текущий маршрут ----
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val destination = navBackStackEntry?.destination
    val currentRoute = destination?.route

    // ── Idle timer ─────────────────────────────────────────────────────────
    val isSettingsScreen = currentRoute?.startsWith(Route.Settings.value) == true

    LaunchedEffect(isSettingsScreen) {
        if (isSettingsScreen) {
            IdleTimer.stop()
        } else {
            IdleTimer.start {
                navController.navigate(Route.Dashboard.value) {
                    popUpTo(0) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
    }

    // сброс при любой навигации (смене экрана) — пользователь явно что-то делает
    LaunchedEffect(currentRoute) {
        if (!isSettingsScreen) IdleTimer.reset()
    }

    val isMainRoute = destination?.hierarchy?.any { it.route == Route.Main.value } == true
    val isReportRoute = destination?.hierarchy?.any { it.route == Route.Report.value } == true
    val isPdfRoute = destination?.hierarchy?.any { it.route == Route.Pdf.value } == true
    val isSettingsRoute = destination?.hierarchy?.any { it.route == Route.Settings.value } == true
    val isAnalyticsRoute = destination?.hierarchy?.any { it.route == Route.Analytics.value } == true

    // BottomBar скрыт на Dashboard (стартовый экран)
    val showBottomBar =
        isMainRoute || isReportRoute || isPdfRoute || isSettingsRoute || isAnalyticsRoute

    // ---- хелперы навигации ----
    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateAnalytics(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = false        // аналитика не восстанавливает стейт — всегда свежая
        }
    }

    // ---- scaffold ----
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            // AppBottomBar — отдельный файл, ничего не знает про NavController
            AppBottomBar(
                visible = showBottomBar,
                isMainSelected = isMainRoute,
                isReportSelected = isReportRoute,
                isPdfSelected = isPdfRoute,
                isSettingsSelected = isSettingsRoute,
                isAnalyticsSelected = isAnalyticsRoute,
                onMainClick = { navigateTopLevel(Route.Main.value) },
                onReportClick = { navigateTopLevel(Route.Report.value) },
                onPdfClick = { navigateTopLevel(Route.Pdf.value) },
                onSettingsClick = { navigateTopLevel(Route.Settings.value) },
                onAnalyticsClick = { navigateAnalytics(Route.Analytics.yearly()) },
            )
        }
    ) { padding ->

        NavHost(
            navController = navController,
            startDestination = Route.Dashboard.value,
            modifier = Modifier.padding(padding),
        ) {

            //  Dashboard (без BottomBar)
            composable(Route.Dashboard.value) {
                TitleScreen(
                    onOpenProducts = { navigateTopLevel(Route.Main.value) },
                    onOpenAnalytics = { navigateAnalytics(Route.Analytics.yearly()) },
                    onOpenReport = { navigateTopLevel(Route.Report.value) },
                    onOpenPdf = { navigateTopLevel(Route.Pdf.value) },
                    onOpenSalary = { navController.navigate(Route.Salary.value) }
                )
            }

            //  Список товаров
            composable(Route.Main.value) {
                val vm: MainViewModel = koinViewModel()
                MainScreen(
                    vm = vm,
                    onOpenArchive = { navController.navigate(Route.Archive.value) },
                    onOpenDetails = { id -> navController.navigate(Route.Detail.create(id)) },
                    onOpenDashboard = {
                        navController.navigate(Route.Dashboard.value) {
                            popUpTo(Route.Dashboard.value) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                )
            }

            //   Финансовый отчёт
            composable(Route.Report.value) {
                val vm: ReportViewModel = koinViewModel()
                ReportScreen(vm = vm)
            }

            //   PDF-экран
            composable(Route.Pdf.value) {
                val vm: ReportViewModel = koinViewModel()
                PDFScreen(
                    reportVm = vm,
                    onOpenPreview = { mode, from, to, title ->
                        navController.navigate(Route.PdfPreview.create(mode, from, to, title))
                    },
                )
            }

            //   Архив
            composable(Route.Archive.value) {
                ArchiveScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDetails = { id -> navController.navigate(Route.Detail.create(id)) },
                    onOpenPreview = { modeRaw, from, to, title ->
                        navController.navigate(Route.PdfPreview.create(modeRaw, from, to, title))
                    },
                )
            }
            //  ЗП - выплачено
            composable(Route.Salary.value) {
                val vm: SalaryViewModel = koinViewModel()
                SalaryScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                )
            }

            //   Детали товара
            composable(
                route = Route.Detail.value,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { backStack ->
                val id = backStack.arguments?.getLong("id") ?: 0L
                val vm: DetailViewModel = koinViewModel(parameters = { parametersOf(id) })
                DetailScreen(vm = vm, onBack = { navController.popBackStack() })
            }

            //   Превью PDF
            composable(
                route = Route.PdfPreview.value,
                arguments = listOf(
                    navArgument("mode") { type = NavType.StringType; defaultValue = "sales" },
                    navArgument("from") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("to") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { backStack ->
                val mode = backStack.arguments?.getString("mode") ?: "sales"
                val from = backStack.arguments?.getLong("from") ?: 0L
                val to = backStack.arguments?.getLong("to") ?: 0L
                val title = backStack.arguments?.getString("title") ?: ""
                val vm: ReportViewModel = koinViewModel()
                PdfPreviewScreen(
                    vm = vm,
                    mode = mode,
                    from = from,
                    to = to,
                    title = title,
                    onBack = { navController.popBackStack() },
                )
            }

            //   Настройки
            composable(Route.Settings.value) {
                val vm: SettingsViewModel = koinViewModel()
                SettingsScreen(vm = vm)
            }

            //   Аналитика
            composable(
                route = Route.Analytics.value,
                arguments = listOf(
                    navArgument("year") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("month") { type = NavType.IntType; defaultValue = 0 },
                ),
            ) { backStackEntry ->
                val year = backStackEntry.arguments?.getInt("year") ?: 0
                val month = backStackEntry.arguments?.getInt("month") ?: 0
                val vm: AnalyticsViewModel =
                    koinViewModel(parameters = { parametersOf(year, month) })
                AnalyticsScreen(
                    vm = vm,
                    onNavigate = { newRoute -> navigateAnalytics(newRoute) },
                )
            }
        }
    }
}