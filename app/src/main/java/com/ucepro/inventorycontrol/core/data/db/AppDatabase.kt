package com.ucepro.inventorycontrol.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ucepro.inventorycontrol.core.data.db.interfaces.FinanceDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.ProductDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.PurchaseDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.SalaryDao
import com.ucepro.inventorycontrol.core.data.db.interfaces.SalesDao
import com.ucepro.inventorycontrol.core.data.db.model.FinanceEntity
import com.ucepro.inventorycontrol.core.data.db.model.ProductEntity
import com.ucepro.inventorycontrol.core.data.db.model.PurchaseEntity
import com.ucepro.inventorycontrol.core.data.db.model.SalaryEntity
import com.ucepro.inventorycontrol.core.data.db.model.SaleEntity


@Database(
    entities = [
        ProductEntity::class,
        SaleEntity::class,
        FinanceEntity::class,
        PurchaseEntity::class,
        SalaryEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun salesDao(): SalesDao
    abstract fun financeDao(): FinanceDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun salaryDao(): SalaryDao

}
