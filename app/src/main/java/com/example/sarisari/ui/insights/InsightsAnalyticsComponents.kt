package com.example.sarisari.ui.insights

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sarisari.data.local.dto.toCompactPesoString
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.components.HigCard
import com.example.sarisari.ui.components.MoneyText
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.ChartProfitGold
import com.example.ui.theme.DisplayMoneyStyle
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val HeroGradientEnd = Color(0xFF1F544E)
private val HeatmapMidTeal = Color(0xFF8CC0B9)
private val HeatmapMidInk = Color(0xFF133A36)
private val WEEKDAY_LABELS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

enum class HottestPeriod(val label: String, val testTag: String) {
    TODAY("Today", "hottest_period_today"),
    MONTH("Month", "hottest_period_month"),
    ALL("All", "hottest_period_all")
}

data class SevenDaySparklinePoint(
    val dayKey: String,
    val shortLabel: String,
    val salesCents: Long
)

data class MonthHeatmapSummary(
    val totalSalesCents: Long,
    val activeDays: Int,
    val maxDaySalesCents: Long
)

data class TopProductRank(
    val productId: Long,
    val productName: String,
    val totalQty: Int,
    val totalRevenueCents: Long,
    val ratioToTop: Float
)

internal fun buildLast7DaysSeries(
    salesByDayKey: Map<String, DailySalesGroup>,
    nowMillis: Long = System.currentTimeMillis()
): List<SevenDaySparklinePoint> {
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -6)
    }
    return List(7) {
        val date = cal.time
        val key = keyFmt.format(date)
        val shortLabel = dayFmt.format(date).take(3)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        SevenDaySparklinePoint(
            dayKey = key,
            shortLabel = shortLabel,
            salesCents = salesByDayKey[key]?.totalSalesCents ?: 0L
        )
    }
}

internal fun computeMonthHeatmapSummary(
    year: Int,
    month: Int,
    salesByDayKey: Map<String, DailySalesGroup>
): MonthHeatmapSummary {
    val monthPrefix = String.format(Locale.US, "%04d-%02d-", year, month + 1)
    var totalCents = 0L
    var activeDays = 0
    var maxDayCents = 0L

    salesByDayKey.forEach { (dayKey, group) ->
        if (dayKey.startsWith(monthPrefix)) {
            totalCents += group.totalSalesCents
            if (group.totalSalesCents > 0L) {
                activeDays += 1
                if (group.totalSalesCents > maxDayCents) {
                    maxDayCents = group.totalSalesCents
                }
            }
        }
    }

    return MonthHeatmapSummary(
        totalSalesCents = totalCents,
        activeDays = activeDays,
        maxDaySalesCents = maxDayCents
    )
}

internal fun buildTopHottestProducts(
    dailySalesGroups: List<DailySalesGroup>,
    period: HottestPeriod,
    limit: Int = 5,
    nowMillis: Long = System.currentTimeMillis()
): List<TopProductRank> {
    if (limit <= 0) return emptyList()
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    val monthPrefix = SimpleDateFormat("yyyy-MM-", Locale.US).format(cal.time)

    val filteredGroups = when (period) {
        HottestPeriod.TODAY -> dailySalesGroups.filter { it.dayKey == todayKey }
        HottestPeriod.MONTH -> dailySalesGroups.filter { it.dayKey.startsWith(monthPrefix) }
        HottestPeriod.ALL -> dailySalesGroups
    }

    data class MutableAggregate(
        val productId: Long,
        var productName: String,
        var totalQty: Int = 0,
        var totalRevenueCents: Long = 0L
    )

    val aggregates = linkedMapOf<String, MutableAggregate>()
    filteredGroups.forEach { group ->
        group.itemsSold.forEach { item ->
            if (item.totalQty <= 0) return@forEach
            val key = if (item.productId > 0L) {
                "id:${item.productId}"
            } else {
                "name:${item.productName.trim().lowercase(Locale.US)}"
            }
            val current = aggregates.getOrPut(key) {
                MutableAggregate(
                    productId = item.productId,
                    productName = item.productName
                )
            }
            if (item.productName.isNotBlank()) {
                current.productName = item.productName
            }
            current.totalQty += item.totalQty
            current.totalRevenueCents += item.totalRevenueCents
        }
    }

    val sorted = aggregates.values
        .sortedWith(
            compareByDescending<MutableAggregate> { it.totalQty }
                .thenByDescending { it.totalRevenueCents }
                .thenBy { it.productName.lowercase(Locale.US) }
        )
        .take(limit)

    val topQty = sorted.firstOrNull()?.totalQty?.coerceAtLeast(1) ?: 1
    return sorted.map { item ->
        TopProductRank(
            productId = item.productId,
            productName = item.productName,
            totalQty = item.totalQty,
            totalRevenueCents = item.totalRevenueCents,
            ratioToTop = (item.totalQty.toFloat() / topQty.toFloat()).coerceIn(0f, 1f)
        )
    }
}

@Composable
fun DailySalesHeroCard(
    dailySalesCents: Long,
    todayGroup: DailySalesGroup?,
    sparklinePoints: List<SevenDaySparklinePoint>,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val todayTransactions = todayGroup?.transactionCount ?: 0
    val todayProfitCents = remember(todayGroup) {
        todayGroup?.tickets?.sumOf { it.sale.totalProfitCents } ?: 0L
    }
    val peak7DayCents = remember(sparklinePoints) {
        sparklinePoints.maxOfOrNull { it.salesCents } ?: 0L
    }

    var revealTriggered by remember(sparklinePoints) { mutableStateOf(false) }
    LaunchedEffect(sparklinePoints) { revealTriggered = true }
    val sparkProgress by animateFloatAsState(
        targetValue = if (revealTriggered) 1f else 0f,
        animationSpec = tween(durationMillis = 440),
        label = "heroSparkReveal"
    )

    val cardModifier = modifier
        .clip(shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .testTag("insights_daily_sales_card")

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = listOf(AccentTeal, HeroGradientEnd)))
                .clipToBounds()
        ) {
            Icon(
                imageVector = Icons.Rounded.Today,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 18.dp, y = (-12).dp)
                    .size(116.dp)
                    .rotate(-16f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Sales",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when (todayTransactions) {
                                    0 -> "Today · No sales yet"
                                    1 -> "Today · 1 sale"
                                    else -> "Today · $todayTransactions sales"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                            if (onClick != null) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open today's sales summary",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MoneyText(
                        cents = dailySalesCents,
                        style = DisplayMoneyStyle,
                        color = Color.White
                    )
                    Text(
                        text = if (todayTransactions > 0) {
                            "${todayProfitCents.toPesoString(includeSign = true)} profit today"
                        } else {
                            "7-day sales pulse"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                // Embedded 7-day momentum sparkline panel
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.11f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "7-Day Momentum",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Text(
                                text = if (peak7DayCents > 0L) {
                                    "Peak ${peak7DayCents.toCompactPesoString()}"
                                } else {
                                    "No sales this week"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            if (sparklinePoints.isEmpty()) return@Canvas
                            val padX = 6.dp.toPx()
                            val padTop = 6.dp.toPx()
                            val padBottom = 6.dp.toPx()
                            val drawWidth = (size.width - padX * 2).coerceAtLeast(1f)
                            val drawHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
                            val baselineY = padTop + drawHeight
                            val maxVal = peak7DayCents.coerceAtLeast(1L).toFloat()

                            val coords = sparklinePoints.mapIndexed { index, pt ->
                                val xFraction = if (sparklinePoints.size == 1) 0.5f else {
                                    index.toFloat() / (sparklinePoints.size - 1).toFloat()
                                }
                                val yFraction = if (peak7DayCents <= 0L) 0f else {
                                    (pt.salesCents.toFloat() / maxVal).coerceIn(0f, 1f)
                                }
                                Offset(
                                    x = padX + xFraction * drawWidth,
                                    y = baselineY - (yFraction * drawHeight)
                                )
                            }

                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    val prev = coords[i - 1]
                                    val curr = coords[i]
                                    val midX = (prev.x + curr.x) / 2f
                                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                }
                            }

                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(coords.last().x, baselineY)
                                lineTo(coords.first().x, baselineY)
                                close()
                            }

                            clipRect(right = size.width * sparkProgress.coerceIn(0.02f, 1f)) {
                                drawPath(
                                    path = areaPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.02f)
                                        ),
                                        startY = padTop,
                                        endY = baselineY
                                    )
                                )
                                drawPath(
                                    path = linePath,
                                    color = Color.White,
                                    style = Stroke(
                                        width = 2.4.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }

                            val todayPoint = coords.last()
                            if (sparkProgress >= 0.92f) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.28f),
                                    radius = 6.dp.toPx(),
                                    center = todayPoint
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 3.2.dp.toPx(),
                                    center = todayPoint
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            sparklinePoints.forEachIndexed { index, point ->
                                val isTodayPoint = index == sparklinePoints.lastIndex
                                Text(
                                    text = point.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isTodayPoint) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isTodayPoint) Color.White else Color.White.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class CalendarDayCell(
    val dayOfMonth: Int,
    val dayKey: String,
    val shortLabel: String,
    val isToday: Boolean
)

@Composable
fun MonthlySalesCalendarCard(
    salesByDayKey: Map<String, DailySalesGroup>,
    onOpenDailyTicket: (DailySalesGroup) -> Unit,
    onNoSalesDateTapped: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayCal = remember { Calendar.getInstance() }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayMonth = todayCal.get(Calendar.MONTH)
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

    var displayYear by remember { mutableIntStateOf(todayYear) }
    var displayMonth by remember { mutableIntStateOf(todayMonth) }

    val isCurrentMonth = displayYear == todayYear && displayMonth == todayMonth

    val monthTitle = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    val monthSummary = remember(displayYear, displayMonth, salesByDayKey) {
        computeMonthHeatmapSummary(displayYear, displayMonth, salesByDayKey)
    }

    val weeks = remember(displayYear, displayMonth, todayYear, todayMonth, todayDay) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val leadingBlanks = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val cells = mutableListOf<CalendarDayCell?>()
        repeat(leadingBlanks) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            val date = cal.time
            cells.add(
                CalendarDayCell(
                    dayOfMonth = day,
                    dayKey = keyFmt.format(date),
                    shortLabel = shortFmt.format(date),
                    isToday = displayYear == todayYear && displayMonth == todayMonth && day == todayDay
                )
            )
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        cells.chunked(7)
    }

    HigCard(modifier = modifier.testTag("insights_calendar_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (displayMonth == Calendar.JANUARY) {
                            displayMonth = Calendar.DECEMBER
                            displayYear -= 1
                        } else {
                            displayMonth -= 1
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous month",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("calendar_month_title")
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StoreTheme.semantics.brandContainer,
                        modifier = Modifier.testTag("calendar_monthly_total_pill")
                    ) {
                        Text(
                            text = "${monthSummary.totalSalesCents.toPesoString()} · ${monthSummary.activeDays} ${
                                if (monthSummary.activeDays == 1) "active day" else "active days"
                            }",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    if (!isCurrentMonth) {
                        TextButton(
                            onClick = {
                                displayYear = todayYear
                                displayMonth = todayMonth
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("calendar_jump_today")
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (displayMonth == Calendar.DECEMBER) {
                            displayMonth = Calendar.JANUARY
                            displayYear += 1
                        } else {
                            displayMonth += 1
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Next month",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_LABELS.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                weeks.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { cell ->
                            if (cell == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                )
                            } else {
                                val salesGroup = salesByDayKey[cell.dayKey]
                                val daySalesCents = salesGroup?.totalSalesCents ?: 0L
                                val hasSales = salesGroup != null && daySalesCents > 0L
                                val heatTier = computeHeatmapTier(
                                    daySalesCents = daySalesCents,
                                    maxMonthSalesCents = monthSummary.maxDaySalesCents
                                )
                                val accessibilityLabel = when {
                                    cell.isToday && hasSales ->
                                        "${cell.shortLabel}, today, ${daySalesCents.toPesoString()} sales. Tap to view ticket."
                                    cell.isToday -> "${cell.shortLabel}, today, no sales."
                                    hasSales ->
                                        "${cell.shortLabel}, ${daySalesCents.toPesoString()} sales. Tap to view ticket."
                                    else -> "${cell.shortLabel}, no sales."
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .semantics { contentDescription = accessibilityLabel }
                                        .clickable {
                                            if (salesGroup != null) {
                                                onOpenDailyTicket(salesGroup)
                                            } else {
                                                onNoSalesDateTapped(cell.shortLabel)
                                            }
                                        }
                                        .testTag("calendar_day_${cell.dayKey}")
                                ) {
                                    val cellFill = when (heatTier) {
                                        0 -> Color.Transparent
                                        1 -> AccentTealSoft
                                        2 -> HeatmapMidTeal
                                        else -> AccentTeal
                                    }
                                    val textColor = when (heatTier) {
                                        0 -> if (cell.isToday) AccentTeal else MaterialTheme.colorScheme.onSurfaceVariant
                                        1 -> AccentTeal
                                        2 -> HeatmapMidInk
                                        else -> Color.White
                                    }
                                    val fontWeight = when {
                                        cell.isToday -> FontWeight.ExtraBold
                                        heatTier > 0 -> FontWeight.SemiBold
                                        else -> FontWeight.Normal
                                    }
                                    val todayBorderModifier = if (cell.isToday) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = if (heatTier >= 3) ChartProfitGold else AccentTeal,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(cellFill)
                                            .then(todayBorderModifier)
                                    ) {
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = fontWeight,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = textColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = StoreTheme.semantics.divider,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .border(2.dp, AccentTeal, CircleShape)
                    )
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Less",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HeatmapLegendDot(fill = Color.Transparent, hasOutline = true)
                    HeatmapLegendDot(fill = AccentTealSoft)
                    HeatmapLegendDot(fill = HeatmapMidTeal)
                    HeatmapLegendDot(fill = AccentTeal)
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun computeHeatmapTier(daySalesCents: Long, maxMonthSalesCents: Long): Int {
    if (daySalesCents <= 0L || maxMonthSalesCents <= 0L) return 0
    val ratio = daySalesCents.toFloat() / maxMonthSalesCents.toFloat()
    return when {
        ratio <= 0.33f -> 1
        ratio <= 0.66f -> 2
        else -> 3
    }
}

@Composable
private fun HeatmapLegendDot(
    fill: Color,
    hasOutline: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(fill)
            .then(
                if (hasOutline) Modifier.border(1.dp, StoreTheme.semantics.divider, CircleShape)
                else Modifier
            )
    )
}

@Composable
fun TopHottestProductsCard(
    dailySalesGroups: List<DailySalesGroup>,
    modifier: Modifier = Modifier
) {
    var selectedPeriod by remember { mutableStateOf(HottestPeriod.MONTH) }
    val topProducts = remember(dailySalesGroups, selectedPeriod) {
        buildTopHottestProducts(dailySalesGroups, selectedPeriod, limit = 5)
    }

    HigCard(modifier = modifier.testTag("insights_hottest_products_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(StoreTheme.semantics.warningContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = ChartProfitGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Top 5 Hottest",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "By pcs sold",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HottestPeriod.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    FilterChip(
                        selected = selected,
                        onClick = { selectedPeriod = period },
                        label = {
                            Text(
                                text = period.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StoreTheme.semantics.brandContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = StoreTheme.semantics.divider,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.testTag(period.testTag)
                    )
                }
            }

            if (topProducts.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp)
                        .testTag("hottest_empty_state")
                ) {
                    Text(
                        text = "No product sales recorded for this period yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    topProducts.forEachIndexed { index, item ->
                        HottestProductRow(
                            rank = index + 1,
                            item = item
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HottestProductRow(
    rank: Int,
    item: TopProductRank
) {
    val barProgress by animateFloatAsState(
        targetValue = item.ratioToTop.coerceIn(0.08f, 1f),
        animationSpec = tween(durationMillis = 360),
        label = "hottestBar_$rank"
    )

    val badgeContainer = when (rank) {
        1 -> ChartProfitGold
        2, 3 -> StoreTheme.semantics.brandContainer
        else -> StoreTheme.semantics.cardSubtle
    }
    val badgeTextColor = when (rank) {
        1 -> Color.White
        2, 3 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val barFillColor = if (rank == 1) ChartProfitGold else MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hottest_product_row_$rank"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(badgeContainer)
        ) {
            Text(
                text = rank.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = badgeTextColor
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Text(
                    text = "${item.totalQty} pcs · ${item.totalRevenueCents.toPesoString()}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(StoreTheme.semantics.cardSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(barFillColor)
                )
            }
        }
    }
}
