package com.ucepro.inventorycontrol.core.domain.models

data class YearAnalytics(
    val year: Int,
    val revenue: Double,
    val cogs: Double,
    val soldQty: Int
) {
    val profit: Double get() = revenue - cogs
}