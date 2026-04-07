package com.ucepro.inventorycontrol.core.data.db.interfaces

data class DailySalesAgg (
    val dayOfMonth: Int,
    val revenue: Double,
    val cogs: Double,
    val unaccountedCogs: Double,
    val soldQty: Int = 0
    )