package com.example.sarisari.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.sarisari.update.AppReleaseInfo
import com.example.sarisari.update.AppUpdateManager
import com.example.sarisari.update.UpdateState
import com.example.ui.theme.StoreTheme
import java.io.File

@Composable
fun UpdateAvailableDialog(
    currentVersion: String,
    state: UpdateState,
    onDownloadAndInstall: (AppReleaseInfo) -> Unit,
    onInstallReady: (File) -> Unit,
    onDismiss: () -> Unit
) {
    when (state) {
        is UpdateState.UpdateAvailable -> {
            val release = state.release
            val sizeLabel = AppUpdateManager.formatBytes(release.apkSizeBytes)
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Text(
                        text = "Update Available · ${release.tagName}",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Installed: v$currentVersion → New: v${release.versionName}" +
                                if (sizeLabel.isNotEmpty()) " ($sizeLabel)" else "",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (release.releaseNotes.isNotBlank()) {
                            Text(
                                text = release.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "A newer release of Sari-Sari is ready to download and install.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onDownloadAndInstall(release) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("update_download_button")
                    ) {
                        Text("Download & Install")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later")
                    }
                }
            )
        }

        is UpdateState.Downloading -> {
            val progress = (state.progressPercent / 100f).coerceIn(0f, 1f)
            val downloadedLabel = AppUpdateManager.formatBytes(state.downloadedBytes)
            val totalLabel = AppUpdateManager.formatBytes(state.totalBytes)
            AlertDialog(
                onDismissRequest = { /* Keep visible while actively downloading */ },
                title = {
                    Text(
                        text = "Downloading ${state.release.tagName}",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            progress = { if (state.totalBytes > 0L) progress else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (totalLabel.isNotEmpty()) "$downloadedLabel / $totalLabel" else downloadedLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.progressPercent}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "The installer will open automatically once finished.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Text(
                        text = "Ready to Install",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Text(
                        text = if (state.needsInstallPermission) {
                            "Allow \"Install unknown apps\" for Sari-Sari in Settings, then return here and tap Install Now."
                        } else {
                            "${state.release.tagName} is downloaded and ready to install."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.needsInstallPermission) {
                            StoreTheme.semantics.warning
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onInstallReady(state.apkFile) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("update_install_now_button")
                    ) {
                        Text("Install Now")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            )
        }

        is UpdateState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update Error", style = MaterialTheme.typography.titleLarge) },
                text = {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StoreTheme.semantics.danger
                    )
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
                        Text("OK")
                    }
                }
            )
        }

        else -> Unit
    }
}
