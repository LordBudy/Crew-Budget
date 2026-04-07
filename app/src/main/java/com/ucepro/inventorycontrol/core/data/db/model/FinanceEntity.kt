package com.ucepro.inventorycontrol.core.data.db.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "finance")
data class FinanceEntity(
    @PrimaryKey val id: Int = 1,
    val allocatedTotal: Double = 110000.0
)