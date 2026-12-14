package com.attendance.tracker.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attendance.tracker.data.ImportedTimetable
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.WeeklySlot
import com.attendance.tracker.data.formatMinutes
import com.attendance.tracker.data.parseIsoDateOrNull
import com.attendance.tracker.ui.UiState
import com.attendance.tracker.ui.components.CalendarGridMath
import com.attendance.tracker.ui.components.DatePickerModal
import com.attendance.tracker.ui.components.ImportExportSheet
import com.attendance.tracker.ui.components.QuickSessionSheet
import com.attendance.tracker.ui.components.QuickSlotDraft
import com.attendance.tracker.ui.components.SessionTypeBadge
import com.attendance.tracker.ui.components.WeeklyCalendarGrid
import com.attendance.tracker.ui.components.formatShortDate
import com.attendance.tracker.ui.components.toDraft
import com.attendance.tracker.ui.components.weekdayFullName
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    state: UiState,
    hasUpdate: Boolean,
    onCheckForUpdate: () -> Unit,
    onSetSemester: (LocalDate, LocalDate) -> Unit,
    onUpsertSlot: (String?, String, SessionType, Int, Int, Int, String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onImportTimetable: (ImportedTimetable, Boolean) -> Unit,
    onResetAll: () -> Unit
) {
    val startDate = parseIsoDateOrNull(state.data.semester?.startIso)
    val endDate = parseIsoDateOrNull(state.data.semester?.endIso)

    var pickStartDate by remember { mutableStateOf(false) }
    var pickEndDate by remember { mutableStateOf(false) }
    var activeDraft by remember { mutableStateOf<QuickSlotDraft?>(null) }
    var showImportSheet by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    var isGridView by remember { mutableStateOf(true) }
    var showWeekendToggle by remember { mutableStateOf(false) }

    val hasWeekendSlot = remember(state.data.slots) {
        state.data.slots.any { it.dayOfWeek == 5 || it.dayOfWeek == 6 }
    }
    val showWeekend = showWeekendToggle || hasWeekendSlot
    val visibleDays = remember(showWeekend) {
        if (showWeekend) CalendarGridMath.FULL_WEEK_SUN_START else CalendarGridMath.SUN_TO_THU
    }

    val slotsByDay = remember(state.data.slots) {
        val dayOrder = CalendarGridMath.FULL_WEEK_SUN_START.withIndex().associate { it.value to it.index }
        state.data.slots
            .sortedWith(compareBy<WeeklySlot> { dayOrder[it.dayOfWeek] ?: it.dayOfWeek }.thenBy { it.startMinutes })
            .groupBy { it.dayOfWeek }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Schedule") },
                actions = {
                    FilterChip(
                        selected = showWeekend,
                        onClick = { showWeekendToggle = !showWeekendToggle },
                        label = { Text(if (showWeekend) "7d" else "5d", fontSize = 12.sp) },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    IconButton(onClick = { showImportSheet = true }) {
                        Icon(
                            imageVector = Icons.Outlined.UploadFile,
                            contentDescription = "Import / Export JSON timetable"
                        )
                    }
                    IconButton(onClick = { isGridView = !isGridView }) {
                        Icon(
                            imageVector = if (isGridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.CalendarViewWeek,
                            contentDescription = if (isGridView) "Switch to list view" else "Switch to calendar grid"
                        )
                    }
                    IconButton(onClick = onCheckForUpdate) {
                        BadgedBox(
                            badge = {
                                if (hasUpdate) {
                                    Badge()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdate,
                                contentDescription = "Check for updates",
                                tint = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { confirmReset = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = "Reset all data",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    activeDraft = QuickSlotDraft(
                        dayOfWeek = 7, // Sunday
                        startMinutes = 8 * 60 + 30,
                        endMinutes = 10 * 60 // 1h 30m default
                    )
                }
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add weekly slot")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact Semester Date Bar
            CompactSemesterBar(
                startDate = startDate,
                endDate = endDate,
                onPickStart = { pickStartDate = true },
                onPickEnd = { pickEndDate = true }
            )

            if (isGridView) {
                if (state.data.slots.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tap any slot on the grid, or import via AI:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = false,
                            onClick = { showImportSheet = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("AI JSON", fontSize = 12.sp) }
                        )
                    }
                }

                WeeklyCalendarGrid(
                    slots = state.data.slots,
                    days = visibleDays,
                    onEmptySlotTap = { day, snappedStart ->
                        activeDraft = QuickSlotDraft(
                            dayOfWeek = day,
                            startMinutes = snappedStart,
                            endMinutes = (snappedStart + 90).coerceAtMost(23 * 60 + 59)
                        )
                    },
                    onSlotClick = { slot ->
                        activeDraft = slot.toDraft()
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (slotsByDay.isEmpty()) {
                        item(key = "empty_slots") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Text(
                                    text = "No weekly sessions yet. Tap + or switch to the calendar grid to tap any time slot.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        slotsByDay.forEach { (day, slots) ->
                            item(key = "day_header_$day") {
                                Text(
                                    text = weekdayFullName(day),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(slots, key = { it.id }) { slot ->
                                WeeklySlotCard(
                                    slot = slot,
                                    onEdit = { activeDraft = slot.toDraft() },
                                    onDelete = { onDeleteSlot(slot.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickStartDate) {
        DatePickerModal(
            initialDate = startDate ?: LocalDate.now(),
            onConfirm = { picked ->
                val end = endDate ?: picked.plusWeeks(14)
                onSetSemester(picked, end)
            },
            onDismiss = { pickStartDate = false }
        )
    }

    if (pickEndDate) {
        DatePickerModal(
            initialDate = endDate ?: (startDate?.plusWeeks(14) ?: LocalDate.now().plusWeeks(14)),
            onConfirm = { picked ->
                val start = startDate ?: LocalDate.now()
                onSetSemester(start, picked)
            },
            onDismiss = { pickEndDate = false }
        )
    }

    if (activeDraft != null) {
        QuickSessionSheet(
            draft = activeDraft!!,
            existingModules = state.existingModules,
            showWeekend = showWeekend,
            onSave = { id, module, type, day, startMin, endMin, room ->
                onUpsertSlot(id, module, type, day, startMin, endMin, room)
                activeDraft = null
            },
            onDuplicate = { copyDraft ->
                // Suggest next day in Sun–Thu cycle for quick duplication
                val nextDay = when (copyDraft.dayOfWeek) {
                    7 -> 1
                    1 -> 2
                    2 -> 3
                    3 -> 4
                    else -> 7
                }
                activeDraft = copyDraft.copy(dayOfWeek = nextDay)
            },
            onDelete = { id ->
                onDeleteSlot(id)
                activeDraft = null
            },
            onDismiss = { activeDraft = null }
        )
    }

    if (showImportSheet) {
        ImportExportSheet(
            semester = state.data.semester,
            slots = state.data.slots,
            onImport = onImportTimetable,
            onDismiss = { showImportSheet = false }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all data?") },
            text = { Text("This will delete your semester dates, weekly schedule, and all saved attendance records.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        confirmReset = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CompactSemesterBar(
    startDate: LocalDate?,
    endDate: LocalDate?,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Semester",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable(onClick = onPickStart)
            ) {
                Text(
                    text = startDate?.let(::formatShortDate) ?: "Start date",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (startDate != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            Text("→", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable(onClick = onPickEnd)
            ) {
                Text(
                    text = endDate?.let(::formatShortDate) ?: "End date",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (endDate != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun WeeklySlotCard(
    slot: WeeklySlot,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SessionTypeBadge(slot.type)
                    Text(
                        text = slot.module,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                val time = "${formatMinutes(slot.startMinutes)}–${formatMinutes(slot.endMinutes)}"
                val roomPart = if (slot.room.isNotBlank()) " · ${slot.room}" else ""
                Text(
                    text = "$time$roomPart",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete slot",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
