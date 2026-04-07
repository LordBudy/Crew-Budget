package com.ucepro.inventorycontrol.core.domain.models

data class MonthAnalytics(
    val year: Int,
    val month: Int,          // 1..12
    val revenue: Double,     // доход/оборот продаж
    val cogs: Double,        // материал/себестоимость
    val progress: Double     // общий оборот средств
) {
    val profit: Double get() = revenue - cogs
}