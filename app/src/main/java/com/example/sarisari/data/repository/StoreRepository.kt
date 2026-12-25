package com.example.sarisari.data.repository

import androidx.room.withTransaction
import com.example.sarisari.data.backup.JsonBackupManager
import com.example.sarisari.data.backup.RestoreSummary
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.ReturnCondition
import com.example.sarisari.data.local.ReturnType
import com.example.sarisari.data.local.StoreDatabase
import com.example.sarisari.data.local.dto.DailyChartPoint
import com.example.sarisari.data.local.dto.SalesSummary
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.ReturnLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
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
    private val returnDao = db.returnDao()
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
    val pendingSupplierReturns: Flow<List<ReturnLogEntity>> = returnDao.observePendingSupplierReturns()
    val recentReturns: Flow<List<ReturnLogEntity>> = returnDao.observeRecentReturns(50)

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

    fun observeCashRefunds(startMillis: Long, endMillis: Long): Flow<Long> =
        returnDao.observeCashRefunds(startMillis, endMillis)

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

    suspend fun deleteProduct(product: ProductEntity): DeleteProductResult {
        val refs = productDao.countSaleItems(product.id) +
            productDao.countRestockLogs(product.id) +
            productDao.countReturnLogs(product.id)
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

        // Determine if this is a short-cash split sale where remainder goes to Utang
        val partialCashCents = when {
            paymentType == PaymentType.CASH && amountTenderedCents != null && amountTenderedCents < totalAmount ->
                amountTenderedCents.coerceAtLeast(0L)
            paymentType == PaymentType.UTANG && amountTenderedCents != null && amountTenderedCents > 0L ->
                amountTenderedCents.coerceAtMost(totalAmount)
            else -> 0L
        }
        val isSplitToUtang = paymentType == PaymentType.CASH && amountTenderedCents != null && amountTenderedCents < totalAmount
        val effectivePaymentType = if (isSplitToUtang) PaymentType.UTANG else paymentType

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

            // Record the partial cash upfront so debtor's remaining balance equals totalAmount - partialCashCents
            if (effectivePaymentType == PaymentType.UTANG && resolvedDebtorId != null && partialCashCents > 0L) {
                debtorDao.insertPayment(
                    UtangPaymentEntity(
                        debtorId = resolvedDebtorId,
                        amountCents = partialCashCents,
                        note = "Partial cash paid at checkout (Ticket #$savedId)",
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

    suspend fun recordReturn(
        saleId: Long?,
        productId: Long,
        qty: Int,
        refundAmountCents: Long,
        condition: ReturnCondition,
        type: ReturnType,
        note: String?,
        exchangeNewProductId: Long? = null,
        exchangeNewQty: Int = 0
    ) {
        val resolved = type != ReturnType.SUPPLIER_BO
        returnDao.recordReturn(
            log = ReturnLogEntity(
                saleId = saleId,
                productId = productId,
                qty = qty,
                refundAmountCents = refundAmountCents,
                condition = condition,
                type = type,
                note = note?.takeIf { it.isNotBlank() },
                resolved = resolved
            ),
            exchangeNewProductId = exchangeNewProductId,
            exchangeNewQty = exchangeNewQty
        )
    }

    suspend fun markSupplierBoResolved(returnId: Long) =
        returnDao.markResolved(returnId)

    /**
     * Items without a SKU/barcode default to isFavorite = true so they
     * automatically prefill the Quick-Tap Grid for fast 1-tap checkout.
     */
    suspend fun loadStarterCatalog() {
        val starterItems = listOf(
            ProductEntity(
                name = "Ice (Tub)",
                barcode = null,
                category = "Frozen",
                unitType = "pack",
                unitsPerPack = 1,
                costPriceCents = 150L,
                sellingPriceCents = 500L,
                stockQty = 20,
                reorderThreshold = 5,
                isFavorite = true
            ),
            ProductEntity(
                name = "Egg (Medium)",
                barcode = null,
                category = "Fresh",
                unitType = "pcs",
                unitsPerPack = 30,
                costPriceCents = 750L,
                sellingPriceCents = 900L,
                stockQty = 18,
                reorderThreshold = 10,
                isFavorite = true
            ),
            ProductEntity(
                name = "Lucky Me! Pancit Canton Original",
                barcode = "4807770270017",
                category = "Noodles",
                unitType = "pack",
                unitsPerPack = 12,
                costPriceCents = 1350L,
                sellingPriceCents = 1800L,
                stockQty = 14,
                reorderThreshold = 6,
                isFavorite = false
            ),
            ProductEntity(
                name = "Kopiko Blanca Twin Pack",
                barcode = "4800016644801",
                category = "Beverages",
                unitType = "sachet",
                unitsPerPack = 10,
                costPriceCents = 1300L,
                sellingPriceCents = 1700L,
                stockQty = 4,
                reorderThreshold = 5,
                isFavorite = false
            ),
            ProductEntity(
                name = "Great Taste White Twin",
                barcode = "4800016645112",
                category = "Beverages",
                unitType = "sachet",
                unitsPerPack = 10,
                costPriceCents = 1250L,
                sellingPriceCents = 1600L,
                stockQty = 12,
                reorderThreshold = 5,
                isFavorite = false
            ),
            ProductEntity(
                name = "Coca-Cola Mismo 295ml",
                barcode = "4801981116003",
                category = "Drinks",
                unitType = "bottle",
                unitsPerPack = 12,
                costPriceCents = 1600L,
                sellingPriceCents = 2200L,
                stockQty = 3,
                reorderThreshold = 6,
                isFavorite = false
            ),
            ProductEntity(
                name = "Silver Swan Soy Sauce 100ml",
                barcode = "4800010011104",
                category = "Condiments",
                unitType = "pack",
                unitsPerPack = 12,
                costPriceCents = 800L,
                sellingPriceCents = 1100L,
                stockQty = 9,
                reorderThreshold = 4,
                isFavorite = false
            ),
            ProductEntity(
                name = "Surf Powder Cherry Blossom",
                barcode = "4800888140111",
                category = "Laundry",
                unitType = "sachet",
                unitsPerPack = 12,
                costPriceCents = 650L,
                sellingPriceCents = 900L,
                stockQty = 2,
                reorderThreshold = 6,
                isFavorite = false
            ),
            ProductEntity(
                name = "Safeguard Pure White 60g",
                barcode = "4902430861120",
                category = "Personal Care",
                unitType = "pcs",
                unitsPerPack = 12,
                costPriceCents = 2100L,
                sellingPriceCents = 2800L,
                stockQty = 7,
                reorderThreshold = 3,
                isFavorite = false
            ),
            ProductEntity(
                name = "Bear Brand Swak 33g",
                barcode = "4800361392242",
                category = "Beverages",
                unitType = "sachet",
                unitsPerPack = 12,
                costPriceCents = 1100L,
                sellingPriceCents = 1400L,
                stockQty = 15,
                reorderThreshold = 5,
                isFavorite = false
            )
        )
        productDao.insertAllIgnore(starterItems)
    }

    suspend fun exportJson(): String = backupManager.exportToJson()
    suspend fun restoreJson(json: String): RestoreSummary = backupManager.restoreFromJson(json)
    suspend fun exportCsv(): String = backupManager.exportSalesAndRestockCsv()
}
