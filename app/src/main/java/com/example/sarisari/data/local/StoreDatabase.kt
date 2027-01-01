package com.example.sarisari.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.sarisari.data.local.dao.DebtorDao
import com.example.sarisari.data.local.dao.ProductDao
import com.example.sarisari.data.local.dao.RestockDao
import com.example.sarisari.data.local.dao.SaleDao
import com.example.sarisari.data.local.dao.StockingListDao
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.StockingListEntity
import com.example.sarisari.data.local.entity.StockingListItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity

@Database(
    entities = [
        ProductEntity::class,
        DebtorEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        UtangPaymentEntity::class,
        RestockLogEntity::class,
        StockingListEntity::class,
        StockingListItemEntity::class
    ],
    version = 11,
    exportSchema = false
)
@TypeConverters(StoreConverters::class)
abstract class StoreDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun debtorDao(): DebtorDao
    abstract fun saleDao(): SaleDao
    abstract fun restockDao(): RestockDao
    abstract fun stockingListDao(): StockingListDao

    companion object {
        @Volatile
        private var INSTANCE: StoreDatabase? = null

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS products_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        barcode TEXT,
                        category TEXT NOT NULL,
                        unitType TEXT NOT NULL,
                        unitsPerPack INTEGER NOT NULL,
                        costPriceCents INTEGER NOT NULL,
                        sellingPriceCents INTEGER NOT NULL,
                        stockQty INTEGER NOT NULL,
                        reorderThreshold INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO products_new (
                        id, name, barcode, category, unitType, unitsPerPack,
                        costPriceCents, sellingPriceCents, stockQty, reorderThreshold, isFavorite
                    )
                    SELECT
                        id, name, barcode, category, unitType, unitsPerPack,
                        costPriceCents, sellingPriceCents, stockQty, reorderThreshold, isFavorite
                    FROM products
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE products")
                db.execSQL("ALTER TABLE products_new RENAME TO products")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_products_barcode ON products (barcode)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS products_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        barcode TEXT,
                        category TEXT NOT NULL,
                        unitsPerPack INTEGER NOT NULL,
                        costPriceCents INTEGER NOT NULL,
                        sellingPriceCents INTEGER NOT NULL,
                        stockQty INTEGER NOT NULL,
                        reorderThreshold INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO products_new (
                        id, name, barcode, category, unitsPerPack,
                        costPriceCents, sellingPriceCents, stockQty, reorderThreshold, isFavorite
                    )
                    SELECT
                        id, name, barcode, category, unitsPerPack,
                        costPriceCents, sellingPriceCents, stockQty, reorderThreshold, isFavorite
                    FROM products
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE products")
                db.execSQL("ALTER TABLE products_new RENAME TO products")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_products_barcode ON products (barcode)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS products_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        barcode TEXT,
                        unitsPerPack INTEGER NOT NULL,
                        costPriceCents INTEGER NOT NULL,
                        sellingPriceCents INTEGER NOT NULL,
                        stockQty INTEGER NOT NULL,
                        reorderThreshold INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO products_new (
                        id, name, barcode, unitsPerPack,
                        costPriceCents, sellingPriceCents, stockQty, reorderThreshold, isFavorite
                    )
                    SELECT
                        id, name, barcode, unitsPerPack,
                        costPriceCents, sellingPriceCents, stockQty, reorderThreshold, isFavorite
                    FROM products
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE products")
                db.execSQL("ALTER TABLE products_new RENAME TO products")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_products_barcode ON products (barcode)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN imagePath TEXT DEFAULT NULL")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS return_logs")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stocking_list_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        productId INTEGER,
                        name TEXT NOT NULL,
                        plannedQty INTEGER NOT NULL,
                        unitCostCents INTEGER NOT NULL,
                        isPersonal INTEGER NOT NULL,
                        isChecked INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stocking_list_items_productId ON stocking_list_items (productId)")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stocking_lists (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        completedAt INTEGER,
                        isCompleted INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                val hasExistingItems = db.query("SELECT COUNT(*) FROM stocking_list_items").use { cursor ->
                    cursor.moveToFirst() && cursor.getInt(0) > 0
                }
                if (hasExistingItems) {
                    val (minCreated, maxCreated) = db.query(
                        "SELECT MIN(createdAt), MAX(createdAt) FROM stocking_list_items"
                    ).use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getLong(0) to cursor.getLong(1)
                        } else {
                            val now = System.currentTimeMillis()
                            now to now
                        }
                    }
                    db.execSQL(
                        "INSERT INTO stocking_lists (id, createdAt, updatedAt, completedAt, isCompleted) VALUES (1, ?, ?, NULL, 0)",
                        arrayOf<Any?>(minCreated, maxCreated)
                    )
                }
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stocking_list_items_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        listId INTEGER NOT NULL,
                        productId INTEGER,
                        name TEXT NOT NULL,
                        plannedQty INTEGER NOT NULL,
                        unitCostCents INTEGER NOT NULL,
                        isPersonal INTEGER NOT NULL,
                        isChecked INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(listId) REFERENCES stocking_lists(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                if (hasExistingItems) {
                    db.execSQL(
                        """
                        INSERT INTO stocking_list_items_new (
                            id, listId, productId, name, plannedQty, unitCostCents, isPersonal, isChecked, createdAt
                        )
                        SELECT
                            id, 1, productId, name, plannedQty, unitCostCents, isPersonal, isChecked, createdAt
                        FROM stocking_list_items
                        """.trimIndent()
                    )
                }
                db.execSQL("DROP TABLE stocking_list_items")
                db.execSQL("ALTER TABLE stocking_list_items_new RENAME TO stocking_list_items")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stocking_list_items_listId ON stocking_list_items (listId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stocking_list_items_productId ON stocking_list_items (productId)")
            }
        }

        fun getInstance(context: Context): StoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StoreDatabase::class.java,
                    "sarisari_store.db"
                )
                    .addMigrations(
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
