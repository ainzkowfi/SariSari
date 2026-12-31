package com.example.sarisari.ui.restock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.ui.theme.StoreTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestockItemSheet(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onConfirm: (qtyAdded: Int, totalCostCents: Long, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var usePackMode by remember { mutableStateOf(product.unitsPerPack > 1) }
    var countText by remember { mutableStateOf("1") }
    var unitsPerPackText by remember { mutableStateOf(product.unitsPerPack.coerceAtLeast(1).toString()) }
    val defaultUnitTotal = (product.costPriceCents * if (product.unitsPerPack > 1) product.unitsPerPack else 10)
    var totalCostText by remember { mutableStateOf("%.2f".format(defaultUnitTotal / 100.0)) }
    var note by remember { mutableStateOf("") }

    val count = countText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val packSize = unitsPerPackText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val totalPiecesAdded = if (usePackMode) count * packSize else count
    val totalCostCents = parsePesoToCents(totalCostText) ?: 0L
    val computedUnitCostCents = if (totalPiecesAdded > 0) totalCostCents / totalPiecesAdded else 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Restock Item", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "${product.name} · Currently ${product.stockQty} pcs",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !usePackMode,
                    onClick = { usePackMode = false },
                    label = { Text("By Pieces") }
                )
                FilterChip(
                    selected = usePackMode,
                    onClick = { usePackMode = true },
                    label = { Text("By Pack / Tray") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(if (usePackMode) "Packs / trays" else "Qty added") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                if (usePackMode) {
                    OutlinedTextField(
                        value = unitsPerPackText,
                        onValueChange = { unitsPerPackText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Pcs/pack") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = totalCostText,
                onValueChange = { totalCostText = it },
                label = { Text("Total puhunan paid") },
                prefix = { Text("₱") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StoreTheme.semantics.brandContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Adding to stock",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+$totalPiecesAdded pcs",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "New unit cost",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = computedUnitCostCents.toPesoString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onConfirm(totalPiecesAdded, totalCostCents, note) },
                enabled = totalPiecesAdded > 0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_restock_button")
            ) {
                Text("Confirm Restock (+$totalPiecesAdded)")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
