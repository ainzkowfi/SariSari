package com.example.sarisari.ui.stock

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.ui.StockFilter
import com.example.sarisari.ui.components.AlphabetIndexRail
import com.example.sarisari.ui.components.EmptyState
import com.example.sarisari.ui.components.HigCard
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatusBadge
import com.example.sarisari.ui.onboarding.MascotMood
import com.example.sarisari.ui.onboarding.SariSariMascotVector
import com.example.ui.theme.StoreTheme
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StockScreen(
    products: List<ProductEntity>,
    lowStockProducts: List<ProductEntity>,
    recentRestocks: List<RestockLogEntity>,
    searchQuery: String,
    activeFilter: StockFilter,
    onSearchChange: (String) -> Unit,
    onFilterChange: (StockFilter) -> Unit,
    onEditProduct: (ProductEntity) -> Unit,
    onToggleFavorite: (ProductEntity) -> Unit,
    onOpenSettings: () -> Unit,
    lowStockThreshold: Int = 5,
    bottomNavInset: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    val productMap = remember(products) { products.associateBy { it.id } }
    val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filteredProducts = remember(products, searchQuery, activeFilter, lowStockThreshold) {
        val base = when (activeFilter) {
            StockFilter.ALL -> products
            StockFilter.TO_BUY -> products.filter { it.stockQty <= lowStockThreshold }
            StockFilter.FAVORITES -> products.filter { it.isFavorite }
            StockFilter.NO_BARCODE -> products.filter { it.barcode == null }
        }
        val searched = if (searchQuery.isBlank()) base
        else {
            val q = searchQuery.trim().lowercase()
            base.filter {
                it.name.lowercase().contains(q) ||
                    (it.barcode?.contains(q) == true)
            }
        }
        searched.sortedWith(
            compareBy<ProductEntity> { stockBucketOrder(it.name) }
                .thenBy { it.name.trim().lowercase(Locale.getDefault()) }
        )
    }

    val indexMap = remember(filteredProducts) {
        val map = LinkedHashMap<Char, Int>()
        filteredProducts.forEachIndexed { idx, product ->
            val bucket = stockAlphaBucket(product.name)
            if (bucket !in map) map[bucket] = idx
        }
        map
    }
    val railSymbols = remember(indexMap) {
        if ('#' in indexMap) ('A'..'Z').toList() + '#' else ('A'..'Z').toList()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(Modifier.height(12.dp))

            // Clean header with Settings button (add/scan actions live in the Stock FAB)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Stock",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${products.size} items · ${lowStockProducts.size} low",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = if (lowStockProducts.isNotEmpty()) {
                            StoreTheme.semantics.warning
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("stock_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Store settings and backup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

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
                    .padding(horizontal = 16.dp)
                    .testTag("stock_search_input")
            )

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Black,
                                    0.90f to Color.Black,
                                    1.0f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) {
                    items(StockFilter.entries) { filter ->
                        val countSuffix = when (filter) {
                            StockFilter.TO_BUY -> if (lowStockProducts.isNotEmpty()) " (${lowStockProducts.size})" else ""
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
            }

            Spacer(Modifier.height(10.dp))

            if (products.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Inventory2,
                    title = "No products yet",
                    subtitle = "Tap the + button below to scan a barcode or add an item manually. You can also load starter items in Settings.",
                    illustration = {
                        SariSariMascotVector(
                            mood = MascotMood.SHELF_STOCK,
                            size = 116.dp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = bottomNavInset)
                )
            } else if (filteredProducts.isEmpty()) {
                val emptyTitle = if (activeFilter == StockFilter.TO_BUY) "Shelves are stocked" else "Nothing in this filter"
                val emptySub = if (activeFilter == StockFilter.TO_BUY) {
                    "Items at or below your low-stock alert ($lowStockThreshold pcs) appear here."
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
                        .padding(horizontal = 16.dp)
                        .padding(bottom = bottomNavInset)
                )
            } else {
                val showAlphaRail = filteredProducts.size >= 4
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = if (showAlphaRail) 30.dp else 16.dp,
                            bottom = bottomNavInset + 80.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredProducts, key = { it.id }) { product ->
                            StreamlinedStockCard(
                                product = product,
                                lowStockThreshold = lowStockThreshold,
                                onEdit = { onEditProduct(product) },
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
                                            Spacer(Modifier.width(12.dp))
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

                    if (showAlphaRail) {
                        AlphabetIndexRail(
                            symbols = railSymbols,
                            availableSymbols = indexMap.keys,
                            onSymbolSelected = { symbol ->
                                val targetIndex = indexMap[symbol]
                                    ?: railSymbols.dropWhile { it != symbol }
                                        .firstNotNullOfOrNull { indexMap[it] }
                                    ?: indexMap.values.lastOrNull()
                                if (targetIndex != null) {
                                    scope.launch { listState.scrollToItem(targetIndex) }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(top = 4.dp, end = 0.dp, bottom = bottomNavInset + 84.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun stockAlphaBucket(name: String): Char {
    val first = name.trim().firstOrNull()?.uppercaseChar() ?: return '#'
    return if (first in 'A'..'Z') first else '#'
}

private fun stockBucketOrder(name: String): Int =
    if (stockAlphaBucket(name) == '#') 1 else 0

@Composable
private fun StreamlinedStockCard(
    product: ProductEntity,
    lowStockThreshold: Int = 5,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val isOut = product.stockQty <= 0
    val isLow = product.stockQty <= lowStockThreshold
    val profit = product.sellingPriceCents - product.costPriceCents
    val stripeColor by animateColorAsState(
        targetValue = when {
            isOut -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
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
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .alpha(if (isOut) 0.45f else 1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .background(stripeColor)
                )

                val imageFile = remember(product.imagePath) {
                    product.imagePath?.let { File(it) }?.takeIf { it.exists() }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StoreTheme.semantics.cardSubtle,
                    border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
                    modifier = Modifier
                        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp)
                        .size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (imageFile != null) {
                            AsyncImage(
                                model = imageFile,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isOut && isLow) {
                            StatusBadge(
                                text = "LOW",
                                containerColor = StoreTheme.semantics.warningContainer,
                                contentColor = StoreTheme.semantics.warning
                            )
                        }
                    }

                    val profitColor = if (profit >= 0L) StoreTheme.semantics.profit else StoreTheme.semantics.danger
                    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    val primaryTextColor = MaterialTheme.colorScheme.onSurface
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = primaryTextColor, fontWeight = FontWeight.SemiBold)) {
                                append(product.sellingPriceCents.toPesoString())
                            }
                            withStyle(SpanStyle(color = secondaryTextColor)) {
                                append(" · Cost ${product.costPriceCents.toPesoString()} ")
                            }
                            withStyle(SpanStyle(color = profitColor, fontWeight = FontWeight.SemiBold)) {
                                append("(${profit.toPesoString(includeSign = true)})")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = product.stockQty.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = when {
                                isOut -> StoreTheme.semantics.danger
                                isLow -> StoreTheme.semantics.warning
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = "pcs left",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .testTag("stock_favorite_${product.id}")
                ) {
                    Icon(
                        imageVector = if (product.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (product.isFavorite) "Remove from Quick-Tap Grid" else "Pin to Quick-Tap Grid",
                        tint = if (product.isFavorite) StoreTheme.semantics.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Full-card subtle gray cover + emphasized centered pill when out of stock
            if (isOut) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f))
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StoreTheme.semantics.danger,
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.92f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = "Out of Stock",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}
