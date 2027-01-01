package com.example.sarisari.data.backup

import androidx.room.withTransaction
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.StoreDatabase
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.StockingListEntity
import com.example.sarisari.data.local.entity.StockingListItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RestoreSummary(
    val productsRestored: Int,
    val salesRestored: Int,
    val debtorsRestored: Int,
    val restocksRestored: Int
)

class JsonBackupManager(private val db: StoreDatabase) {

    suspend fun exportToJson(): String {
        val products = db.productDao().getAllSnapshot()
        val debtors = db.debtorDao().getAllSnapshot()
        val sales = db.saleDao().getAllSalesSnapshot()
        val saleItems = db.saleDao().getAllSaleItemsSnapshot()
        val payments = db.debtorDao().getAllPaymentsSnapshot()
        val restocks = db.restockDao().getAllSnapshot()
        val stockingLists = db.stockingListDao().getAllListsSnapshot()
        val stockingItems = db.stockingListDao().getAllSnapshot()

        val root = JSONObject().apply {
            put("version", 11)
            put("exportedAt", System.currentTimeMillis())
            put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("barcode", p.barcode ?: JSONObject.NULL)
                        put("unitsPerPack", p.unitsPerPack)
                        put("costPriceCents", p.costPriceCents)
                        put("sellingPriceCents", p.sellingPriceCents)
                        put("stockQty", p.stockQty)
                        put("reorderThreshold", p.reorderThreshold)
                        put("isFavorite", p.isFavorite)
                        put("imagePath", p.imagePath ?: JSONObject.NULL)
                    })
                }
            })
            put("debtors", JSONArray().apply {
                debtors.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("name", d.name)
                        put("normalizedName", d.normalizedName)
                        put("createdAt", d.createdAt)
                        put("updatedAt", d.updatedAt)
                    })
                }
            })
            put("sales", JSONArray().apply {
                sales.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("totalAmountCents", s.totalAmountCents)
                        put("totalProfitCents", s.totalProfitCents)
                        put("paymentType", s.paymentType.name)
                        put("debtorId", s.debtorId ?: JSONObject.NULL)
                        put("debtorName", s.debtorName ?: JSONObject.NULL)
                        put("amountTenderedCents", s.amountTenderedCents ?: JSONObject.NULL)
                        put("changeCents", s.changeCents ?: JSONObject.NULL)
                        put("timestamp", s.timestamp)
                    })
                }
            })
            put("saleItems", JSONArray().apply {
                saleItems.forEach { si ->
                    put(JSONObject().apply {
                        put("id", si.id)
                        put("saleId", si.saleId)
                        put("productId", si.productId)
                        put("productNameSnapshot", si.productNameSnapshot)
                        put("qty", si.qty)
                        put("priceAtSaleCents", si.priceAtSaleCents)
                        put("costAtSaleCents", si.costAtSaleCents)
                    })
                }
            })
            put("utangPayments", JSONArray().apply {
                payments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("debtorId", p.debtorId)
                        put("amountCents", p.amountCents)
                        put("note", p.note ?: JSONObject.NULL)
                        put("timestamp", p.timestamp)
                    })
                }
            })
            put("restockLogs", JSONArray().apply {
                restocks.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("productId", r.productId)
                        put("qtyAdded", r.qtyAdded)
                        put("totalCostCents", r.totalCostCents)
                        put("supplierNote", r.supplierNote ?: JSONObject.NULL)
                        put("timestamp", r.timestamp)
                    })
                }
            })
            put("stockingLists", JSONArray().apply {
                stockingLists.forEach { list ->
                    put(JSONObject().apply {
                        put("id", list.id)
                        put("createdAt", list.createdAt)
                        put("updatedAt", list.updatedAt)
                        put("completedAt", list.completedAt ?: JSONObject.NULL)
                        put("isCompleted", list.isCompleted)
                    })
                }
            })
            put("stockingListItems", JSONArray().apply {
                stockingItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("listId", item.listId)
                        put("productId", item.productId ?: JSONObject.NULL)
                        put("name", item.name)
                        put("plannedQty", item.plannedQty)
                        put("unitCostCents", item.unitCostCents)
                        put("isPersonal", item.isPersonal)
                        put("isChecked", item.isChecked)
                        put("createdAt", item.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun restoreFromJson(jsonString: String): RestoreSummary {
        val root = JSONObject(jsonString)
        val products = mutableListOf<ProductEntity>()
        val debtors = mutableListOf<DebtorEntity>()
        val sales = mutableListOf<SaleEntity>()
        val saleItems = mutableListOf<SaleItemEntity>()
        val payments = mutableListOf<UtangPaymentEntity>()
        val restocks = mutableListOf<RestockLogEntity>()
        val stockingLists = mutableListOf<StockingListEntity>()
        val stockingItems = mutableListOf<StockingListItemEntity>()

        root.optJSONArray("products")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                products += ProductEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    barcode = o.optStringOrNull("barcode"),
                    unitsPerPack = o.optInt("unitsPerPack", 1),
                    costPriceCents = o.getLong("costPriceCents"),
                    sellingPriceCents = o.getLong("sellingPriceCents"),
                    stockQty = o.getInt("stockQty"),
                    reorderThreshold = o.optInt("reorderThreshold", 5),
                    isFavorite = o.optBoolean("isFavorite", false),
                    imagePath = o.optStringOrNull("imagePath")
                )
            }
        }

        root.optJSONArray("debtors")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                debtors += DebtorEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    normalizedName = o.optString("normalizedName", o.getString("name").trim().lowercase()),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
        }

        root.optJSONArray("sales")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                sales += SaleEntity(
                    id = o.getLong("id"),
                    totalAmountCents = o.getLong("totalAmountCents"),
                    totalProfitCents = o.getLong("totalProfitCents"),
                    paymentType = PaymentType.valueOf(o.optString("paymentType", "CASH")),
                    debtorId = if (o.isNull("debtorId") || !o.has("debtorId")) null else o.optLong("debtorId"),
                    debtorName = o.optStringOrNull("debtorName"),
                    amountTenderedCents = if (o.isNull("amountTenderedCents") || !o.has("amountTenderedCents")) null else o.optLong("amountTenderedCents"),
                    changeCents = if (o.isNull("changeCents") || !o.has("changeCents")) null else o.optLong("changeCents"),
                    timestamp = o.getLong("timestamp")
                )
            }
        }

        root.optJSONArray("saleItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                saleItems += SaleItemEntity(
                    id = o.getLong("id"),
                    saleId = o.getLong("saleId"),
                    productId = o.getLong("productId"),
                    productNameSnapshot = o.optString("productNameSnapshot", ""),
                    qty = o.getInt("qty"),
                    priceAtSaleCents = o.getLong("priceAtSaleCents"),
                    costAtSaleCents = o.getLong("costAtSaleCents")
                )
            }
        }

        root.optJSONArray("utangPayments")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                payments += UtangPaymentEntity(
                    id = o.getLong("id"),
                    debtorId = o.getLong("debtorId"),
                    amountCents = o.getLong("amountCents"),
                    note = o.optStringOrNull("note"),
                    timestamp = o.getLong("timestamp")
                )
            }
        }

        root.optJSONArray("restockLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                restocks += RestockLogEntity(
                    id = o.getLong("id"),
                    productId = o.getLong("productId"),
                    qtyAdded = o.getInt("qtyAdded"),
                    totalCostCents = o.getLong("totalCostCents"),
                    supplierNote = o.optStringOrNull("supplierNote"),
                    timestamp = o.getLong("timestamp")
                )
            }
        }

        root.optJSONArray("stockingLists")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val now = System.currentTimeMillis()
                stockingLists += StockingListEntity(
                    id = o.getLong("id"),
                    createdAt = o.optLong("createdAt", now),
                    updatedAt = o.optLong("updatedAt", o.optLong("createdAt", now)),
                    completedAt = if (o.isNull("completedAt") || !o.has("completedAt")) null else o.optLong("completedAt"),
                    isCompleted = o.optBoolean("isCompleted", false)
                )
            }
        }

        val hasStockingLists = stockingLists.isNotEmpty()
        root.optJSONArray("stockingListItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val unitCostCents = if (o.has("unitCostCents")) {
                    o.optLong("unitCostCents", 0L)
                } else {
                    (o.optDouble("unitCost", 0.0) * 100.0).toLong()
                }
                val resolvedListId = if (o.has("listId") && !o.isNull("listId")) {
                    o.optLong("listId", 1L)
                } else {
                    1L
                }
                stockingItems += StockingListItemEntity(
                    id = o.getLong("id"),
                    listId = resolvedListId,
                    productId = if (o.isNull("productId") || !o.has("productId")) null else o.optLong("productId"),
                    name = o.getString("name"),
                    plannedQty = o.optInt("plannedQty", 1).coerceAtLeast(1),
                    unitCostCents = unitCostCents.coerceAtLeast(0L),
                    isPersonal = o.optBoolean("isPersonal", false),
                    isChecked = o.optBoolean("isChecked", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        // Backward compatibility for v10 backups that had items without parent stocking_lists rows
        if (!hasStockingLists && stockingItems.isNotEmpty()) {
            val minCreated = stockingItems.minOf { it.createdAt }
            val maxCreated = stockingItems.maxOf { it.createdAt }
            stockingLists += StockingListEntity(
                id = 1L,
                createdAt = minCreated,
                updatedAt = maxCreated,
                completedAt = null,
                isCompleted = false
            )
        }
        val validListIds = stockingLists.map { it.id }.toSet()
        val validProductIds = products.map { it.id }.toSet()
        val safeStockingItems = stockingItems
            .filter { it.listId in validListIds }
            .map { item ->
                if (item.productId != null && item.productId !in validProductIds) {
                    item.copy(productId = null)
                } else {
                    item
                }
            }

        // Legacy "returnLogs" array in older backups is intentionally ignored.

        db.withTransaction {
            db.stockingListDao().deleteAll()
            db.stockingListDao().deleteAllLists()
            db.saleDao().deleteAllSaleItems()
            db.restockDao().deleteAll()
            db.saleDao().deleteAllSales()
            db.debtorDao().deleteAllPayments()
            db.debtorDao().deleteAllDebtors()
            db.productDao().deleteAll()

            if (products.isNotEmpty()) db.productDao().upsertAll(products)
            if (debtors.isNotEmpty()) db.debtorDao().insertAll(debtors)
            if (sales.isNotEmpty()) db.saleDao().insertSales(sales)
            if (saleItems.isNotEmpty()) db.saleDao().insertSaleItems(saleItems)
            if (payments.isNotEmpty()) db.debtorDao().insertAllPayments(payments)
            if (restocks.isNotEmpty()) db.restockDao().insertAll(restocks)
            if (stockingLists.isNotEmpty()) db.stockingListDao().insertAllLists(stockingLists)
            if (safeStockingItems.isNotEmpty()) db.stockingListDao().insertAll(safeStockingItems)
        }

        return RestoreSummary(
            productsRestored = products.size,
            salesRestored = sales.size,
            debtorsRestored = debtors.size,
            restocksRestored = restocks.size
        )
    }

    suspend fun exportSalesAndRestockCsv(): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val sales = db.saleDao().getAllSalesSnapshot()
        val restocks = db.restockDao().getAllSnapshot()
        val productMap = db.productDao().getAllSnapshot().associateBy { it.id }

        val sb = StringBuilder()
        sb.appendLine("Type,Date,CategoryOrPayment,ItemOrNote,Qty,AmountPHP,ProfitPHP")
        sales.forEach { s ->
            val note = if (s.debtorName != null) "Sale #${s.id} - ${s.debtorName}" else "Sale #${s.id}"
            sb.appendLine(
                "SALE,\"${dateFmt.format(Date(s.timestamp))}\",${s.paymentType.name},\"${note.replace("\"", "\"\"")}\",1,\"${s.totalAmountCents.toPesoString()}\",\"${s.totalProfitCents.toPesoString()}\""
            )
        }
        restocks.forEach { r ->
            val pName = productMap[r.productId]?.name ?: "Item #${r.productId}"
            val safeName = pName.replace("\"", "\"\"")
            sb.appendLine(
                "RESTOCK,\"${dateFmt.format(Date(r.timestamp))}\",PUHUNAN,\"$safeName\",${r.qtyAdded},\"${(-r.totalCostCents).toPesoString()}\",\"\""
            )
        }
        return sb.toString()
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        return if (isNull(key) || !has(key)) null else optString(key).takeIf { it.isNotBlank() }
    }
}
