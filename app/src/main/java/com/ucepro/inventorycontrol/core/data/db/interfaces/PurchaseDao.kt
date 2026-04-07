package com.ucepro.inventorycontrol.core.data.db.interfaces

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.ucepro.inventorycontrol.core.data.db.model.PurchaseEntity

@Dao
interface PurchaseDao {

    @Insert
    suspend fun insert(p: PurchaseEntity): Long

    // Сумма всех закупок (расходов) с учетом excludeFromInvested:
    @Query("""
        SELECT COALESCE(SUM(p.qtyDelta * p.unitCost), 0)
        FROM purchases p
        JOIN products pr ON pr.id = p.productId
        WHERE pr.excludeFromInvested = 0
    """)
    suspend fun totalPurchasesCostOnce(): Double

    @Query("""
        SELECT productId, SUM(qtyDelta) as totalQty
        FROM purchases
        WHERE createdAt <= :upToTimestamp
        GROUP BY productId
    """)
    suspend fun getAggregatedPurchasesUpTo(upToTimestamp: Long): List<ProductQtyAgg>

}

data class ProductQtyAgg(
    val productId: Long,
    val totalQty: Int
)