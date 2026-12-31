package com.example.sarisari.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.components.StatCard
import com.example.ui.theme.KpiValueStyle
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun InsightsScreen(
    dailySalesCents: Long,
    monthlySalesCents: Long,
    yearlySalesCents: Long,
    dailySalesGroups: List<DailySalesGroup>,
    onOpenDailyTicket: (DailySalesGroup) -> Unit,
    onNoSalesDateTapped: (String) -> Unit,
    onOpenSettings: () -> Unit,
    bottomNavInset: Dp = 112.dp,
    modifier: Modifier = Modifier
) {

    val salesByDayKey = remember(dailySalesGroups) {
        dailySalesGroups.associateBy { it.dayKey }
    }
    val todayCal = remember(dailySalesGroups) { Calendar.getInstance() }
    val todayKey = remember(todayCal) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(todayCal.time)
    }
    val todayGroup = salesByDayKey[todayKey]
    val sparklinePoints = remember(salesByDayKey, todayCal) {
        buildLast7DaysSeries(salesByDayKey, todayCal.timeInMillis)
    }
    val currentMonthSummary = remember(salesByDayKey, todayCal) {
        computeMonthHeatmapSummary(
            year = todayCal.get(Calendar.YEAR),
            month = todayCal.get(Calendar.MONTH),
            salesByDayKey = salesByDayKey
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomNavInset + 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Insights",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("insights_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Store settings and backup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Hero Daily Sales card with 7-day sparkline
        DailySalesHeroCard(
            dailySalesCents = dailySalesCents,
            todayGroup = todayGroup,
            sparklinePoints = sparklinePoints,
            onClick = todayGroup?.let { group -> { onOpenDailyTicket(group) } },
            modifier = Modifier.fillMaxWidth()
        )

        // Monthly & Yearly summary cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                label = "Monthly Sales",
                cents = monthlySalesCents,
                subtitle = if (currentMonthSummary.activeDays == 1) {
                    "1 active day"
                } else {
                    "${currentMonthSummary.activeDays} active days"
                },
                accentColor = MaterialTheme.colorScheme.onSurface,
                icon = Icons.Rounded.CalendarMonth,
                iconTint = MaterialTheme.colorScheme.primary,
                valueStyle = KpiValueStyle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("insights_monthly_sales_card")
            )
            StatCard(
                label = "Yearly Sales",
                cents = yearlySalesCents,
                subtitle = "Year-to-date",
                accentColor = StoreTheme.semantics.profit,
                icon = Icons.Rounded.TrendingUp,
                iconTint = StoreTheme.semantics.profit,
                valueStyle = KpiValueStyle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("insights_yearly_sales_card")
            )
        }

        // Interactive Monthly Sales Heatmap Calendar
        MonthlySalesCalendarCard(
            salesByDayKey = salesByDayKey,
            onOpenDailyTicket = onOpenDailyTicket,
            onNoSalesDateTapped = onNoSalesDateTapped,
            modifier = Modifier.fillMaxWidth()
        )

        // Top 5 Hottest Products ranked by quantity sold
        TopHottestProductsCard(
            dailySalesGroups = dailySalesGroups,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

