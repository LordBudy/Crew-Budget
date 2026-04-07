package com.ucepro.inventorycontrol.core.domain.usecases

import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.models.HistoricalMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class GetHistoricalMetricsUseCase(
    private val repo: InventoryRepository,
) {

    enum class ProfitMode {
        CUMULATIVE,   // накопительно на дату
        PERIOD_DELTA  // прибыль за период
    }

    suspend operator fun invoke(
        timestamps: List<Long>,
        profitMode: ProfitMode = ProfitMode.CUMULATIVE
    ): List<HistoricalMetrics> = withContext(Dispatchers.IO) {
        if (timestamps.isEmpty()) return@withContext emptyList()

        val sorted         = timestamps.sorted()
        val allProducts    = repo.getAllProductsOnce()
        val allocatedTotal = repo.allocatedTotalOnce()

        val snapshots: List<HistoricalMetrics> = coroutineScope {
            sorted.map { timestamp ->
                async {
                    val purchasesAgg = repo.getAggregatedPurchasesUpTo(timestamp)
                        .associate { it.productId to it.totalQty }
                    val salesAgg = repo.getAggregatedSalesUpTo(timestamp)
                        .associate { it.productId to it.totalQty }

                    // materialValue = стоимость остатка на дату
                    var totalMaterialValue = 0.0
                    for (product in allProducts) {
                        if (product.excludeFromInvested) continue
                        val stockAtTime = (purchasesAgg[product.id] ?: 0) - (salesAgg[product.id] ?: 0)
                        if (stockAtTime > 0) totalMaterialValue += stockAtTime * product.purchasePrice
                    }

                    val salesTotals     = repo.getSalesTotalsUpTo(timestamp)
                    val profitRaw       = salesTotals.revenue - salesTotals.cogs
                    val unaccountedCogs = repo.getUnaccountedCogsUpTo(timestamp)
                    val profitAdjusted  = profitRaw + unaccountedCogs

                    // ← зарплата накопительно на эту дату
                    val salaryUpTo      = repo.salaryPaidUpTo(timestamp)

                    // developmentProgress = валовый оборот на дату (с учётом выплат З/П)
                    val developmentProgress = allocatedTotal + profitAdjusted - salaryUpTo

                    HistoricalMetrics(
                        profit              = profitAdjusted,
                        materialValue       = totalMaterialValue,
                        developmentProgress = developmentProgress,
                    )
                }
            }.awaitAll()
        }

        if (profitMode == ProfitMode.CUMULATIVE) {
            snapshots
        } else {
            // прибыль за период = curAdjusted - prevAdjusted
            val out = ArrayList<HistoricalMetrics>(snapshots.size)
            for (i in snapshots.indices) {
                val cur        = snapshots[i]
                val prevProfit = if (i == 0) 0.0 else snapshots[i - 1].profit
                out.add(
                    HistoricalMetrics(
                        profit              = cur.profit - prevProfit,
                        materialValue       = cur.materialValue,
                        developmentProgress = cur.developmentProgress,
                    )
                )
            }
            out
        }
    }
}
