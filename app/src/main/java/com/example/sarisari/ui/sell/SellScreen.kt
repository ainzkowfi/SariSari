package com.example.sarisari.ui.sell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.repository.CartLine
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.components.EmptyState
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatusBadge
import com.example.sarisari.ui.insights.HottestPeriod
import com.example.sarisari.ui.insights.buildTopHottestProducts
import com.example.sarisari.ui.onboarding.MascotMood
import com.example.sarisari.ui.onboarding.SariSariMascotVector
import com.example.ui.theme.CardPriceStyle
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.StoreTheme
import java.io.File

@Composable
fun SellScreen(
    storeName: String,
    products: List<ProductEntity>,
    dailySalesGroups: List<DailySalesGroup> = emptyList(),
    cartLines: List<CartLine>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onDecrementFromCart: (Long) -> Unit = {},
    onSetCartQty: (ProductEntity, Int) -> Unit = { _, _ -> },
    onOpenCurrentSale: () -> Unit,
    onSetFavorite: (Long, Boolean) -> Unit,
    onOpenAddProduct: () -> Unit,
    onOpenSettings: () -> Unit,
    lowStockThreshold: Int = 5,
    bottomNavInset: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    var showQuickTapSheet by remember { mutableStateOf(false) }
    var qtyDialogProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val cartQtyById = remember(cartLines) {
        cartLines.associate { it.product.id to it.qty }
    }
    val cartTotalCents = remember(cartLines) { cartLines.sumOf { it.lineTotalCents } }
    val cartItemCount = remember(cartLines) { cartLines.sumOf { it.qty } }

    // Top 4 best-selling live products across recorded sales (shown first when not searching)
    val topSellingProducts = remember(products, dailySalesGroups) {
        resolveTopSellingProducts(
            products = products,
            dailySalesGroups = dailySalesGroups,
            limit = 4
        )
    }

    // Quick-Tap Grid displays items toggled on (No-SKU items default to ON when created, toggleable OFF anytime)
    val quickTapProducts = remember(products) {
        filterQuickTapProducts(products)
    }

    val displayedProducts = remember(products, quickTapProducts, searchQuery) {
        if (searchQuery.isBlank()) {
            quickTapProducts
        } else {
            val q = searchQuery.trim().lowercase()
            products.filter {
                it.name.lowercase().contains(q) ||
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

            // Clean store title header with Settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("sell_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Store settings and backup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Full-width search input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = "Search any item or barcode",
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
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
                    .testTag("sell_search_input")
            )

            Spacer(Modifier.height(14.dp))

            val gridBottomPadding = if (cartItemCount > 0) bottomNavInset + 148.dp else bottomNavInset + 80.dp

            if (searchQuery.isBlank() && topSellingProducts.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = gridBottomPadding),
                    modifier = Modifier.weight(1f)
                ) {
                    item(key = "header_top_selling", span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(
                            title = "Top Selling",
                            modifier = Modifier.testTag("top_selling_section_header")
                        )
                    }
                    items(topSellingProducts, key = { "top_${it.id}" }) { product ->
                        QuickTapProductCard(
                            product = product,
                            qtyInCart = cartQtyById[product.id] ?: 0,
                            lowStockThreshold = lowStockThreshold,
                            tileTestTag = "top_selling_tile_${product.id}",
                            onTap = { onAddToCart(product) },
                            onDecrement = { onDecrementFromCart(product.id) },
                            onOpenQtyEditor = { qtyDialogProduct = product }
                        )
                    }

                    item(key = "header_quick_tap", span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            SectionHeader(
                                title = "Quick-Tap Grid",
                                trailing = {
                                    TextButton(
                                        onClick = { showQuickTapSheet = true },
                                        modifier = Modifier.testTag("edit_quick_tap_button")
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit Grid", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            )
                        }
                    }

                    if (quickTapProducts.isEmpty()) {
                        item(key = "empty_quick_tap", span = { GridItemSpan(maxLineSpan) }) {
                            EmptyState(
                                icon = Icons.Rounded.GridView,
                                title = "No pinned items yet",
                                subtitle = "Click Edit Grid on the top right to add products. No SKU products will be added automatically.",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(quickTapProducts, key = { "qt_${it.id}" }) { product ->
                            QuickTapProductCard(
                                product = product,
                                qtyInCart = cartQtyById[product.id] ?: 0,
                                lowStockThreshold = lowStockThreshold,
                                onTap = { onAddToCart(product) },
                                onDecrement = { onDecrementFromCart(product.id) },
                                onOpenQtyEditor = { qtyDialogProduct = product }
                            )
                        }
                    }
                }
            } else {
                SectionHeader(
                    title = if (searchQuery.isBlank()) "Quick-Tap Grid" else "Results (${displayedProducts.size})",
                    trailing = {
                        if (searchQuery.isBlank()) {
                            TextButton(
                                onClick = { showQuickTapSheet = true },
                                modifier = Modifier.testTag("edit_quick_tap_button")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit Grid", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            TextButton(onClick = onOpenAddProduct) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Item", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                )
                Spacer(Modifier.height(6.dp))

                if (searchQuery.isBlank() && quickTapProducts.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.GridView,
                        title = if (products.isEmpty()) "Quick-tap grid is empty" else "No pinned items yet",
                        subtitle = "Click Edit Grid on the top right to add products. No SKU products will be added automatically.",
                        illustration = {
                            SariSariMascotVector(
                                mood = MascotMood.WELCOME_WAVE,
                                size = 116.dp
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = bottomNavInset)
                    )
                } else if (displayedProducts.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "No matching item",
                        subtitle = "Try another keyword or tap the scan button below.",
                        actionLabel = "Clear Search",
                        onAction = { onSearchChange("") },
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = bottomNavInset)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = gridBottomPadding),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(displayedProducts, key = { it.id }) { product ->
                            QuickTapProductCard(
                                product = product,
                                qtyInCart = cartQtyById[product.id] ?: 0,
                                lowStockThreshold = lowStockThreshold,
                                onTap = { onAddToCart(product) },
                                onDecrement = { onDecrementFromCart(product.id) },
                                onOpenQtyEditor = { qtyDialogProduct = product }
                            )
                        }
                    }
                }
            }
        }

        // Pinned Cart Checkout Bar floating cleanly above the floating bottom navbar
        AnimatedVisibility(
            visible = cartItemCount > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomNavInset)
        ) {
            Surface(
                onClick = onOpenCurrentSale,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("charge_bar_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cartItemCount.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        MoneyText(
                            cents = cartTotalCents,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(
                        text = "Charge →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    if (showQuickTapSheet) {
        ManageQuickTapSheet(
            products = products,
            onToggleFavorite = onSetFavorite,
            onDismiss = { showQuickTapSheet = false }
        )
    }

    qtyDialogProduct?.let { selected ->
        val latest = products.firstOrNull { it.id == selected.id } ?: selected
        QuickQtyDialog(
            product = latest,
            currentQty = cartQtyById[latest.id] ?: 0,
            onApplyQty = { qty ->
                onSetCartQty(latest, qty)
                qtyDialogProduct = null
            },
            onRemove = {
                onSetCartQty(latest, 0)
                qtyDialogProduct = null
            },
            onDismiss = { qtyDialogProduct = null }
        )
    }
}

/**
 * Uniform fixed-height photo tile + constant border width prevents jagged rows and
 * eliminates any layout jump when tapping a product to add it to cart (qty 0 -> 1).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickTapProductCard(
    product: ProductEntity,
    qtyInCart: Int,
    lowStockThreshold: Int = 5,
    tileTestTag: String = "product_tile_${product.id}",
    onTap: () -> Unit,
    onDecrement: () -> Unit,
    onOpenQtyEditor: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLow = product.stockQty <= lowStockThreshold
    val isOut = product.stockQty <= 0
    val imageFile = remember(product.imagePath) {
        product.imagePath?.let { File(it) }?.takeIf { it.exists() }
    }
    var imageFailed by remember(product.imagePath) { mutableStateOf(false) }
    val showPhoto = imageFile != null && !imageFailed
    val cardShape = RoundedCornerShape(18.dp)

    Surface(
        shape = cardShape,
        color = when {
            isOut && !showPhoto -> StoreTheme.semantics.dangerContainer
            else -> StoreTheme.semantics.cardSubtle
        },
        border = BorderStroke(
            width = if (isOut) 1.5.dp else 2.dp,
            color = when {
                qtyInCart > 0 -> MaterialTheme.colorScheme.primary
                isOut -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                else -> StoreTheme.semantics.divider
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(cardShape)
            .testTag(tileTestTag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Dimmed product card content wrapper (handles tap +1 and long-press quick qty edit)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onTap,
                        onLongClick = {
                            if (!isOut) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenQtyEditor()
                            }
                        }
                    )
                    .alpha(if (isOut) 0.45f else 1f)
            ) {
                // Layer 1: Full-bleed product photo OR centered generalized product icon placeholder
                if (showPhoto) {
                    AsyncImage(
                        model = imageFile,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        onError = { imageFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = if (isOut) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f)
                            },
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                // Layer 2: Smooth bottom dark scrim gradient (photo cards only)
                if (showPhoto) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.70f)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.35f to InkPrimary.copy(alpha = 0.36f),
                                    0.72f to InkPrimary.copy(alpha = 0.80f),
                                    1.0f to InkPrimary.copy(alpha = 0.92f)
                                )
                            )
                    )
                }

                // Layer 3: Bottom text block (name, bold peso price, remaining stock)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = when {
                            showPhoto -> Color.White
                            isOut -> StoreTheme.semantics.danger
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        MoneyText(
                            cents = product.sellingPriceCents,
                            style = CardPriceStyle,
                            color = when {
                                showPhoto -> Color.White
                                isOut -> StoreTheme.semantics.danger
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${product.stockQty} left",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = if (showPhoto) FontWeight.Medium else FontWeight.Normal
                            ),
                            color = when {
                                showPhoto && isOut -> StoreTheme.semantics.dangerContainer
                                showPhoto && isLow -> StoreTheme.semantics.warningContainer
                                showPhoto -> Color.White.copy(alpha = 0.88f)
                                isOut -> StoreTheme.semantics.danger
                                isLow -> StoreTheme.semantics.warning
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }



            // Layer 5a: Floating top-left low-stock pill (hidden while in cart so it never collides with −)
            if (!isOut && isLow && qtyInCart == 0) {
                StatusBadge(
                    text = "LOW",
                    containerColor = StoreTheme.semantics.warningContainer,
                    contentColor = StoreTheme.semantics.warning,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
            }

            // Layer 5b: Floating top-left decrement button and top-right tappable qty badge when in cart
            if (qtyInCart > 0) {
                Box(
                    contentAlignment = Alignment.TopStart,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(48.dp)
                        .clickable(
                            role = Role.Button,
                            onClick = onDecrement
                        )
                        .testTag("product_tile_minus_${product.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (qtyInCart == 1) {
                                StoreTheme.semantics.danger.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            }
                        ),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = if (qtyInCart == 1) {
                                    "Remove ${product.name} from cart"
                                } else {
                                    "Decrease ${product.name} quantity"
                                },
                                tint = if (qtyInCart == 1) {
                                    StoreTheme.semantics.danger
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopEnd,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .clickable(
                            role = Role.Button,
                            onClick = onOpenQtyEditor
                        )
                        .testTag("product_tile_qty_${product.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.92f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = qtyInCart.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // Full-card subtle gray cover + emphasized centered pill when out of stock
            if (isOut) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageQuickTapSheet(
    products: List<ProductEntity>,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(products, query) {
        if (query.isBlank()) products
        else products.filter { it.name.lowercase().contains(query.trim().lowercase()) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            Text(text = "Quick-Tap Grid", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "No-SKU items are added automatically. Toggle any product on or off for 1-tap checkout.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            if (products.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.GridView,
                    title = "No products in Stock yet",
                    subtitle = "Add products in the Stock tab first, then come back to manage your Quick-Tap Grid.",
                    modifier = Modifier.weight(1f, fill = false)
                )
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter items...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 120.dp, max = 320.dp)
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        val isNoSku = prod.barcode == null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prod.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${prod.sellingPriceCents.toPesoString()} · ${prod.stockQty} left${if (isNoSku) " · No SKU" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prod.isFavorite,
                                onCheckedChange = { onToggleFavorite(prod.id, it) },
                                modifier = Modifier.testTag("quick_tap_switch_${prod.id}")
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Done", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

internal fun filterQuickTapProducts(products: List<ProductEntity>): List<ProductEntity> =
    products.filter { it.isFavorite }.sortedBy { it.name }

internal fun resolveTopSellingProducts(
    products: List<ProductEntity>,
    dailySalesGroups: List<DailySalesGroup>,
    limit: Int = 4
): List<ProductEntity> {
    if (limit <= 0 || products.isEmpty() || dailySalesGroups.isEmpty()) return emptyList()
    val productById = products.associateBy { it.id }
    val ranked = buildTopHottestProducts(
        dailySalesGroups = dailySalesGroups,
        period = HottestPeriod.ALL,
        limit = Int.MAX_VALUE
    )
    return ranked.mapNotNull { productById[it.productId] }.take(limit)
}
