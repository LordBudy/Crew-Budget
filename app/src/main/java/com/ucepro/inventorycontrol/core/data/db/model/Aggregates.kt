package com.ucepro.inventorycontrol.core.data.db.model

data class ProductSalesAgg(
    val soldQty: Int,
    val revenue: Double
)

data class TotalSalesAgg(
    val revenue: Double,
    val cogs: Double,   // себестоимость проданного
    val soldQty: Int
)
