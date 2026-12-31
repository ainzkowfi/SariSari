package com.example.sarisari.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.TableChart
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.sarisari.data.local.StoreSettings
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatCard
import com.example.sarisari.update.UpdateState
import com.example.ui.theme.KpiValueStyle
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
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
    onLoadStarterCatalog: () -> Unit,
    onReplayOnboarding: () -> Unit,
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
        contentWindowInsets = { WindowInsets(0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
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

            SectionHeader(title = "Starter Catalog")
            Text(
                text = "Load 10 common sari-sari items (coffee, noodles, drinks, eggs, ice) to quickly jump-start your inventory.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onLoadStarterCatalog()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_load_starter_items_button")
            ) {
                Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Load Starter Items", style = MaterialTheme.typography.labelLarge)
            }

            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

            SectionHeader(title = "Welcome Guide")
            Text(
                text = "Revisit the store setup tour, scan feedback test, and permission checks anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onReplayOnboarding()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("replay_onboarding_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Replay Welcome Guide", style = MaterialTheme.typography.labelLarge)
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
