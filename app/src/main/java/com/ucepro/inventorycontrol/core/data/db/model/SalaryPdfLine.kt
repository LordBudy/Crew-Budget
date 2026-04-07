package com.ucepro.inventorycontrol.core.data.db.model

data class SalaryPdfLine(
    val paidAt: Long,
    val amount: Double,
    val note: String = ""
)
