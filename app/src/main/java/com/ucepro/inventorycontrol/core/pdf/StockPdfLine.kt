package com.ucepro.inventorycontrol.core.pdf

// ✅ Одна модель для "Склад сейчас" и "Архив".
// В обычном складе заполняем только name/qty.
// В архиве дополнительно можем показать наценку/цену/продано.vcvc
data class StockPdfLine(
    val name: String,
    val qty: Int,
    val markupPercent: Double? = null,
    val salePrice: Double? = null,
    val soldQty: Int? = null
)
