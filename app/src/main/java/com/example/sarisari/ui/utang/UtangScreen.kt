package com.example.sarisari.ui.utang

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.ui.DebtorLedgerSummary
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

@Composable
fun UtangScreen(
    debtorLedgers: List<DebtorLedgerSummary>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onRecordPayment: (debtorId: Long, debtorName: String, amountCents: Long, note: String?) -> Unit,
    bottomNavInset: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    var selectedDebtorId by remember { mutableStateOf<Long?>(null) }
    val selectedLedger = remember(debtorLedgers, selectedDebtorId) {
        debtorLedgers.firstOrNull { it.debtor.id == selectedDebtorId }
    }

    val totalUnpaidCents = remember(debtorLedgers) { debtorLedgers.sumOf { it.balanceCents } }
    val unpaidCount = remember(debtorLedgers) { debtorLedgers.count { it.balanceCents > 0L } }
    val timeFmt = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    val filtered = remember(debtorLedgers, searchQuery) {
        if (searchQuery.isBlank()) debtorLedgers
        else {
            val q = searchQuery.trim().lowercase()
            debtorLedgers.filter { ledger ->
                ledger.debtor.name.lowercase().contains(q) ||
                    ledger.entries.any { entry ->
                        entry.items.any { it.productNameSnapshot.lowercase().contains(q) }
                    }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))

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

        Spacer(Modifier.height(12.dp))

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
                title = "No matching debtor",
                subtitle = "Try a different name or clear your search.",
                actionLabel = "Clear Search",
                onAction = { onSearchChange("") },
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomNavInset)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = bottomNavInset),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.debtor.id }) { ledger ->
                    val latestItemPreview = ledger.entries.firstOrNull()?.items
                        ?.joinToString(", ") { "${it.qty}× ${it.productNameSnapshot.ifBlank { "Item" }}" }
                        ?.takeIf { it.isNotBlank() }

                    HigCard(
                        onClick = { selectedDebtorId = ledger.debtor.id },
                        modifier = Modifier
                            .fillMaxWidth()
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
                                        style = MaterialTheme.typography.titleMedium,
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Text(
                                text = "Updated ${timeFmt.format(Date(ledger.lastActivityMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtorDetailSheet(
    ledger: DebtorLedgerSummary,
    onDismiss: () -> Unit,
    onRecordPayment: (amountCents: Long, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeFmt = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = ledger.debtor.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Total Utang ${ledger.totalUtangCents.toPesoString()} · Paid ${ledger.totalPaidCents.toPesoString()}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                            Surface(
                                onClick = { payText = "%.2f".format(ledger.balanceCents / 100.0) },
                                shape = RoundedCornerShape(8.dp),
                                color = StoreTheme.semantics.profitContainer
                            ) {
                                Text(
                                    text = "Pay Full",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StoreTheme.semantics.profit,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = payText,
                            onValueChange = { payText = it },
                            label = { Text("Payment amount") },
                            prefix = { Text("₱") },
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
                            Text("Save Payment${if (payCents > 0L) " · ${payCents.toPesoString()}" else ""}")
                        }
                    }
                }
            }

            // Appended Utang Items & Timestamps
            SectionHeader(title = "Utang History (${ledger.entries.size})")
            ledger.entries.forEach { entry ->
                HigCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = StoreTheme.semantics.cardSubtle
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeFmt.format(Date(entry.sale.timestamp)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                cents = entry.sale.totalAmountCents,
                                style = MaterialTheme.typography.titleSmall,
                                color = StoreTheme.semantics.danger
                            )
                        }
                        if (entry.items.isNotEmpty()) {
                            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
                            entry.items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${item.qty}× ${item.productNameSnapshot.ifBlank { "Item #${item.productId}" }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MoneyText(
                                        cents = item.priceAtSaleCents * item.qty,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Payment History with Timestamps
            if (ledger.payments.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                SectionHeader(title = "Payments (${ledger.payments.size})")
                HigCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ledger.payments.forEachIndexed { idx, payment ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = timeFmt.format(Date(payment.timestamp)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!payment.note.isNullOrBlank()) {
                                        Text(
                                            text = payment.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                MoneyText(
                                    cents = -payment.amountCents,
                                    includeSign = true,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StoreTheme.semantics.profit
                                )
                            }
                            if (idx < ledger.payments.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
