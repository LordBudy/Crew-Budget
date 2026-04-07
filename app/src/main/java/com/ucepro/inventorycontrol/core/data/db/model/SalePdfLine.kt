package com.ucepro.inventorycontrol.core.data.db.model

data class SalePdfLine(
    val productId: Long,
    val productName: String,
    val createdAt: Long,
    val qty: Int,
    val salePricePerUnit: Double,
    val markupPercentUsed: Double,
    val seqInProduct: Int,
    val stockBefore: Int,
    val stockAfter: Int
)