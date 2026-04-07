package com.ucepro.inventorycontrol.core.data.db.model

data class PeriodTotals(
    val revenue: Double,
    val cogs: Double,
    val soldQty: Int,
    val unaccountedCogs: Double
)