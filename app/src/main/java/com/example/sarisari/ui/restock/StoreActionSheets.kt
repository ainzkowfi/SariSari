package com.example.sarisari.ui.restock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import com.example.sarisari.data.local.ReturnCondition
import com.example.sarisari.data.local.ReturnType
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
            Text(text = "Restock Item", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "${product.name} · Currently ${product.stockQty} ${product.unitType}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !usePackMode,
                    onClick = { usePackMode = false },
                    label = { Text("By ${product.unitType}") }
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
                        label = { Text("${product.unitType}/pack") },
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
                            text = "+$totalPiecesAdded ${product.unitType}",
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReturnSheet(
    products: List<ProductEntity>,
    initialProduct: ProductEntity? = null,
    saleId: Long? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        product: ProductEntity,
        qty: Int,
        refundCents: Long,
        condition: ReturnCondition,
        type: ReturnType,
        note: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedProduct by remember { mutableStateOf(initialProduct ?: products.firstOrNull()) }
    var type by remember { mutableStateOf(ReturnType.CUSTOMER_REFUND) }
    var condition by remember { mutableStateOf(ReturnCondition.RESELLABLE) }
    var qtyText by remember { mutableStateOf("1") }
    var refundText by remember {
        mutableStateOf(
            initialProduct?.let { "%.2f".format(it.sellingPriceCents / 100.0) }
                ?: products.firstOrNull()?.let { "%.2f".format(it.sellingPriceCents / 100.0) }
                ?: ""
        )
    }
    var note by remember { mutableStateOf("") }

    val qty = qtyText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val refundCents = if (type == ReturnType.CUSTOMER_REFUND) {
        parsePesoToCents(refundText) ?: 0L
    } else {
        0L
    }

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
            Text(
                text = if (saleId != null) "Return / Refund (Sale #$saleId)" else "Return, Exchange or BO",
                style = MaterialTheme.typography.titleLarge
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = type == ReturnType.CUSTOMER_REFUND,
                    onClick = { type = ReturnType.CUSTOMER_REFUND },
                    label = { Text("Customer Refund") }
                )
                FilterChip(
                    selected = type == ReturnType.CUSTOMER_EXCHANGE,
                    onClick = { type = ReturnType.CUSTOMER_EXCHANGE },
                    label = { Text("Exchange") }
                )
                FilterChip(
                    selected = type == ReturnType.SUPPLIER_BO,
                    onClick = {
                        type = ReturnType.SUPPLIER_BO
                        condition = ReturnCondition.DAMAGED
                    },
                    label = { Text("Supplier BO") }
                )
            }

            if (products.isNotEmpty() && initialProduct == null) {
                Text(
                    text = "Select Product",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    products.take(12).forEach { prod ->
                        FilterChip(
                            selected = selectedProduct?.id == prod.id,
                            onClick = {
                                selectedProduct = prod
                                refundText = "%.2f".format((prod.sellingPriceCents * qty.coerceAtLeast(1)) / 100.0)
                            },
                            label = { Text(prod.name.take(18)) }
                        )
                    }
                }
            } else if (selectedProduct != null) {
                Text(
                    text = "Item: ${selectedProduct?.name}",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (type != ReturnType.SUPPLIER_BO) {
                Text(
                    text = "Is it still sellable?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = condition == ReturnCondition.RESELLABLE,
                        onClick = { condition = ReturnCondition.RESELLABLE },
                        label = { Text("Yes · Resellable") }
                    )
                    FilterChip(
                        selected = condition == ReturnCondition.DAMAGED,
                        onClick = { condition = ReturnCondition.DAMAGED },
                        label = { Text("Damaged") }
                    )
                    FilterChip(
                        selected = condition == ReturnCondition.EXPIRED,
                        onClick = { condition = ReturnCondition.EXPIRED },
                        label = { Text("Expired") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                if (type == ReturnType.CUSTOMER_REFUND) {
                    OutlinedTextField(
                        value = refundText,
                        onValueChange = { refundText = it },
                        label = { Text("Cash refunded") },
                        prefix = { Text("₱") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val impactSummary = when {
                type == ReturnType.SUPPLIER_BO -> "Stock -$qty · Refund ₱0 · Added to Pending BO"
                condition == ReturnCondition.RESELLABLE && type == ReturnType.CUSTOMER_REFUND ->
                    "Stock +$qty · Refund ${refundCents.toPesoString()}"
                condition != ReturnCondition.RESELLABLE && type == ReturnType.CUSTOMER_REFUND ->
                    "Stock unchanged (waste) · Refund ${refundCents.toPesoString()}"
                condition == ReturnCondition.RESELLABLE -> "Stock +$qty · Refund ₱0"
                else -> "Stock unchanged · Refund ₱0"
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StoreTheme.semantics.warningContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = impactSummary,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = StoreTheme.semantics.warning,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Reason / note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val p = selectedProduct ?: return@Button
                    onConfirm(p, qty, refundCents, condition, type, note)
                },
                enabled = selectedProduct != null && qty > 0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_return_button")
            ) {
                Text("Save Record")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
