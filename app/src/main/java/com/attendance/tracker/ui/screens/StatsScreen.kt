package com.attendance.tracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attendance.tracker.data.ModuleStats
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.TypeStats
import com.attendance.tracker.ui.UiState
import com.attendance.tracker.ui.components.SessionTypeBadge
import com.attendance.tracker.ui.theme.StatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    state: UiState,
    onGoToSetup: () -> Unit
) {
    val stats = state.stats

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Attendance Stats") })
        }
    ) { innerPadding ->
        if (stats.modules.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.BarChart,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "No stats yet",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Counts appear here once you have sessions on or before today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.data.semester == null || state.data.slots.isEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onGoToSetup) {
                        Text("Go to Setup")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "summary_cards") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryStatTile(
                            label = "Missed TD",
                            value = stats.totalMissedTd.toString(),
                            color = StatusColors.Absent,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Missed TP",
                            value = stats.totalMissedTp.toString(),
                            color = StatusColors.Justified,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Teacher Abs.",
                            value = stats.totalTeacherAbsent.toString(),
                            color = StatusColors.TeacherAbsent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "breakdown_note") {
                    val parts = buildList {
                        add("Unjustified: ${stats.totalUnjustified}")
                        add("Justified: ${stats.totalJustified}")
                        if (stats.totalCancelled > 0) add("Cancelled: ${stats.totalCancelled}")
                    }
                    Text(
                        text = parts.joinToString("  ·  "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                items(stats.modules, key = { it.module }) { mod ->
                    ModuleStatsCard(mod)
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModuleStatsCard(mod: ModuleStats) {
    val hasTd = mod.td.heldTotal > 0 || mod.td.teacherAbsent > 0 || mod.td.cancelled > 0
    val hasTp = mod.tp.heldTotal > 0 || mod.tp.teacherAbsent > 0 || mod.tp.cancelled > 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = mod.module,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            if (hasTd) {
                TypeStatsRow(SessionType.TD, mod.td)
            }
            if (hasTd && hasTp) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            }
            if (hasTp) {
                TypeStatsRow(SessionType.TP, mod.tp)
            }
        }
    }
}

@Composable
private fun TypeStatsRow(type: SessionType, stats: TypeStats) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SessionTypeBadge(type)
            Text(
                text = "Attended ${stats.attended} / ${stats.heldTotal}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CountPill("Absent", stats.absent, StatusColors.Absent, Modifier.weight(1f))
            CountPill("Justified", stats.justified, StatusColors.Justified, Modifier.weight(1f))
            CountPill("Teacher", stats.teacherAbsent, StatusColors.TeacherAbsent, Modifier.weight(1f))
            if (stats.cancelled > 0) {
                CountPill("Cancel", stats.cancelled, StatusColors.Cancelled, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CountPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val active = count > 0
    Surface(
        modifier = modifier,
        color = if (active) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (active) color else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
