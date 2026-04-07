package com.ucepro.inventorycontrol.core.domain.usecases

import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState

class ComputeReportStateUseCase(
    private val repo: InventoryRepository
) {
    suspend operator fun invoke(): ReportUiState {
        val (products, totals) = repo.totalReportOnce()

        val allocatedTotal = repo.allocatedTotalOnce()
        val totalPurchases = repo.totalPurchasesOnce()
        val totalSalary     = repo.totalSalaryPaidOnce()

        val counted = products.filter { !it.excludeFromInvested }
        val materialNow = counted.sumOf { it.stockQty * it.purchasePrice }

        val revenue = totals.revenue
        val profit = totals.revenue - totals.cogs

        // зарплата вычитается из кассы
        val cashBalance = allocatedTotal + revenue - totalPurchases - totalSalary

        val debt        = if (cashBalance < 0) -cashBalance else 0.0
        val cashOnHand  = if (cashBalance < 0) 0.0 else cashBalance

        val capitalTotal = allocatedTotal + profit
        val capitalFreeAfterStock = capitalTotal - materialNow

        val unaccountedStock = products
            .filter { it.excludeFromInvested }
            .sumOf { it.stockQty * it.purchasePrice }

        val unaccountedCogs = repo.unaccountedCogsOnce()
        val profitAdjusted = profit + unaccountedCogs

        // зарплата вычитается из капитала
        val capitalAdjusted  = allocatedTotal + profitAdjusted - totalSalary

        return ReportUiState(
            allocatedTotal = allocatedTotal,
            materialNow = materialNow,
            revenue = revenue,
            profit = profit,
            cashOnHand = cashOnHand,
            debt = debt,
            capitalTotal = capitalTotal,
            capitalFreeAfterStock = capitalFreeAfterStock,
            unaccountedStock = unaccountedStock,
            unaccountedCogs = unaccountedCogs,
            profitAdjusted = profitAdjusted,
            capitalAdjusted = capitalAdjusted,
            totalSalaryPaid       = totalSalary,
        )
    }
}
