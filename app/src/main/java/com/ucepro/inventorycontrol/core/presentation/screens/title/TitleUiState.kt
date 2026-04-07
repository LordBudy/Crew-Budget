package com.ucepro.inventorycontrol.core.presentation.screens.title

import com.ucepro.inventorycontrol.core.domain.models.ReportUiState

data class TitleUiState(
    val totalActiveProducts: Int = 0,
    val lowStockItems: List<String> = emptyList(),
    val todaySoldQty: Int = 0,
    val todaySoldPositions: Long = 0L,
    val todayRevenue: Double = 0.0,
    val todayProfit: Double = 0.0,
    val report: ReportUiState = ReportUiState(),
    val totalSalaryPaid: Double = 0.0,
    val isLoading: Boolean = false,
)
