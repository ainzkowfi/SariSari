package com.example.sarisari.ui.sell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.ui.components.MoneyText
import com.example.ui.theme.StoreTheme

@Composable
fun QuickQtyDialog(
    product: ProductEntity,
    currentQty: Int,
    onApplyQty: (Int) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val maxQty = product.stockQty.coerceAtLeast(0)
    var qtyText by remember(product.id) { mutableStateOf(if (currentQty > 0) currentQty.toString() else "0") }
    var replaceOnNextDigit by remember(product.id) { mutableStateOf(true) }
    var hitStockLimit by remember(product.id) { mutableStateOf(false) }

    val parsedQty = qtyText.toIntOrNull() ?: 0
    val lineSubtotalCents = parsedQty.toLong() * product.sellingPriceCents

    fun setClamped(value: Int) {
        val next = value.coerceIn(0, maxQty)
        hitStockLimit = value > maxQty
        qtyText = next.toString()
        replaceOnNextDigit = false
    }

    fun onDigit(digit: String) {
        val candidateText = if (replaceOnNextDigit || qtyText == "0") digit else qtyText + digit
        val candidate = candidateText.toIntOrNull() ?: maxQty
        if (candidate > maxQty) {
            qtyText = maxQty.toString()
            hitStockLimit = true
        } else {
            qtyText = candidate.toString()
            hitStockLimit = false
        }
        replaceOnNextDigit = false
    }

    fun onBackspace() {
        hitStockLimit = false
        if (replaceOnNextDigit) {
            qtyText = "0"
            replaceOnNextDigit = false
            return
        }
        qtyText = if (qtyText.length <= 1) "0" else qtyText.dropLast(1)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("quick_qty_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Product Name, Price & Stock, Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${product.sellingPriceCents.toPesoString()} · ${product.stockQty} left",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = if (hitStockLimit) StoreTheme.semantics.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("quick_qty_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close quantity editor",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Qty Display & Live Line Subtotal
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hitStockLimit) StoreTheme.semantics.warning else StoreTheme.semantics.divider
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "QUANTITY",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = parsedQty.toString(),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("quick_qty_value")
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (hitStockLimit) "MAX $maxQty" else "LINE TOTAL",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                                color = if (hitStockLimit) StoreTheme.semantics.warning else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                cents = lineSubtotalCents,
                                style = MaterialTheme.typography.titleLarge,
                                color = if (parsedQty > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Quick adjustment chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickDeltaChip(
                        label = "−1",
                        enabled = parsedQty > 0,
                        onClick = { setClamped(parsedQty - 1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_qty_minus_1")
                    )
                    QuickDeltaChip(
                        label = "+1",
                        enabled = parsedQty < maxQty,
                        onClick = { setClamped(parsedQty + 1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_qty_plus_1")
                    )
                    QuickDeltaChip(
                        label = "+5",
                        enabled = parsedQty < maxQty,
                        onClick = { setClamped(parsedQty + 5) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_qty_plus_5")
                    )
                    QuickDeltaChip(
                        label = "+10",
                        enabled = parsedQty < maxQty,
                        onClick = { setClamped(parsedQty + 10) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_qty_plus_10")
                    )
                }

                // Compact 3x4 Numeric Keypad
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "BACK")
                    )
                    rows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowKeys.forEach { key ->
                                when (key) {
                                    "C" -> QtyKeypadKey(
                                        onClick = {
                                            hitStockLimit = false
                                            qtyText = "0"
                                            replaceOnNextDigit = false
                                        },
                                        containerColor = StoreTheme.semantics.cardSubtle,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_qty_key_clear")
                                    ) {
                                        Text(
                                            text = "C",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = StoreTheme.semantics.danger
                                        )
                                    }
                                    "BACK" -> QtyKeypadKey(
                                        onClick = ::onBackspace,
                                        containerColor = StoreTheme.semantics.cardSubtle,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_qty_key_backspace")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    else -> QtyKeypadKey(
                                        onClick = { onDigit(key) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_qty_key_$key")
                                    ) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentQty > 0) {
                        TextButton(
                            onClick = onRemove,
                            modifier = Modifier.testTag("quick_qty_remove_button")
                        ) {
                            Text(
                                text = "Remove",
                                style = MaterialTheme.typography.labelLarge,
                                color = StoreTheme.semantics.danger
                            )
                        }
                    } else {
                        Spacer(Modifier.size(0.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("quick_qty_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onApplyQty(parsedQty) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_qty_apply_button")
                    ) {
                        Text(
                            text = when {
                                parsedQty <= 0 && currentQty > 0 -> "Remove"
                                currentQty == 0 && parsedQty > 0 -> "Add $parsedQty"
                                else -> "Apply"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDeltaChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) StoreTheme.semantics.brandContainer else StoreTheme.semantics.cardSubtle.copy(alpha = 0.6f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
        }
    }
}

@Composable
private fun QtyKeypadKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.background,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
    ) {
        content()
    }
}
