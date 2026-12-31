package com.example.sarisari.scanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.ui.components.StatusBadge
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.StoreTheme
import java.io.File

@Composable
internal fun ScannedProductCard(
    product: ProductEntity,
    currentCount: Int,
    lowStockThreshold: Int,
    isRestockMode: Boolean,
    modifier: Modifier = Modifier
) {
    val isOut = product.stockQty <= 0
    val isLow = product.stockQty <= lowStockThreshold
    val profit = product.sellingPriceCents - product.costPriceCents
    val stripeColor = when {
        isOut -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        isLow -> StoreTheme.semantics.warning
        else -> MaterialTheme.colorScheme.primary
    }

    val imageFile = remember(product.imagePath) {
        product.imagePath?.let { File(it) }?.takeIf { it.exists() }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("scanner_product_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(stripeColor)
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StoreTheme.semantics.cardSubtle,
                border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
                modifier = Modifier
                    .padding(start = 10.dp, top = 9.dp, bottom = 9.dp)
                    .size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    if (imageFile != null) {
                        AsyncImage(
                            model = imageFile,
                            contentDescription = product.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOut) {
                        StatusBadge(
                            text = "OUT",
                            containerColor = StoreTheme.semantics.dangerContainer,
                            contentColor = StoreTheme.semantics.danger
                        )
                    } else if (isLow) {
                        StatusBadge(
                            text = "LOW",
                            containerColor = StoreTheme.semantics.warningContainer,
                            contentColor = StoreTheme.semantics.warning
                        )
                    }
                }

                val profitColor = if (profit >= 0L) StoreTheme.semantics.profit else StoreTheme.semantics.danger
                val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                val primaryTextColor = MaterialTheme.colorScheme.onSurface
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = primaryTextColor, fontWeight = FontWeight.SemiBold)) {
                            append(product.sellingPriceCents.toPesoString())
                        }
                        withStyle(SpanStyle(color = secondaryTextColor)) {
                            append(" · Cost ${product.costPriceCents.toPesoString()} ")
                        }
                        withStyle(SpanStyle(color = profitColor, fontWeight = FontWeight.SemiBold)) {
                            append("(${profit.toPesoString(includeSign = true)})")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = product.stockQty.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = when {
                                isOut -> StoreTheme.semantics.danger
                                isLow -> StoreTheme.semantics.warning
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = "pcs left",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val pillText = if (isRestockMode) {
                        "+$currentCount to add"
                    } else if (currentCount > 0) {
                        "$currentCount in cart"
                    } else {
                        "0 in cart"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (currentCount > 0) StoreTheme.semantics.brandContainer else StoreTheme.semantics.cardSubtle
                    ) {
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (currentCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ScannerQuantityControlBar(
    productId: Long,
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    var textValue by remember(productId) {
        val initial = quantity.toString()
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }

    LaunchedEffect(quantity, productId) {
        val currentParsed = textValue.text.toIntOrNull() ?: 0
        if (currentParsed != quantity || (textValue.text.isEmpty() && !isFocused)) {
            val next = quantity.toString()
            textValue = TextFieldValue(next, TextRange(next.length))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("scanner_quantity_bar"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(-5, -2, -1).forEach { delta ->
            ScannerDeltaButton(
                label = delta.toString(),
                isPositive = false,
                onClick = {
                    focusManager.clearFocus()
                    onQuantityChange((quantity + delta).coerceAtLeast(0))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scanner_qty_minus_${-delta}")
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(56.dp)
                .height(48.dp)
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) AccentTeal else StoreTheme.semantics.divider,
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            BasicTextField(
                value = textValue,
                onValueChange = { incoming ->
                    val digitsOnly = incoming.text.filter { it.isDigit() }.take(4)
                    textValue = incoming.copy(text = digitsOnly)
                    onQuantityChange(digitsOnly.toIntOrNull() ?: 0)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                cursorBrush = SolidColor(AccentTeal),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .onFocusChanged { focusState ->
                        isFocused = focusState.isFocused
                        if (!focusState.isFocused && textValue.text.isEmpty()) {
                            val reset = quantity.toString()
                            textValue = TextFieldValue(reset, TextRange(reset.length))
                        }
                    }
                    .testTag("scanner_qty_input")
            )
        }

        listOf(1, 2, 5).forEach { delta ->
            ScannerDeltaButton(
                label = "+$delta",
                isPositive = true,
                onClick = {
                    focusManager.clearFocus()
                    onQuantityChange((quantity + delta).coerceAtMost(9999))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scanner_qty_plus_$delta")
            )
        }
    }
}

@Composable
private fun ScannerDeltaButton(
    label: String,
    isPositive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isPositive) AccentTeal else Color.Black.copy(alpha = 0.68f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isPositive) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.20f)
        ),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
