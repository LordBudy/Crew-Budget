package com.ucepro.inventorycontrol.core.data.db.interfaces

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.ucepro.inventorycontrol.core.data.db.model.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Query("SELECT * FROM products WHERE isArchived = 0 ORDER BY createdAt ASC")
    fun observeActive(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isArchived = 1 ORDER BY createdAt DESC")
    fun observeArchived(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ProductEntity?>

    @Query("SELECT * FROM products ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE isArchived = 0 ORDER BY createdAt ASC")
    suspend fun getActiveOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE isArchived = 1 ORDER BY createdAt DESC")
    suspend fun getArchivedOnce(): List<ProductEntity>

    @Insert
    suspend fun insert(product: ProductEntity): Long


    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Update
    suspend fun update(product: ProductEntity)
}
