package com.ucepro.inventorycontrol.core.data.db.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val purchasePrice: Double,
    val defaultMarkupPercent: Double,
    val purchasedQtyTotal: Int,
    val stockQty: Int,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val excludeFromInvested: Boolean = false
)