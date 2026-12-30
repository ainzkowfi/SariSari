package com.example.sarisari.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.sarisari.data.local.StoreSettings
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.components.HigCard
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatCard
import com.example.sarisari.update.UpdateState
import com.example.ui.theme.DisplayMoneyStyle
import com.example.ui.theme.KpiValueStyle
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val WEEKDAY_LABELS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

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

        // 3 clear sales summary cards (no tiny subtitle text, subtle watermark icons)
        StatCard(
            label = "Daily Sales",
            cents = dailySalesCents,
            accentColor = MaterialTheme.colorScheme.primary,
            icon = Icons.Rounded.Today,
            iconTint = MaterialTheme.colorScheme.primary,
            valueStyle = DisplayMoneyStyle,
            labelStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            labelColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("insights_daily_sales_card")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                label = "Monthly Sales",
                cents = monthlySalesCents,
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
                accentColor = StoreTheme.semantics.profit,
                icon = Icons.Rounded.TrendingUp,
                iconTint = StoreTheme.semantics.profit,
                valueStyle = KpiValueStyle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("insights_yearly_sales_card")
            )
        }

        // Interactive Monthly Sales Calendar
        MonthlySalesCalendarCard(
            salesByDayKey = salesByDayKey,
            onOpenDailyTicket = onOpenDailyTicket,
            onNoSalesDateTapped = onNoSalesDateTapped,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private data class CalendarDayCell(
    val dayOfMonth: Int,
    val dayKey: String,
    val shortLabel: String,
    val isToday: Boolean
)

@Composable
private fun MonthlySalesCalendarCard(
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

    val weeks = remember(displayYear, displayMonth, todayYear, todayMonth, todayDay) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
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
            // Month navigation header with generous 48dp arrows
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
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("calendar_month_title")
                    )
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

            // Weekday header row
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

            // Calendar day rows — clean date numbers only, >= 48dp touch targets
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
                                val hasSales = salesGroup != null
                                val accessibilityLabel = when {
                                    cell.isToday && hasSales -> "${cell.shortLabel}, today, has sales. Tap to view ticket."
                                    cell.isToday -> "${cell.shortLabel}, today, no sales."
                                    hasSales -> "${cell.shortLabel}, has sales. Tap to view ticket."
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
                                    val circleColor = when {
                                        cell.isToday -> MaterialTheme.colorScheme.primary
                                        hasSales -> StoreTheme.semantics.brandContainer
                                        else -> Color.Transparent
                                    }
                                    val textColor = when {
                                        cell.isToday -> MaterialTheme.colorScheme.onPrimary
                                        hasSales -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    val fontWeight = when {
                                        cell.isToday -> FontWeight.Bold
                                        hasSales -> FontWeight.SemiBold
                                        else -> FontWeight.Normal
                                    }
                                    val dotColor = if (cell.isToday) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(circleColor)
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
                                        if (hasSales) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = 5.dp)
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                        }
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

            // Calm, scannable legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendItem(
                    fillColor = MaterialTheme.colorScheme.primary,
                    label = "Today"
                )
                CalendarLegendItem(
                    fillColor = StoreTheme.semantics.brandContainer,
                    dotColor = MaterialTheme.colorScheme.primary,
                    label = "Has sales (tap to view)"
                )
            }
        }
    }
}

@Composable
private fun CalendarLegendItem(
    fillColor: Color,
    label: String,
    dotColor: Color? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(fillColor)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreSettingsSheet(
    settings: StoreSettings,
    updateState: UpdateState,
    onSaveStoreName: (String) -> Unit,
    onSaveLowStockThreshold: (Int) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onToggleBeep: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportCsv: () -> Unit,
    onClearAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameText by remember(settings.storeName) { mutableStateOf(settings.storeName) }
    var lowStockText by remember(settings.lowStockThreshold) { mutableStateOf(settings.lowStockThreshold.toString()) }
    var showClearDataConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = "Settings", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = nameText,
                onValueChange = { nameText = it },
                label = { Text("Store name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = lowStockText,
                onValueChange = { lowStockText = it.filter { ch -> ch.isDigit() }.take(4) },
                label = { Text("Low-stock alert (pcs)") },
                supportingText = {
                    Text("Flags items at or below this count as LOW across Sell and Stock")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_low_stock_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Scan Beep Sound", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "Short confirmation tone on barcode read",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = settings.beepEnabled, onCheckedChange = onToggleBeep)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Scan Haptic Vibration", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "Quick tap vibration on barcode read",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = settings.vibrationEnabled, onCheckedChange = onToggleVibration)
            }

            Button(
                onClick = {
                    onSaveStoreName(nameText)
                    onSaveLowStockThreshold((lowStockText.toIntOrNull() ?: settings.lowStockThreshold).coerceAtLeast(0))
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Settings", style = MaterialTheme.typography.labelLarge)
            }

            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

            // Backup & Export inside Settings
            SectionHeader(title = "Backup & Export")
            val backupLabel = if (settings.lastBackupMillis > 0L) {
                val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                "Last backup: ${fmt.format(Date(settings.lastBackupMillis))}"
            } else {
                "Save a local JSON copy to Downloads or Drive anytime."
            }
            Text(
                text = backupLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_json_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Backup", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onRestoreJson,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("restore_json_button")
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore", style = MaterialTheme.typography.labelLarge)
                }
            }
            OutlinedButton(
                onClick = onExportCsv,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("export_csv_button")
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export CSV Report", style = MaterialTheme.typography.labelLarge)
            }

            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

            SectionHeader(title = "App Version & Updates")
            Text(
                text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Source: github.com/${BuildConfig.GITHUB_REPO}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val statusText = when (updateState) {
                UpdateState.Idle -> "Checks GitHub Releases for newer APKs."
                UpdateState.NotConfigured -> "Set owner/repo above to enable update checks."
                UpdateState.Checking -> "Checking GitHub Releases..."
                is UpdateState.UpToDate -> "You're up to date (v${updateState.currentVersion})."
                is UpdateState.UpdateAvailable -> "New update ready: ${updateState.release.tagName}"
                is UpdateState.Downloading -> "Downloading ${updateState.release.tagName} (${updateState.progressPercent}%)"
                is UpdateState.ReadyToInstall -> "${updateState.release.tagName} downloaded — ready to install."
                is UpdateState.Error -> updateState.message
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = when (updateState) {
                    is UpdateState.Error -> StoreTheme.semantics.danger
                    is UpdateState.UpdateAvailable, is UpdateState.ReadyToInstall -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            val hasActionableUpdate = updateState is UpdateState.UpdateAvailable ||
                updateState is UpdateState.Downloading ||
                updateState is UpdateState.ReadyToInstall

            if (hasActionableUpdate) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenUpdateDialog()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_update_dialog_button")
                ) {
                    Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (updateState is UpdateState.ReadyToInstall) "Install Update" else "View Update",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onCheckForUpdates,
                    enabled = updateState !is UpdateState.Checking,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("check_updates_button")
                ) {
                    Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (updateState is UpdateState.Checking) "Checking..." else "Check for Updates",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

            SectionHeader(title = "Reset Store")
            Text(
                text = "Clear all products, sales, utang records, restock logs, and saved photos to start fresh. Store settings stay intact.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { showClearDataConfirm = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StoreTheme.semantics.danger,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("clear_all_data_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Clear All Data", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showClearDataConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            title = { Text("Clear all store data?") },
            text = {
                Text(
                    "This permanently deletes all products, sales tickets, utang records, restock logs, and product photos. Consider saving a Backup first. This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataConfirm = false
                        onClearAllData()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StoreTheme.semantics.danger,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_all_data_button")
                ) {
                    Text("Clear Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
