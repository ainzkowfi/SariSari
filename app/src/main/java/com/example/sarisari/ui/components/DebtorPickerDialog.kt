package com.example.sarisari.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sarisari.ui.DebtorLedgerSummary
import com.example.ui.theme.StoreTheme

/**
 * Searchable modal displaying existing debtors and their total unpaid debt.
 * Clicking a debtor picks their name for the Utang input field.
 */
@Composable
fun DebtorPickerDialog(
    debtorLedgers: List<DebtorLedgerSummary>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    allowCreateNew: Boolean = false,
    initialName: String = ""
) {
    var query by remember(initialName) { mutableStateOf(initialName) }
    val trimmedQuery = query.trim()
    val filtered = remember(debtorLedgers, trimmedQuery) {
        if (trimmedQuery.isEmpty()) debtorLedgers
        else debtorLedgers.filter { it.debtor.name.contains(trimmedQuery, ignoreCase = true) }
    }
    val hasExactMatch = remember(debtorLedgers, trimmedQuery) {
        trimmedQuery.isNotEmpty() && debtorLedgers.any {
            it.debtor.normalizedName == trimmedQuery.lowercase()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("debtor_picker_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Debtor",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }

                if (allowCreateNew || debtorLedgers.isNotEmpty()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(if (allowCreateNew) "Search or type new customer name" else "Search debtor name")
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (allowCreateNew && trimmedQuery.isNotEmpty()) {
                                    onPick(trimmedQuery)
                                }
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debtor_picker_input")
                    )
                }

                if (allowCreateNew && trimmedQuery.isNotEmpty() && !hasExactMatch) {
                    Surface(
                        onClick = { onPick(trimmedQuery) },
                        shape = RoundedCornerShape(14.dp),
                        color = StoreTheme.semantics.brandContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("use_new_debtor_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Use \"$trimmedQuery\"",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = if (debtorLedgers.isEmpty()) {
                            "No saved debtors yet. Type a new name above to create one."
                        } else {
                            "No saved debtor matches \"$trimmedQuery\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 260.dp)
                    ) {
                        items(filtered, key = { it.debtor.id }) { ledger ->
                            Surface(
                                onClick = { onPick(ledger.debtor.name) },
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pick_debtor_${ledger.debtor.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ledger.debtor.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (ledger.isPaidOff) "Paid off" else "${ledger.entries.size} ${if (ledger.entries.size == 1) "entry" else "entries"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.padding(horizontal = 6.dp))
                                    MoneyText(
                                        cents = ledger.balanceCents,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (ledger.isPaidOff) StoreTheme.semantics.profit else StoreTheme.semantics.danger
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
                        }
                    }
                }
            }
        }
    }
}
