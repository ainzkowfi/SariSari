package com.example.sarisari.ui.utang

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import com.example.sarisari.ui.DebtorLedgerSummary
import com.example.sarisari.ui.UtangEntryRecord
import com.example.sarisari.ui.components.EmptyState
import com.example.sarisari.ui.components.HigCard
import com.example.sarisari.ui.components.MaxKeypadCents
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.PosNumericKeypad
import com.example.sarisari.ui.components.QuickKeyAction
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatusBadge
import com.example.sarisari.ui.components.SummaryAmountCard
import com.example.sarisari.ui.components.applyKeypadDigit
import com.example.sarisari.ui.components.buildPaymentQuickKeys
import com.example.sarisari.ui.components.formatCentsForKeypad
import com.example.sarisari.ui.onboarding.MascotMood
import com.example.sarisari.ui.onboarding.SariSariMascotVector
import com.example.ui.theme.KpiValueStyle
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class UtangFilter(val label: String) {
    ALL("All"),
    UNPAID("Unpaid"),
    PAID("Paid")
}

@Composable
fun UtangScreen(
    debtorLedgers: List<DebtorLedgerSummary>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onRecordPayment: (debtorId: Long, debtorName: String, amountCents: Long, note: String?) -> Unit,
    onOpenSettings: () -> Unit,
    bottomNavInset: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    var selectedDebtorId by remember { mutableStateOf<Long?>(null) }
    var activeFilter by remember { mutableStateOf(UtangFilter.ALL) }
    val selectedLedger = remember(debtorLedgers, selectedDebtorId) {
        debtorLedgers.firstOrNull { it.debtor.id == selectedDebtorId }
    }

    val totalUnpaidCents = remember(debtorLedgers) { debtorLedgers.sumOf { it.balanceCents } }
    val unpaidCount = remember(debtorLedgers) { debtorLedgers.count { it.balanceCents > 0L } }
    val paidCount = remember(debtorLedgers) { debtorLedgers.count { it.isPaidOff } }
    val timeFmt = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    val filtered = remember(debtorLedgers, searchQuery, activeFilter) {
        val byStatus = when (activeFilter) {
            UtangFilter.ALL -> debtorLedgers
            UtangFilter.UNPAID -> debtorLedgers.filter { !it.isPaidOff }
            UtangFilter.PAID -> debtorLedgers.filter { it.isPaidOff }
        }
        if (searchQuery.isBlank()) byStatus
        else {
            val q = searchQuery.trim().lowercase()
            byStatus.filter { ledger ->
                ledger.debtor.name.lowercase().contains(q) ||
                    ledger.entries.any { entry ->
                        entry.items.any { it.productNameSnapshot.lowercase().contains(q) }
                    }
            }
        }
    }

    val unpaidFiltered = remember(filtered) { filtered.filter { !it.isPaidOff } }
    val paidFiltered = remember(filtered) { filtered.filter { it.isPaidOff } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Utang",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$unpaidCount unpaid account${if (unpaidCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("utang_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Store settings and backup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        HigCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("utang_summary_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UtangSummaryHalf(
                    label = "Total Unpaid",
                    cents = totalUnpaidCents,
                    subtitle = "$unpaidCount active account${if (unpaidCount == 1) "" else "s"}",
                    accentColor = if (totalUnpaidCents > 0L) StoreTheme.semantics.warning else StoreTheme.semantics.profit,
                    icon = Icons.Rounded.ReceiptLong,
                    iconTint = StoreTheme.semantics.warning,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .fillMaxHeight(0.80f)
                        .background(StoreTheme.semantics.divider)
                )
                UtangSummaryHalf(
                    label = "Total Collected",
                    cents = debtorLedgers.sumOf { it.totalPaidCents },
                    subtitle = "All repayments",
                    accentColor = StoreTheme.semantics.profit,
                    icon = Icons.Rounded.CreditScore,
                    iconTint = StoreTheme.semantics.profit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search debtor or item name") },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = StoreTheme.semantics.divider
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("utang_search_input")
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UtangFilter.entries.forEach { filter ->
                val countSuffix = when (filter) {
                    UtangFilter.UNPAID -> if (unpaidCount > 0) " ($unpaidCount)" else ""
                    UtangFilter.PAID -> if (paidCount > 0) " ($paidCount)" else ""
                    UtangFilter.ALL -> ""
                }
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = {
                        Text(
                            text = "${filter.label}$countSuffix",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.testTag("utang_filter_${filter.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (debtorLedgers.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.AccountCircle,
                title = "No utang records yet",
                subtitle = "Select UTANG when charging a sale on the Sell tab, enter the debtor name, and their items and timestamps will automatically append here.",
                illustration = {
                    SariSariMascotVector(
                        mood = MascotMood.LEDGER_NOTE,
                        size = 116.dp
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomNavInset)
            )
        } else if (filtered.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Search,
                title = when (activeFilter) {
                    UtangFilter.UNPAID -> "No unpaid accounts"
                    UtangFilter.PAID -> "No settled accounts yet"
                    UtangFilter.ALL -> "No matching debtor"
                },
                subtitle = when (activeFilter) {
                    UtangFilter.UNPAID -> "All utang accounts are settled!"
                    else -> "Try a different name, filter, or clear your search."
                },
                actionLabel = if (searchQuery.isNotEmpty() || activeFilter != UtangFilter.ALL) "Show All" else null,
                onAction = {
                    activeFilter = UtangFilter.ALL
                    onSearchChange("")
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomNavInset)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = bottomNavInset + 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(unpaidFiltered, key = { it.debtor.id }) { ledger ->
                    DebtorLedgerCard(
                        ledger = ledger,
                        timeFmt = timeFmt,
                        muted = false,
                        onClick = { selectedDebtorId = ledger.debtor.id }
                    )
                }

                if (paidFiltered.isNotEmpty()) {
                    if (activeFilter == UtangFilter.ALL || unpaidFiltered.isEmpty()) {
                        item(key = "settled_history_header") {
                            SectionHeader(
                                title = "Settled History",
                                modifier = Modifier.padding(top = if (unpaidFiltered.isNotEmpty()) 6.dp else 0.dp)
                            )
                        }
                    }
                    items(paidFiltered, key = { it.debtor.id }) { ledger ->
                        DebtorLedgerCard(
                            ledger = ledger,
                            timeFmt = timeFmt,
                            muted = activeFilter != UtangFilter.PAID,
                            onClick = { selectedDebtorId = ledger.debtor.id }
                        )
                    }
                }
            }
        }
    }

    selectedLedger?.let { ledger ->
        DebtorDetailSheet(
            ledger = ledger,
            onDismiss = { selectedDebtorId = null },
            onRecordPayment = { amountCents, note ->
                onRecordPayment(ledger.debtor.id, ledger.debtor.name, amountCents, note)
            }
        )
    }
}

@Composable
private fun DebtorLedgerCard(
    ledger: DebtorLedgerSummary,
    timeFmt: SimpleDateFormat,
    muted: Boolean,
    onClick: () -> Unit
) {
    val latestItemPreview = ledger.entries.firstOrNull()?.items
        ?.joinToString(", ") { "${it.qty}× ${it.productNameSnapshot.ifBlank { "Item" }}" }
        ?.takeIf { it.isNotBlank() }

    HigCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (muted) 0.72f else 1f }
            .testTag("debtor_card_${ledger.debtor.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = ledger.debtor.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (ledger.isPaidOff) {
                        StatusBadge(
                            text = "PAID",
                            containerColor = StoreTheme.semantics.profitContainer,
                            contentColor = StoreTheme.semantics.profit
                        )
                    } else {
                        StatusBadge(
                            text = "${ledger.entries.size} ${if (ledger.entries.size == 1) "entry" else "entries"}",
                            containerColor = StoreTheme.semantics.warningContainer,
                            contentColor = StoreTheme.semantics.warning
                        )
                    }
                }
                MoneyText(
                    cents = ledger.balanceCents,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (ledger.isPaidOff) StoreTheme.semantics.profit else StoreTheme.semantics.danger
                )
            }

            if (latestItemPreview != null) {
                Text(
                    text = "Latest: $latestItemPreview",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Updated ${timeFmt.format(Date(ledger.lastActivityMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private sealed interface LedgerTimelineEvent {
    val key: String
    val timestamp: Long
    val sortPriority: Int
    val rawId: Long

    data class UtangCharge(
        override val key: String,
        override val timestamp: Long,
        override val rawId: Long,
        val entry: UtangEntryRecord
    ) : LedgerTimelineEvent {
        override val sortPriority: Int = 0
    }

    data class Payment(
        override val key: String,
        override val timestamp: Long,
        override val rawId: Long,
        val payment: UtangPaymentEntity
    ) : LedgerTimelineEvent {
        override val sortPriority: Int = 1
    }
}

private data class LedgerDateGroup(
    val dateLabel: String,
    val events: List<LedgerTimelineEvent>
)

private fun buildTimelineGroups(
    ledger: DebtorLedgerSummary,
    dateFmt: SimpleDateFormat
): List<LedgerDateGroup> {
    data class RawEvent(
        val timestamp: Long,
        val sortPriority: Int,
        val rawId: Long,
        val entry: UtangEntryRecord? = null,
        val payment: UtangPaymentEntity? = null
    )

    val computed = buildList {
        ledger.entries.forEach { entry ->
            add(
                RawEvent(
                    timestamp = entry.sale.timestamp,
                    sortPriority = 0,
                    rawId = entry.sale.id,
                    entry = entry
                )
            )
        }
        ledger.payments.forEach { payment ->
            add(
                RawEvent(
                    timestamp = payment.timestamp,
                    sortPriority = 1,
                    rawId = payment.id,
                    payment = payment
                )
            )
        }
    }.sortedWith(compareByDescending<RawEvent> { it.timestamp }.thenByDescending { it.sortPriority }.thenByDescending { it.rawId })
        .map { raw ->
            if (raw.entry != null) {
                LedgerTimelineEvent.UtangCharge(
                    key = "utang_${raw.rawId}",
                    timestamp = raw.timestamp,
                    rawId = raw.rawId,
                    entry = raw.entry
                )
            } else {
                LedgerTimelineEvent.Payment(
                    key = "pay_${raw.rawId}",
                    timestamp = raw.timestamp,
                    rawId = raw.rawId,
                    payment = requireNotNull(raw.payment)
                )
            }
        }

    val grouped = LinkedHashMap<String, MutableList<LedgerTimelineEvent>>()
    computed.forEach { event ->
        val label = dateFmt.format(Date(event.timestamp))
        grouped.getOrPut(label) { mutableListOf() }.add(event)
    }
    return grouped.entries.map { (label, events) -> LedgerDateGroup(label, events) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtorDetailSheet(
    ledger: DebtorLedgerSummary,
    onDismiss: () -> Unit,
    onRecordPayment: (amountCents: Long, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val timeOnlyFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val timelineGroups = remember(ledger.entries, ledger.payments, dateFmt) {
        buildTimelineGroups(ledger, dateFmt)
    }
    val totalTransactions = ledger.entries.size + ledger.payments.size

    var payText by remember(ledger.debtor.id) { mutableStateOf("") }
    val typedCents = remember(payText) { parsePesoToCents(payText) }
    val rawPaymentCents = (typedCents ?: 0L).coerceAtLeast(0L)
    val appliedPaymentCents = rawPaymentCents.coerceAtMost(ledger.balanceCents)
    val changeCents = (rawPaymentCents - ledger.balanceCents).coerceAtLeast(0L)
    val remainingAfterCents = (ledger.balanceCents - appliedPaymentCents).coerceAtLeast(0L)
    val quickKeys = remember(ledger.balanceCents, typedCents, payText.isEmpty()) {
        buildPaymentQuickKeys(
            targetCents = ledger.balanceCents,
            typedCents = typedCents,
            isBlank = payText.isEmpty()
        )
    }

    val listState = rememberLazyListState()
    val canScrollMore by remember { derivedStateOf { listState.canScrollForward } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = true,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        contentWindowInsets = { WindowInsets(0) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
        ) {
                // ── Band 1: Pinned Header (Name, Total/Paid, Balance, Close) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = ledger.debtor.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (ledger.isPaidOff) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = StoreTheme.semantics.profitContainer
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = StoreTheme.semantics.profit,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Settled",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StoreTheme.semantics.profit
                                        )
                                    }
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_debtor_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close utang details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

                // ── Band 2: Full-width Scrollable Utang / Bayad Ledger ────────
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StoreTheme.semantics.cardSubtle.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ENTRY ($totalTransactions)",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "AMOUNT",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

                    if (timelineGroups.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 28.dp)
                        ) {
                            Text(
                                text = "No utang or bayad entries yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("utang_ledger_list")
                            ) {
                                timelineGroups.forEach { group ->
                                    item(key = "date_${group.dateLabel}") {
                                        Text(
                                            text = group.dateLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 0.3.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(StoreTheme.semantics.cardSubtle.copy(alpha = 0.38f))
                                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                    items(
                                        items = group.events,
                                        key = { it.key }
                                    ) { event ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.background)
                                        ) {
                                            when (event) {
                                                is LedgerTimelineEvent.UtangCharge -> {
                                                    UtangLedgerRow(
                                                        entry = event.entry,
                                                        timeText = timeOnlyFmt.format(Date(event.timestamp))
                                                    )
                                                }
                                                is LedgerTimelineEvent.Payment -> {
                                                    PaymentLedgerRow(
                                                        payment = event.payment,
                                                        timeText = timeOnlyFmt.format(Date(event.timestamp))
                                                    )
                                                }
                                            }
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = StoreTheme.semantics.divider,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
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
                    }
                }

                // ── Band 3: Anchored Bottom Payment Dock ──────────────────────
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

                        if (ledger.isPaidOff) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StoreTheme.semantics.profitContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                    .testTag("utang_settled_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Account settled",
                                        tint = StoreTheme.semantics.profit,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "All paid · Settled",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = StoreTheme.semantics.profit
                                        )
                                        Text(
                                            text = "No remaining utang balance.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            val (statusText, statusColor) = when {
                                rawPaymentCents <= 0L ->
                                    "Tap keypad or Exact" to MaterialTheme.colorScheme.onSurfaceVariant
                                changeCents > 0L ->
                                    "Change ${changeCents.toPesoString()} · Full bayad" to StoreTheme.semantics.profit
                                remainingAfterCents == 0L ->
                                    "Settles account in full" to StoreTheme.semantics.profit
                                else ->
                                    "New bal ${remainingAfterCents.toPesoString()}" to StoreTheme.semantics.warning
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(74.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(0.95f),
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "BALANCE DUE",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        MoneyText(
                                            cents = ledger.balanceCents,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = StoreTheme.semantics.danger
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

                                    SummaryAmountCard(
                                        label = "Bayad Received",
                                        amountText = if (payText.isEmpty()) "₱0.00" else "₱$payText",
                                        isPlaceholder = payText.isEmpty(),
                                        containerColor = MaterialTheme.colorScheme.background,
                                        borderColor = when {
                                            rawPaymentCents > 0L && remainingAfterCents == 0L -> StoreTheme.semantics.profit
                                            rawPaymentCents > 0L -> StoreTheme.semantics.warning
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        onClick = null,
                                        modifier = Modifier
                                            .weight(1.05f)
                                            .height(66.dp)
                                            .testTag("utang_payment_input")
                                    )
                                }

                                PosNumericKeypad(
                                    quickKeys = quickKeys,
                                    testTagPrefix = "utang_keypad",
                                    onDigit = { digit ->
                                        payText = applyKeypadDigit(payText, digit)
                                    },
                                    onBackspace = {
                                        if (payText.isNotEmpty()) {
                                            payText = payText.dropLast(1)
                                        }
                                    },
                                    onClear = { payText = "" },
                                    onQuickKey = { action ->
                                        payText = when (action) {
                                            is QuickKeyAction.Exact -> formatCentsForKeypad(ledger.balanceCents)
                                            is QuickKeyAction.Bill -> {
                                                val current = parsePesoToCents(payText) ?: 0L
                                                val updated = (current + action.cents).coerceAtMost(MaxKeypadCents)
                                                formatCentsForKeypad(updated)
                                            }
                                            QuickKeyAction.Clear -> ""
                                        }
                                    }
                                )

                                Button(
                                    onClick = {
                                        if (appliedPaymentCents > 0L) {
                                            onRecordPayment(appliedPaymentCents, null)
                                            payText = ""
                                        }
                                    },
                                    enabled = appliedPaymentCents > 0L,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("record_utang_payment_button")
                                ) {
                                    Text(
                                        text = if (appliedPaymentCents > 0L) {
                                            "Save Bayad · ${appliedPaymentCents.toPesoString()}"
                                        } else {
                                            "Enter Bayad Amount"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

private fun formatCleanPeso(cents: Long): String =
    if (cents % 100L == 0L) "₱${"%,d".format(cents / 100L)}" else cents.toPesoString()

@Composable
private fun SignedMoneyText(
    cents: Long,
    color: Color,
    style: TextStyle = MaterialTheme.typography.titleSmall
) {
    val sign = if (cents < 0L) "−" else if (cents > 0L) "+" else ""
    val formatted = kotlin.math.abs(cents).toPesoString()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (sign.isNotEmpty()) {
            Text(
                text = sign,
                style = style.copy(fontFeatureSettings = "tnum"),
                color = color,
                maxLines = 1
            )
        }
        Text(
            text = formatted,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun UtangLedgerRow(
    entry: UtangEntryRecord,
    timeText: String
) {
    val singleItem = entry.items.singleOrNull()
    val isKulang = entry.isKulang
    val kindLabel = if (isKulang) "Kulang" else "Utang"
    val primaryTitle = when {
        singleItem != null -> "${singleItem.qty}× ${singleItem.productNameSnapshot.ifBlank { "Item #${singleItem.productId}" }}"
        entry.items.isNotEmpty() -> {
            val totalQty = entry.items.sumOf { it.qty }
            "$totalQty items · Ticket #${entry.sale.id}"
        }
        else -> "$kindLabel · Ticket #${entry.sale.id}"
    }
    val warningColor = StoreTheme.semantics.warning
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val subtitleAnnotated = remember(isKulang, entry.sale.totalAmountCents, entry.cashPaidAtCheckoutCents, warningColor, mutedColor) {
        buildAnnotatedString {
            if (isKulang) {
                withStyle(SpanStyle(color = warningColor, fontWeight = FontWeight.SemiBold)) {
                    append("Kulang")
                }
                withStyle(SpanStyle(color = mutedColor)) {
                    append(" · Total ${formatCleanPeso(entry.sale.totalAmountCents)} · Cash ${formatCleanPeso(entry.cashPaidAtCheckoutCents)}")
                }
            } else {
                withStyle(SpanStyle(color = mutedColor)) {
                    append("Utang · Added")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(StoreTheme.semantics.dangerContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = "$kindLabel added",
                    tint = StoreTheme.semantics.danger,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = primaryTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = " · $timeText",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = mutedColor,
                            maxLines = 1
                        )
                    }
                    SignedMoneyText(
                        cents = entry.netDebtCents,
                        color = StoreTheme.semantics.danger
                    )
                }
                Text(
                    text = subtitleAnnotated,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (entry.items.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                entry.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.qty}× ${item.productNameSnapshot.ifBlank { "Item #${item.productId}" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        MoneyText(
                            cents = item.priceAtSaleCents * item.qty,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentLedgerRow(
    payment: UtangPaymentEntity,
    timeText: String
) {
    val note = payment.note?.trim().orEmpty()
    val isCheckoutCashPaid = note.startsWith("Cash paid at checkout", ignoreCase = true) ||
        note.startsWith("Partial cash paid at checkout", ignoreCase = true)
    val title = if (isCheckoutCashPaid) "Bayad (Cash Paid)" else "Bayad"
    val subtitle = when {
        isCheckoutCashPaid -> "Cash at checkout"
        note.isNotEmpty() -> "Paid · $note"
        else -> "Paid · Less balance"
    }
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(StoreTheme.semantics.profitContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = "Bayad received",
                tint = StoreTheme.semantics.profit,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = " · $timeText",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = mutedColor,
                        maxLines = 1
                    )
                }
                SignedMoneyText(
                    cents = -payment.amountCents,
                    color = StoreTheme.semantics.profit
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UtangSummaryHalf(
    label: String,
    cents: Long,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint.copy(alpha = 0.11f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 10.dp, y = 10.dp)
                .size(78.dp)
                .rotate(-18f)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MoneyText(
                cents = cents,
                style = KpiValueStyle,
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
