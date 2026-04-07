package com.ucepro.inventorycontrol.core.domain.models

data class ReportUiState(
    val allocatedTotal: Double = 110000.0,
    val materialNow: Double = 0.0,
    val revenue: Double = 0.0,
    val profit: Double = 0.0,
    val cashOnHand: Double = 0.0,
    val debt: Double = 0.0,
    val capitalTotal: Double = 0.0,
    val capitalFreeAfterStock: Double = 0.0,
    val unaccountedStock: Double = 0.0,
    val unaccountedCogs: Double = 0.0,
    val profitAdjusted: Double = 0.0,
    val capitalAdjusted: Double = 0.0,
    val totalSalaryPaid: Double = 0.0
)