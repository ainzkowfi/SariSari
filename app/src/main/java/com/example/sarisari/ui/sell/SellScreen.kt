package com.example.sarisari.ui.sell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.repository.CartLine
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.DebtorLedgerSummary
import com.example.sarisari.ui.components.DebtorPickerDialog
import com.example.sarisari.ui.components.EmptyState
import com.example.sarisari.ui.components.HigCard
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.QtyStepper
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatusBadge
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val StorePaymentOptions = listOf(PaymentType.CASH, PaymentType.UTANG)

@Composable
fun SellScreen(
    storeName: String,
    products: List<ProductEntity>,
    cartLines: List<CartLine>,
    debtorLedgers: List<DebtorLedgerSummary>,
    recentSales: List<SaleEntity>,
    dailySalesGroups: List<DailySalesGroup>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onDecrementCart: (Long) -> Unit,
    onClearCart: () -> Unit,
    onCheckout: (PaymentType, String?, Long?) -> Unit,
    onSetFavorite: (Long, Boolean) -> Unit,
    onOpenReturn: (SaleEntity?) -> Unit,
    onOpenTicketForSale: (SaleEntity) -> Unit,
    onOpenDailyTicket: (DailySalesGroup) -> Unit,
    onOpenAddProduct: () -> Unit,
    onLoadStarterCatalog: () -> Unit,
    showRecentSheet: Boolean,
    onDismissRecentSheet: () -> Unit,
    bottomNavInset: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    var showCartSheet by remember { mutableStateOf(false) }
    var showQuickTapSheet by remember { mutableStateOf(false) }

    val cartQtyById = remember(cartLines) {
        cartLines.associate { it.product.id to it.qty }
    }
    val cartTotalCents = remember(cartLines) { cartLines.sumOf { it.lineTotalCents } }
    val cartItemCount = remember(cartLines) { cartLines.sumOf { it.qty } }

    // Prefill Quick-Tap Grid with all products that have NO SKU/barcode, plus any user-pinned items
    val quickTapProducts = remember(products) {
        products.filter { it.barcode == null || it.isFavorite }.sortedBy { it.name }
    }

    val displayedProducts = remember(products, quickTapProducts, searchQuery) {
        if (searchQuery.isBlank()) {
            quickTapProducts
        } else {
            val q = searchQuery.trim().lowercase()
            products.filter {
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

            // Pure calm header — History, Return, and Scan live inside the bottom-right FAB
            Text(
                text = storeName,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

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
                if (products.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.GridView,
                        title = "Quick-tap grid is empty",
                        subtitle = "Add items without a barcode (like ice or eggs) or load starter items — they automatically show here.",
                        actionLabel = "Add First Product",
                        onAction = onOpenAddProduct,
                        secondaryActionLabel = "Load Starter Items",
                        onSecondaryAction = onLoadStarterCatalog,
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = bottomNavInset)
                    )
                } else {
                    EmptyState(
                        icon = Icons.Rounded.GridView,
                        title = "No pinned items yet",
                        subtitle = "Items without a SKU show here automatically, or pin any product from Stock for 1-tap checkout.",
                        actionLabel = "Choose Items",
                        onAction = { showQuickTapSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = bottomNavInset)
                    )
                }
            } else if (displayedProducts.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No matching item",
                    subtitle = "Try another keyword or tap + below to scan a barcode.",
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
                    contentPadding = PaddingValues(bottom = if (cartItemCount > 0) bottomNavInset + 140.dp else bottomNavInset + 76.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(displayedProducts, key = { it.id }) { product ->
                        QuickTapProductCard(
                            product = product,
                            qtyInCart = cartQtyById[product.id] ?: 0,
                            onTap = { onAddToCart(product) }
                        )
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
                onClick = { showCartSheet = true },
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

    if (showCartSheet && cartLines.isNotEmpty()) {
        CartBottomSheet(
            cartLines = cartLines,
            debtorLedgers = debtorLedgers,
            onIncrement = onAddToCart,
            onDecrement = onDecrementCart,
            onClear = {
                onClearCart()
                showCartSheet = false
            },
            onCheckout = { paymentType, debtorName, tenderedCents ->
                onCheckout(paymentType, debtorName, tenderedCents)
                showCartSheet = false
            },
            onDismiss = { showCartSheet = false }
        )
    }

    if (showRecentSheet) {
        RecentSalesSheet(
            recentSales = recentSales,
            dailySalesGroups = dailySalesGroups,
            onSelectSale = { sale ->
                onDismissRecentSheet()
                onOpenTicketForSale(sale)
            },
            onSelectDailyGroup = { group ->
                onDismissRecentSheet()
                onOpenDailyTicket(group)
            },
            onRefundSale = { sale ->
                onDismissRecentSheet()
                onOpenReturn(sale)
            },
            onDismiss = onDismissRecentSheet
        )
    }

    if (showQuickTapSheet) {
        ManageQuickTapSheet(
            products = products,
            onToggleFavorite = onSetFavorite,
            onAddNewProduct = {
                showQuickTapSheet = false
                onOpenAddProduct()
            },
            onDismiss = { showQuickTapSheet = false }
        )
    }
}

/**
 * Fixed-height badge row + constant border width prevents any layout jump/shift
 * when tapping a product to add it to cart (qty 0 -> 1).
 */
@Composable
private fun QuickTapProductCard(
    product: ProductEntity,
    qtyInCart: Int,
    onTap: () -> Unit
) {
    val isLow = product.stockQty <= product.reorderThreshold
    val isOut = product.stockQty <= 0

    Surface(
        onClick = onTap,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (qtyInCart > 0) MaterialTheme.colorScheme.primary else StoreTheme.semantics.divider
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_tile_${product.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Constant 24.dp height guarantees card height & text position never shift on click
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (product.isFavorite && product.barcode != null) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Pinned",
                            tint = StoreTheme.semantics.warning,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    when {
                        product.barcode == null -> StatusBadge(
                            text = "NO SKU",
                            containerColor = StoreTheme.semantics.brandContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                        isOut -> StatusBadge(
                            text = "OUT",
                            containerColor = StoreTheme.semantics.dangerContainer,
                            contentColor = StoreTheme.semantics.danger
                        )
                        isLow -> StatusBadge(
                            text = "LOW",
                            containerColor = StoreTheme.semantics.warningContainer,
                            contentColor = StoreTheme.semantics.warning
                        )
                    }
                }

                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qtyInCart > 0) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = qtyInCart.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(40.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                MoneyText(
                    cents = product.sellingPriceCents,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${product.stockQty} left",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = when {
                        isOut -> StoreTheme.semantics.danger
                        isLow -> StoreTheme.semantics.warning
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CartBottomSheet(
    cartLines: List<CartLine>,
    debtorLedgers: List<DebtorLedgerSummary>,
    onIncrement: (ProductEntity) -> Unit,
    onDecrement: (Long) -> Unit,
    onClear: () -> Unit,
    onCheckout: (PaymentType, String?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentType by remember { mutableStateOf(PaymentType.CASH) }
    var cashTenderedText by remember { mutableStateOf("") }
    var debtorName by remember { mutableStateOf("") }
    var showDebtorPicker by remember { mutableStateOf(false) }

    val totalCents = cartLines.sumOf { it.lineTotalCents }
    val profitCents = cartLines.sumOf { it.lineProfitCents }
    val typedTenderedCents = parsePesoToCents(cashTenderedText)

    // Short cash automatically splits remaining unpaid amount into Utang
    val isShortCash = paymentType == PaymentType.CASH && typedTenderedCents != null && typedTenderedCents < totalCents
    val needsDebtorName = paymentType == PaymentType.UTANG || isShortCash

    val effectiveTenderedCents = when (paymentType) {
        PaymentType.UTANG -> 0L
        PaymentType.CASH, PaymentType.GCASH -> typedTenderedCents ?: totalCents
    }
    val changeCents = typedTenderedCents?.let { it - totalCents }
    val shortCents = if (isShortCash) (totalCents - (typedTenderedCents ?: 0L)).coerceAtLeast(0L) else 0L

    val matchingDebtor = remember(debtorName, debtorLedgers) {
        val norm = debtorName.trim().lowercase()
        if (norm.isEmpty()) null else debtorLedgers.firstOrNull { it.debtor.normalizedName == norm }
    }
    val canComplete = !needsDebtorName || debtorName.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Current Sale", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onClear) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", color = StoreTheme.semantics.danger)
                }
            }

            cartLines.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = line.product.name,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        MoneyText(
                            cents = line.lineTotalCents,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    QtyStepper(
                        qty = line.qty,
                        onDecrement = { onDecrement(line.product.id) },
                        onIncrement = { onIncrement(line.product) }
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
            }

            Spacer(Modifier.height(12.dp))

            // Payment options: Cash and Utang only
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StorePaymentOptions.forEach { pt ->
                    FilterChip(
                        selected = paymentType == pt,
                        onClick = { paymentType = pt },
                        label = { Text(pt.name, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("payment_${pt.name.lowercase()}")
                    )
                }
            }

            if (paymentType == PaymentType.CASH) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = cashTenderedText,
                    onValueChange = { cashTenderedText = it },
                    label = { Text("Money given (blank = exact)") },
                    prefix = { Text("₱") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cash_tendered_input")
                )

                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = cashTenderedText.isEmpty() || typedTenderedCents == totalCents,
                        onClick = { cashTenderedText = "%.2f".format(totalCents / 100.0) },
                        label = { Text("Exact", style = MaterialTheme.typography.labelMedium) }
                    )
                    listOf(2000L, 5000L, 10000L, 20000L, 50000L, 100000L)
                        .filter { it >= totalCents }
                        .take(4)
                        .forEach { billCents ->
                            FilterChip(
                                selected = typedTenderedCents == billCents,
                                onClick = { cashTenderedText = (billCents / 100L).toString() },
                                label = {
                                    Text(
                                        text = "₱${billCents / 100L}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                }

                if (changeCents != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (changeCents >= 0L) {
                            "Change: ${changeCents.toPesoString()}"
                        } else {
                            "Short by ${(-changeCents).toPesoString()} · Add debtor name for Utang"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (changeCents >= 0L) StoreTheme.semantics.profit else StoreTheme.semantics.warning
                    )
                }
            }

            // Show Utang debtor name input for full Utang OR when cash given is less than total
            if (needsDebtorName) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = debtorName,
                        onValueChange = { debtorName = it },
                        label = {
                            Text(if (isShortCash) "Debtor name for unpaid balance *" else "Debtor name *")
                        },
                        placeholder = { Text("e.g. Ate Anna") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("utang_debtor_name_input")
                    )
                    OutlinedButton(
                        onClick = { showDebtorPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("open_debtor_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PeopleOutline,
                            contentDescription = "Choose existing debtor",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Pick", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (debtorName.isNotBlank()) {
                    val amountToAdd = if (isShortCash) shortCents else totalCents
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StoreTheme.semantics.warningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (matchingDebtor != null) {
                                "Adds ${amountToAdd.toPesoString()} to ${matchingDebtor.debtor.name}'s Utang · New balance ${(matchingDebtor.balanceCents + amountToAdd).toPesoString()}"
                            } else {
                                "Creates Utang record for ${debtorName.trim()} (${amountToAdd.toPesoString()})"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = StoreTheme.semantics.warning,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Due",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Est. profit ${profitCents.toPesoString(includeSign = true)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = StoreTheme.semantics.profit
                    )
                }
                MoneyText(
                    cents = totalCents,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onCheckout(
                        paymentType,
                        if (needsDebtorName) debtorName.trim() else null,
                        effectiveTenderedCents
                    )
                },
                enabled = canComplete,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_sale_button")
            ) {
                Text(
                    text = when {
                        isShortCash -> "Paid ${effectiveTenderedCents.toPesoString()} + Utang ${shortCents.toPesoString()}"
                        paymentType == PaymentType.UTANG -> "Save to Utang · ${totalCents.toPesoString()}"
                        else -> "Complete Sale · ${totalCents.toPesoString()}"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDebtorPicker) {
        DebtorPickerDialog(
            debtorLedgers = debtorLedgers,
            onPick = { pickedName ->
                debtorName = pickedName
                showDebtorPicker = false
            },
            onDismiss = { showDebtorPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageQuickTapSheet(
    products: List<ProductEntity>,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onAddNewProduct: () -> Unit,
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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Quick-Tap Grid", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onAddNewProduct) {
                    Text("+ New")
                }
            }
            Text(
                text = "Items without a SKU appear automatically. Pin any barcode item below to add it too.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            if (products.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.GridView,
                    title = "No products in Stock yet",
                    subtitle = "Add your products first, then come back to pin your favorites.",
                    actionLabel = "Add Product",
                    onAction = onAddNewProduct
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
                        .height(320.dp)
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
                                    text = "${prod.sellingPriceCents.toPesoString()} · ${prod.stockQty} left${if (isNoSku) " · No SKU (auto)" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prod.isFavorite || isNoSku,
                                enabled = !isNoSku,
                                onCheckedChange = { onToggleFavorite(prod.id, it) }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecentSalesSheet(
    recentSales: List<SaleEntity>,
    dailySalesGroups: List<DailySalesGroup>,
    onSelectSale: (SaleEntity) -> Unit,
    onSelectDailyGroup: (DailySalesGroup) -> Unit,
    onRefundSale: (SaleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Tickets History, 1 = Daily Tickets

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Sales History", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        label = { Text("Receipts", style = MaterialTheme.typography.labelMedium) }
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        label = { Text("Daily", style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (recentSales.isEmpty()) {
                Text(
                    text = "No sales logged yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else if (activeTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recentSales, key = { it.id }) { sale ->
                        val isUtang = sale.paymentType == PaymentType.UTANG
                        HigCard(
                            onClick = { onSelectSale(sale) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sale_history_row_${sale.id}"),
                            containerColor = MaterialTheme.colorScheme.background
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Ticket #${sale.id.toString().padStart(4, '0')}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        StatusBadge(
                                            text = if (isUtang && sale.debtorName != null) "UTANG · ${sale.debtorName}" else "CASH",
                                            containerColor = if (isUtang) {
                                                StoreTheme.semantics.warningContainer
                                            } else {
                                                StoreTheme.semantics.brandContainer
                                            },
                                            contentColor = if (isUtang) {
                                                StoreTheme.semantics.warning
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${timeFmt.format(Date(sale.timestamp))} · Tap for ticket",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MoneyText(
                                    cents = sale.totalAmountCents,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                IconButton(
                                    onClick = { onRefundSale(sale) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Undo,
                                        contentDescription = "Refund or return sale",
                                        tint = StoreTheme.semantics.warning
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(dailySalesGroups, key = { it.dayKey }) { group ->
                        HigCard(
                            onClick = { onSelectDailyGroup(group) },
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.background
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = group.displayLabel,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${group.itemsSold.sumOf { it.totalQty }} pcs · ${group.transactionCount} sale${if (group.transactionCount == 1) "" else "s"} · Tap for full ticket",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                MoneyText(
                                    cents = group.totalSalesCents,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
