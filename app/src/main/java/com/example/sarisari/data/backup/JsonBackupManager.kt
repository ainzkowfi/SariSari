package com.example.sarisari.data.backup

import androidx.room.withTransaction
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.ReturnCondition
import com.example.sarisari.data.local.ReturnType
import com.example.sarisari.data.local.StoreDatabase
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.ReturnLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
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
    val restocksRestored: Int,
    val returnsRestored: Int
)

class JsonBackupManager(private val db: StoreDatabase) {

    suspend fun exportToJson(): String {
        val products = db.productDao().getAllSnapshot()
        val debtors = db.debtorDao().getAllSnapshot()
        val sales = db.saleDao().getAllSalesSnapshot()
        val saleItems = db.saleDao().getAllSaleItemsSnapshot()
        val payments = db.debtorDao().getAllPaymentsSnapshot()
        val restocks = db.restockDao().getAllSnapshot()
        val returns = db.returnDao().getAllSnapshot()

        val root = JSONObject().apply {
            put("version", 5)
            put("exportedAt", System.currentTimeMillis())
            put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("barcode", p.barcode ?: JSONObject.NULL)
                        put("category", p.category)
                        put("unitType", p.unitType)
                        put("unitsPerPack", p.unitsPerPack)
                        put("costPriceCents", p.costPriceCents)
                        put("sellingPriceCents", p.sellingPriceCents)
                        put("stockQty", p.stockQty)
                        put("reorderThreshold", p.reorderThreshold)
                        put("isFavorite", p.isFavorite)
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
            put("returnLogs", JSONArray().apply {
                returns.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("saleId", r.saleId ?: JSONObject.NULL)
                        put("productId", r.productId)
                        put("qty", r.qty)
                        put("refundAmountCents", r.refundAmountCents)
                        put("condition", r.condition.name)
                        put("type", r.type.name)
                        put("note", r.note ?: JSONObject.NULL)
                        put("resolved", r.resolved)
                        put("timestamp", r.timestamp)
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
        val returns = mutableListOf<ReturnLogEntity>()

        root.optJSONArray("products")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                products += ProductEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    barcode = o.optStringOrNull("barcode"),
                    category = o.optString("category", "General"),
                    unitType = o.optString("unitType", "pcs"),
                    unitsPerPack = o.optInt("unitsPerPack", 1),
                    costPriceCents = o.getLong("costPriceCents"),
                    sellingPriceCents = o.getLong("sellingPriceCents"),
                    stockQty = o.getInt("stockQty"),
                    reorderThreshold = o.optInt("reorderThreshold", 5),
                    isFavorite = o.optBoolean("isFavorite", false)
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

        root.optJSONArray("returnLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                returns += ReturnLogEntity(
                    id = o.getLong("id"),
                    saleId = if (o.isNull("saleId")) null else o.optLong("saleId"),
                    productId = o.getLong("productId"),
                    qty = o.getInt("qty"),
                    refundAmountCents = o.getLong("refundAmountCents"),
                    condition = ReturnCondition.valueOf(o.optString("condition", "RESELLABLE")),
                    type = ReturnType.valueOf(o.optString("type", "CUSTOMER_REFUND")),
                    note = o.optStringOrNull("note"),
                    resolved = o.optBoolean("resolved", true),
                    timestamp = o.getLong("timestamp")
                )
            }
        }

        db.withTransaction {
            db.saleDao().deleteAllSaleItems()
            db.restockDao().deleteAll()
            db.returnDao().deleteAll()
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
            if (returns.isNotEmpty()) db.returnDao().insertAll(returns)
        }

        return RestoreSummary(
            productsRestored = products.size,
            salesRestored = sales.size,
            debtorsRestored = debtors.size,
            restocksRestored = restocks.size,
            returnsRestored = returns.size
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
