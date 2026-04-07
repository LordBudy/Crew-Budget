package com.ucepro.inventorycontrol.core.data.db.interfaces

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ucepro.inventorycontrol.core.data.db.model.FinanceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    @Query("SELECT * FROM finance WHERE id = 1 LIMIT 1")
    fun observe(): Flow<FinanceEntity?>

    @Query("SELECT * FROM finance WHERE id = 1 LIMIT 1")
    suspend fun getOnce(): FinanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FinanceEntity)
}