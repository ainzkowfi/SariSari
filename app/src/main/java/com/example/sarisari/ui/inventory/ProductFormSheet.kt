package com.example.sarisari.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.ui.theme.StoreTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormSheet(
    existing: ProductEntity? = null,
    prefillBarcode: String? = null,
    isUnknownBarcodeMode: Boolean = false,
    onDismiss: () -> Unit,
    onDelete: ((ProductEntity) -> Unit)? = null,
    onSave: (
        name: String,
        barcode: String?,
        category: String,
        unitType: String,
        unitsPerPack: Int,
        costPriceCents: Long,
        sellingPriceCents: Long,
        stockQty: Int,
        reorderThreshold: Int,
        isFavorite: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var barcode by remember(existing, prefillBarcode) {
        mutableStateOf(prefillBarcode ?: existing?.barcode ?: "")
    }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "General") }
    var unitType by remember(existing) { mutableStateOf(existing?.unitType ?: "pcs") }
    var unitsPerPack by remember(existing) { mutableStateOf((existing?.unitsPerPack ?: 1).toString()) }
    var costText by remember(existing) {
        mutableStateOf(
            existing?.let { "%.2f".format(it.costPriceCents / 100.0) } ?: ""
        )
    }
    var priceText by remember(existing) {
        mutableStateOf(
            existing?.let { "%.2f".format(it.sellingPriceCents / 100.0) } ?: ""
        )
    }
    var stockText by remember(existing) { mutableStateOf((existing?.stockQty ?: 10).toString()) }
    var reorderText by remember(existing) { mutableStateOf((existing?.reorderThreshold ?: 5).toString()) }
    var isFavorite by remember(existing) { mutableStateOf(existing?.isFavorite ?: false) }

    val costCents = parsePesoToCents(costText) ?: 0L
    val priceCents = parsePesoToCents(priceText) ?: 0L
    val profitCents = priceCents - costCents
    val canSave = name.isNotBlank() && priceCents > 0L

    val unitPresets = listOf("pcs", "sachet", "pack", "bottle")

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
                    Text(
                        text = when {
                            isUnknownBarcodeMode -> "New Barcode Item"
                            existing != null -> "Edit Product"
                            else -> "Add Product"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (isUnknownBarcodeMode) {
                        Text(
                            text = "Barcode captured! Fill in details to save and add to cart.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { isFavorite = !isFavorite },
                    modifier = Modifier.testTag("product_favorite_toggle")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Pin to quick-tap grid",
                        tint = if (isFavorite) StoreTheme.semantics.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product name *") },
                placeholder = { Text("e.g. Kopiko Blanca Twin Pack") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            OutlinedTextField(
                value = barcode,
                onValueChange = { barcode = it.trim() },
                label = { Text("Barcode (optional for tingi / ice)") },
                leadingIcon = {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_barcode_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("Cost (Puhunan)") },
                    prefix = { Text("₱") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_cost_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Selling price *") },
                    prefix = { Text("₱") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input")
                )
            }

            // Live margin preview pill
            if (priceCents > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (profitCents >= 0L) {
                        StoreTheme.semantics.profitContainer
                    } else {
                        StoreTheme.semantics.dangerContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profit per $unitType",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val pct = if (costCents > 0L) (profitCents * 100L) / costCents else 0L
                        Text(
                            text = "${profitCents.toPesoString(includeSign = true)}${if (costCents > 0L) " ($pct%)" else ""}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (profitCents >= 0L) {
                                StoreTheme.semantics.profit
                            } else {
                                StoreTheme.semantics.danger
                            }
                        )
                    }
                }
            }

            if (existing == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Starting stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_stock_input")
                    )
                    OutlinedTextField(
                        value = reorderText,
                        onValueChange = { reorderText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Low-stock alert") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_reorder_input")
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = "Current stock",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${existing.stockQty} ${existing.unitType} · Use Restock",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reorderText,
                        onValueChange = { reorderText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Low-stock alert") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_reorder_input")
                    )
                }
            }

            Text(
                text = "Unit Type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                unitPresets.forEach { preset ->
                    FilterChip(
                        selected = unitType == preset,
                        onClick = { unitType = preset },
                        label = { Text(preset) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = unitsPerPack,
                    onValueChange = { unitsPerPack = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Pcs per pack/tray") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    placeholder = { Text("Beverages, Noodles...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pin to Quick-Tap Grid",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Shows on the Sell screen for 1-tap checkout",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = isFavorite,
                    onCheckedChange = { isFavorite = it }
                )
            }

            if (existing != null && onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = StoreTheme.semantics.danger
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("delete_product_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Delete", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            onSave(
                                name.trim(),
                                barcode.trim().takeIf { it.isNotEmpty() },
                                category.trim().ifEmpty { "General" },
                                unitType.trim().ifEmpty { "pcs" },
                                unitsPerPack.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                costCents,
                                priceCents,
                                stockText.toIntOrNull() ?: 0,
                                reorderText.toIntOrNull() ?: 5,
                                isFavorite
                            )
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("save_product_button")
                    ) {
                        Text("Save Changes", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Button(
                    onClick = {
                        onSave(
                            name.trim(),
                            barcode.trim().takeIf { it.isNotEmpty() },
                            category.trim().ifEmpty { "General" },
                            unitType.trim().ifEmpty { "pcs" },
                            unitsPerPack.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            costCents,
                            priceCents,
                            stockText.toIntOrNull() ?: 0,
                            reorderText.toIntOrNull() ?: 5,
                            isFavorite
                        )
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_product_button")
                ) {
                    Text(
                        text = if (isUnknownBarcodeMode) "Save & Add to Cart" else "Save Product",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDeleteConfirm && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${existing.name}?") },
            text = {
                Text(
                    "This removes the item from your Stock list. Items linked to past sales or restocks are protected so your records stay accurate."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existing)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StoreTheme.semantics.danger
                    ),
                    modifier = Modifier.testTag("confirm_delete_product_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
