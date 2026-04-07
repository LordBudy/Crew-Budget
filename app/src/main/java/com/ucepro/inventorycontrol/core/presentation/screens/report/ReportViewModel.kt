package com.ucepro.inventorycontrol.core.presentation.screens.report

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.inventorycontrol.core.data.db.model.SalaryPdfLine
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState
import com.ucepro.inventorycontrol.core.domain.usecases.ComputeReportStateUseCase
import com.ucepro.inventorycontrol.core.domain.usecases.GenerateArchivePdfUseCase
import com.ucepro.inventorycontrol.core.domain.usecases.GenerateSalesPdfUseCase
import com.ucepro.inventorycontrol.core.domain.usecases.GenerateStockPdfUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import kotlin.collections.map

class ReportViewModel(
    private val repo: InventoryRepository,
    private val computeReportState: ComputeReportStateUseCase,
    private val genStockPdf: GenerateStockPdfUseCase,
    private val genArchivePdf: GenerateArchivePdfUseCase,
    private val genSalesPdf: GenerateSalesPdfUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(ReportUiState())
    val state: StateFlow<ReportUiState> = _state

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    fun clearError() { _error.value = null }

    fun refresh() {
        viewModelScope.launch { _state.value = computeReportState() }
    }

    suspend fun computeNow(): ReportUiState = computeReportState()

    fun setAllocatedTotal(newTotal: Double) {
        viewModelScope.launch {
            val r = repo.setAllocatedTotal(newTotal)
            _error.value = r.exceptionOrNull()?.message
            if (r.isSuccess) _state.value = computeReportState()
        }
    }

    suspend fun buildStockPdf(context: Context): File = genStockPdf(context)
    suspend fun buildArchivedStockPdf(context: Context): File = genArchivePdf(context)

    suspend fun buildSalesPdf(
        context: Context,
        from: Long,
        to: Long,
        periodTitle: String
    ): File = genSalesPdf(context, from, to, periodTitle)

    suspend fun getSalaryLines(): List<SalaryPdfLine> =
        repo.salaryPaymentsOnce().map { entity ->
            SalaryPdfLine(
                paidAt = entity.createdAt,   // в SalaryEntity это createdAt
                amount = entity.amount,
                note   = entity.comment      // в SalaryEntity это comment
            )
        }
}
