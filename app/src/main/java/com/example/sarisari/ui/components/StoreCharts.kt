package com.example.sarisari.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.dto.DailyChartPoint
import com.example.sarisari.data.local.dto.toCompactPesoString
import com.example.sarisari.data.local.dto.toPesoString
import com.example.ui.theme.StoreTheme

@Composable
fun DailySalesProfitChart(
    points: List<DailyChartPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(168.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sales and profit bars will appear here as you log transactions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    var animateTrigger by remember(points) { mutableStateOf(false) }
    LaunchedEffect(points) { animateTrigger = true }
    val progress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "chartReveal"
    )

    val salesColor = MaterialTheme.colorScheme.primary
    val profitColor = StoreTheme.semantics.profit
    val gridColor = StoreTheme.semantics.divider
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val maxValue = remember(points) {
        (points.maxOfOrNull { maxOf(it.totalSalesCents, it.totalProfitCents) } ?: 100L)
            .coerceAtLeast(100L)
    }

    val selected = points.getOrNull(selectedIndex) ?: points.last()

    Column(modifier = modifier.fillMaxWidth()) {
        // Selected point header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selected.day.takeLast(5), // MM-DD
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendValue(
                    dotColor = salesColor,
                    label = "Sales",
                    value = selected.totalSalesCents.toPesoString()
                )
                LegendValue(
                    dotColor = profitColor,
                    label = "Profit",
                    value = selected.totalProfitCents.toPesoString()
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .height(148.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = maxValue.toCompactPesoString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = (maxValue / 2).toCompactPesoString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = "₱0",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(148.dp)
                    .pointerInput(points) {
                        detectTapGestures { tapOffset ->
                            val slotWidth = size.width.toFloat() / points.size.coerceAtLeast(1)
                            val idx = (tapOffset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                            selectedIndex = idx
                        }
                    }
            ) {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = size.height * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (frac < 1f) dashEffect else null
                    )
                }

                val slotWidth = size.width / points.size.coerceAtLeast(1)
                val barPairWidth = (slotWidth * 0.62f).coerceAtMost(36.dp.toPx())
                val singleBarWidth = (barPairWidth - 4.dp.toPx()) / 2f
                val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

                points.forEachIndexed { index, pt ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val isSelected = index == selectedIndex
                    val salesRatio = (pt.totalSalesCents.toFloat() / maxValue.toFloat()) * progress
                    val profitRatio = (pt.totalProfitCents.toFloat() / maxValue.toFloat()) * progress
                    val salesHeight = (size.height * salesRatio).coerceAtLeast(4.dp.toPx())
                    val profitHeight = (size.height * profitRatio).coerceAtLeast(3.dp.toPx())

                    val alpha = if (isSelected) 1f else 0.45f

                    drawRoundRect(
                        color = salesColor.copy(alpha = alpha),
                        topLeft = Offset(centerX - singleBarWidth - 2.dp.toPx(), size.height - salesHeight),
                        size = Size(singleBarWidth, salesHeight),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = profitColor.copy(alpha = alpha),
                        topLeft = Offset(centerX + 2.dp.toPx(), size.height - profitHeight),
                        size = Size(singleBarWidth, profitHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 44.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            val stride = if (points.size > 7) 2 else 1
            points.forEachIndexed { index, pt ->
                if (index % stride == 0 || index == points.lastIndex) {
                    Text(
                        text = pt.day.takeLast(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == selectedIndex) MaterialTheme.colorScheme.primary else labelColor
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendValue(
    dotColor: Color,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = "$label $value",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
