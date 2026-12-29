package com.example.sarisari.ui.sell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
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
import com.example.sarisari.ui.components.DebtorPickerDialog
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.QtyStepper
import com.example.ui.theme.StoreTheme

private val PosPaymentOptions = listOf(PaymentType.CASH, PaymentType.UTANG)
private val BillDenominationsCents = listOf(2000L, 5000L, 10000L, 20000L, 50000L, 100000L)

private sealed interface QuickKeyAction {
    val label: String
    val highlighted: Boolean

    data class Exact(override val label: String = "Exact", override val highlighted: Boolean) : QuickKeyAction
    data class Zero(override val label: String = "₱0", override val highlighted: Boolean) : QuickKeyAction
    data class Bill(val cents: Long, override val highlighted: Boolean) : QuickKeyAction {
        override val label: String = "₱${cents / 100L}"
    }
    data object Clear : QuickKeyAction {
        override val label: String = "Clear"
        override val highlighted: Boolean = false
    }
}

/**
 * Full-screen grocery POS checkout page with a strictly locked bottom dock.
 * Band 1 (Top bar) and Band 3 (Toggle, Summary, Keypad, Confirm) use fixed heights
 * so adding products, typing digits, or switching Cash/Utang never causes layout shift.
 */
@Composable
fun CurrentSaleScreen(
    cartLines: List<CartLine>,
    debtorLedgers: List<DebtorLedgerSummary>,
    onIncrement: (ProductEntity) -> Unit,
    onDecrement: (Long) -> Unit,
    onClear: () -> Unit,
    onCheckout: (PaymentType, String?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var paymentType by remember { mutableStateOf(PaymentType.CASH) }
    var tenderedText by remember { mutableStateOf("") }
    var debtorName by remember { mutableStateOf("") }
    var showDebtorPicker by remember { mutableStateOf(false) }

    val totalCents = remember(cartLines) { cartLines.sumOf { it.lineTotalCents } }
    val totalItems = remember(cartLines) { cartLines.sumOf { it.qty } }
    val typedTenderedCents = remember(tenderedText) { parsePesoToCents(tenderedText) }

    // Return to Sell cleanly if the cart becomes empty (e.g. decremented final item)
    LaunchedEffect(cartLines.isEmpty()) {
        if (cartLines.isEmpty()) onDismiss()
    }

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

    val utangDownpaymentCents = if (paymentType == PaymentType.UTANG) {
        (typedTenderedCents ?: 0L).coerceAtLeast(0L)
    } else 0L
    val utangBalanceCents = (totalCents - utangDownpaymentCents).coerceAtLeast(0L)

    val effectiveTenderedCents = when (paymentType) {
        PaymentType.CASH -> typedTenderedCents ?: totalCents
        PaymentType.UTANG -> utangDownpaymentCents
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
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // ── Band 1: Fixed Top Bar (56dp) ────────────────────────────────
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
                    onClick = {
                        onClear()
                        onDismiss()
                    },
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

            // ── Band 2: Flexible Receipt Product List (weight(1f)) ──────────
            // Expands/scrolls within remaining space; never shifts Band 3 below.
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StoreTheme.semantics.cardSubtle.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ITEM",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "QTY · LINE TOTAL",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("current_sale_receipt_list")
                        ) {
                            items(cartLines, key = { it.product.id }) { line ->
                                ReceiptLineRow(
                                    line = line,
                                    onDecrement = { onDecrement(line.product.id) },
                                    onIncrement = { onIncrement(line.product) }
                                )
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = StoreTheme.semantics.divider,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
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
                                            listOf(Color.Transparent, MaterialTheme.colorScheme.surface)
                                        )
                                    )
                            )
                        }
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

                            // Same fixed 68dp slot for Cash read-only display OR Utang debtor button
                            if (paymentType == PaymentType.CASH) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = if (isShortCash) StoreTheme.semantics.warning else MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1.05f)
                                        .height(68.dp)
                                        .testTag("cash_tendered_input")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = "CASH RECEIVED",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (tenderedText.isEmpty()) "₱0.00" else "₱$tenderedText",
                                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                            color = if (tenderedText.isEmpty()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = { showDebtorPicker = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (debtorName.isBlank()) {
                                        StoreTheme.semantics.warningContainer
                                    } else {
                                        StoreTheme.semantics.brandContainer
                                    },
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = if (debtorName.isBlank()) {
                                            StoreTheme.semantics.warning.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1.05f)
                                        .height(68.dp)
                                        .testTag("open_debtor_picker_button")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (tenderedText.isNotEmpty()) "UTANG · DP" else "CUSTOMER (UTANG)",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    letterSpacing = 0.3.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = if (debtorName.isBlank()) {
                                                    StoreTheme.semantics.warning
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (tenderedText.isNotEmpty()) {
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "₱$tenderedText",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PeopleOutline,
                                                contentDescription = null,
                                                tint = if (debtorName.isBlank()) {
                                                    StoreTheme.semantics.warning
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = debtorName.ifBlank { "Select name" },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (debtorName.isBlank()) {
                                                    StoreTheme.semantics.warning
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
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
                                    is QuickKeyAction.Zero -> ""
                                    is QuickKeyAction.Bill -> (action.cents / 100L).toString()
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
                        val needsDebtorFirst = effectiveIsUtang && debtorName.isBlank()
                        val buttonLabel = when {
                            paymentType == PaymentType.UTANG && debtorName.isBlank() ->
                                "Select Customer to Save"
                            isShortCash && debtorName.isBlank() ->
                                "Assign Debtor · Short ${shortCents.toPesoString()}"
                            isShortCash ->
                                "Paid ${effectiveTenderedCents.toPesoString()} + Utang ${shortCents.toPesoString()}"
                            paymentType == PaymentType.UTANG ->
                                if (utangDownpaymentCents > 0L) {
                                    "DP ${utangDownpaymentCents.toPesoString()} + Utang ${utangBalanceCents.toPesoString()}"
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
                                    onDismiss()
                                }
                            },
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
}

@Composable
private fun ReceiptLineRow(
    line: CartLine,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = line.product.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            MoneyText(
                cents = line.lineTotalCents,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${line.product.sellingPriceCents.toPesoString()} / pc",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            QtyStepper(
                qty = line.qty,
                onDecrement = onDecrement,
                onIncrement = onIncrement
            )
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PosNumericKeypad(
    quickKeys: List<QuickKeyAction>,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onQuickKey: (QuickKeyAction) -> Unit
) {
    val digitRows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "⌫")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        digitRows.forEachIndexed { rowIndex, rowKeys ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowKeys.forEach { key ->
                    if (key == "⌫") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StoreTheme.semantics.cardSubtle,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    role = Role.Button,
                                    onClick = onBackspace,
                                    onLongClick = onClear
                                )
                                .testTag("keypad_backspace")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Backspace (hold to clear)",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = { onDigit(key) },
                            shape = RoundedCornerShape(12.dp),
                            color = StoreTheme.semantics.cardSubtle,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .testTag("keypad_${if (key == ".") "dot" else key}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                val quickAction = quickKeys.getOrElse(rowIndex) { QuickKeyAction.Clear }
                Surface(
                    onClick = { onQuickKey(quickAction) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (quickAction.highlighted) {
                        StoreTheme.semantics.brandContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (quickAction.highlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            StoreTheme.semantics.divider
                        }
                    ),
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxSize()
                        .testTag("keypad_quick_$rowIndex")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = quickAction.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (quickAction.highlighted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1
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
        val bills = BillDenominationsCents
            .filter { it > totalCents }
            .take(3)
            .map { QuickKeyAction.Bill(it, highlighted = typedTenderedCents == it) }
        buildList {
            add(QuickKeyAction.Exact(highlighted = exactHighlighted))
            addAll(bills)
            while (size < 4) add(QuickKeyAction.Clear)
        }
    } else {
        val partialBills = BillDenominationsCents
            .filter { it < totalCents }
            .take(2)
            .map { QuickKeyAction.Bill(it, highlighted = typedTenderedCents == it) }
        buildList {
            add(QuickKeyAction.Zero(highlighted = isBlank || (typedTenderedCents ?: 0L) == 0L))
            addAll(partialBills)
            while (size < 4) add(QuickKeyAction.Clear)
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
    utangBalanceCents: Long,
    profitColor: Color,
    warningColor: Color,
    mutedColor: Color
): Pair<String, Color> {
    return when {
        paymentType == PaymentType.CASH && isBlank ->
            "Tap keypad or Exact" to mutedColor
        paymentType == PaymentType.CASH && isShortCash ->
            "Short ${shortCents.toPesoString()} · Utang" to warningColor
        paymentType == PaymentType.CASH && changeCents == 0L ->
            "Exact cash" to profitColor
        paymentType == PaymentType.CASH && changeCents != null && changeCents > 0L ->
            "Change ${changeCents.toPesoString()}" to profitColor
        paymentType == PaymentType.UTANG && debtorName.isBlank() ->
            "Pick a customer name" to warningColor
        paymentType == PaymentType.UTANG && matchingDebtor != null ->
            "New bal ${(matchingDebtor.balanceCents + utangBalanceCents).toPesoString()}" to warningColor
        paymentType == PaymentType.UTANG ->
            "Adds ${utangBalanceCents.toPesoString()} to Utang" to warningColor
        else -> "" to mutedColor
    }
}

private fun applyKeypadDigit(current: String, key: String): String {
    if (key == ".") {
        if (current.contains(".")) return current
        return if (current.isEmpty()) "0." else "$current."
    }
    if (current.contains(".")) {
        val decimals = current.substringAfter(".")
        if (decimals.length >= 2) return current
        return current + key
    }
    val next = if (current == "0") key else current + key
    return if (next.length > 7) current else next
}

private fun formatCentsForKeypad(cents: Long): String {
    return if (cents % 100L == 0L) {
        (cents / 100L).toString()
    } else {
        "%.2f".format(cents / 100.0)
    }
}
