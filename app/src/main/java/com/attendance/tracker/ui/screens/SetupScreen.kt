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
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.dp
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.WeeklySlot
import com.attendance.tracker.data.formatMinutes
import com.attendance.tracker.data.parseIsoDateOrNull
import com.attendance.tracker.ui.UiState
import com.attendance.tracker.ui.components.DatePickerModal
import com.attendance.tracker.ui.components.SessionTypeBadge
import com.attendance.tracker.ui.components.TimePickerModal
import com.attendance.tracker.ui.components.formatDisplayDate
import com.attendance.tracker.ui.components.weekdayFullName
import com.attendance.tracker.ui.components.weekdayShortName
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    state: UiState,
    onSetSemester: (LocalDate, LocalDate) -> Unit,
    onUpsertSlot: (String?, String, SessionType, Int, Int, Int, String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onResetAll: () -> Unit
) {
    val startDate = parseIsoDateOrNull(state.data.semester?.startIso)
    val endDate = parseIsoDateOrNull(state.data.semester?.endIso)

    var pickStartDate by remember { mutableStateOf(false) }
    var pickEndDate by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<WeeklySlot?>(null) }
    var showAddSlotDialog by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    val slotsByDay = remember(state.data.slots) {
        state.data.slots
            .sortedWith(compareBy<WeeklySlot> { it.dayOfWeek }.thenBy { it.startMinutes })
            .groupBy { it.dayOfWeek }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Semester & Schedule") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddSlotDialog = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add weekly slot")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "semester_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Semester Dates",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { pickStartDate = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Start: ${startDate?.let(::formatDisplayDate) ?: "Tap to choose"}"
                            )
                        }
                        OutlinedButton(
                            onClick = { pickEndDate = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "End: ${endDate?.let(::formatDisplayDate) ?: "Tap to choose"}"
                            )
                        }
                    }
                }
            }

            item(key = "schedule_header") {
                Text(
                    text = "Weekly TD / TP Schedule",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (slotsByDay.isEmpty()) {
                item(key = "empty_slots") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = "No weekly sessions yet. Tap the + button below to add your TD and TP slots.",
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
                            onEdit = { editingSlot = slot },
                            onDelete = { onDeleteSlot(slot.id) }
                        )
                    }
                }
            }

            item(key = "reset_section") {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset all data")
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

    if (showAddSlotDialog) {
        SlotEditorDialog(
            initial = null,
            existingModules = state.existingModules,
            onSave = { module, type, day, startMin, endMin, room ->
                onUpsertSlot(null, module, type, day, startMin, endMin, room)
                showAddSlotDialog = false
            },
            onDismiss = { showAddSlotDialog = false }
        )
    }

    if (editingSlot != null) {
        val slot = editingSlot!!
        SlotEditorDialog(
            initial = slot,
            existingModules = state.existingModules,
            onSave = { module, type, day, startMin, endMin, room ->
                onUpsertSlot(slot.id, module, type, day, startMin, endMin, room)
                editingSlot = null
            },
            onDismiss = { editingSlot = null }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlotEditorDialog(
    initial: WeeklySlot?,
    existingModules: List<String>,
    onSave: (String, SessionType, Int, Int, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var module by remember { mutableStateOf(initial?.module.orEmpty()) }
    var type by remember { mutableStateOf(initial?.type ?: SessionType.TD) }
    var dayOfWeek by remember { mutableIntStateOf(initial?.dayOfWeek ?: 1) }
    var startMinutes by remember { mutableIntStateOf(initial?.startMinutes ?: (8 * 60 + 30)) }
    var endMinutes by remember { mutableIntStateOf(initial?.endMinutes ?: (10 * 60)) }
    var room by remember { mutableStateOf(initial?.room.orEmpty()) }

    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Weekly Session" else "Edit Weekly Session") },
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

                Text(
                    text = "Day of week",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..7).forEach { day ->
                        FilterChip(
                            selected = dayOfWeek == day,
                            onClick = { dayOfWeek = day },
                            label = { Text(weekdayShortName(day)) }
                        )
                    }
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
                    onSave(module, type, dayOfWeek, startMinutes, fixedEnd, room)
                },
                enabled = module.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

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
