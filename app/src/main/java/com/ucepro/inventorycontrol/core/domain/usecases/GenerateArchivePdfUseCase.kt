package com.ucepro.inventorycontrol.core.domain.usecases

import android.content.Context
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState
import com.ucepro.inventorycontrol.core.pdf.FullReportPdf
import com.ucepro.inventorycontrol.core.pdf.StockPdfLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class GenerateArchivePdfUseCase(
    private val repo: InventoryRepository,
    private val pdf: FullReportPdf
) {
    suspend operator fun invoke(context: Context): File = withContext(Dispatchers.IO) {

        val archived = repo.archivedProductsOnce()
            .sortedBy { it.name.lowercase() }

        val ids = archived.map { it.id }
        val soldMap = repo.soldAggForProducts(ids)
            .associate { it.productId to it.soldQty }

        val lines = archived.map { p ->
            val salePrice = p.purchasePrice * (1.0 + p.defaultMarkupPercent / 100.0)
            StockPdfLine(
                name = p.name,
                qty = p.stockQty, // как есть
                markupPercent = p.defaultMarkupPercent,
                salePrice = salePrice,
                soldQty = soldMap[p.id] ?: 0
            )
        }

        val totalSold = lines.sumOf { it.soldQty ?: 0 }

        pdf.generate(
            context = context,
            title = "Архив",
            periodTitle = "Кол-во проданного: $totalSold",
            from = 0L,
            to = 0L,
            finance = ReportUiState(),
            stock = lines,
            sales = emptyList(),
            includeFinance = false,
            includeStock = true,
            includeSales = false
        )
    }
}
