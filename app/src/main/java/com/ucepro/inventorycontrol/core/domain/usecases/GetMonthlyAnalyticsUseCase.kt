package com.ucepro.inventorycontrol.core.domain.usecases

import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.mapper.toMonthAnalytics
import com.ucepro.inventorycontrol.core.domain.models.MonthAnalytics

class GetMonthlyAnalyticsUseCase(
    private val repo: InventoryRepository
) {
    suspend operator fun invoke(from: Long, to: Long): List<MonthAnalytics> {
        return repo.monthlySalesAggOnce(from, to)
            .map { it.toMonthAnalytics() }
    }
}
