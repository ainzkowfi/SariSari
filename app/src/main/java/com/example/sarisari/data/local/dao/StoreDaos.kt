package com.example.sarisari.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.sarisari.data.local.dto.DailyChartPoint
import com.example.sarisari.data.local.dto.SalesSummary
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.StockingListEntity
import com.example.sarisari.data.local.entity.StockingListItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllSnapshot(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE isFavorite = 1 ORDER BY name ASC")
    fun observeFavorites(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE stockQty <= reorderThreshold ORDER BY stockQty ASC, name ASC")
    fun observeLowStock(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(products: List<ProductEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("UPDATE products SET stockQty = stockQty + :delta WHERE id = :productId")
    suspend fun adjustStock(productId: Long, delta: Int)

    @Query("UPDATE products SET stockQty = :newQty WHERE id = :productId")
    suspend fun setStock(productId: Long, newQty: Int)

    @Query("UPDATE products SET isFavorite = :isFavorite WHERE id = :productId")
    suspend fun setFavorite(productId: Long, isFavorite: Boolean)

    @Query("UPDATE products SET isFavorite = 1 WHERE barcode IS NULL")
    suspend fun enableFavoriteForNoSkuProducts()

    @Query("SELECT COUNT(*) FROM sale_items WHERE productId = :productId")
    suspend fun countSaleItems(productId: Long): Int

    @Query("SELECT COUNT(*) FROM restock_logs WHERE productId = :productId")
    suspend fun countRestockLogs(productId: Long): Int

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface DebtorDao {
    @Query("SELECT * FROM debtors ORDER BY updatedAt DESC, name ASC")
    fun observeAll(): Flow<List<DebtorEntity>>

    @Query("SELECT * FROM debtors ORDER BY name ASC")
    suspend fun getAllSnapshot(): List<DebtorEntity>

    @Query("SELECT * FROM debtors WHERE normalizedName = :normalized LIMIT 1")
    suspend fun findByNormalizedName(normalized: String): DebtorEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(debtor: DebtorEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(debtors: List<DebtorEntity>)

    @Query("UPDATE debtors SET updatedAt = :timestamp WHERE id = :debtorId")
    suspend fun touchUpdatedAt(debtorId: Long, timestamp: Long)

    @Query("SELECT * FROM utang_payments ORDER BY timestamp DESC")
    fun observeAllPayments(): Flow<List<UtangPaymentEntity>>

    @Query("SELECT * FROM utang_payments ORDER BY timestamp DESC")
    suspend fun getAllPaymentsSnapshot(): List<UtangPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: UtangPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPayments(payments: List<UtangPaymentEntity>)

    @Query("DELETE FROM utang_payments")
    suspend fun deleteAllPayments()

    @Query("DELETE FROM debtors")
    suspend fun deleteAllDebtors()
}

@Dao
interface SaleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(sales: List<SaleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Query("UPDATE products SET stockQty = stockQty - :qty WHERE id = :productId AND stockQty >= :qty")
    suspend fun deductStockIfAvailable(productId: Long, qty: Int): Int

    @Transaction
    suspend fun recordSale(sale: SaleEntity, items: List<SaleItemEntity>): Long {
        val saleId = insertSale(sale)
        val linkedItems = items.map { it.copy(saleId = saleId) }
        insertSaleItems(linkedItems)
        linkedItems.forEach { item ->
            val updated = deductStockIfAvailable(item.productId, item.qty)
            if (updated == 0) {
                throw IllegalStateException("Not enough stock for ${item.productNameSnapshot}")
            }
        }
        return saleId
    }

    @Query("SELECT * FROM sales ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentSales(limit: Int = 50): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    fun observeAllSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE paymentType = 'UTANG' ORDER BY timestamp DESC")
    fun observeAllUtangSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    suspend fun getAllSalesSnapshot(): List<SaleEntity>

    @Query("SELECT * FROM sale_items")
    fun observeAllSaleItems(): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items")
    suspend fun getAllSaleItemsSnapshot(): List<SaleItemEntity>

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getItemsForSale(saleId: Long): List<SaleItemEntity>

    @Query("""
        SELECT COALESCE(SUM(totalAmountCents), 0) AS totalSalesCents,
               COALESCE(SUM(totalProfitCents), 0) AS totalProfitCents,
               COUNT(*) AS transactionCount
        FROM sales
        WHERE timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeSummary(startMillis: Long, endMillis: Long): Flow<SalesSummary>

    @Query("""
        SELECT COALESCE(SUM(totalAmountCents), 0)
        FROM sales
        WHERE paymentType = 'CASH' AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeCashSales(startMillis: Long, endMillis: Long): Flow<Long>

    @Query("""
        SELECT COALESCE(SUM(totalAmountCents), 0)
        FROM sales
        WHERE paymentType = 'GCASH' AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeGcashSales(startMillis: Long, endMillis: Long): Flow<Long>

    @Query("""
        SELECT COALESCE(SUM(totalAmountCents), 0)
        FROM sales
        WHERE paymentType = 'UTANG' AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeUtangSales(startMillis: Long, endMillis: Long): Flow<Long>

    @Query("""
        SELECT strftime('%Y-%m-%d', timestamp / 1000, 'unixepoch', 'localtime') AS day,
               SUM(totalAmountCents) AS totalSalesCents,
               SUM(totalProfitCents) AS totalProfitCents
        FROM sales
        WHERE timestamp BETWEEN :startMillis AND :endMillis
        GROUP BY day
        ORDER BY day ASC
    """)
    fun observeDailyChart(startMillis: Long, endMillis: Long): Flow<List<DailyChartPoint>>

    @Query("DELETE FROM sale_items")
    suspend fun deleteAllSaleItems()

    @Query("DELETE FROM sales")
    suspend fun deleteAllSales()
}

@Dao
interface RestockDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: RestockLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<RestockLogEntity>)

    @Query("UPDATE products SET stockQty = stockQty + :qty, costPriceCents = :newUnitCost WHERE id = :productId")
    suspend fun increaseStockAndCost(productId: Long, qty: Int, newUnitCost: Long)

    @Transaction
    suspend fun recordRestock(log: RestockLogEntity) {
        insertLog(log)
        val unitCost = if (log.qtyAdded > 0) log.totalCostCents / log.qtyAdded else 0L
        if (unitCost > 0L) {
            increaseStockAndCost(log.productId, log.qtyAdded, unitCost)
        } else {
            increaseStockOnly(log.productId, log.qtyAdded)
        }
    }

    @Query("UPDATE products SET stockQty = stockQty + :qty WHERE id = :productId")
    suspend fun increaseStockOnly(productId: Long, qty: Int)

    @Query("SELECT * FROM restock_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 50): Flow<List<RestockLogEntity>>

    @Query("SELECT * FROM restock_logs ORDER BY timestamp DESC")
    suspend fun getAllSnapshot(): List<RestockLogEntity>

    @Query("""
        SELECT COALESCE(SUM(totalCostCents), 0)
        FROM restock_logs
        WHERE timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeTotalRestockCost(startMillis: Long, endMillis: Long): Flow<Long>

    @Query("DELETE FROM restock_logs")
    suspend fun deleteAll()
}

data class StockingCommitSummary(
    val restockedCount: Int,
    val clearedPersonalCount: Int,
    val customStoreItems: List<StockingListItemEntity>,
    val completedListId: Long? = null
)

@Dao
interface StockingListDao {
    @Query(
        """
        SELECT * FROM stocking_lists
        ORDER BY isCompleted ASC, COALESCE(completedAt, updatedAt) DESC, id DESC
        """
    )
    fun observeAllLists(): Flow<List<StockingListEntity>>

    @Query("SELECT * FROM stocking_lists ORDER BY id DESC")
    suspend fun getAllListsSnapshot(): List<StockingListEntity>

    @Query("SELECT * FROM stocking_lists WHERE id = :id LIMIT 1")
    suspend fun getListById(id: Long): StockingListEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: StockingListEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllLists(lists: List<StockingListEntity>)

    @Update
    suspend fun updateList(list: StockingListEntity)

    @Query("UPDATE stocking_lists SET updatedAt = :updatedAt WHERE id = :listId")
    suspend fun touchListUpdatedAt(listId: Long, updatedAt: Long)

    @Query("DELETE FROM stocking_lists WHERE id = :id")
    suspend fun deleteListById(id: Long)

    @Query("DELETE FROM stocking_lists")
    suspend fun deleteAllLists()

    @Query("SELECT * FROM stocking_list_items WHERE isPersonal = 0 ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<StockingListItemEntity>>

    @Query("SELECT * FROM stocking_list_items ORDER BY createdAt DESC, id DESC")
    suspend fun getAllSnapshot(): List<StockingListItemEntity>

    @Query("SELECT * FROM stocking_list_items WHERE listId = :listId AND isPersonal = 0 ORDER BY createdAt DESC, id DESC")
    suspend fun getItemsForList(listId: Long): List<StockingListItemEntity>

    @Query("SELECT * FROM stocking_list_items WHERE listId = :listId AND productId = :productId AND isPersonal = 0 AND isChecked = 0 LIMIT 1")
    suspend fun findUncheckedByProductInList(listId: Long, productId: Long): StockingListItemEntity?

    @Query("SELECT * FROM stocking_list_items WHERE listId = :listId AND isChecked = 1 AND isPersonal = 0 ORDER BY createdAt DESC, id DESC")
    suspend fun getCheckedItemsInList(listId: Long): List<StockingListItemEntity>

    @Query("SELECT COUNT(*) FROM stocking_list_items WHERE listId = :listId AND isChecked = 0 AND isPersonal = 0")
    suspend fun countUncheckedInList(listId: Long): Int

    @Query("SELECT COUNT(*) FROM stocking_list_items WHERE listId = :listId")
    suspend fun countAllItemsInList(listId: Long): Int

    @Query("DELETE FROM stocking_lists WHERE id NOT IN (SELECT DISTINCT listId FROM stocking_list_items)")
    suspend fun deleteEmptyLists()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: StockingListItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StockingListItemEntity>)

    @Update
    suspend fun update(item: StockingListItemEntity)

    @Delete
    suspend fun delete(item: StockingListItemEntity)

    @Query("DELETE FROM stocking_list_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM stocking_list_items")
    suspend fun deleteAll()

    @Query("UPDATE products SET stockQty = stockQty + :qty, costPriceCents = :newUnitCost WHERE id = :productId")
    suspend fun increaseProductStockAndCost(productId: Long, qty: Int, newUnitCost: Long)

    @Query("UPDATE products SET stockQty = stockQty + :qty WHERE id = :productId")
    suspend fun increaseProductStockOnly(productId: Long, qty: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRestockLog(log: RestockLogEntity)

    @Transaction
    suspend fun commitCheckedStockingItems(
        listId: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): StockingCommitSummary {
        val list = getListById(listId) ?: return StockingCommitSummary(
            restockedCount = 0,
            clearedPersonalCount = 0,
            customStoreItems = emptyList(),
            completedListId = null
        )
        val checked = getCheckedItemsInList(listId)
        if (checked.isEmpty()) {
            return StockingCommitSummary(
                restockedCount = 0,
                clearedPersonalCount = 0,
                customStoreItems = emptyList(),
                completedListId = null
            )
        }

        var restockedCount = 0
        var clearedPersonalCount = 0
        val customStoreItems = mutableListOf<StockingListItemEntity>()

        checked.forEach { item ->
            when {
                item.isPersonal -> clearedPersonalCount++
                item.productId != null -> {
                    val qty = item.plannedQty.coerceAtLeast(0)
                    if (qty > 0) {
                        if (item.unitCostCents > 0L) {
                            increaseProductStockAndCost(item.productId, qty, item.unitCostCents)
                        } else {
                            increaseProductStockOnly(item.productId, qty)
                        }
                        insertRestockLog(
                            RestockLogEntity(
                                productId = item.productId,
                                qtyAdded = qty,
                                totalCostCents = item.unitCostCents * qty,
                                supplierNote = "Stocking List",
                                timestamp = nowMillis
                            )
                        )
                        restockedCount++
                    }
                }
                else -> customStoreItems += item
            }
        }

        val remainingUnchecked = countUncheckedInList(listId)
        val completedListId = if (remainingUnchecked == 0) {
            updateList(
                list.copy(
                    updatedAt = nowMillis,
                    completedAt = nowMillis,
                    isCompleted = true
                )
            )
            list.id
        } else {
            val archivedId = insertList(
                StockingListEntity(
                    createdAt = nowMillis,
                    updatedAt = nowMillis,
                    completedAt = nowMillis,
                    isCompleted = true
                )
            )
            checked.forEach { item ->
                update(item.copy(listId = archivedId))
            }
            touchListUpdatedAt(listId, nowMillis)
            archivedId
        }

        return StockingCommitSummary(
            restockedCount = restockedCount,
            clearedPersonalCount = clearedPersonalCount,
            customStoreItems = customStoreItems,
            completedListId = completedListId
        )
    }
}
