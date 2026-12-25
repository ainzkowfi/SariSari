package com.example.sarisari.ui.stock

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.ReturnLogEntity
import com.example.sarisari.ui.StockFilter
import com.example.sarisari.ui.components.EmptyState
import com.example.sarisari.ui.components.HigCard
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatusBadge
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StockScreen(
    products: List<ProductEntity>,
    lowStockProducts: List<ProductEntity>,
    pendingBoLogs: List<ReturnLogEntity>,
    recentRestocks: List<RestockLogEntity>,
    searchQuery: String,
    activeFilter: StockFilter,
    onSearchChange: (String) -> Unit,
    onFilterChange: (StockFilter) -> Unit,
    onEditProduct: (ProductEntity) -> Unit,
    onRestockProduct: (ProductEntity) -> Unit,
    onResolveBo: (Long) -> Unit,
    onToggleFavorite: (ProductEntity) -> Unit,
    onLoadStarterCatalog: () -> Unit,
    bottomNavInset: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    val productMap = remember(products) { products.associateBy { it.id } }
    val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    val filteredProducts = remember(products, searchQuery, activeFilter) {
        val base = when (activeFilter) {
            StockFilter.ALL -> products
            StockFilter.TO_BUY -> products.filter { it.stockQty <= it.reorderThreshold }
            StockFilter.FAVORITES -> products.filter { it.isFavorite || it.barcode == null }
            StockFilter.NO_BARCODE -> products.filter { it.barcode == null }
            StockFilter.BO -> emptyList()
        }
        if (searchQuery.isBlank()) base
        else {
            val q = searchQuery.trim().lowercase()
            base.filter {
                it.name.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    (it.barcode?.contains(q) == true)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            // Pure calm header — no duplicate buttons on top
            Text(
                text = "Stock",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${products.size} items · ${lowStockProducts.size} low${if (pendingBoLogs.isNotEmpty()) " · ${pendingBoLogs.size} BO" else ""}",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = if (lowStockProducts.isNotEmpty() || pendingBoLogs.isNotEmpty()) {
                    StoreTheme.semantics.warning
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Spacer(Modifier.height(14.dp))

            // Clean search bar — no scanner icon cramped inside the input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = "Search name or barcode",
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = StoreTheme.semantics.divider
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_search_input")
            )

            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StockFilter.entries) { filter ->
                    val countSuffix = when (filter) {
                        StockFilter.TO_BUY -> if (lowStockProducts.isNotEmpty()) " (${lowStockProducts.size})" else ""
                        StockFilter.BO -> if (pendingBoLogs.isNotEmpty()) " (${pendingBoLogs.size})" else ""
                        else -> ""
                    }
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = {
                            Text(
                                text = "${filter.label}$countSuffix",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (activeFilter == StockFilter.BO) {
                if (pendingBoLogs.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.CheckCircle,
                        title = "No pending Supplier BO",
                        subtitle = "Any bad order logged from Return on the Sell tab appears here until resolved.",
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = bottomNavInset)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = bottomNavInset + 76.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(pendingBoLogs, key = { "bo_${it.id}" }) { bo ->
                            val prod = productMap[bo.productId]
                            HigCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(5.dp)
                                            .fillMaxHeight()
                                            .background(StoreTheme.semantics.danger)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = prod?.name ?: "Item #${bo.productId}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                StatusBadge(
                                                    text = "BO",
                                                    containerColor = StoreTheme.semantics.dangerContainer,
                                                    contentColor = StoreTheme.semantics.danger
                                                )
                                            }
                                            Text(
                                                text = "${bo.qty} pcs · ${timeFmt.format(Date(bo.timestamp))}${bo.note?.let { " · $it" } ?: ""}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(onClick = { onResolveBo(bo.id) }) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Resolved")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (products.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Inventory2,
                    title = "No products yet",
                    subtitle = "Tap the scan or add buttons below, or load 10 starter sari-sari products.",
                    actionLabel = "Load Starter Items",
                    onAction = onLoadStarterCatalog,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = bottomNavInset)
                )
            } else if (filteredProducts.isEmpty()) {
                val emptyTitle = if (activeFilter == StockFilter.TO_BUY) "Shelves are stocked" else "Nothing in this filter"
                val emptySub = if (activeFilter == StockFilter.TO_BUY) {
                    "Items at or below their low-stock alert appear here."
                } else {
                    "Switch back to All items or clear your search."
                }
                EmptyState(
                    icon = if (activeFilter == StockFilter.TO_BUY) Icons.Rounded.ShoppingCartCheckout else Icons.Rounded.Search,
                    title = emptyTitle,
                    subtitle = emptySub,
                    actionLabel = "Show All",
                    onAction = {
                        onFilterChange(StockFilter.ALL)
                        onSearchChange("")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = bottomNavInset)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = bottomNavInset + 132.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        StreamlinedStockCard(
                            product = product,
                            onEdit = { onEditProduct(product) },
                            onRestock = { onRestockProduct(product) },
                            onToggleFavorite = { onToggleFavorite(product) }
                        )
                    }

                    if (recentRestocks.isNotEmpty() && (activeFilter == StockFilter.ALL || activeFilter == StockFilter.TO_BUY)) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            SectionHeader(title = "Recent Restocks")
                        }
                        item {
                            HigCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    recentRestocks.take(8).forEachIndexed { idx, log ->
                                        val prodName = productMap[log.productId]?.name ?: "Item #${log.productId}"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = prodName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "+${log.qtyAdded} added · ${timeFmt.format(Date(log.timestamp))}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            MoneyText(
                                                cents = -log.totalCostCents,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (idx < recentRestocks.take(8).lastIndex) {
                                            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamlinedStockCard(
    product: ProductEntity,
    onEdit: () -> Unit,
    onRestock: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val isLow = product.stockQty <= product.reorderThreshold
    val profit = product.sellingPriceCents - product.costPriceCents
    val stripeColor by animateColorAsState(
        targetValue = when {
            product.stockQty <= 0 -> StoreTheme.semantics.danger
            isLow -> StoreTheme.semantics.warning
            else -> MaterialTheme.colorScheme.primary
        },
        label = "stockStripeColor"
    )

    HigCard(
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_card_${product.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(stripeColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (product.stockQty <= 0) {
                                StatusBadge(
                                    text = "OUT",
                                    containerColor = StoreTheme.semantics.dangerContainer,
                                    contentColor = StoreTheme.semantics.danger
                                )
                            } else if (isLow) {
                                StatusBadge(
                                    text = "LOW",
                                    containerColor = StoreTheme.semantics.warningContainer,
                                    contentColor = StoreTheme.semantics.warning
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                append(product.sellingPriceCents.toPesoString())
                                append(" · Cost ${product.costPriceCents.toPesoString()} (+${profit.toPesoString()})")
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (product.isFavorite || product.barcode == null) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (product.isFavorite) "Remove from Quick-Tap Grid" else "Pin to Quick-Tap Grid",
                            tint = if (product.isFavorite || product.barcode == null) StoreTheme.semantics.warning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = product.stockQty.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = when {
                                product.stockQty <= 0 -> StoreTheme.semantics.danger
                                isLow -> StoreTheme.semantics.warning
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = "${product.unitType} left",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                    Surface(
                        onClick = onRestock,
                        shape = RoundedCornerShape(12.dp),
                        color = StoreTheme.semantics.brandContainer,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stock_restock_item_${product.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Restock",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
