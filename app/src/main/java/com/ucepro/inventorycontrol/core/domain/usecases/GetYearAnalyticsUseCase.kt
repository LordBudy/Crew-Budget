package com.ucepro.inventorycontrol.core.domain.usecases

import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.mapper.toYearAnalytics
import com.ucepro.inventorycontrol.core.domain.models.YearAnalytics

class GetYearAnalyticsUseCase(
    private val repo: InventoryRepository
) {
    suspend operator fun invoke(from: Long, to: Long): List<YearAnalytics> {
        return repo.yearSalesAggOnce(from, to).map { it.toYearAnalytics() }
    }
}
