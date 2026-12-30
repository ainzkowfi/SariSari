package com.example.sarisari.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StoreTheme

val PhilippineDenominationsCents = listOf(
    100L, 500L, 1000L, 2000L, 5000L, 10000L, 20000L, 50000L, 100000L
)

const val MaxKeypadCents = 999_999_900L

sealed interface QuickKeyAction {
    val label: String
    val highlighted: Boolean

    data class Exact(
        override val label: String = "Exact",
        override val highlighted: Boolean
    ) : QuickKeyAction

    data class Bill(
        val cents: Long,
        override val highlighted: Boolean = false
    ) : QuickKeyAction {
        override val label: String = "+₱${cents / 100L}"
    }

    data object Clear : QuickKeyAction {
        override val label: String = "Clear"
        override val highlighted: Boolean = false
    }
}

@Composable
fun SummaryAmountCard(
    label: String,
    amountText: String,
    isPlaceholder: Boolean,
    containerColor: Color,
    borderColor: Color,
    labelColor: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isPlaceholder) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            border = BorderStroke(width = 1.5.dp, color = borderColor),
            modifier = modifier,
            content = content
        )
    } else {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            border = BorderStroke(width = 1.5.dp, color = borderColor),
            modifier = modifier,
            content = content
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PosNumericKeypad(
    quickKeys: List<QuickKeyAction>,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onQuickKey: (QuickKeyAction) -> Unit,
    testTagPrefix: String = "keypad"
) {
    val digitRows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "⌫")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(3f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            digitRows.forEach { rowKeys ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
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
                                    .testTag("${testTagPrefix}_backspace")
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
                                    .testTag("${testTagPrefix}_${if (key == ".") "dot" else key}")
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
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickKeys.forEachIndexed { idx, quickAction ->
                val containerColor = when (quickAction) {
                    is QuickKeyAction.Exact -> MaterialTheme.colorScheme.primary
                    QuickKeyAction.Clear -> StoreTheme.semantics.dangerContainer
                    is QuickKeyAction.Bill -> if (quickAction.highlighted) {
                        StoreTheme.semantics.brandContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                }
                val borderColor = when (quickAction) {
                    is QuickKeyAction.Exact -> MaterialTheme.colorScheme.primary
                    QuickKeyAction.Clear -> StoreTheme.semantics.danger.copy(alpha = 0.35f)
                    is QuickKeyAction.Bill -> if (quickAction.highlighted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        StoreTheme.semantics.divider
                    }
                }
                val contentColor = when (quickAction) {
                    is QuickKeyAction.Exact -> MaterialTheme.colorScheme.onPrimary
                    QuickKeyAction.Clear -> StoreTheme.semantics.danger
                    is QuickKeyAction.Bill -> if (quickAction.highlighted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                }
                Surface(
                    onClick = { onQuickKey(quickAction) },
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    border = BorderStroke(width = 1.dp, color = borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("${testTagPrefix}_quick_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = quickAction.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

fun buildPaymentQuickKeys(
    targetCents: Long,
    typedCents: Long?,
    isBlank: Boolean
): List<QuickKeyAction> {
    val exactHighlighted = isBlank || typedCents == targetCents
    val lowerBills = PhilippineDenominationsCents.filter { it < targetCents }.takeLast(2)
    val bills = if (lowerBills.size == 2) {
        lowerBills
    } else {
        val fallback = PhilippineDenominationsCents
            .filterNot { it in lowerBills }
            .take(2 - lowerBills.size)
        (lowerBills + fallback).sorted()
    }
    return buildList {
        add(QuickKeyAction.Exact(highlighted = exactHighlighted))
        bills.forEach { add(QuickKeyAction.Bill(it)) }
        add(QuickKeyAction.Clear)
    }
}

fun applyKeypadDigit(current: String, key: String): String {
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

fun formatCentsForKeypad(cents: Long): String {
    return if (cents % 100L == 0L) {
        (cents / 100L).toString()
    } else {
        "%.2f".format(cents / 100.0)
    }
}
