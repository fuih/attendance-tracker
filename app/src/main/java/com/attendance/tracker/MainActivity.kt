package com.attendance.tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.attendance.tracker.data.AppUpdater
import com.attendance.tracker.data.UpdateInfo
import com.attendance.tracker.ui.AttendanceViewModel
import com.attendance.tracker.ui.components.UpdateDialog
import com.attendance.tracker.ui.components.UpdateDialogState
import com.attendance.tracker.ui.screens.SessionsScreen
import com.attendance.tracker.ui.screens.SetupScreen
import com.attendance.tracker.ui.screens.StatsScreen
import com.attendance.tracker.ui.theme.AttendanceTrackerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AttendanceTrackerTheme {
                AttendanceApp()
            }
        }
    }
}

private enum class AppTab(val label: String, val icon: ImageVector) {
    SESSIONS("Sessions", Icons.Outlined.CalendarMonth),
    STATS("Stats", Icons.Outlined.BarChart),
    SETUP("Schedule", Icons.Outlined.Tune)
}

@Composable
private fun AttendanceApp(viewModel: AttendanceViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val currentVersion = remember { AppUpdater.getCurrentVersionName(context) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateDialogState by remember { mutableStateOf<UpdateDialogState>(UpdateDialogState.Hidden) }

    // Silent background update check once on app launch (ignores offline/network errors)
    LaunchedEffect(Unit) {
        val found = runCatching { AppUpdater.checkForUpdate(currentVersion) }.getOrNull()
        if (found != null) {
            availableUpdate = found
            updateDialogState = UpdateDialogState.Available(found)
        }
    }

    fun checkForUpdatesManually() {
        val cached = availableUpdate
        if (cached != null) {
            updateDialogState = UpdateDialogState.Available(cached)
            return
        }
        updateDialogState = UpdateDialogState.Checking
        scope.launch {
            runCatching { AppUpdater.checkForUpdate(currentVersion) }
                .onSuccess { info ->
                    if (info != null) {
                        availableUpdate = info
                        updateDialogState = UpdateDialogState.Available(info)
                    } else {
                        updateDialogState = UpdateDialogState.UpToDate(currentVersion)
                    }
                }
                .onFailure { err ->
                    updateDialogState = UpdateDialogState.Error(
                        err.message ?: "Could not reach GitHub. Check your internet connection."
                    )
                }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (AppTab.entries[selectedTab]) {
                AppTab.SESSIONS -> SessionsScreen(
                    state = state,
                    onGoToSetup = { selectedTab = AppTab.SETUP.ordinal },
                    onSetStatus = viewModel::setStatus,
                    onSetOverride = viewModel::setOverride,
                    onClearOverride = viewModel::clearOverride,
                    onUpsertExtraSession = viewModel::upsertExtraSession,
                    onDeleteExtraSession = viewModel::deleteExtraSession
                )
                AppTab.STATS -> StatsScreen(
                    state = state,
                    onGoToSetup = { selectedTab = AppTab.SETUP.ordinal }
                )
                AppTab.SETUP -> SetupScreen(
                    state = state,
                    hasUpdate = availableUpdate != null,
                    onCheckForUpdate = ::checkForUpdatesManually,
                    onSetSemester = viewModel::setSemester,
                    onUpsertSlot = viewModel::upsertSlot,
                    onDeleteSlot = viewModel::deleteSlot,
                    onImportTimetable = viewModel::importTimetable,
                    onResetAll = viewModel::resetAll
                )
            }
        }
    }

    UpdateDialog(
        state = updateDialogState,
        currentVersion = currentVersion,
        onStartDownload = { info ->
            updateDialogState = UpdateDialogState.Downloading(info, 0f)
            scope.launch {
                runCatching {
                    AppUpdater.downloadApk(
                        context = context,
                        apkUrl = info.apkUrl,
                        expectedBytes = info.apkSizeBytes,
                        onProgress = { progress ->
                            updateDialogState = UpdateDialogState.Downloading(info, progress)
                        }
                    )
                }.onSuccess { apkFile ->
                    val launched = AppUpdater.launchInstaller(context, apkFile)
                    updateDialogState = if (launched) {
                        UpdateDialogState.Hidden
                    } else {
                        UpdateDialogState.ReadyToInstall(info, apkFile, needsPermission = true)
                    }
                }.onFailure { err ->
                    updateDialogState = UpdateDialogState.Error(
                        err.message ?: "Download failed. Please try again."
                    )
                }
            }
        },
        onInstallNow = { info, apkFile ->
            val launched = AppUpdater.launchInstaller(context, apkFile)
            updateDialogState = if (launched) {
                UpdateDialogState.Hidden
            } else {
                UpdateDialogState.ReadyToInstall(info, apkFile, needsPermission = true)
            }
        },
        onDismiss = { updateDialogState = UpdateDialogState.Hidden }
    )
}
