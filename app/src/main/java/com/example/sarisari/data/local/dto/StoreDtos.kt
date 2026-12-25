package com.example.sarisari.data.local.dto

data class SalesSummary(
    val totalSalesCents: Long = 0L,
    val totalProfitCents: Long = 0L,
    val transactionCount: Int = 0
)

data class DailyChartPoint(
    val day: String,                  // "YYYY-MM-DD"
    val totalSalesCents: Long,
    val totalProfitCents: Long
)

data class SaleWithItems(
    val saleId: Long,
    val totalAmountCents: Long,
    val totalProfitCents: Long,
    val paymentType: String,
    val timestamp: Long,
    val itemCount: Int,
    val summaryText: String
)

data class ProductStockAdjustment(
    val productId: Long,
    val name: String,
    val barcode: String?,
    val stockQty: Int,
    val reorderThreshold: Int
)

fun Long.toPesoString(includeSign: Boolean = false): String {
    val absValue = kotlin.math.abs(this)
    val pesos = absValue / 100
    val cents = absValue % 100
    val formatted = "%,d.%02d".format(pesos, cents)
    return when {
        this < 0L -> "-₱$formatted"
        includeSign && this > 0L -> "+₱$formatted"
        else -> "₱$formatted"
    }
}

fun Long.toCompactPesoString(): String {
    val absValue = kotlin.math.abs(this)
    val pesos = absValue / 100.0
    val sign = if (this < 0L) "-" else ""
    return when {
        pesos >= 1_000_000 -> "${sign}₱${"%.1f".format(pesos / 1_000_000)}M"
        pesos >= 1_000 -> "${sign}₱${"%.1f".format(pesos / 1_000)}k"
        else -> "${sign}₱${pesos.toInt()}"
    }
}

fun parsePesoToCents(raw: String): Long? {
    val cleaned = raw.trim().replace(",", "").replace("₱", "")
    if (cleaned.isEmpty()) return null
    val bd = cleaned.toBigDecimalOrNull() ?: return null
    if (bd.signum() < 0) return null
    return bd.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).toLong()
}
