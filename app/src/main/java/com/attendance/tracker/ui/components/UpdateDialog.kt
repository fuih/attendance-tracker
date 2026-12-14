package com.attendance.tracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attendance.tracker.data.UpdateInfo
import java.io.File

sealed interface UpdateDialogState {
    data object Hidden : UpdateDialogState
    data object Checking : UpdateDialogState
    data class UpToDate(val currentVersion: String) : UpdateDialogState
    data class Available(val info: UpdateInfo) : UpdateDialogState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateDialogState
    data class ReadyToInstall(val info: UpdateInfo, val apkFile: File, val needsPermission: Boolean) : UpdateDialogState
    data class Error(val message: String) : UpdateDialogState
}

@Composable
fun UpdateDialog(
    state: UpdateDialogState,
    currentVersion: String,
    onStartDownload: (UpdateInfo) -> Unit,
    onInstallNow: (UpdateInfo, File) -> Unit,
    onDismiss: () -> Unit
) {
    when (state) {
        UpdateDialogState.Hidden -> Unit

        UpdateDialogState.Checking -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Checking for updates") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Current version: v$currentVersion")
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }

        is UpdateDialogState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("You're up to date") },
                text = { Text("TD/TP Tracker v${state.currentVersion} is the latest version.") },
                confirmButton = {
                    Button(onClick = onDismiss) { Text("OK") }
                }
            )
        }

        is UpdateDialogState.Available -> {
            val sizeMb = if (state.info.apkSizeBytes > 0) {
                " · %.1f MB".format(state.info.apkSizeBytes / (1024f * 1024f))
            } else {
                ""
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update available (${state.info.versionTag})") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Installed: v$currentVersion → New: ${state.info.versionTag}$sizeMb",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (state.info.releaseNotes.isNotBlank()) {
                            Text(
                                text = state.info.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { onStartDownload(state.info) }) {
                        Text("Download & Install")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Later") }
                }
            )
        }

        is UpdateDialogState.Downloading -> {
            val pctText = if (state.progress >= 0f) {
                "${(state.progress * 100).toInt()}%"
            } else {
                "Downloading…"
            }
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Downloading ${state.info.versionTag}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(pctText, style = MaterialTheme.typography.bodyMedium)
                        if (state.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateDialogState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Ready to install ${state.info.versionTag}") },
                text = {
                    Column {
                        Text(
                            text = if (state.needsPermission) {
                                "Enable \"Allow from this source\" in the settings screen that just opened, then come back and tap Install."
                            } else {
                                "The update has been downloaded. Tap Install to upgrade without losing your data."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                },
                confirmButton = {
                    Button(onClick = { onInstallNow(state.info, state.apkFile) }) {
                        Text("Install")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            )
        }

        is UpdateDialogState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update check failed") },
                text = { Text(state.message) },
                confirmButton = {
                    Button(onClick = onDismiss) { Text("OK") }
                }
            )
        }
    }
}
