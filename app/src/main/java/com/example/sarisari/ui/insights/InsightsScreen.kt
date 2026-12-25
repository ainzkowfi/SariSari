package com.example.sarisari.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.sarisari.data.local.StoreSettings
import com.example.sarisari.data.local.dto.DailyChartPoint
import com.example.sarisari.data.local.dto.SalesSummary
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.InsightsPeriod
import com.example.sarisari.ui.PeriodFinancials
import com.example.sarisari.ui.components.DailySalesProfitChart
import com.example.sarisari.ui.components.HigCard
import com.example.sarisari.ui.components.MoneyText
import com.example.sarisari.ui.components.SectionHeader
import com.example.sarisari.ui.components.StatCard
import com.example.sarisari.update.UpdateState
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InsightsScreen(
    period: InsightsPeriod,
    summary: SalesSummary,
    financials: PeriodFinancials,
    chartPoints: List<DailyChartPoint>,
    dailySalesGroups: List<DailySalesGroup>,
    settings: StoreSettings,
    updateState: UpdateState,
    onPeriodChange: (InsightsPeriod) -> Unit,
    onOpenDailyTicket: (DailySalesGroup) -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportCsv: () -> Unit,
    onUpdateStoreName: (String) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onToggleBeep: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    bottomNavInset: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    var showSettingsSheet by remember { mutableStateOf(false) }

    val marginPct = if (summary.totalSalesCents > 0L) {
        (summary.totalProfitCents * 100L) / summary.totalSalesCents
    } else 0L

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomNavInset)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Insights",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sales summary & daily tickets",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showSettingsSheet = true },
                    modifier = Modifier.testTag("insights_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Store settings and backup"
                    )
                }
            }
        }

        // Period selector
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightsPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { onPeriodChange(p) },
                        label = { Text(p.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }

        // KPI 2x2 grid with subtle watermark background icons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    label = "Total Sales",
                    cents = summary.totalSalesCents,
                    subtitle = "${summary.transactionCount} transaction${if (summary.transactionCount == 1) "" else "s"}",
                    icon = Icons.Rounded.Payments,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Gross Profit",
                    cents = summary.totalProfitCents,
                    subtitle = if (summary.totalSalesCents > 0L) "$marginPct% margin" else "No sales yet",
                    accentColor = StoreTheme.semantics.profit,
                    icon = Icons.Rounded.TrendingUp,
                    iconTint = StoreTheme.semantics.profit,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    label = "Restock Spend",
                    cents = financials.restockCostCents,
                    subtitle = "Puhunan added",
                    icon = Icons.Rounded.Inventory2,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Refunds",
                    cents = financials.cashRefundsCents,
                    subtitle = "Customer returns",
                    accentColor = if (financials.cashRefundsCents > 0L) StoreTheme.semantics.warning else MaterialTheme.colorScheme.onSurface,
                    icon = Icons.Rounded.Undo,
                    iconTint = if (financials.cashRefundsCents > 0L) StoreTheme.semantics.warning else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Sales vs Profit Chart
        item {
            HigCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = if (period == InsightsPeriod.MONTH) "30-Day Trend" else "7-Day Sales vs Profit"
                    )
                    Spacer(Modifier.height(12.dp))
                    DailySalesProfitChart(points = chartPoints)
                }
            }
        }

        // Payment Breakdown (Cash and Utang only — GCash removed)
        item {
            HigCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(title = "Payment Breakdown")
                    BucketRow("Cash Sales", financials.cashSalesCents)
                    BucketRow("Utang Sales", financials.utangSalesCents)
                    HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Net After Restock & Refunds",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MoneyText(
                            cents = financials.netAfterRestockCents,
                            includeSign = true,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (financials.netAfterRestockCents >= 0L) {
                                StoreTheme.semantics.profit
                            } else {
                                StoreTheme.semantics.danger
                            }
                        )
                    }
                }
            }
        }

        // Daily Purchased Product List (tap any day to open long scrollable ticket modal)
        item {
            SectionHeader(title = "Daily Sales Tickets")
        }

        if (dailySalesGroups.isEmpty()) {
            item {
                HigCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Completed sales appear here by day. Tap a day to view the full scrollable product ticket.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(dailySalesGroups, key = { "daily_${it.dayKey}" }) { group ->
                HigCard(
                    onClick = { onOpenDailyTicket(group) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_ticket_card_${group.dayKey}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = group.displayLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${group.itemsSold.sumOf { it.totalQty }} pcs · ${group.transactionCount} sale${if (group.transactionCount == 1) "" else "s"} · Tap for full ticket",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        MoneyText(
                            cents = group.totalSalesCents,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        StoreSettingsSheet(
            settings = settings,
            updateState = updateState,
            onSaveStoreName = onUpdateStoreName,
            onCheckForUpdates = onCheckForUpdates,
            onOpenUpdateDialog = onOpenUpdateDialog,
            onToggleBeep = onToggleBeep,
            onToggleVibration = onToggleVibration,
            onExportJson = onExportJson,
            onRestoreJson = onRestoreJson,
            onExportCsv = onExportCsv,
            onDismiss = { showSettingsSheet = false }
        )
    }
}

@Composable
private fun BucketRow(label: String, cents: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        MoneyText(
            cents = cents,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoreSettingsSheet(
    settings: StoreSettings,
    updateState: UpdateState,
    onSaveStoreName: (String) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onToggleBeep: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportCsv: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameText by remember(settings.storeName) { mutableStateOf(settings.storeName) }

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

            // Backup & Export moved into Settings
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
        }
    }
}
