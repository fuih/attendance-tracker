package com.attendance.tracker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attendance.tracker.data.AttendanceStatus
import com.attendance.tracker.data.SessionInstance
import com.attendance.tracker.data.SessionOverride
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.formatMinutes
import com.attendance.tracker.ui.UiState
import com.attendance.tracker.ui.components.DURATION_PRESETS
import com.attendance.tracker.ui.components.DatePickerModal
import com.attendance.tracker.ui.components.SessionTypeBadge
import com.attendance.tracker.ui.components.SmallTagBadge
import com.attendance.tracker.ui.components.TimePickerModal
import com.attendance.tracker.ui.components.color
import com.attendance.tracker.ui.components.description
import com.attendance.tracker.ui.components.formatShortDate
import com.attendance.tracker.ui.components.icon
import com.attendance.tracker.ui.components.label
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsScreen(
    state: UiState,
    onGoToSetup: () -> Unit,
    onSetStatus: (String, AttendanceStatus) -> Unit,
    onSetOverride: (String, SessionOverride) -> Unit,
    onClearOverride: (String) -> Unit,
    onUpsertExtraSession: (String?, String, SessionType, LocalDate, Int, Int, String) -> Unit,
    onDeleteExtraSession: (String) -> Unit
) {
    val today = remember { LocalDate.now() }
    var showUpcoming by remember { mutableStateOf(false) }
    var selectedSession by remember { mutableStateOf<SessionInstance?>(null) }
    var editingSession by remember { mutableStateOf<SessionInstance?>(null) }
    var showAddExtraDialog by remember { mutableStateOf(false) }

    val hasSetup = state.data.semester != null &&
        (state.data.slots.isNotEmpty() || state.data.extraSessions.isNotEmpty())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sessions") },
                actions = {
                    if (hasSetup) {
                        FilterChip(
                            selected = showUpcoming,
                            onClick = { showUpcoming = !showUpcoming },
                            label = { Text("Upcoming") },
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (hasSetup) {
                FloatingActionButton(onClick = { showAddExtraDialog = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add extra session")
                }
            }
        }
    ) { innerPadding ->
        if (!hasSetup) {
            EmptySetupPrompt(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                onGoToSetup = onGoToSetup
            )
        } else {
            val todaySessions = remember(state.sessions, today) {
                state.sessions.filter { it.effectiveDate == today }
            }
            val pastSessions = remember(state.sessions, today) {
                state.sessions.filter { it.effectiveDate.isBefore(today) }
            }
            val upcomingSessions = remember(state.sessions, today) {
                state.sessions.filter { it.effectiveDate.isAfter(today) }
            }

            // Group past sessions by Monday of their week, newest week first
            val pastByWeek = remember(pastSessions) {
                pastSessions
                    .groupBy { it.effectiveDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
                    .entries
                    .sortedByDescending { it.key }
                    .map { (weekStart, list) ->
                        weekStart to list.sortedWith(
                            compareByDescending<SessionInstance> { it.effectiveDate }
                                .thenBy { it.startMinutes }
                        )
                    }
            }

            val upcomingByWeek = remember(upcomingSessions) {
                upcomingSessions
                    .groupBy { it.effectiveDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
                    .entries
                    .sortedBy { it.key }
                    .map { (weekStart, list) -> weekStart to list }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (todaySessions.isNotEmpty()) {
                    item(key = "header_today") {
                        SectionHeader("Today · ${formatShortDate(today)}")
                    }
                    items(todaySessions, key = { it.key }) { session ->
                        SessionCard(
                            session = session,
                            isFuture = false,
                            onClick = { selectedSession = session }
                        )
                    }
                }

                if (showUpcoming && upcomingByWeek.isNotEmpty()) {
                    item(key = "header_upcoming") {
                        SectionHeader("Upcoming (not counted in stats yet)")
                    }
                    upcomingByWeek.forEach { (weekStart, list) ->
                        item(key = "up_week_$weekStart") {
                            WeekSubheader(weekStart)
                        }
                        items(list, key = { it.key }) { session ->
                            SessionCard(
                                session = session,
                                isFuture = true,
                                onClick = { selectedSession = session }
                            )
                        }
                    }
                }

                if (pastByWeek.isNotEmpty()) {
                    pastByWeek.forEach { (weekStart, list) ->
                        item(key = "past_week_$weekStart") {
                            WeekSubheader(weekStart)
                        }
                        items(list, key = { it.key }) { session ->
                            SessionCard(
                                session = session,
                                isFuture = false,
                                onClick = { selectedSession = session }
                            )
                        }
                    }
                } else if (todaySessions.isEmpty() && !showUpcoming) {
                    item(key = "no_past") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No past sessions yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Tap \"Upcoming\" above to preview scheduled sessions, or tap + to add an extra session.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Bottom sheet for marking status or rescheduling/editing a session
    val activeSession = selectedSession?.let { sel ->
        state.sessions.find { it.key == sel.key } ?: sel
    }
    if (activeSession != null) {
        SessionActionBottomSheet(
            session = activeSession,
            onSelectStatus = { status ->
                onSetStatus(activeSession.key, status)
                selectedSession = null
            },
            onEditSession = {
                selectedSession = null
                editingSession = activeSession
            },
            onDismiss = { selectedSession = null }
        )
    }

    // Dialog to reschedule/edit a single session (override or extra session)
    if (editingSession != null) {
        val target = editingSession!!
        EditSingleSessionDialog(
            session = target,
            existingModules = state.existingModules,
            onSaveOverride = { ov ->
                onSetOverride(target.key, ov)
                editingSession = null
            },
            onResetOverride = {
                onClearOverride(target.key)
                editingSession = null
            },
            onSaveExtra = { module, type, date, startMin, endMin, room ->
                onUpsertExtraSession(target.extraId, module, type, date, startMin, endMin, room)
                editingSession = null
            },
            onDeleteExtra = {
                target.extraId?.let(onDeleteExtraSession)
                editingSession = null
            },
            onDismiss = { editingSession = null }
        )
    }

    // Dialog to add a new extra/make-up session
    if (showAddExtraDialog) {
        AddExtraSessionDialog(
            existingModules = state.existingModules,
            onSave = { module, type, date, startMin, endMin, room ->
                onUpsertExtraSession(null, module, type, date, startMin, endMin, room)
                showAddExtraDialog = false
            },
            onDismiss = { showAddExtraDialog = false }
        )
    }
}

@Composable
private fun EmptySetupPrompt(
    modifier: Modifier = Modifier,
    onGoToSetup: () -> Unit
) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Set up your semester",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Enter your semester start & end dates and weekly TD/TP schedule. Every session defaults to Attended — just tap when you miss one or a teacher changes it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onGoToSetup) {
            Text("Go to Setup")
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun WeekSubheader(weekStart: LocalDate) {
    val weekEnd = weekStart.plusDays(6)
    val fmt = DateTimeFormatter.ofPattern("MMM d")
    Text(
        text = "Week of ${weekStart.format(fmt)} – ${weekEnd.format(fmt)}",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun SessionCard(
    session: SessionInstance,
    isFuture: Boolean,
    onClick: () -> Unit
) {
    val statusColor = session.status.color()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFuture) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFuture) 0.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SessionTypeBadge(session.type)
                    Text(
                        text = session.module,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (session.isRescheduled) {
                        SmallTagBadge("Moved", MaterialTheme.colorScheme.tertiary)
                    }
                    if (session.isExtra) {
                        SmallTagBadge("Extra", MaterialTheme.colorScheme.secondary)
                    }
                }
                Spacer(Modifier.height(4.dp))
                val timeStr = "${formatMinutes(session.startMinutes)}–${formatMinutes(session.endMinutes)}"
                val roomPart = if (session.room.isNotBlank()) " · ${session.room}" else ""
                Text(
                    text = "${formatShortDate(session.effectiveDate)} · $timeStr$roomPart",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(10.dp))

            Surface(
                color = statusColor.copy(alpha = 0.13f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = session.status.icon(),
                        contentDescription = session.status.label(),
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = session.status.label(),
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionActionBottomSheet(
    session: SessionInstance,
    onSelectStatus: (AttendanceStatus) -> Unit,
    onEditSession: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SessionTypeBadge(session.type)
                Text(
                    text = session.module,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(4.dp))
            val timeStr = "${formatMinutes(session.startMinutes)}–${formatMinutes(session.endMinutes)}"
            val roomPart = if (session.room.isNotBlank()) " · ${session.room}" else ""
            Text(
                text = "${formatShortDate(session.effectiveDate)} · $timeStr$roomPart",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            AttendanceStatus.entries.forEach { status ->
                val selected = session.status == status
                val color = status.color()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelectStatus(status) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = status.icon(),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = status.label(),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) color else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = status.description(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onEditSession,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (session.isExtra) "Edit or delete extra session"
                    else "Reschedule / Edit this session"
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSingleSessionDialog(
    session: SessionInstance,
    existingModules: List<String>,
    onSaveOverride: (SessionOverride) -> Unit,
    onResetOverride: () -> Unit,
    onSaveExtra: (String, SessionType, LocalDate, Int, Int, String) -> Unit,
    onDeleteExtra: () -> Unit,
    onDismiss: () -> Unit
) {
    var module by remember { mutableStateOf(session.module) }
    var type by remember { mutableStateOf(session.type) }
    var date by remember { mutableStateOf(session.effectiveDate) }
    var startMinutes by remember { mutableIntStateOf(session.startMinutes) }
    var endMinutes by remember { mutableIntStateOf(session.endMinutes) }
    var room by remember { mutableStateOf(session.room) }

    var pickDate by remember { mutableStateOf(false) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (session.isExtra) "Edit Extra Session" else "Reschedule Session")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (session.isExtra) {
                    OutlinedTextField(
                        value = module,
                        onValueChange = { module = it },
                        label = { Text("Module") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (existingModules.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingModules.forEach { m ->
                                FilterChip(
                                    selected = module.equals(m, ignoreCase = true),
                                    onClick = { module = m },
                                    label = { Text(m) }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "${session.module} (only changes this occurrence)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SessionType.entries.forEachIndexed { idx, t ->
                        SegmentedButton(
                            selected = type == t,
                            onClick = { type = t },
                            shape = SegmentedButtonDefaults.itemShape(idx, SessionType.entries.size)
                        ) {
                            Text(t.name)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { pickDate = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Date: ${formatShortDate(date)}")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pickStart = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(formatMinutes(startMinutes))
                    }
                    OutlinedButton(
                        onClick = { pickEnd = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(formatMinutes(endMinutes))
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val curDur = (endMinutes - startMinutes).coerceAtLeast(15)
                    DURATION_PRESETS.forEach { (mins, label) ->
                        FilterChip(
                            selected = curDur == mins,
                            onClick = { endMinutes = (startMinutes + mins).coerceAtMost(23 * 60 + 59) },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!session.isExtra && session.isRescheduled) {
                    TextButton(
                        onClick = onResetOverride,
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset to original schedule")
                    }
                }

                if (session.isExtra) {
                    TextButton(
                        onClick = onDeleteExtra,
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Delete extra session", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fixedEnd = if (endMinutes <= startMinutes) (startMinutes + 90).coerceAtMost(23 * 60 + 59) else endMinutes
                    if (session.isExtra) {
                        onSaveExtra(module, type, date, startMinutes, fixedEnd, room)
                    } else {
                        onSaveOverride(
                            SessionOverride(
                                newDateIso = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                newStartMinutes = startMinutes,
                                newEndMinutes = fixedEnd,
                                newType = type,
                                newRoom = room.trim()
                            )
                        )
                    }
                },
                enabled = !session.isExtra || module.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (pickDate) {
        DatePickerModal(
            initialDate = date,
            onConfirm = { date = it },
            onDismiss = { pickDate = false }
        )
    }
    if (pickStart) {
        TimePickerModal(
            title = "Start time",
            initialMinutes = startMinutes,
            onConfirm = { startMinutes = it },
            onDismiss = { pickStart = false }
        )
    }
    if (pickEnd) {
        TimePickerModal(
            title = "End time",
            initialMinutes = endMinutes,
            onConfirm = { endMinutes = it },
            onDismiss = { pickEnd = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExtraSessionDialog(
    existingModules: List<String>,
    onSave: (String, SessionType, LocalDate, Int, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var module by remember { mutableStateOf(existingModules.firstOrNull().orEmpty()) }
    var type by remember { mutableStateOf(SessionType.TD) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var startMinutes by remember { mutableIntStateOf(9 * 60 + 30) }
    var endMinutes by remember { mutableIntStateOf(11 * 60) }
    var room by remember { mutableStateOf("") }

    var pickDate by remember { mutableStateOf(false) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Extra Session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = module,
                    onValueChange = { module = it },
                    label = { Text("Module name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existingModules.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingModules.forEach { m ->
                            FilterChip(
                                selected = module.equals(m, ignoreCase = true),
                                onClick = { module = m },
                                label = { Text(m) }
                            )
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SessionType.entries.forEachIndexed { idx, t ->
                        SegmentedButton(
                            selected = type == t,
                            onClick = { type = t },
                            shape = SegmentedButtonDefaults.itemShape(idx, SessionType.entries.size)
                        ) {
                            Text(t.name)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { pickDate = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Date: ${formatShortDate(date)}")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pickStart = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Start ${formatMinutes(startMinutes)}")
                    }
                    OutlinedButton(
                        onClick = { pickEnd = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("End ${formatMinutes(endMinutes)}")
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val curDur = (endMinutes - startMinutes).coerceAtLeast(15)
                    DURATION_PRESETS.forEach { (mins, label) ->
                        FilterChip(
                            selected = curDur == mins,
                            onClick = { endMinutes = (startMinutes + mins).coerceAtMost(23 * 60 + 59) },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fixedEnd = if (endMinutes <= startMinutes) (startMinutes + 90).coerceAtMost(23 * 60 + 59) else endMinutes
                    onSave(module, type, date, startMinutes, fixedEnd, room)
                },
                enabled = module.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (pickDate) {
        DatePickerModal(
            initialDate = date,
            onConfirm = { date = it },
            onDismiss = { pickDate = false }
        )
    }
    if (pickStart) {
        TimePickerModal(
            title = "Start time",
            initialMinutes = startMinutes,
            onConfirm = { startMinutes = it },
            onDismiss = { pickStart = false }
        )
    }
    if (pickEnd) {
        TimePickerModal(
            title = "End time",
            initialMinutes = endMinutes,
            onConfirm = { endMinutes = it },
            onDismiss = { pickEnd = false }
        )
    }
}
