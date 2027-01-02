package com.example.sarisari.ui.sell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.repository.CartLine
import com.example.sarisari.ui.DebtorLedgerSummary
import com.example.sarisari.ui.RemovedCartItem
import com.example.sarisari.ui.components.DebtorPickerDialog
import com.example.sarisari.ui.components.MaxKeypadCents
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.PhilippineDenominationsCents
import com.example.sarisari.ui.components.PosNumericKeypad
import com.example.sarisari.ui.components.QuickKeyAction
import com.example.sarisari.ui.components.SummaryAmountCard
import com.example.sarisari.ui.components.applyKeypadDigit
import com.example.sarisari.ui.components.formatCentsForKeypad
import com.example.ui.theme.StoreTheme
import kotlin.math.abs
import kotlinx.coroutines.launch

private val PosPaymentOptions = listOf(PaymentType.CASH, PaymentType.UTANG)

/**
 * Full-screen grocery POS checkout page with a strictly locked bottom dock.
 * Band 1 (Top bar) and Band 3 (Toggle, Summary, Keypad, Confirm) use fixed heights
 * so adding products, typing digits, or switching Cash/Utang never causes layout shift.
 */
@Composable
fun CurrentSaleScreen(
    cartLines: List<CartLine>,
    pendingUndo: RemovedCartItem?,
    debtorLedgers: List<DebtorLedgerSummary>,
    onIncrement: (ProductEntity) -> Unit,
    onDecrement: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onUndoRemove: () -> Unit,
    onDismissUndo: () -> Unit,
    onClear: () -> Unit,
    onCheckout: (PaymentType, String?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var paymentType by remember { mutableStateOf(PaymentType.CASH) }
    var tenderedText by remember { mutableStateOf("") }
    var debtorName by remember { mutableStateOf("") }
    var showDebtorPicker by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val totalCents = remember(cartLines) { cartLines.sumOf { it.lineTotalCents } }
    val totalItems = remember(cartLines) { cartLines.sumOf { it.qty } }
    val typedTenderedCents = remember(tenderedText) { parsePesoToCents(tenderedText) }
    var displayedUndo by remember { mutableStateOf<RemovedCartItem?>(null) }
    if (pendingUndo != null) displayedUndo = pendingUndo

    // Dynamic Cash/Utang awareness: whenever an amount is entered, < total switches to Utang
    // and >= total switches to Cash. Blank input preserves the cashier's chosen toggle.
    LaunchedEffect(totalCents, typedTenderedCents) {
        if (typedTenderedCents != null) {
            paymentType = if (typedTenderedCents < totalCents) {
                PaymentType.UTANG
            } else {
                PaymentType.CASH
            }
        }
    }

    val isShortCash = paymentType == PaymentType.CASH &&
        typedTenderedCents != null &&
        typedTenderedCents < totalCents
    val effectiveIsUtang = paymentType == PaymentType.UTANG || isShortCash

    val shortCents = if (isShortCash) {
        (totalCents - (typedTenderedCents ?: 0L)).coerceAtLeast(0L)
    } else 0L
    val changeCents = if (paymentType == PaymentType.CASH && typedTenderedCents != null && typedTenderedCents >= totalCents) {
        typedTenderedCents - totalCents
    } else null

    val utangCashPaidCents = if (paymentType == PaymentType.UTANG) {
        (typedTenderedCents ?: 0L).coerceAtLeast(0L)
    } else 0L
    val utangBalanceCents = (totalCents - utangCashPaidCents).coerceAtLeast(0L)

    val effectiveTenderedCents = when (paymentType) {
        PaymentType.CASH -> typedTenderedCents ?: totalCents
        PaymentType.UTANG -> utangCashPaidCents
        PaymentType.GCASH -> typedTenderedCents ?: totalCents
    }

    val matchingDebtor = remember(debtorName, debtorLedgers) {
        val norm = debtorName.trim().lowercase()
        if (norm.isEmpty()) null else debtorLedgers.firstOrNull { it.debtor.normalizedName == norm }
    }

    val quickKeys = remember(paymentType, totalCents, typedTenderedCents, tenderedText) {
        buildQuickKeyColumn(
            paymentType = paymentType,
            totalCents = totalCents,
            typedTenderedCents = typedTenderedCents,
            isBlank = tenderedText.isEmpty()
        )
    }

    val listState = rememberLazyListState()
    val canScrollMore by remember { derivedStateOf { listState.canScrollForward } }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("current_sale_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // ── Band 1: Fixed Top Bar (56dp) on white surface ──────────────
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("current_sale_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Sell",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Current Sale",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StoreTheme.semantics.cardSubtle
                            ) {
                                Text(
                                    text = "$totalItems ${if (totalItems == 1) "item" else "items"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.testTag("clear_cart_button")
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelLarge,
                                color = StoreTheme.semantics.danger
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
                }
            }

            // ── Band 2: Flexible Receipt Product List (weight(1f)) ──────────
            // Expands/scrolls within remaining space; never shifts Band 3 below.
            // Undo banner overlays the top of Band 2 right below the header divider.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (cartLines.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Item removed",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Tap Undo above to restore it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("current_sale_receipt_list")
                    ) {
                        itemsIndexed(cartLines, key = { _, line -> line.product.id }) { index, line ->
                            SafeSwipeToDeleteRow(
                                onRemove = { onRemove(line.product.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .testTag("receipt_item_swipe_${line.product.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.background)
                                ) {
                                    ReceiptLineRow(
                                        line = line,
                                        onDecrement = { onDecrement(line.product.id) },
                                        onIncrement = { onIncrement(line.product) },
                                        onRemove = { onRemove(line.product.id) }
                                    )
                                    if (index < cartLines.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = StoreTheme.semantics.divider,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (canScrollMore) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(22.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                                    )
                                )
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = pendingUndo != null,
                    enter = slideInVertically(animationSpec = tween(200)) { -it } + fadeIn(tween(180)),
                    exit = slideOutVertically(animationSpec = tween(180)) { -it } + fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    displayedUndo?.let { removed ->
                        UndoRemovalBanner(
                            removed = removed,
                            onUndo = onUndoRemove,
                            onDismiss = onDismissUndo
                        )
                    }
                }
            }

            // ── Band 3: Strictly Anchored Bottom Checkout Dock ──────────────
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Slot A: Cash / Utang Segmented Toggle (fixed 48dp height)
                        PosPaymentSegmentedToggle(
                            selected = paymentType,
                            onSelect = { target ->
                                if (target == PaymentType.UTANG &&
                                    typedTenderedCents != null &&
                                    typedTenderedCents >= totalCents
                                ) {
                                    // Clear paid-in-full amount to ₱0 first so Utang starts clean and unpaid
                                    tenderedText = ""
                                } else if (target == PaymentType.CASH &&
                                    typedTenderedCents != null &&
                                    typedTenderedCents < totalCents
                                ) {
                                    // Clear partial amount back to blank (exact Cash) so toggle stays on Cash
                                    tenderedText = ""
                                }
                                paymentType = target
                            }
                        )

                        // Slot B: Fixed-Height Summary & Input Strip (fixed 82dp — zero shift)
                        val (statusText, statusColor) = resolveStatusLine(
                            paymentType = paymentType,
                            isBlank = tenderedText.isEmpty(),
                            changeCents = changeCents,
                            isShortCash = isShortCash,
                            shortCents = shortCents,
                            debtorName = debtorName,
                            matchingDebtor = matchingDebtor,
                            utangCashPaidCents = utangCashPaidCents,
                            utangBalanceCents = utangBalanceCents,
                            profitColor = StoreTheme.semantics.profit,
                            warningColor = StoreTheme.semantics.warning,
                            mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(0.95f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "TOTAL DUE",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                MoneyText(
                                    cents = totalCents,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(18.dp)
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFeatureSettings = "tnum",
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = statusColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Unified fixed 68dp right-aligned card for both Cash and Utang
                            val isUtangMode = paymentType == PaymentType.UTANG
                            val trimmedDebtor = debtorName.trim()
                            val creditLabel = if (utangCashPaidCents > 0L) "Kulang" else "Utang"
                            val cardLabel = if (isUtangMode) {
                                if (trimmedDebtor.isNotEmpty()) "Customer ($creditLabel) - $trimmedDebtor" else "Customer ($creditLabel)"
                            } else {
                                "Cash Received"
                            }
                            val cardContainer = when {
                                isUtangMode && trimmedDebtor.isEmpty() -> StoreTheme.semantics.warningContainer
                                isUtangMode -> StoreTheme.semantics.brandContainer
                                else -> MaterialTheme.colorScheme.background
                            }
                            val cardBorderColor = when {
                                isUtangMode && trimmedDebtor.isEmpty() -> StoreTheme.semantics.warning.copy(alpha = 0.65f)
                                isUtangMode -> MaterialTheme.colorScheme.primary
                                isShortCash -> StoreTheme.semantics.warning
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val cardLabelColor = when {
                                isUtangMode && trimmedDebtor.isEmpty() -> StoreTheme.semantics.warning
                                isUtangMode -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            SummaryAmountCard(
                                label = cardLabel,
                                amountText = if (tenderedText.isEmpty()) "₱0.00" else "₱$tenderedText",
                                isPlaceholder = tenderedText.isEmpty(),
                                containerColor = cardContainer,
                                borderColor = cardBorderColor,
                                labelColor = cardLabelColor,
                                onClick = if (isUtangMode) ({ showDebtorPicker = true }) else null,
                                modifier = Modifier
                                    .weight(1.05f)
                                    .height(68.dp)
                                    .testTag(if (isUtangMode) "open_debtor_picker_button" else "cash_tendered_input")
                            )
                        }

                        // Slot C: Fixed 4-Column Keypad + Quick Bills (210dp)
                        PosNumericKeypad(
                            quickKeys = quickKeys,
                            onDigit = { digit ->
                                val next = applyKeypadDigit(tenderedText, digit)
                                tenderedText = next
                                val nextCents = parsePesoToCents(next)
                                if (nextCents != null) {
                                    paymentType = if (nextCents < totalCents) {
                                        PaymentType.UTANG
                                    } else {
                                        PaymentType.CASH
                                    }
                                }
                            },
                            onBackspace = {
                                if (tenderedText.isNotEmpty()) {
                                    val next = tenderedText.dropLast(1)
                                    tenderedText = next
                                    val nextCents = parsePesoToCents(next)
                                    if (nextCents != null) {
                                        paymentType = if (nextCents < totalCents) {
                                            PaymentType.UTANG
                                        } else {
                                            PaymentType.CASH
                                        }
                                    }
                                }
                            },
                            onClear = { tenderedText = "" },
                            onQuickKey = { action ->
                                val next = when (action) {
                                    is QuickKeyAction.Exact -> formatCentsForKeypad(totalCents)
                                    is QuickKeyAction.Bill -> {
                                        val currentCents = parsePesoToCents(tenderedText) ?: 0L
                                        val updatedCents = (currentCents + action.cents).coerceAtMost(MaxKeypadCents)
                                        formatCentsForKeypad(updatedCents)
                                    }
                                    QuickKeyAction.Clear -> ""
                                }
                                tenderedText = next
                                val nextCents = parsePesoToCents(next)
                                if (nextCents != null) {
                                    paymentType = if (nextCents < totalCents) {
                                        PaymentType.UTANG
                                    } else {
                                        PaymentType.CASH
                                    }
                                }
                            }
                        )

                        // Slot D: Fixed Single-Line Confirm Button (52dp)
                        val isCartEmpty = cartLines.isEmpty()
                        val hasInsufficientStock = cartLines.any { it.product.stockQty <= 0 || it.qty > it.product.stockQty }
                        val needsDebtorFirst = !isCartEmpty && !hasInsufficientStock && effectiveIsUtang && debtorName.isBlank()
                        val buttonLabel = when {
                            isCartEmpty ->
                                "No items in sale"
                            hasInsufficientStock ->
                                "Adjust Over-Stock Items to Continue"
                            paymentType == PaymentType.UTANG && debtorName.isBlank() ->
                                if (utangCashPaidCents > 0L) {
                                    "Assign Customer · Kulang ${utangBalanceCents.toPesoString()}"
                                } else {
                                    "Select Customer to Save"
                                }
                            isShortCash && debtorName.isBlank() ->
                                "Assign Customer · Kulang ${shortCents.toPesoString()}"
                            isShortCash ->
                                "Paid ${effectiveTenderedCents.toPesoString()} · Kulang ${shortCents.toPesoString()}"
                            paymentType == PaymentType.UTANG ->
                                if (utangCashPaidCents > 0L) {
                                    "Paid ${utangCashPaidCents.toPesoString()} · Kulang ${utangBalanceCents.toPesoString()}"
                                } else {
                                    "Save to Utang · ${totalCents.toPesoString()}"
                                }
                            else ->
                                "Complete Sale · ${totalCents.toPesoString()}"
                        }

                        Button(
                            onClick = {
                                if (needsDebtorFirst) {
                                    showDebtorPicker = true
                                } else {
                                    val finalPaymentType = if (effectiveIsUtang) PaymentType.UTANG else PaymentType.CASH
                                    onCheckout(
                                        finalPaymentType,
                                        if (effectiveIsUtang) debtorName.trim() else null,
                                        effectiveTenderedCents
                                    )
                                }
                            },
                            enabled = !isCartEmpty && !hasInsufficientStock,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("confirm_sale_button")
                        ) {
                            Text(
                                text = buttonLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDebtorPicker) {
        DebtorPickerDialog(
            debtorLedgers = debtorLedgers,
            allowCreateNew = true,
            initialName = debtorName,
            onPick = { pickedName ->
                debtorName = pickedName
                showDebtorPicker = false
            },
            onDismiss = { showDebtorPicker = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear current sale?") },
            text = {
                Text(
                    "This removes all $totalItems ${if (totalItems == 1) "item" else "items"} from the current cart."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClear()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StoreTheme.semantics.danger,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_cart_button")
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ReceiptLineRow(
    line: CartLine,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit
) {
    val atStockLimit = line.qty >= line.product.stockQty
    val isOverStock = line.product.stockQty <= 0 || line.qty > line.product.stockQty
    val canDecrement = line.qty > 1
    val canIncrement = line.product.stockQty > 0 && line.qty < line.product.stockQty

    val subtitleText = when {
        line.product.stockQty <= 0 -> "Out of stock"
        isOverStock -> "Only ${line.product.stockQty} left"
        atStockLimit -> "${line.product.stockQty} in stock · Max"
        else -> "${line.product.stockQty} in stock"
    }
    val subtitleColor = when {
        isOverStock -> StoreTheme.semantics.danger
        atStockLimit -> StoreTheme.semantics.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag("cart_item_${line.product.id}")
    ) {
        // Line 1: Product name + stock subtitle on left, Line Total on right
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = line.product.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = line.lineTotalCents.toPesoString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }

        // Line 2 (slim): compact [- qty +] stepper, @ ₱X.XX chip, remove icon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(
                        color = StoreTheme.semantics.cardSubtle,
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clickable(enabled = canDecrement, onClick = onDecrement)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("cart_qty_minus_${line.product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease quantity",
                        tint = if (canDecrement) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "${line.qty}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clickable(enabled = canIncrement, onClick = onIncrement)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("cart_qty_plus_${line.product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase quantity",
                        tint = if (canIncrement) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Transparent,
                border = BorderStroke(0.5.dp, StoreTheme.semantics.divider)
            ) {
                Text(
                    text = "@ ${line.product.sellingPriceCents.toPesoString()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clickable(onClick = onRemove)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("cart_remove_${line.product.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${line.product.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun PosPaymentSegmentedToggle(
    selected: PaymentType,
    onSelect: (PaymentType) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StoreTheme.semantics.cardSubtle,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PosPaymentOptions.forEach { option ->
                val isActive = selected == option
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (isActive) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .testTag("payment_${option.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (option == PaymentType.CASH) "Cash" else "Utang",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun buildQuickKeyColumn(
    paymentType: PaymentType,
    totalCents: Long,
    typedTenderedCents: Long?,
    isBlank: Boolean
): List<QuickKeyAction> {
    return if (paymentType == PaymentType.CASH) {
        val exactHighlighted = isBlank || typedTenderedCents == totalCents
        val higherBills = PhilippineDenominationsCents.filter { it > totalCents }.take(2)
        val bills = if (higherBills.size == 2) {
            higherBills
        } else {
            val fallback = PhilippineDenominationsCents
                .filterNot { it in higherBills }
                .takeLast(2 - higherBills.size)
            (higherBills + fallback).sorted()
        }
        buildList {
            add(QuickKeyAction.Exact(highlighted = exactHighlighted))
            bills.forEach { add(QuickKeyAction.Bill(it)) }
            add(QuickKeyAction.Clear)
        }
    } else {
        val lowerBills = PhilippineDenominationsCents.filter { it < totalCents }.takeLast(3)
        buildList {
            lowerBills.forEach { add(QuickKeyAction.Bill(it)) }
            add(QuickKeyAction.Clear)
        }
    }
}

private fun resolveStatusLine(
    paymentType: PaymentType,
    isBlank: Boolean,
    changeCents: Long?,
    isShortCash: Boolean,
    shortCents: Long,
    debtorName: String,
    matchingDebtor: DebtorLedgerSummary?,
    utangCashPaidCents: Long,
    utangBalanceCents: Long,
    profitColor: Color,
    warningColor: Color,
    mutedColor: Color
): Pair<String, Color> {
    return when {
        paymentType == PaymentType.CASH && isBlank ->
            "Tap keypad or Exact" to mutedColor
        paymentType == PaymentType.CASH && isShortCash ->
            "Kulang ${shortCents.toPesoString()}" to warningColor
        paymentType == PaymentType.CASH && changeCents == 0L ->
            "Exact cash" to profitColor
        paymentType == PaymentType.CASH && changeCents != null && changeCents > 0L ->
            "Change ${changeCents.toPesoString()}" to profitColor
        paymentType == PaymentType.UTANG && debtorName.isBlank() ->
            if (utangCashPaidCents > 0L) {
                "Kulang ${utangBalanceCents.toPesoString()} · Pick customer" to warningColor
            } else {
                "Pick a customer name" to warningColor
            }
        paymentType == PaymentType.UTANG && matchingDebtor != null ->
            if (utangCashPaidCents > 0L) {
                "Kulang ${utangBalanceCents.toPesoString()} · Bal ${(matchingDebtor.balanceCents + utangBalanceCents).toPesoString()}" to warningColor
            } else {
                "New bal ${(matchingDebtor.balanceCents + utangBalanceCents).toPesoString()}" to warningColor
            }
        paymentType == PaymentType.UTANG ->
            if (utangCashPaidCents > 0L) {
                "Kulang ${utangBalanceCents.toPesoString()}" to warningColor
            } else {
                "Adds ${utangBalanceCents.toPesoString()} to Utang" to warningColor
            }
        else -> "" to mutedColor
    }
}

/**
 * Deliberate two-way swipe-to-delete row that ignores short high-velocity flicks.
 * Deletion arms strictly when dragged past 50% of row width, firing one subtle
 * haptic tick and popping the delete icon. Dragging back below 50% disarms cleanly.
 */
@Composable
private fun SafeSwipeToDeleteRow(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val latestOnRemove by rememberUpdatedState(onRemove)
    val offsetX = remember { Animatable(0f) }
    var rowWidthPx by remember { mutableFloatStateOf(0f) }
    var isDismissing by remember { mutableStateOf(false) }
    var wasArmed by remember { mutableStateOf(false) }

    val thresholdPx = rowWidthPx * 0.50f
    val isArmed = thresholdPx > 0f && abs(offsetX.value) >= thresholdPx
    val isDragging = abs(offsetX.value) > 0.5f
    val isSwipingRight = offsetX.value >= 0f

    LaunchedEffect(isArmed) {
        if (isArmed && !wasArmed && !isDismissing) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasArmed = isArmed
    }

    val bgColor by animateColorAsState(
        targetValue = when {
            isArmed -> StoreTheme.semantics.danger
            isDragging -> StoreTheme.semantics.dangerContainer
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 140),
        label = "swipe_bg_color"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isArmed) MaterialTheme.colorScheme.onError else StoreTheme.semantics.danger,
        animationSpec = tween(durationMillis = 140),
        label = "swipe_icon_tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = when {
            isArmed -> 1.2f
            isDragging -> 0.88f
            else -> 0.72f
        },
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe_icon_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { rowWidthPx = it.width.toFloat() }
            .clip(RoundedCornerShape(0.dp))
    ) {
        Box(
            contentAlignment = if (isSwipingRight) Alignment.CenterStart else Alignment.CenterEnd,
            modifier = Modifier
                .matchParentSize()
                .background(bgColor)
                .padding(horizontal = 20.dp)
        ) {
            if (isDragging) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove item",
                    tint = iconTint,
                    modifier = Modifier
                        .size(22.dp)
                        .scale(iconScale)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offsetX.value }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(label = "Remove item") {
                            if (!isDismissing) {
                                isDismissing = true
                                latestOnRemove()
                            }
                            true
                        }
                    )
                }
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = !isDismissing,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val maxDrag = if (rowWidthPx > 0f) rowWidthPx else 1000f
                            val next = (offsetX.value + delta).coerceIn(-maxDrag, maxDrag)
                            offsetX.snapTo(next)
                        }
                    },
                    onDragStopped = {
                        // Ignore velocity flicks below the 50% distance threshold.
                        if (thresholdPx > 0f && abs(offsetX.value) >= thresholdPx) {
                            isDismissing = true
                            val exitX = if (offsetX.value >= 0f) rowWidthPx else -rowWidthPx
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = exitX,
                                    animationSpec = tween(durationMillis = 160)
                                )
                                latestOnRemove()
                            }
                        } else {
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.78f,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                )
        ) {
            content()
        }
    }
}

@Composable
private fun UndoRemovalBanner(
    removed: RemovedCartItem,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val progress = remember(removed.token) { Animatable(1f) }
    LaunchedEffect(removed.token) {
        progress.snapTo(1f)
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 4000, easing = LinearEasing)
        )
    }

    val scope = rememberCoroutineScope()
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val offsetY = remember(removed.token) { Animatable(0f) }
    var bannerHeightPx by remember { mutableFloatStateOf(0f) }
    val dismissAlpha = (1f + (offsetY.value / (bannerHeightPx.coerceAtLeast(1f) * 1.4f))).coerceIn(0.2f, 1f)

    val qtySuffix = if (removed.qty > 1) " (×${removed.qty})" else ""

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { bannerHeightPx = it.height.toFloat() }
            .graphicsLayer {
                translationY = offsetY.value
                alpha = dismissAlpha
            }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    scope.launch {
                        val next = (offsetY.value + delta).coerceIn(-bannerHeightPx.coerceAtLeast(220f), 18f)
                        offsetY.snapTo(next)
                    }
                },
                onDragStopped = { velocity ->
                    val threshold = -(bannerHeightPx.coerceAtLeast(120f) * 0.35f)
                    if (offsetY.value <= threshold || velocity < -600f) {
                        scope.launch {
                            offsetY.animateTo(
                                targetValue = -bannerHeightPx.coerceAtLeast(180f),
                                animationSpec = tween(durationMillis = 130)
                            )
                            latestOnDismiss()
                        }
                    } else {
                        scope.launch {
                            offsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                }
            )
            .testTag("undo_remove_banner")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Removed ${removed.product.name}$qtySuffix",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.surface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onUndo,
                    modifier = Modifier.testTag("undo_remove_button")
                ) {
                    Text(
                        text = "Undo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = StoreTheme.semantics.brandContainer
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(StoreTheme.semantics.brandContainer)
                )
            }
        }
    }
}

