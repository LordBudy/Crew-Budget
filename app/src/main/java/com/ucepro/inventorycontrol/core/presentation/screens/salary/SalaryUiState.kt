package com.ucepro.inventorycontrol.core.presentation.screens.salary

import com.ucepro.inventorycontrol.core.data.db.model.SalaryEntity

data class SalaryUiState(
    val payments: List<SalaryEntity> = emptyList(),
    val totalPaid: Double = 0.0,
    val error: String? = null,
    val isRestricted: Boolean = true
)