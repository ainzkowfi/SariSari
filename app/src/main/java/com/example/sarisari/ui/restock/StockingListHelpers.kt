package com.example.sarisari.ui.restock

import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.StockingListEntity
import com.example.sarisari.data.local.entity.StockingListItemEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StockingSubtotals(
    val checkedTotalCents: Long,
    val checkedCount: Int,
    val totalCount: Int
)

data class StockingListWithItems(
    val list: StockingListEntity,
    val items: List<StockingListItemEntity>
) {
    val displayTimestampMillis: Long get() = list.completedAt ?: list.updatedAt
    val itemCount: Int get() = items.size
    val pickedCount: Int get() = items.count { it.isChecked }
    val unpickedCount: Int get() = items.count { !it.isChecked }
    val totalEstimateCents: Long get() = items.sumOf { it.lineTotalCents }
    val checkedTotalCents: Long get() = items.filter { it.isChecked }.sumOf { it.lineTotalCents }
}

internal fun groupStockingHistory(
    lists: List<StockingListEntity>,
    items: List<StockingListItemEntity>
): List<StockingListWithItems> {
    val grouped = items.groupBy { it.listId }
    return lists.map { list ->
        StockingListWithItems(
            list = list,
            items = grouped[list.id].orEmpty()
        )
    }
}

internal fun formatFullStockingTimestamp(epochMillis: Long): String {
    val formatter = SimpleDateFormat("EEEE, MMMM d, yyyy · h:mm a", Locale.getDefault())
    return formatter.format(Date(epochMillis))
}

/**
 * Pure, zero-latency fuzzy product search prioritizing:
 * 1) Exact prefix match
 * 2) Word-start match
 * 3) Substring match (or barcode contains)
 * 4) Minor typo tolerance (Levenshtein distance <= 2 against name tokens or full short query)
 */
internal fun fuzzyMatchProducts(
    products: List<ProductEntity>,
    rawQuery: String,
    limit: Int = 6
): List<ProductEntity> {
    val query = rawQuery.trim().lowercase()
    if (query.isEmpty()) return emptyList()

    val scored = products.mapNotNull { product ->
        val nameLower = product.name.trim().lowercase()
        val barcodeLower = product.barcode?.trim()?.lowercase().orEmpty()
        val score = computeMatchScore(nameLower, barcodeLower, query) ?: return@mapNotNull null
        Triple(product, score, nameLower)
    }

    return scored
        .sortedWith(compareBy<Triple<ProductEntity, Int, String>> { it.second }.thenBy { it.third })
        .take(limit)
        .map { it.first }
}

private fun computeMatchScore(nameLower: String, barcodeLower: String, query: String): Int? {
    if (nameLower.startsWith(query)) return 0
    if (barcodeLower.isNotEmpty() && barcodeLower == query) return 1

    val tokens = nameLower.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
    if (tokens.any { it.startsWith(query) }) return 2
    if (nameLower.contains(query)) return 3
    if (barcodeLower.isNotEmpty() && barcodeLower.contains(query)) return 4

    // Typo tolerance: only allow Levenshtein <= 2 when query has at least 3 characters
    if (query.length >= 3) {
        val maxDistance = if (query.length <= 4) 1 else 2
        val bestTokenDist = tokens.minOfOrNull { token ->
            levenshteinDistance(query, token)
        } ?: Int.MAX_VALUE
        if (bestTokenDist <= maxDistance) return 5 + bestTokenDist

        val prefixCandidate = nameLower.take(query.length + 1)
        val prefixDist = levenshteinDistance(query, prefixCandidate)
        if (prefixDist <= maxDistance) return 8 + prefixDist
    }
    return null
}

internal fun levenshteinDistance(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length

    val prev = IntArray(b.length + 1) { it }
    val curr = IntArray(b.length + 1)

    for (i in 1..a.length) {
        curr[0] = i
        val ca = a[i - 1]
        for (j in 1..b.length) {
            val cost = if (ca == b[j - 1]) 0 else 1
            curr[j] = minOf(
                curr[j - 1] + 1,
                prev[j] + 1,
                prev[j - 1] + cost
            )
        }
        System.arraycopy(curr, 0, prev, 0, prev.size)
    }
    return prev[b.length]
}

internal fun filterSuggestedRestockProducts(
    lowStockProducts: List<ProductEntity>,
    activeItems: List<StockingListItemEntity>
): List<ProductEntity> {
    val listedStoreProductIds = activeItems
        .asSequence()
        .filter { !it.isPersonal && it.productId != null }
        .mapNotNull { it.productId }
        .toSet()

    return lowStockProducts
        .filter { it.id !in listedStoreProductIds }
        .sortedWith(compareBy<ProductEntity> { it.stockQty }.thenBy { it.name.lowercase() })
}

internal fun computeStockingSubtotals(items: List<StockingListItemEntity>): StockingSubtotals {
    var checkedTotal = 0L
    var checkedCount = 0

    items.forEach { item ->
        if (item.isChecked) {
            checkedCount++
            checkedTotal += item.lineTotalCents
        }
    }

    return StockingSubtotals(
        checkedTotalCents = checkedTotal,
        checkedCount = checkedCount,
        totalCount = items.size
    )
}
