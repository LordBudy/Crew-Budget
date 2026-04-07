package com.ucepro.inventorycontrol.core.data.db.interfaces

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ucepro.inventorycontrol.core.data.db.model.SalaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SalaryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SalaryEntity): Long

    @Query("SELECT * FROM salary_payments ORDER BY createdAt  DESC")
    suspend fun allPaymentsOnce(): List<SalaryEntity>

    @Query("SELECT * FROM salary_payments ORDER BY createdAt   DESC")
    fun observeAll(): Flow<List<SalaryEntity>>

    @Query("SELECT * FROM salary_payments ORDER BY createdAt   DESC")
    suspend fun getAllOnce(): List<SalaryEntity>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM salary_payments")
    suspend fun totalPaidOnce(): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM salary_payments WHERE createdAt   <= :timestamp")
    suspend fun totalPaidUpTo(timestamp: Long): Double

    @Query("DELETE FROM salary_payments WHERE id = :id")
    suspend fun deleteById(id: Long)
}