package com.ucepro.inventorycontrol.core.data.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE products ADD COLUMN excludeFromInvested INTEGER NOT NULL DEFAULT 0")
    }
}
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS finance (
                id INTEGER NOT NULL PRIMARY KEY,
                allocatedTotal REAL NOT NULL
            )
        """.trimIndent())
        db.execSQL("INSERT OR IGNORE INTO finance (id, allocatedTotal) VALUES (1, 110000.0)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS purchases (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                productId INTEGER NOT NULL,
                qtyDelta INTEGER NOT NULL,
                unitCost REAL NOT NULL,
                createdAt INTEGER NOT NULL,
                FOREIGN KEY(productId) REFERENCES products(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS index_purchases_productId ON purchases(productId)")

        // ✅ Базовая закупка для существующих товаров: purchasedQtyTotal * purchasePrice
        db.execSQL("""
            INSERT INTO purchases (productId, qtyDelta, unitCost, createdAt)
            SELECT id, purchasedQtyTotal, purchasePrice, strftime('%s','now') * 1000
            FROM products
            WHERE purchasedQtyTotal != 0
        """.trimIndent())
    }
}
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sales ADD COLUMN stockBefore INTEGER NOT NULL DEFAULT -1")
        db.execSQL("ALTER TABLE sales ADD COLUMN stockAfter INTEGER NOT NULL DEFAULT -1")
    }
}
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sales ADD COLUMN seqInProduct INTEGER NOT NULL DEFAULT 0")
    }
}
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS salary_payments (
                id        INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                amount    REAL NOT NULL,
                comment   TEXT NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}