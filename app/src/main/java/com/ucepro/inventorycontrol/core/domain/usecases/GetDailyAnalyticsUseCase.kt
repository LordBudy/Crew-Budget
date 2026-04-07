package com.ucepro.inventorycontrol.core.domain.usecases

import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.models.DailyAnalytics

class GetDailyAnalyticsUseCase(private val repo: InventoryRepository) {

    suspend operator fun invoke(from: Long, to: Long): List<DailyAnalytics> {
        return repo.dailySalesAggOnce(from, to).map { agg ->
            // прибыль дня = (revenue - cogs) + неучтёнка
            DailyAnalytics(
                dayOfMonth = agg.dayOfMonth,
                profit = (agg.revenue - agg.cogs) + agg.unaccountedCogs
            )
        }
    }
}
