package com.ucepro.inventorycontrol.core.data.db.model

data class ArchivePdfLine(
    val name: String,
    val stockQty: Int,
    val markupPercent: Double,
    val price: Double,
    val soldQty: Int
)