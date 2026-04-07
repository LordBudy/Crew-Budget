package com.ucepro.inventorycontrol.core.data.repository

import com.ucepro.inventorycontrol.core.data.db.interfaces.DailySalesAgg
import com.ucepro.inventorycontrol.core.data.db.interfaces.FinanceDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.ProductDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.ProductQtyAgg
import com.ucepro.inventorycontrol.core.data.db.interfaces.PurchaseDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.SalaryDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.SalesDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.SoldAgg
import com.ucepro.inventorycontrol.core.data.db.model.FinanceEntity
import com.ucepro.inventorycontrol.core.data.db.model.MonthlySalesAgg
import com.ucepro.inventorycontrol.core.data.db.model.ProductEntity
import com.ucepro.inventorycontrol.core.data.db.model.PurchaseEntity
import com.ucepro.inventorycontrol.core.data.db.model.SalaryEntity
import com.ucepro.inventorycontrol.core.data.db.model.SaleEntity
import com.ucepro.inventorycontrol.core.data.db.model.TotalSalesAgg
import com.ucepro.inventorycontrol.core.data.db.model.YearSalesAgg
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs
import kotlinx.coroutines.flow.Flow

class InventoryRepository(
    private val productDao: ProductDao,
    private val salesDao: SalesDao,
    private val financeDao: FinanceDao,
    private val purchaseDao: PurchaseDao,
    private val cloudPrefs: CloudBackupPrefs,
    private val salaryDao: SalaryDao,
) {
    private suspend fun markDirty() {
        cloudPrefs.setDirty(true)
    }

    fun observeActiveProducts(): Flow<List<ProductEntity>> = productDao.observeActive()
    fun observeArchivedProducts(): Flow<List<ProductEntity>> = productDao.observeArchived()
    fun observeProduct(id: Long): Flow<ProductEntity?> = productDao.observeById(id)
    fun observeSales(productId: Long): Flow<List<SaleEntity>> = salesDao.observeSales(productId)
    fun observeSalesAgg(productId: Long) = salesDao.observeAgg(productId)

    suspend fun todayDistinctProductsSoldOnce(): Long {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        return salesDao.distinctProductsSoldOnce(start, start + 86_400_000L)
    }
    suspend fun activeProductsOnce(): List<ProductEntity> = productDao.getActiveOnce()
    suspend fun archivedProductsOnce(): List<ProductEntity> = productDao.getArchivedOnce()
    suspend fun getAllProductsOnce(): List<ProductEntity> = productDao.getAllOnce()

    suspend fun salaryPaymentsOnce(): List<SalaryEntity> = salaryDao.allPaymentsOnce()
    suspend fun soldAggForProducts(ids: List<Long>): List<SoldAgg> {
        if (ids.isEmpty()) return emptyList()
        return salesDao.soldAggForProducts(ids)
    }

    suspend fun monthlySalesAggOnce(from: Long, to: Long): List<MonthlySalesAgg> =
        salesDao.monthlyAggOnce(from, to)

    suspend fun yearSalesAggOnce(from: Long, to: Long): List<YearSalesAgg> =
        salesDao.yearAggOnce(from, to)

    suspend fun dailySalesAggOnce(from: Long, to: Long): List<DailySalesAgg> =
        salesDao.dailyAggOnce(from, to)

    suspend fun getAggregatedPurchasesUpTo(timestamp: Long): List<ProductQtyAgg> =
        purchaseDao.getAggregatedPurchasesUpTo(timestamp)

    suspend fun getAggregatedSalesUpTo(timestamp: Long): List<ProductQtyAgg> =
        salesDao.getAggregatedSalesUpTo(timestamp)

    suspend fun getSalesTotalsUpTo(timestamp: Long): TotalSalesAgg =
        salesDao.getSalesTotalsUpTo(timestamp)

    suspend fun getUnaccountedCogsUpTo(timestamp: Long): Double =
        salesDao.getUnaccountedCogsUpTo(timestamp)

    suspend fun allocatedTotalOnce(): Double =
        financeDao.getOnce()?.allocatedTotal ?: 110000.0

    suspend fun totalPurchasesOnce(): Double = purchaseDao.totalPurchasesCostOnce()
    suspend fun unaccountedCogsOnce(): Double = salesDao.unaccountedCogsOnce()
    suspend fun totalSalaryPaidOnce(): Double = salaryDao.totalPaidOnce()

    // выплаты З/П накопительно на дату (для аналитических срезов)
    suspend fun salaryPaidUpTo(timestamp: Long): Double = salaryDao.totalPaidUpTo(timestamp)

    suspend fun setAllocatedTotal(newTotal: Double): Result<Unit> {
        if (newTotal < 0.0) return Result.failure(IllegalArgumentException("Сумма должна быть >= 0"))
        val cur = financeDao.getOnce() ?: FinanceEntity(id = 1, allocatedTotal = 110000.0)
        financeDao.upsert(cur.copy(allocatedTotal = newTotal))
        markDirty()
        return Result.success(Unit)
    }

    suspend fun addProduct(
        name: String, qty: Int?, purchasePrice: Double?,
        markup: Double?, excludeFromInvested: Boolean
    ): Result<Long> {
        val n = name.trim()
        if (n.isEmpty()) return Result.failure(IllegalArgumentException("Введите название"))
        if (qty == null) return Result.failure(IllegalArgumentException("Введите количество"))
        if (qty < 0) return Result.failure(IllegalArgumentException("Количество не может быть меньше 0"))
        if (purchasePrice == null) return Result.failure(IllegalArgumentException("Введите цену"))
        if (purchasePrice <= 0.0) return Result.failure(IllegalArgumentException("Цена должна быть > 0"))
        if (markup == null) return Result.failure(IllegalArgumentException("Введите %"))
        if (markup < 0.0) return Result.failure(IllegalArgumentException("Наценка % должна быть >= 0"))

        val id = productDao.insert(
            ProductEntity(
                name = n, purchasePrice = purchasePrice,
                defaultMarkupPercent = markup, purchasedQtyTotal = qty,
                stockQty = qty, excludeFromInvested = excludeFromInvested,
            )
        )
        if (qty != 0) purchaseDao.insert(
            PurchaseEntity(
                productId = id,
                qtyDelta = qty,
                unitCost = purchasePrice
            )
        )
        markDirty()
        return Result.success(id)
    }

    suspend fun undoLastSale(productId: Long): Result<Unit> {
        val product = productDao.getAllOnce().firstOrNull { it.id == productId }
            ?: return Result.failure(IllegalArgumentException("Товар не найден"))
        val lastSale = salesDao.getLastSaleOnce(productId)
            ?: return Result.failure(IllegalArgumentException("Продаж для отката нет"))
        val restoredStock = if (lastSale.stockBefore >= 0) lastSale.stockBefore
        else product.stockQty + lastSale.qty
        productDao.update(product.copy(stockQty = restoredStock))
        salesDao.deleteById(lastSale.id)
        markDirty()
        return Result.success(Unit)
    }

    suspend fun deleteProduct(productId: Long): Result<Unit> {
        productDao.deleteById(productId)
        markDirty()
        return Result.success(Unit)
    }

    suspend fun updateProductFields(
        productId: Long, newName: String, newMarkup: Double, newPurchasedQty: Int
    ): Result<Unit> {
        val name = newName.trim()
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("Название не может быть пустым"))
        if (newMarkup < 0.0) return Result.failure(IllegalArgumentException("Наценка должна быть >= 0"))
        if (newPurchasedQty < 0) return Result.failure(IllegalArgumentException("Закуплено должно быть >= 0"))

        val product = productDao.getAllOnce().firstOrNull { it.id == productId }
            ?: return Result.failure(IllegalArgumentException("Товар не найден"))
        val sold = salesDao.soldQtyOnce(productId)
        if (newPurchasedQty < sold) return Result.failure(
            IllegalArgumentException("Нельзя указать закуплено меньше, чем уже продано ($sold шт).")
        )
        val delta = newPurchasedQty - product.purchasedQtyTotal
        if (delta != 0) purchaseDao.insert(
            PurchaseEntity(
                productId = productId,
                qtyDelta = delta,
                unitCost = product.purchasePrice
            )
        )
        productDao.update(
            product.copy(
                name = name, defaultMarkupPercent = newMarkup,
                purchasedQtyTotal = newPurchasedQty, stockQty = newPurchasedQty - sold
            )
        )
        markDirty()
        return Result.success(Unit)
    }

    suspend fun archive(product: ProductEntity) {
        productDao.update(product.copy(isArchived = true)); markDirty()
    }

    suspend fun unarchive(product: ProductEntity) {
        productDao.update(product.copy(isArchived = false)); markDirty()
    }

    suspend fun sellProduct(
        product: ProductEntity,
        qtyToSell: Int?,
        customMarkup: Double?
    ): Result<Unit> {
        if (qtyToSell == null || qtyToSell < 0)
            return Result.failure(IllegalArgumentException("Количество не может быть меньше 0"))
        if (qtyToSell == 0) return Result.success(Unit)
        if (qtyToSell > product.stockQty)
            return Result.failure(IllegalArgumentException("Недостаточно товара на складе"))
        val markup = customMarkup ?: product.defaultMarkupPercent
        if (markup < 0.0) return Result.failure(IllegalArgumentException("Наценка должна быть >= 0"))
        val salePrice = product.purchasePrice * (1.0 + markup / 100.0)
        val nextSeq = salesDao.maxSeqOnce(product.id) + 1
        salesDao.insert(
            SaleEntity(
                productId = product.id, qty = qtyToSell, salePricePerUnit = salePrice,
                markupPercentUsed = markup, createdAt = System.currentTimeMillis(),
                seqInProduct = nextSeq, stockBefore = product.stockQty,
                stockAfter = product.stockQty - qtyToSell,
            )
        )
        productDao.update(product.copy(stockQty = product.stockQty - qtyToSell))
        markDirty()
        return Result.success(Unit)
    }

    suspend fun totalReportOnce(): Pair<List<ProductEntity>, TotalSalesAgg> =
        productDao.getAllOnce() to salesDao.totalAggOnce()

    suspend fun pdfLinesOnce(from: Long, to: Long) = salesDao.pdfLinesOnce(from, to)

    suspend fun activeProductsCountOnce(): Int = productDao.getActiveOnce().size

    suspend fun todaySalesAggOnce(): DailySalesAgg {
        val now = System.currentTimeMillis()
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
        val todayDayOfMonth = cal.get(java.util.Calendar.DAY_OF_MONTH)
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        return salesDao.dailyAggOnce(start, start + 86_400_000L).firstOrNull()
            ?: DailySalesAgg(
                dayOfMonth = todayDayOfMonth,
                revenue = 0.0,
                cogs = 0.0,
                unaccountedCogs = 0.0
            )
    }

    suspend fun lowStockItemsOnce(threshold: Int = 3): List<ProductEntity> =
        productDao.getActiveOnce().filter { it.stockQty in 1..threshold }
}