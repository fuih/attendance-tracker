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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.attendance.tracker.ui.AttendanceViewModel
import com.attendance.tracker.ui.screens.SessionsScreen
import com.attendance.tracker.ui.screens.SetupScreen
import com.attendance.tracker.ui.screens.StatsScreen
import com.attendance.tracker.ui.theme.AttendanceTrackerTheme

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
    SETUP("Setup", Icons.Outlined.Tune)
}

@Composable
private fun AttendanceApp(viewModel: AttendanceViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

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
                    onSetSemester = viewModel::setSemester,
                    onUpsertSlot = viewModel::upsertSlot,
                    onDeleteSlot = viewModel::deleteSlot,
                    onResetAll = viewModel::resetAll
                )
            }
        }
    }
}
