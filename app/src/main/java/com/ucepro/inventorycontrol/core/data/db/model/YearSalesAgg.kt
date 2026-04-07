package com.ucepro.inventorycontrol.core.data.db.model

data class YearSalesAgg(
    val year: Int,
    val revenue: Double,
    val cogs: Double,
    val soldQty: Int,
    val progress: Double
) {
    val profit: Double get() = revenue - cogs
}