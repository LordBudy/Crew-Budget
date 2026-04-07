package com.ucepro.inventorycontrol.core.presentation.screens.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.inventorycontrol.core.data.db.interfaces.SalaryDao
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState
import com.ucepro.inventorycontrol.core.domain.usecases.ComputeReportStateUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TitleViewModel(
    private val repo: InventoryRepository,
    private val computeReport: ComputeReportStateUseCase,
    private val salaryDao: SalaryDao,    // ← новый параметр
) : ViewModel() {

    private val _state = MutableStateFlow(TitleUiState())
    val state: StateFlow<TitleUiState> = _state.asStateFlow()

    init {
        refresh()
        startAutoRefresh()
    }

    private fun startAutoRefresh() {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                refresh()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)

            val totalActive    = repo.activeProductsCountOnce()
            val lowStockItems  = repo.lowStockItemsOnce(threshold = 3).map { it.name }
            val today          = repo.todaySalesAggOnce()
            val todayProfit    = (today.revenue - today.cogs) + today.unaccountedCogs
            val report         = computeReport()
            val totalSalary    = salaryDao.totalPaidOnce()
            val todayPositions = repo.todayDistinctProductsSoldOnce()

            _state.value = TitleUiState(
                totalActiveProducts = totalActive,
                lowStockItems       = lowStockItems,
                todaySoldQty        = today.soldQty,
                todaySoldPositions = todayPositions,
                todayRevenue        = today.revenue,
                todayProfit         = todayProfit,
                report              = report,
                totalSalaryPaid     = totalSalary,
                isLoading           = false,
            )
        }
    }
}