package com.ucepro.inventorycontrol.core.pdf

// ✅ строка для PDF-отчёта по архиву (без остатков, но с ценами/наценкой)
data class ArchivePdfLine(
    val name: String,
    val purchasePrice: Double,
    val markupPercent: Double,
    val salePrice: Double
)