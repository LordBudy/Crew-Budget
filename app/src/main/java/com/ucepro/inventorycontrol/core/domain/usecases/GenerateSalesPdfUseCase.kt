package com.ucepro.inventorycontrol.core.domain.usecases

import android.content.Context
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState
import com.ucepro.inventorycontrol.core.pdf.FullReportPdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class GenerateSalesPdfUseCase(
    private val repo: InventoryRepository,
    private val pdf: FullReportPdf
) {
    suspend operator fun invoke(
        context: Context,
        from: Long,
        to: Long,
        periodTitle: String
    ): File = withContext(Dispatchers.IO) {
        val salesLines = repo.pdfLinesOnce(from, to)

        pdf.generate(
            context = context,
            title = "Отчёт по продажам",
            periodTitle = periodTitle,
            from = from,
            to = to,
            finance = ReportUiState(), // не используется
            stock = emptyList(),
            sales = salesLines,
            includeFinance = false,
            includeStock = false,
            includeSales = true
        )
    }
}
