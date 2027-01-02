package com.example.sarisari.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.sarisari.data.local.StoreSettings
import com.example.sarisari.update.UpdateState
import com.example.ui.theme.StoreTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var lowStockText by remember(settings.lowStockThreshold) {
        mutableStateOf(settings.lowStockThreshold.toString())
    }
    var showClearDataConfirm by remember { mutableStateOf(false) }

    val backupLabel = remember(settings.lastBackupMillis) {
        if (settings.lastBackupMillis > 0L) {
            val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
            "Last backup: ${fmt.format(Date(settings.lastBackupMillis))}"
        } else {
            "Save a local JSON copy to Downloads or Drive anytime."
        }
    }

    val statusText = when (updateState) {
        UpdateState.Idle -> "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · Tap to check"
        UpdateState.NotConfigured -> "v${BuildConfig.VERSION_NAME} · Repo not configured"
        UpdateState.Checking -> "Checking GitHub Releases..."
        is UpdateState.UpToDate -> "Up to date · v${updateState.currentVersion} (Build ${BuildConfig.VERSION_CODE})"
        is UpdateState.UpdateAvailable -> "Update ready: ${updateState.release.tagName}"
        is UpdateState.Downloading -> "Downloading ${updateState.release.tagName} (${updateState.progressPercent}%)"
        is UpdateState.ReadyToInstall -> "${updateState.release.tagName} downloaded — ready to install"
        is UpdateState.Error -> updateState.message
    }

    val hasActionableUpdate = updateState is UpdateState.UpdateAvailable ||
        updateState is UpdateState.Downloading ||
        updateState is UpdateState.ReadyToInstall

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Group 1: Store identity & low-stock rule
            SettingsGroupSection(title = "Store") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.Storefront)
                        OutlinedTextField(
                            value = nameText,
                            onValueChange = { nameText = it },
                            label = { Text("Store name") },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = StoreTheme.semantics.divider,
                        modifier = Modifier.padding(start = 44.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.NotificationsActive)
                        OutlinedTextField(
                            value = lowStockText,
                            onValueChange = { lowStockText = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Low-stock alert (pcs)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_low_stock_input")
                        )
                    }

                    Button(
                        onClick = {
                            onSaveStoreName(nameText)
                            onSaveLowStockThreshold(
                                (lowStockText.toIntOrNull() ?: settings.lowStockThreshold).coerceAtLeast(0)
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Save Store Settings", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Group 2: Scanner feedback preferences
            SettingsGroupSection(title = "Scanner Feedback") {
                SettingsToggleRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = "Scan Beep Sound",
                    subtitle = "Short confirmation tone on barcode read",
                    checked = settings.beepEnabled,
                    onCheckedChange = onToggleBeep
                )
                SettingsInsetDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Scan Haptic Vibration",
                    subtitle = "Quick tap vibration on barcode read",
                    checked = settings.vibrationEnabled,
                    onCheckedChange = onToggleVibration
                )
            }

            // Group 3: Data backups, exports, and starter catalog
            SettingsGroupSection(
                title = "Data & Catalog",
                footer = backupLabel
            ) {
                SettingsActionRow(
                    icon = Icons.Rounded.Download,
                    title = "Backup JSON",
                    subtitle = "Save a local copy of all store data",
                    testTag = "export_json_button",
                    onClick = onExportJson
                )
                SettingsInsetDivider()
                SettingsActionRow(
                    icon = Icons.Rounded.Upload,
                    title = "Restore JSON",
                    subtitle = "Import from a previous backup file",
                    testTag = "restore_json_button",
                    onClick = onRestoreJson
                )
                SettingsInsetDivider()
                SettingsActionRow(
                    icon = Icons.Rounded.TableChart,
                    title = "Export CSV Report",
                    subtitle = "Share sales and inventory spreadsheet",
                    testTag = "export_csv_button",
                    onClick = onExportCsv
                )
                SettingsInsetDivider()
                SettingsActionRow(
                    icon = Icons.Rounded.Inventory2,
                    title = "Load Starter Items",
                    subtitle = "Add sample items, sales, utang & restocks",
                    testTag = "settings_load_starter_items_button",
                    onClick = {
                        onDismiss()
                        onLoadStarterCatalog()
                    }
                )
            }

            // Group 4: App version, updates, and welcome guide
            SettingsGroupSection(
                title = "App & Guide",
                footer = "Update source: github.com/${BuildConfig.GITHUB_REPO}"
            ) {
                SettingsUpdateRow(
                    statusText = statusText,
                    statusColor = when (updateState) {
                        is UpdateState.Error -> StoreTheme.semantics.danger
                        is UpdateState.UpdateAvailable, is UpdateState.ReadyToInstall -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    isChecking = updateState is UpdateState.Checking,
                    hasActionableUpdate = hasActionableUpdate,
                    actionLabel = when {
                        updateState is UpdateState.ReadyToInstall -> "Install"
                        hasActionableUpdate -> "View"
                        updateState is UpdateState.Checking -> "Checking"
                        else -> "Check"
                    },
                    testTag = if (hasActionableUpdate) "open_update_dialog_button" else "check_updates_button",
                    onClick = {
                        if (hasActionableUpdate) {
                            onDismiss()
                            onOpenUpdateDialog()
                        } else {
                            onCheckForUpdates()
                        }
                    }
                )
                SettingsInsetDivider()
                SettingsActionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Replay Welcome Guide",
                    subtitle = "Revisit setup tour, scan test, and permissions",
                    testTag = "replay_onboarding_button",
                    onClick = {
                        onDismiss()
                        onReplayOnboarding()
                    }
                )
            }

            // Group 5: Destructive reset isolated at the bottom
            SettingsGroupSection(
                title = "Reset Store",
                footer = "Clears products, sales, utang logs, and photos. Store settings stay intact."
            ) {
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteForever,
                    title = "Clear All Data",
                    titleColor = StoreTheme.semantics.danger,
                    subtitle = "Permanently wipe store records",
                    showChevron = false,
                    testTag = "clear_all_data_button",
                    onClick = { showClearDataConfirm = true }
                )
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

@Composable
private fun SettingsGroupSection(
    title: String,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title.uppercase(LocalLocale.current.platformLocale),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.7.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
        if (footer != null) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(StoreTheme.semantics.brandContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsInsetDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = StoreTheme.semantics.divider,
        modifier = Modifier.padding(start = 58.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBadge(icon = icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(4.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBadge(icon = icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsUpdateRow(
    statusText: String,
    statusColor: Color,
    isChecking: Boolean,
    hasActionableUpdate: Boolean,
    actionLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(enabled = !isChecking, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBadge(icon = Icons.Rounded.SystemUpdateAlt)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "App Version & Updates",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = statusColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isChecking) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (hasActionableUpdate) {
                    MaterialTheme.colorScheme.primary
                } else {
                    StoreTheme.semantics.cardSubtle
                }
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hasActionableUpdate) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
