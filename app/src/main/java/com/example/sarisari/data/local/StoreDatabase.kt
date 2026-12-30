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
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity

@Database(
    entities = [
        ProductEntity::class,
        DebtorEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        UtangPaymentEntity::class,
        RestockLogEntity::class
    ],
    version = 9,
    exportSchema = false
)
@TypeConverters(StoreConverters::class)
abstract class StoreDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun debtorDao(): DebtorDao
    abstract fun saleDao(): SaleDao
    abstract fun restockDao(): RestockDao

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

        fun getInstance(context: Context): StoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StoreDatabase::class.java,
                    "sarisari_store.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
