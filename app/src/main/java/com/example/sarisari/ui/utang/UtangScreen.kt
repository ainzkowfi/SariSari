package com.example.sarisari.ui.utang

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import com.example.sarisari.ui.DebtorLedgerSummary
import com.example.sarisari.ui.UtangEntryRecord
import com.example.sarisari.ui.components.EmptyState
import com.example.sarisari.ui.components.HigCard
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatCard
import com.example.sarisari.ui.components.StatusBadge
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                label = "Total Unpaid",
                cents = totalUnpaidCents,
                subtitle = "$unpaidCount active account${if (unpaidCount == 1) "" else "s"}",
                accentColor = if (totalUnpaidCents > 0L) StoreTheme.semantics.warning else StoreTheme.semantics.profit,
                icon = Icons.Rounded.ReceiptLong,
                iconTint = StoreTheme.semantics.warning,
                iconBackground = StoreTheme.semantics.warningContainer,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Total Collected",
                cents = debtorLedgers.sumOf { it.totalPaidCents },
                subtitle = "All repayments",
                accentColor = StoreTheme.semantics.profit,
                icon = Icons.Rounded.CreditScore,
                iconTint = StoreTheme.semantics.profit,
                iconBackground = StoreTheme.semantics.profitContainer,
                modifier = Modifier.weight(1f)
            )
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
    val balanceAfterCents: Long

    data class UtangCharge(
        override val key: String,
        override val timestamp: Long,
        override val rawId: Long,
        override val balanceAfterCents: Long,
        val entry: UtangEntryRecord
    ) : LedgerTimelineEvent {
        override val sortPriority: Int = 0
    }

    data class Payment(
        override val key: String,
        override val timestamp: Long,
        override val rawId: Long,
        override val balanceAfterCents: Long,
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
        val deltaCents: Long,
        val entry: UtangEntryRecord? = null,
        val payment: UtangPaymentEntity? = null
    )

    val rawEvents = buildList {
        ledger.entries.forEach { entry ->
            add(
                RawEvent(
                    timestamp = entry.sale.timestamp,
                    sortPriority = 0,
                    rawId = entry.sale.id,
                    deltaCents = entry.sale.totalAmountCents,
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
                    deltaCents = -payment.amountCents,
                    payment = payment
                )
            )
        }
    }.sortedWith(compareBy<RawEvent> { it.timestamp }.thenBy { it.sortPriority }.thenBy { it.rawId })

    var runningBalance = 0L
    val computed = rawEvents.map { raw ->
        runningBalance = (runningBalance + raw.deltaCents).coerceAtLeast(0L)
        if (raw.entry != null) {
            LedgerTimelineEvent.UtangCharge(
                key = "utang_${raw.rawId}",
                timestamp = raw.timestamp,
                rawId = raw.rawId,
                balanceAfterCents = runningBalance,
                entry = raw.entry
            )
        } else {
            LedgerTimelineEvent.Payment(
                key = "pay_${raw.rawId}",
                timestamp = raw.timestamp,
                rawId = raw.rawId,
                balanceAfterCents = runningBalance,
                payment = requireNotNull(raw.payment)
            )
        }
    }.asReversed()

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

    var payText by remember { mutableStateOf("") }
    var payNote by remember { mutableStateOf("") }
    val payCents = parsePesoToCents(payText) ?: 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Header + Status Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = ledger.debtor.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Total Utang ${ledger.totalUtangCents.toPesoString()} · Paid ${ledger.totalPaidCents.toPesoString()}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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
                        Text(
                            text = "Balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MoneyText(
                        cents = ledger.balanceCents,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (ledger.isPaidOff) StoreTheme.semantics.profit else StoreTheme.semantics.danger
                    )
                }
            }

            // Record Payment section if balance > 0
            if (!ledger.isPaidOff) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StoreTheme.semantics.cardSubtle,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Record Payment", style = MaterialTheme.typography.titleSmall)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { payText = "%.2f".format(ledger.balanceCents / 100.0) },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StoreTheme.semantics.profitContainer
                                ) {
                                    Text(
                                        text = "Pay Full",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StoreTheme.semantics.profit,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = payText,
                            onValueChange = { payText = it },
                            label = { Text("Payment amount") },
                            prefix = { Text("₱") },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("utang_payment_input")
                        )
                        OutlinedTextField(
                            value = payNote,
                            onValueChange = { payNote = it },
                            label = { Text("Note (optional, e.g. partial)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onRecordPayment(payCents, payNote)
                                payText = ""
                                payNote = ""
                            },
                            enabled = payCents > 0L,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("record_utang_payment_button")
                        ) {
                            Text(
                                text = "Save Payment${if (payCents > 0L) " · ${payCents.toPesoString()}" else ""}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }

            // Unified Chronological Ledger grouped by Date
            SectionHeader(title = "Activity ($totalTransactions)")

            if (timelineGroups.isEmpty()) {
                Text(
                    text = "No transactions yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                timelineGroups.forEach { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = group.dateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StoreTheme.semantics.cardSubtle,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                group.events.forEachIndexed { idx, event ->
                                    when (event) {
                                        is LedgerTimelineEvent.UtangCharge -> {
                                            UtangLedgerRow(
                                                entry = event.entry,
                                                timeText = timeOnlyFmt.format(Date(event.timestamp)),
                                                balanceAfterCents = event.balanceAfterCents
                                            )
                                        }
                                        is LedgerTimelineEvent.Payment -> {
                                            PaymentLedgerRow(
                                                payment = event.payment,
                                                timeText = timeOnlyFmt.format(Date(event.timestamp)),
                                                balanceAfterCents = event.balanceAfterCents
                                            )
                                        }
                                    }
                                    if (idx < group.events.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun UtangLedgerRow(
    entry: UtangEntryRecord,
    timeText: String,
    balanceAfterCents: Long
) {
    val singleItem = entry.items.singleOrNull()
    val primaryTitle = when {
        singleItem != null -> "${singleItem.qty}× ${singleItem.productNameSnapshot.ifBlank { "Item #${singleItem.productId}" }}"
        entry.items.isNotEmpty() -> {
            val totalQty = entry.items.sumOf { it.qty }
            "$totalQty items · Ticket #${entry.sale.id}"
        }
        else -> "Utang · Ticket #${entry.sale.id}"
    }
    val subtitle = if (singleItem != null) {
        "$timeText · Utang · Ticket #${entry.sale.id}"
    } else {
        "$timeText · Utang"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(StoreTheme.semantics.danger.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = "Utang charge",
                    tint = StoreTheme.semantics.danger,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = primaryTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(
                    cents = entry.sale.totalAmountCents,
                    includeSign = true,
                    style = MaterialTheme.typography.titleSmall,
                    color = StoreTheme.semantics.danger
                )
                Text(
                    text = "Bal: ${balanceAfterCents.toPesoString()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Only expand line-item breakdown when there are multiple items (avoids duplicate single-item total)
        if (entry.items.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp),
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        MoneyText(
                            cents = item.priceAtSaleCents * item.qty,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
    timeText: String,
    balanceAfterCents: Long
) {
    val note = payment.note?.trim().orEmpty()
    val subtitle = if (note.isNotEmpty()) "$timeText · $note" else timeText

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(StoreTheme.semantics.profitContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = "Payment received",
                tint = StoreTheme.semantics.profit,
                modifier = Modifier.size(15.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Payment",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            MoneyText(
                cents = -payment.amountCents,
                includeSign = true,
                style = MaterialTheme.typography.titleSmall,
                color = StoreTheme.semantics.profit
            )
            Text(
                text = "Bal: ${balanceAfterCents.toPesoString()}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
