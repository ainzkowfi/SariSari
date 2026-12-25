package com.example.sarisari.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.SaleTicketData
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaleTicketDialog(
    storeName: String,
    ticket: SaleTicketData,
    onDismiss: () -> Unit,
    onReturnSale: ((SaleEntity) -> Unit)? = null
) {
    val sale = ticket.sale
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }
    val ticketSurface = MaterialTheme.colorScheme.surface
    val dividerColor = StoreTheme.semantics.divider
    val edgeHeight = 10.dp

    val totalQty = remember(ticket.items) { ticket.items.sumOf { it.qty } }
    val isUtang = sale.paymentType == PaymentType.UTANG
    val paidCents = sale.amountTenderedCents ?: if (!isUtang) sale.totalAmountCents else 0L
    val changeCents = sale.changeCents ?: if (!isUtang) (paidCents - sale.totalAmountCents).coerceAtLeast(0L) else 0L
    val remainingUtangCents = if (isUtang) (sale.totalAmountCents - paidCents).coerceAtLeast(0L) else 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(12.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.12f)
                )
                .testTag("sale_ticket_modal")
        ) {
            TicketZigZagEdge(
                color = ticketSurface,
                isTop = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(edgeHeight)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ticketSurface)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = StoreTheme.semantics.brandContainer,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = storeName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Sales Ticket",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))
                DashedTicketDivider(color = dividerColor)
                Spacer(Modifier.height(10.dp))

                TicketMetaRow(
                    label = "Ticket No.",
                    value = "#${sale.id.toString().padStart(4, '0')}"
                )
                Spacer(Modifier.height(4.dp))
                TicketMetaRow(
                    label = "Date & Time",
                    value = dateFmt.format(Date(sale.timestamp))
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Payment",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusBadge(
                        text = if (isUtang && sale.debtorName != null) {
                            if (paidCents > 0L) "SPLIT · ${sale.debtorName}" else "UTANG · ${sale.debtorName}"
                        } else if (sale.paymentType == PaymentType.GCASH) {
                            "CASH"
                        } else {
                            sale.paymentType.name
                        },
                        containerColor = if (isUtang) {
                            StoreTheme.semantics.warningContainer
                        } else {
                            StoreTheme.semantics.brandContainer
                        },
                        contentColor = if (isUtang) {
                            StoreTheme.semantics.warning
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }

                Spacer(Modifier.height(12.dp))
                DashedTicketDivider(color = dividerColor)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Items${if (totalQty > 0) " ($totalQty)" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Amount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (ticket.items.isEmpty()) {
                        Text(
                            text = "Itemized list unavailable for this entry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    } else {
                        ticket.items.forEach { item ->
                            val lineTotal = item.priceAtSaleCents * item.qty
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.qty}× ${item.productNameSnapshot.ifBlank { "Item #${item.productId}" }}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@ ${item.priceAtSaleCents.toPesoString()} each",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                MoneyText(
                                    cents = lineTotal,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                DashedTicketDivider(color = dividerColor)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MoneyText(
                        cents = sale.totalAmountCents,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isUtang) {
                            TicketMetaRow(
                                label = "Debtor",
                                value = sale.debtorName ?: "Utang Account"
                            )
                            TicketMetaRow(
                                label = "Money Given",
                                value = paidCents.toPesoString()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Added to Utang",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StoreTheme.semantics.warning
                                )
                                MoneyText(
                                    cents = remainingUtangCents,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StoreTheme.semantics.warning
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Money Given",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                MoneyText(
                                    cents = paidCents,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StoreTheme.semantics.profit
                                )
                                MoneyText(
                                    cents = changeCents,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StoreTheme.semantics.profit
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Thank you for your purchase!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onReturnSale != null) {
                        TextButton(
                            onClick = {
                                onDismiss()
                                onReturnSale(sale)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ticket_return_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Undo,
                                contentDescription = null,
                                tint = StoreTheme.semantics.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Return",
                                style = MaterialTheme.typography.labelLarge,
                                color = StoreTheme.semantics.warning
                            )
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("ticket_done_button")
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            TicketZigZagEdge(
                color = ticketSurface,
                isTop = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(edgeHeight)
            )
        }
    }
}

/**
 * Long scrollable ticket modal showing the full daily purchased product list,
 * total sales, cash/utang summary, and clickable individual sale receipts.
 */
@Composable
fun DailySalesTicketDialog(
    storeName: String,
    group: DailySalesGroup,
    onSelectTicket: (SaleTicketData) -> Unit,
    onDismiss: () -> Unit
) {
    val ticketSurface = MaterialTheme.colorScheme.surface
    val dividerColor = StoreTheme.semantics.divider
    val edgeHeight = 10.dp
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val totalUnits = remember(group) { group.itemsSold.sumOf { it.totalQty } }
    val utangTotalCents = remember(group) {
        group.tickets.filter { it.sale.paymentType == PaymentType.UTANG }.sumOf { ticket ->
            val paid = ticket.sale.amountTenderedCents ?: 0L
            (ticket.sale.totalAmountCents - paid).coerceAtLeast(0L)
        }
    }
    val cashCollectedCents = (group.totalSalesCents - utangTotalCents).coerceAtLeast(0L)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(12.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.14f)
                )
                .testTag("daily_sales_ticket_modal")
        ) {
            TicketZigZagEdge(
                color = ticketSurface,
                isTop = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(edgeHeight)
            )

            // Long scrollable receipt body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ticketSurface)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "DAILY PURCHASED ITEMS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = group.displayLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))
                DashedTicketDivider(color = dividerColor)
                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Product ($totalUnits pcs)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    group.itemsSold.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.totalQty}× ${item.productName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val avgPrice = if (item.totalQty > 0) item.totalRevenueCents / item.totalQty else 0L
                                Text(
                                    text = "${avgPrice.toPesoString()} avg each",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            MoneyText(
                                cents = item.totalRevenueCents,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    DashedTicketDivider(color = dividerColor)
                    Spacer(Modifier.height(2.dp))

                    // Grand totals summary block
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Sales",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MoneyText(
                            cents = group.totalSalesCents,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TicketMetaRow(
                                label = "Transactions",
                                value = "${group.transactionCount}"
                            )
                            TicketMetaRow(
                                label = "Cash Collected",
                                value = cashCollectedCents.toPesoString()
                            )
                            TicketMetaRow(
                                label = "Remaining Utang",
                                value = utangTotalCents.toPesoString()
                            )
                        }
                    }

                    if (group.tickets.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        DashedTicketDivider(color = dividerColor)
                        Text(
                            text = "Receipts (tap to open ticket)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        group.tickets.forEach { ticket ->
                            Surface(
                                onClick = { onSelectTicket(ticket) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.background,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${ticket.sale.id.toString().padStart(4, '0')} · ${timeFmt.format(Date(ticket.sale.timestamp))}${ticket.sale.debtorName?.let { " · $it" } ?: ""}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    MoneyText(
                                        cents = ticket.sale.totalAmountCents,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("daily_ticket_done_button")
                ) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            TicketZigZagEdge(
                color = ticketSurface,
                isTop = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(edgeHeight)
            )
        }
    }
}

@Composable
private fun TicketMetaRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DashedTicketDivider(color: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    }
}

@Composable
private fun TicketZigZagEdge(
    color: Color,
    isTop: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val toothWidth = 16.dp.toPx()
        val count = (size.width / toothWidth).toInt().coerceAtLeast(1)
        val step = size.width / count
        val path = Path()

        if (isTop) {
            path.moveTo(0f, size.height)
            for (i in 0 until count) {
                val xStart = i * step
                path.lineTo(xStart + step * 0.5f, 0f)
                path.lineTo(xStart + step, size.height)
            }
            path.close()
        } else {
            path.moveTo(0f, 0f)
            for (i in 0 until count) {
                val xStart = i * step
                path.lineTo(xStart + step * 0.5f, size.height)
                path.lineTo(xStart + step, 0f)
            }
            path.close()
        }
        drawPath(path = path, color = color)
    }
}
