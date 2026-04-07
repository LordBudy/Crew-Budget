package com.ucepro.inventorycontrol.core.data.db.interfaces

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.ucepro.inventorycontrol.core.data.db.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SalesDao {

    @Query("SELECT COALESCE(MAX(createdAt), 0) FROM sales")
    fun observeSalesVersion(): Flow<Long>

    @Query("SELECT * FROM sales WHERE productId = :productId ORDER BY createdAt DESC")
    fun observeSales(productId: Long): Flow<List<SaleEntity>>

    @Query(
        """
        SELECT 
          COALESCE(SUM(qty),0) AS soldQty,
          COALESCE(SUM(qty * salePricePerUnit),0) AS revenue
        FROM sales
        WHERE productId = :productId
        """
    )
    fun observeAgg(productId: Long): Flow<ProductSalesAgg>

    @Query(
        """
        SELECT
          COALESCE(SUM(s.qty * s.salePricePerUnit), 0) AS revenue,
          COALESCE(SUM(s.qty * p.purchasePrice), 0) AS cogs,
          COALESCE(SUM(s.qty), 0) AS soldQty
        FROM sales s
        JOIN products p ON p.id = s.productId
        """
    )
    suspend fun totalAggOnce(): TotalSalesAgg
    @Query(
        """
    SELECT COUNT(DISTINCT productId) FROM sales 
    WHERE createdAt >= :from AND createdAt < :to
"""
    )
    suspend fun distinctProductsSoldOnce(from: Long, to: Long): Long
    @Query(
        """
        SELECT COALESCE(SUM(s.qty * p.purchasePrice), 0)
        FROM sales s
        JOIN products p ON p.id = s.productId
        WHERE p.excludeFromInvested = 1
        """
    )
    suspend fun unaccountedCogsOnce(): Double

    @Query("SELECT COALESCE(MAX(seqInProduct), 0) FROM sales WHERE productId = :productId")
    suspend fun maxSeqOnce(productId: Long): Int

    @Insert
    suspend fun insert(sale: SaleEntity): Long

    @Query("SELECT * FROM sales WHERE productId = :productId ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun getLastSaleOnce(productId: Long): SaleEntity?

    @Query("DELETE FROM sales WHERE id = :saleId")
    suspend fun deleteById(saleId: Long)

    @Query("SELECT COALESCE(SUM(qty),0) FROM sales WHERE productId = :productId")
    suspend fun soldQtyOnce(productId: Long): Int

    @Query(
        """
        SELECT
          s.productId AS productId,
          p.name AS productName,
          s.createdAt AS createdAt,
          s.qty AS qty,
          s.salePricePerUnit AS salePricePerUnit,
          s.markupPercentUsed AS markupPercentUsed,
          s.seqInProduct AS seqInProduct,
          s.stockBefore AS stockBefore,
          s.stockAfter AS stockAfter
        FROM sales s
        JOIN products p ON p.id = s.productId
        WHERE s.createdAt BETWEEN :from AND :to
        ORDER BY p.name COLLATE NOCASE, s.createdAt ASC, s.id ASC
        """
    )
    suspend fun pdfLinesOnce(from: Long, to: Long): List<SalePdfLine>

    @Query(
        """
        SELECT
          COALESCE(SUM(s.qty * s.salePricePerUnit), 0) AS revenue,
          COALESCE(SUM(s.qty * p.purchasePrice), 0) AS cogs,
          COALESCE(SUM(s.qty), 0) AS soldQty,
          COALESCE(SUM(
              CASE WHEN p.excludeFromInvested = 1 THEN s.qty * p.purchasePrice ELSE 0 END
          ), 0) AS unaccountedCogs
        FROM sales s
        JOIN products p ON p.id = s.productId
        WHERE s.createdAt BETWEEN :from AND :to
        """
    )
    suspend fun periodTotalsOnce(from: Long, to: Long): PeriodTotals

    @Query(
        """
        SELECT productId as productId, COALESCE(SUM(qty), 0) as soldQty
        FROM sales
        WHERE productId IN (:ids)
        GROUP BY productId
        """
    )
    suspend fun soldAggForProducts(ids: List<Long>): List<SoldAgg>

    /**
     * ✅ DAILY агрегация по дню месяца.
     *
     * - прибыль дня должна быть (revenue - cogs) + unaccountedCogs
     * - если в этот день НЕ было "неучтённых" продаж, сумма CASE даст 0 → ничего не прибавится.
     */
    @Query(
        """
    SELECT
      CAST(strftime('%d', datetime(s.createdAt / 1000, 'unixepoch', 'localtime')) AS INTEGER) AS dayOfMonth,
      COALESCE(SUM(s.qty * s.salePricePerUnit), 0) AS revenue,
      COALESCE(SUM(s.qty * p.purchasePrice), 0) AS cogs,
      COALESCE(SUM(
          CASE WHEN p.excludeFromInvested = 1 THEN s.qty * p.purchasePrice ELSE 0 END
      ), 0) AS unaccountedCogs,
      COALESCE(SUM(s.qty), 0) AS soldQty 
    FROM sales s
    JOIN products p ON p.id = s.productId
    WHERE s.createdAt BETWEEN :from AND :to
    GROUP BY dayOfMonth
    ORDER BY dayOfMonth ASC
    """
    )
    suspend fun dailyAggOnce(from: Long, to: Long): List<DailySalesAgg>


    @Query(
        """
        SELECT
          (strftime('%s',
            strftime('%Y-%m-01',
              datetime(s.createdAt / 1000, 'unixepoch', 'localtime')
            )
          ) * 1000) AS monthStartMs,

          COALESCE(SUM(s.qty * s.salePricePerUnit), 0) AS revenue,
          COALESCE(SUM(s.qty * p.purchasePrice), 0) AS cogs,
          COALESCE(SUM(s.qty), 0) AS soldQty,

          (
            COALESCE(SUM(s.qty * s.salePricePerUnit), 0)
            + (COALESCE(SUM(s.qty * s.salePricePerUnit), 0) - COALESCE(SUM(s.qty * p.purchasePrice), 0))
            + COALESCE(SUM(CASE WHEN p.excludeFromInvested = 1 THEN s.qty * p.purchasePrice ELSE 0 END), 0)
          ) AS progress

        FROM sales s
        JOIN products p ON p.id = s.productId
        WHERE s.createdAt BETWEEN :from AND :to
        GROUP BY monthStartMs
        ORDER BY monthStartMs ASC
        """
    )
    suspend fun monthlyAggOnce(from: Long, to: Long): List<MonthlySalesAgg>

    @Query(
        """
        SELECT
          CAST(strftime('%Y',
            datetime(s.createdAt / 1000, 'unixepoch', 'localtime')
          ) AS INTEGER) AS year,

          COALESCE(SUM(s.qty * s.salePricePerUnit), 0) AS revenue,
          COALESCE(SUM(s.qty * p.purchasePrice), 0) AS cogs,
          COALESCE(SUM(s.qty), 0) AS soldQty,

          (
            COALESCE(SUM(s.qty * s.salePricePerUnit), 0)
            + (COALESCE(SUM(s.qty * s.salePricePerUnit), 0) - COALESCE(SUM(s.qty * p.purchasePrice), 0))
            + COALESCE(SUM(CASE WHEN p.excludeFromInvested = 1 THEN s.qty * p.purchasePrice ELSE 0 END), 0)
          ) AS progress

        FROM sales s
        JOIN products p ON p.id = s.productId
        WHERE s.createdAt BETWEEN :from AND :to
        GROUP BY year
        ORDER BY year ASC
        """
    )
    suspend fun yearAggOnce(from: Long, to: Long): List<YearSalesAgg>

    @Query(
        """
        SELECT productId, SUM(qty) as totalQty
        FROM sales
        WHERE createdAt <= :upToTimestamp
        GROUP BY productId
        """
    )
    suspend fun getAggregatedSalesUpTo(upToTimestamp: Long): List<ProductQtyAgg>

    @Query(
        """
        SELECT
          COALESCE(SUM(s.qty * s.salePricePerUnit), 0) AS revenue,
          COALESCE(SUM(s.qty * p.purchasePrice), 0) AS cogs,
          COALESCE(SUM(s.qty), 0) AS soldQty
        FROM sales s
        JOIN products p ON p.id = s.productId
        WHERE s.createdAt <= :upToTimestamp
        """
    )
    suspend fun getSalesTotalsUpTo(upToTimestamp: Long): TotalSalesAgg

    @Query(
        """
        SELECT COALESCE(SUM(s.qty * p.purchasePrice), 0)
        FROM sales s
        JOIN products p ON p.id = s.productId
        WHERE p.excludeFromInvested = 1 AND s.createdAt <= :upToTimestamp
        """
    )
    suspend fun getUnaccountedCogsUpTo(upToTimestamp: Long): Double
}