package com.example.sarisari.data.repository

import androidx.room.withTransaction
import com.example.sarisari.data.backup.JsonBackupManager
import com.example.sarisari.data.backup.RestoreSummary
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.StoreDatabase
import com.example.sarisari.data.local.dao.StockingCommitSummary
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

data class CartLine(
    val product: ProductEntity,
    val qty: Int
) {
    val lineTotalCents: Long get() = product.sellingPriceCents * qty
    val lineProfitCents: Long get() = (product.sellingPriceCents - product.costPriceCents) * qty
}

sealed interface DeleteProductResult {
    data object Deleted : DeleteProductResult
    data class BlockedByHistory(val totalRecords: Int) : DeleteProductResult
}

class StoreRepository(private val db: StoreDatabase) {
    private val productDao = db.productDao()
    private val debtorDao = db.debtorDao()
    private val saleDao = db.saleDao()
    private val restockDao = db.restockDao()
    private val stockingListDao = db.stockingListDao()
    private val backupManager = JsonBackupManager(db)

    val allProducts: Flow<List<ProductEntity>> = productDao.observeAll()
    val favoriteProducts: Flow<List<ProductEntity>> = productDao.observeFavorites()
    val lowStockProducts: Flow<List<ProductEntity>> = productDao.observeLowStock()
    val allDebtors: Flow<List<DebtorEntity>> = debtorDao.observeAll()
    val allUtangSales: Flow<List<SaleEntity>> = saleDao.observeAllUtangSales()
    val allUtangPayments: Flow<List<UtangPaymentEntity>> = debtorDao.observeAllPayments()
    val recentSales: Flow<List<SaleEntity>> = saleDao.observeRecentSales(50)
    val allSales: Flow<List<SaleEntity>> = saleDao.observeAllSales()
    val allSaleItems: Flow<List<SaleItemEntity>> = saleDao.observeAllSaleItems()
    val recentRestocks: Flow<List<RestockLogEntity>> = restockDao.observeRecentLogs(50)
    val stockingLists: Flow<List<StockingListEntity>> = stockingListDao.observeAllLists()
    val stockingListItems: Flow<List<StockingListItemEntity>> = stockingListDao.observeAll()

    fun observeSummary(startMillis: Long, endMillis: Long): Flow<SalesSummary> =
        saleDao.observeSummary(startMillis, endMillis)

    fun observeCashSales(startMillis: Long, endMillis: Long): Flow<Long> =
        saleDao.observeCashSales(startMillis, endMillis)

    fun observeGcashSales(startMillis: Long, endMillis: Long): Flow<Long> =
        saleDao.observeGcashSales(startMillis, endMillis)

    fun observeUtangSales(startMillis: Long, endMillis: Long): Flow<Long> =
        saleDao.observeUtangSales(startMillis, endMillis)

    fun observeDailyChart(startMillis: Long, endMillis: Long): Flow<List<DailyChartPoint>> =
        saleDao.observeDailyChart(startMillis, endMillis)

    fun observeTotalRestockCost(startMillis: Long, endMillis: Long): Flow<Long> =
        restockDao.observeTotalRestockCost(startMillis, endMillis)

    suspend fun findByBarcode(barcode: String): ProductEntity? =
        productDao.findByBarcode(barcode)

    suspend fun addProduct(product: ProductEntity): Long =
        productDao.insert(product)

    suspend fun updateProduct(product: ProductEntity) =
        productDao.update(product)

    suspend fun setStockQty(productId: Long, newQty: Int) =
        productDao.setStock(productId, newQty.coerceAtLeast(0))

    suspend fun setFavorite(productId: Long, isFavorite: Boolean) =
        productDao.setFavorite(productId, isFavorite)

    suspend fun enableFavoriteForNoSkuProducts() =
        productDao.enableFavoriteForNoSkuProducts()

    suspend fun deleteProduct(product: ProductEntity): DeleteProductResult {
        val refs = productDao.countSaleItems(product.id) +
            productDao.countRestockLogs(product.id)
        return if (refs > 0) {
            DeleteProductResult.BlockedByHistory(refs)
        } else {
            productDao.delete(product)
            DeleteProductResult.Deleted
        }
    }

    suspend fun recordSale(
        cart: List<CartLine>,
        paymentType: PaymentType,
        debtorName: String? = null,
        amountTenderedCents: Long? = null
    ): Pair<SaleEntity, List<SaleItemEntity>> {
        val now = System.currentTimeMillis()
        val totalAmount = cart.sumOf { it.lineTotalCents }
        val totalProfit = cart.sumOf { it.lineProfitCents }

        // A sale is Utang if and only if the money given is strictly below the total amount.
        val isPaidInFullByTender = amountTenderedCents != null && amountTenderedCents >= totalAmount
        val isShortCash = paymentType == PaymentType.CASH && amountTenderedCents != null && amountTenderedCents < totalAmount
        val effectivePaymentType = when {
            paymentType == PaymentType.UTANG && isPaidInFullByTender -> PaymentType.CASH
            isShortCash -> PaymentType.UTANG
            else -> paymentType
        }

        val partialCashCents = if (effectivePaymentType == PaymentType.UTANG && amountTenderedCents != null && amountTenderedCents > 0L) {
            amountTenderedCents.coerceAtMost(totalAmount)
        } else {
            0L
        }

        val resolvedTendered = when (effectivePaymentType) {
            PaymentType.UTANG -> partialCashCents.takeIf { it > 0L }
            PaymentType.CASH, PaymentType.GCASH -> amountTenderedCents ?: totalAmount
        }
        val resolvedChange = when (effectivePaymentType) {
            PaymentType.UTANG -> 0L
            PaymentType.CASH, PaymentType.GCASH -> resolvedTendered?.let { (it - totalAmount).coerceAtLeast(0L) }
        }

        return db.withTransaction {
            var resolvedDebtorId: Long? = null
            var resolvedDebtorName: String? = null

            if (effectivePaymentType == PaymentType.UTANG && !debtorName.isNullOrBlank()) {
                val cleanName = debtorName.trim()
                val normalized = cleanName.lowercase()
                val existing = debtorDao.findByNormalizedName(normalized)
                if (existing != null) {
                    resolvedDebtorId = existing.id
                    resolvedDebtorName = existing.name
                    debtorDao.touchUpdatedAt(existing.id, now)
                } else {
                    resolvedDebtorId = debtorDao.insert(
                        DebtorEntity(
                            name = cleanName,
                            normalizedName = normalized,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    resolvedDebtorName = cleanName
                }
            }

            val sale = SaleEntity(
                totalAmountCents = totalAmount,
                totalProfitCents = totalProfit,
                paymentType = effectivePaymentType,
                debtorId = resolvedDebtorId,
                debtorName = resolvedDebtorName,
                amountTenderedCents = resolvedTendered,
                changeCents = resolvedChange,
                timestamp = now
            )
            val items = cart.map { line ->
                SaleItemEntity(
                    saleId = 0L,
                    productId = line.product.id,
                    productNameSnapshot = line.product.name,
                    qty = line.qty,
                    priceAtSaleCents = line.product.sellingPriceCents,
                    costAtSaleCents = line.product.costPriceCents
                )
            }
            val savedId = saleDao.recordSale(sale, items)

            // Record cash paid upfront so debtor's remaining balance equals totalAmount - cashPaidCents
            if (effectivePaymentType == PaymentType.UTANG && resolvedDebtorId != null && partialCashCents > 0L) {
                debtorDao.insertPayment(
                    UtangPaymentEntity(
                        debtorId = resolvedDebtorId,
                        amountCents = partialCashCents,
                        note = "Cash paid at checkout (Ticket #$savedId)",
                        timestamp = now
                    )
                )
            }

            sale.copy(id = savedId) to items.map { it.copy(saleId = savedId) }
        }
    }

    suspend fun recordUtangPayment(
        debtorId: Long,
        amountCents: Long,
        note: String?
    ) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            debtorDao.insertPayment(
                UtangPaymentEntity(
                    debtorId = debtorId,
                    amountCents = amountCents,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    timestamp = now
                )
            )
            debtorDao.touchUpdatedAt(debtorId, now)
        }
    }

    suspend fun recordRestock(
        productId: Long,
        qtyAdded: Int,
        totalCostCents: Long,
        supplierNote: String?
    ) {
        restockDao.recordRestock(
            RestockLogEntity(
                productId = productId,
                qtyAdded = qtyAdded,
                totalCostCents = totalCostCents,
                supplierNote = supplierNote?.takeIf { it.isNotBlank() }
            )
        )
    }

    suspend fun createStockingList(): Long {
        val now = System.currentTimeMillis()
        return stockingListDao.insertList(
            StockingListEntity(
                createdAt = now,
                updatedAt = now,
                completedAt = null,
                isCompleted = false
            )
        )
    }

    suspend fun deleteStockingList(listId: Long) {
        stockingListDao.deleteListById(listId)
    }

    suspend fun cloneStockingList(sourceListId: Long): Long {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            cloneListForEdit(sourceListId, now).first
        }
    }

    /**
     * Copies all Store items from [sourceListId] into a brand-new active list
     * with isChecked reset to false, returning (newListId, oldItemId -> clonedItem).
     */
    private suspend fun cloneListForEdit(
        sourceListId: Long,
        now: Long
    ): Pair<Long, Map<Long, StockingListItemEntity>> {
        val newListId = stockingListDao.insertList(
            StockingListEntity(
                createdAt = now,
                updatedAt = now,
                completedAt = null,
                isCompleted = false
            )
        )
        val sourceItems = stockingListDao.getItemsForList(sourceListId)
        val mapping = mutableMapOf<Long, StockingListItemEntity>()
        sourceItems.forEach { old ->
            val cloneDraft = StockingListItemEntity(
                listId = newListId,
                productId = old.productId,
                name = old.name,
                plannedQty = old.plannedQty,
                unitCostCents = old.unitCostCents,
                isPersonal = false,
                isChecked = false,
                createdAt = now
            )
            val newId = stockingListDao.insert(cloneDraft)
            mapping[old.id] = cloneDraft.copy(id = newId)
        }
        return newListId to mapping
    }

    suspend fun addProductToStockingList(
        listId: Long,
        product: ProductEntity,
        qtyToAdd: Int = 1
    ): Pair<Long, Boolean> {
        val safeQty = qtyToAdd.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val currentList = stockingListDao.getListById(listId)
            val targetListId = when {
                currentList == null -> stockingListDao.insertList(
                    StockingListEntity(createdAt = now, updatedAt = now, isCompleted = false)
                )
                currentList.isCompleted -> cloneListForEdit(currentList.id, now).first
                else -> currentList.id
            }

            val existing = stockingListDao.findUncheckedByProductInList(targetListId, product.id)
            val incremented = if (existing != null) {
                stockingListDao.update(
                    existing.copy(
                        plannedQty = existing.plannedQty + safeQty,
                        name = product.name
                    )
                )
                true
            } else {
                stockingListDao.insert(
                    StockingListItemEntity(
                        listId = targetListId,
                        productId = product.id,
                        name = product.name,
                        plannedQty = safeQty,
                        unitCostCents = product.costPriceCents.coerceAtLeast(0L),
                        isPersonal = false,
                        isChecked = false,
                        createdAt = now
                    )
                )
                false
            }
            stockingListDao.touchListUpdatedAt(targetListId, now)
            targetListId to incremented
        }
    }

    suspend fun addCustomStockingItem(
        listId: Long,
        name: String,
        plannedQty: Int = 1,
        unitCostCents: Long = 0L
    ): Long {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val currentList = stockingListDao.getListById(listId)
            val targetListId = when {
                currentList == null -> stockingListDao.insertList(
                    StockingListEntity(createdAt = now, updatedAt = now, isCompleted = false)
                )
                currentList.isCompleted -> cloneListForEdit(currentList.id, now).first
                else -> currentList.id
            }
            stockingListDao.insert(
                StockingListItemEntity(
                    listId = targetListId,
                    productId = null,
                    name = name.trim(),
                    plannedQty = plannedQty.coerceAtLeast(1),
                    unitCostCents = unitCostCents.coerceAtLeast(0L),
                    isPersonal = false,
                    isChecked = false,
                    createdAt = now
                )
            )
            stockingListDao.touchListUpdatedAt(targetListId, now)
            targetListId
        }
    }

    suspend fun toggleStockingItemChecked(item: StockingListItemEntity): Long {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val list = stockingListDao.getListById(item.listId)
            if (list != null && list.isCompleted) {
                val (newListId, mapping) = cloneListForEdit(list.id, now)
                mapping[item.id]?.let { cloned ->
                    stockingListDao.update(cloned.copy(isChecked = true))
                }
                newListId
            } else {
                stockingListDao.update(item.copy(isChecked = !item.isChecked))
                stockingListDao.touchListUpdatedAt(item.listId, now)
                item.listId
            }
        }
    }

    suspend fun updateStockingItemQty(item: StockingListItemEntity, newQty: Int): Long {
        val safeQty = newQty.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val list = stockingListDao.getListById(item.listId)
            if (list != null && list.isCompleted) {
                val (newListId, mapping) = cloneListForEdit(list.id, now)
                mapping[item.id]?.let { cloned ->
                    stockingListDao.update(cloned.copy(plannedQty = safeQty))
                }
                newListId
            } else {
                stockingListDao.update(item.copy(plannedQty = safeQty))
                stockingListDao.touchListUpdatedAt(item.listId, now)
                item.listId
            }
        }
    }

    suspend fun updateStockingItemUnitCost(item: StockingListItemEntity, unitCostCents: Long): Long {
        val safeCents = unitCostCents.coerceAtLeast(0L)
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val list = stockingListDao.getListById(item.listId)
            if (list != null && list.isCompleted) {
                val (newListId, mapping) = cloneListForEdit(list.id, now)
                mapping[item.id]?.let { cloned ->
                    stockingListDao.update(cloned.copy(unitCostCents = safeCents))
                }
                newListId
            } else {
                stockingListDao.update(item.copy(unitCostCents = safeCents))
                stockingListDao.touchListUpdatedAt(item.listId, now)
                item.listId
            }
        }
    }

    suspend fun deleteStockingItem(item: StockingListItemEntity): Long {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val list = stockingListDao.getListById(item.listId)
            if (list != null && list.isCompleted) {
                val sourceItems = stockingListDao.getItemsForList(list.id)
                val remaining = sourceItems.filter { it.id != item.id }
                if (remaining.isEmpty()) {
                    0L
                } else {
                    val (newListId, mapping) = cloneListForEdit(list.id, now)
                    mapping[item.id]?.let { cloned ->
                        stockingListDao.deleteById(cloned.id)
                    }
                    newListId
                }
            } else {
                stockingListDao.deleteById(item.id)
                val remainingCount = stockingListDao.countAllItemsInList(item.listId)
                if (remainingCount == 0) {
                    stockingListDao.deleteListById(item.listId)
                    0L
                } else {
                    stockingListDao.touchListUpdatedAt(item.listId, now)
                    item.listId
                }
            }
        }
    }

    suspend fun deleteEmptyStockingLists() {
        stockingListDao.deleteEmptyLists()
    }

    suspend fun commitCheckedStockingItems(listId: Long): StockingCommitSummary =
        stockingListDao.commitCheckedStockingItems(listId = listId)

    suspend fun clearAllData() {
        db.withTransaction {
            stockingListDao.deleteAll()
            stockingListDao.deleteAllLists()
            saleDao.deleteAllSaleItems()
            restockDao.deleteAll()
            saleDao.deleteAllSales()
            debtorDao.deleteAllPayments()
            debtorDao.deleteAllDebtors()
            productDao.deleteAll()
        }
    }

    /**
     * Populates the store with realistic starter products (including placeholders),
     * sales history, debtors/utang entries, payments, and restock logs so every
     * tab can be previewed with real data.
     */
    suspend fun loadStarterCatalog(): StarterSeedResult =
        StarterDataSeeder.seed(db)

    suspend fun exportJson(): String = backupManager.exportToJson()
    suspend fun restoreJson(json: String): RestoreSummary = backupManager.restoreFromJson(json)
    suspend fun exportCsv(): String = backupManager.exportSalesAndRestockCsv()
}
