package com.ucepro.inventorycontrol.core.domain.usecases

import android.content.Context
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState
import com.ucepro.inventorycontrol.core.pdf.FullReportPdf
import com.ucepro.inventorycontrol.core.pdf.StockPdfLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class GenerateStockPdfUseCase(
    private val repo: InventoryRepository,
    private val pdf: FullReportPdf
) {
    suspend operator fun invoke(context: Context): File = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()

        val stockLines = repo.activeProductsOnce()
            .filter { it.stockQty > 0 }
            .sortedBy { it.name.lowercase() }
            .map { StockPdfLine(name = it.name, qty = it.stockQty) }

        // ✅ КРИТИЧНО: sales = emptyList + includeSales = false
        pdf.generate(
            context = context,
            title = "Склад сейчас",
            periodTitle = "Текущее состояние склада",
            from = now,
            to = now,
            finance = ReportUiState(), // не используется
            stock = stockLines,
            sales = emptyList(),
            includeFinance = false,
            includeStock = true,
            includeSales = false
        )
    }
}
