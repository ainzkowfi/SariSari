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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.dto.DailyChartPoint
import com.example.sarisari.data.local.dto.toCompactPesoString
import com.example.sarisari.data.local.dto.toPesoString
import com.example.ui.theme.ChartProfitGold
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun fillMissingChartDays(
    rawPoints: List<DailyChartPoint>,
    dayCount: Int
): List<DailyChartPoint> {
    if (dayCount <= 0) return rawPoints
    val byDay = rawPoints.associateBy { it.day }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -(dayCount - 1))
    return List(dayCount) {
        val key = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        byDay[key] ?: DailyChartPoint(day = key, totalSalesCents = 0L, totalProfitCents = 0L)
    }
}

private fun formatShortDayLabel(dayKey: String, isCompact: Boolean): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(dayKey) ?: return dayKey.takeLast(2)
        val fmt = SimpleDateFormat(if (isCompact) "d" else "EEE", Locale.getDefault())
        fmt.format(date)
    } catch (_: Exception) {
        dayKey.takeLast(2)
    }
}

@Composable
fun DailySalesProfitChart(
    points: List<DailyChartPoint>,
    modifier: Modifier = Modifier,
    dayCount: Int = 7
) {
    val filledPoints = remember(points, dayCount) {
        fillMissingChartDays(points, dayCount)
    }

    var selectedIndex by remember(filledPoints) {
        mutableIntStateOf(
            filledPoints.indexOfLast { it.totalSalesCents > 0L || it.totalProfitCents > 0L }
                .takeIf { it >= 0 } ?: filledPoints.lastIndex.coerceAtLeast(0)
        )
    }
    var animateTrigger by remember(filledPoints) { mutableStateOf(false) }
    LaunchedEffect(filledPoints) { animateTrigger = true }
    val progress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "chartReveal"
    )

    val salesColor = MaterialTheme.colorScheme.primary // Sage Teal (#2B6E67)
    val profitColor = ChartProfitGold                  // Warm Gold/Amber (#C78A3B)
    val gridColor = StoreTheme.semantics.divider
    val trackColor = StoreTheme.semantics.cardSubtle
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val hasAnySales = remember(filledPoints) {
        filledPoints.any { it.totalSalesCents > 0L || it.totalProfitCents > 0L }
    }
    val maxValue = remember(filledPoints) {
        (filledPoints.maxOfOrNull { maxOf(it.totalSalesCents, it.totalProfitCents) } ?: 100L)
            .coerceAtLeast(100L)
    }

    val selected = filledPoints.getOrNull(selectedIndex) ?: filledPoints.last()

    Column(modifier = modifier.fillMaxWidth()) {
        // Selected point header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selected.day.takeLast(5), // MM-DD
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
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
                    text = if (hasAnySales) maxValue.toCompactPesoString() else "₱100",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = if (hasAnySales) (maxValue / 2).toCompactPesoString() else "₱50",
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
                    .pointerInput(filledPoints) {
                        detectTapGestures { tapOffset ->
                            val slotWidth = size.width.toFloat() / filledPoints.size.coerceAtLeast(1)
                            val idx = (tapOffset.x / slotWidth).toInt().coerceIn(0, filledPoints.lastIndex)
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
                        strokeWidth = 0.75.dp.toPx(),
                        pathEffect = if (frac < 1f) dashEffect else null
                    )
                }

                val slotWidth = size.width / filledPoints.size.coerceAtLeast(1)
                val barPairGap = if (filledPoints.size > 10) 1.5.dp.toPx() else 3.dp.toPx()
                val barPairWidth = (slotWidth * 0.66f).coerceAtMost(32.dp.toPx())
                val singleBarWidth = ((barPairWidth - barPairGap) / 2f).coerceAtLeast(2.dp.toPx())
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val trackStroke = 1.dp.toPx()

                filledPoints.forEachIndexed { index, pt ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val salesX = centerX - singleBarWidth - barPairGap / 2f
                    val profitX = centerX + barPairGap / 2f
                    val isSelected = index == selectedIndex

                    // Faint background track bars so ₱0 days keep rhythm across all slots
                    drawRoundRect(
                        color = trackColor.copy(alpha = if (isSelected) 0.9f else 0.55f),
                        topLeft = Offset(salesX, 0f),
                        size = Size(singleBarWidth, size.height - trackStroke),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = trackColor.copy(alpha = if (isSelected) 0.9f else 0.55f),
                        topLeft = Offset(profitX, 0f),
                        size = Size(singleBarWidth, size.height - trackStroke),
                        cornerRadius = corner
                    )

                    val alpha = if (isSelected) 1f else 0.5f
                    if (pt.totalSalesCents > 0L) {
                        val salesRatio = (pt.totalSalesCents.toFloat() / maxValue.toFloat()) * progress
                        val salesHeight = (size.height * salesRatio).coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = salesColor.copy(alpha = alpha),
                            topLeft = Offset(salesX, size.height - salesHeight),
                            size = Size(singleBarWidth, salesHeight),
                            cornerRadius = corner
                        )
                    } else {
                        drawRoundRect(
                            color = gridColor.copy(alpha = 0.7f),
                            topLeft = Offset(salesX, size.height - 2.dp.toPx()),
                            size = Size(singleBarWidth, 2.dp.toPx()),
                            cornerRadius = corner
                        )
                    }

                    if (pt.totalProfitCents > 0L) {
                        val profitRatio = (pt.totalProfitCents.toFloat() / maxValue.toFloat()) * progress
                        val profitHeight = (size.height * profitRatio).coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = profitColor.copy(alpha = alpha),
                            topLeft = Offset(profitX, size.height - profitHeight),
                            size = Size(singleBarWidth, profitHeight),
                            cornerRadius = corner
                        )
                    } else {
                        drawRoundRect(
                            color = gridColor.copy(alpha = 0.7f),
                            topLeft = Offset(profitX, size.height - 2.dp.toPx()),
                            size = Size(singleBarWidth, 2.dp.toPx()),
                            cornerRadius = corner
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        val isCompact = filledPoints.size > 7
        val stride = if (filledPoints.size > 14) 5 else 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 38.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            filledPoints.forEachIndexed { index, pt ->
                val showLabel = !isCompact || index % stride == 0 || index == filledPoints.lastIndex
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (showLabel) {
                        Text(
                            text = formatShortDayLabel(pt.day, isCompact = isCompact),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (index == selectedIndex) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                labelColor
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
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
