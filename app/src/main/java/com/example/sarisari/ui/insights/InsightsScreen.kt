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
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.components.StatCard
import com.example.sarisari.ui.components.StoreTabHeader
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
        modifier = modifier.fillMaxSize()
    ) {
        StoreTabHeader(
            title = "Insights",
            settingsTestTag = "insights_settings_button",
            onOpenSettings = onOpenSettings
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomNavInset + 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
}

