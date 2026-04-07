package com.ucepro.inventorycontrol.core.presentation.screens.title

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors
import org.koin.androidx.compose.koinViewModel

@Composable
fun TitleScreen(
    onOpenProducts: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenPdf: () -> Unit = {},
    onOpenSalary: () -> Unit = {},
    vm: TitleViewModel = koinViewModel(),
) {
    val state by vm.state.collectAsState()

    TitleBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {

            // шапка с градиентным фоном
            TitleDashboardHeader()

            // KPI-карточки (склад / остатки / продажи / прибыль)
            TitleKpiGrid(
                totalItems = state.totalActiveProducts,
                lowStockItems = state.lowStockItems,
                salesToday = state.todaySoldPositions,
                profitToday = state.todayProfit,
                onSalesClick = onOpenPdf,
            )

            // финансовая сводка
            TitleFinanceCard(
                report = state.report,
                totalSalaryPaid = state.totalSalaryPaid,
                onOpenSalary = onOpenSalary,
            )

            Spacer(Modifier.height(4.dp))

            // кнопки быстрого доступа
            TitleQuickActions(
                onOpenProducts = onOpenProducts,
                onOpenAnalytics = onOpenAnalytics,
                onOpenReport = onOpenReport,
            )

            // индикатор загрузки
            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = AppColors.Indigo,
                    trackColor = Color.White.copy(alpha = 0.1f),
                )
            }

            Spacer(Modifier.height(8.dp))
        }

        // кнопка обновить — поверх скролла, прибита к правому верхнему углу
        IconButton(
            onClick = { vm.refresh() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Обновить",
                tint = Color.White.copy(alpha = 0.7f),
            )
        }
    }
}