package com.ucepro.inventorycontrol.core.data.db.model

data class MonthlySalesAgg(
    val monthStartMs: Long,
    val revenue: Double,
    val cogs: Double,
    val soldQty: Int,
    val progress: Double
)