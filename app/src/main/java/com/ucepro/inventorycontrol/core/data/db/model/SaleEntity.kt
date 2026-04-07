package com.ucepro.inventorycontrol.core.data.db.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity
    (tableName = "sales", foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId")]
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val qty: Int,
    val salePricePerUnit: Double,   // цена продажи за 1шт (уже с наценкой)
    val markupPercentUsed: Double,  // % использованный в операции
    val createdAt: Long = System.currentTimeMillis(),
    val seqInProduct: Int = 0,
    val stockBefore: Int = -1,
    val stockAfter: Int = -1
)
