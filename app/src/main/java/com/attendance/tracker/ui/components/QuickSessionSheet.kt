package com.attendance.tracker.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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

val DURATION_PRESETS = listOf(
    60 to "1h",
    90 to "1h 30m",
    120 to "2h",
    180 to "3h"
)

data class QuickSlotDraft(
    val editingId: String? = null,
    val module: String = "",
    val type: SessionType = SessionType.TD,
    val dayOfWeek: Int = 7, // Sunday default
    val startMinutes: Int = 8 * 60 + 30,
    val endMinutes: Int = 10 * 60, // 1h 30m default
    val room: String = "",
    val isDuplicate: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSessionSheet(
    draft: QuickSlotDraft,
    existingModules: List<String>,
    showWeekend: Boolean,
    onSave: (
        id: String?,
        module: String,
        type: SessionType,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        room: String
    ) -> Unit,
    onDuplicate: (QuickSlotDraft) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var module by remember(draft) { mutableStateOf(draft.module) }
    var type by remember(draft) { mutableStateOf(draft.type) }
    var dayOfWeek by remember(draft) { mutableIntStateOf(draft.dayOfWeek) }
    var startMinutes by remember(draft) { mutableIntStateOf(draft.startMinutes) }
    var endMinutes by remember(draft) { mutableIntStateOf(draft.endMinutes) }
    var room by remember(draft) { mutableStateOf(draft.room) }

    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    val currentDuration = (endMinutes - startMinutes).coerceAtLeast(15)
    val dayChoices = remember(showWeekend, dayOfWeek) {
        if (showWeekend || dayOfWeek == 5 || dayOfWeek == 6) {
            CalendarGridMath.FULL_WEEK_SUN_START
        } else {
            CalendarGridMath.SUN_TO_THU
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val title = when {
                draft.editingId != null -> "Edit Weekly Session"
                draft.isDuplicate -> "Duplicate Session"
                else -> "Add Weekly Session"
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = module,
                onValueChange = { module = it },
                label = { Text("Module name") },
                placeholder = { Text("e.g. Networks, OS, Databases") },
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
                            selected = module.trim().equals(m, ignoreCase = true),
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

            // Day selector (Sun–Thu or full week)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dayChoices.forEach { day ->
                    FilterChip(
                        selected = dayOfWeek == day,
                        onClick = { dayOfWeek = day },
                        label = { Text(weekdayShortName(day)) }
                    )
                }
            }

            // Smart Time row with -15m / +15m nudge + direct time pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        val nextStart = (startMinutes - 15).coerceAtLeast(0)
                        startMinutes = nextStart
                        endMinutes = (nextStart + currentDuration).coerceAtMost(23 * 60 + 59)
                    }
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "15 minutes earlier")
                }

                OutlinedButton(
                    onClick = { pickStart = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(formatMinutes(startMinutes), fontWeight = FontWeight.SemiBold)
                }

                Text("–", color = MaterialTheme.colorScheme.onSurfaceVariant)

                OutlinedButton(
                    onClick = { pickEnd = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(formatMinutes(endMinutes), fontWeight = FontWeight.SemiBold)
                }

                IconButton(
                    onClick = {
                        val nextStart = (startMinutes + 15).coerceAtMost(23 * 60)
                        startMinutes = nextStart
                        endMinutes = (nextStart + currentDuration).coerceAtMost(23 * 60 + 59)
                    }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "15 minutes later")
                }
            }

            // 1-tap Duration Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DURATION_PRESETS.forEach { (minutes, label) ->
                    FilterChip(
                        selected = currentDuration == minutes,
                        onClick = {
                            endMinutes = (startMinutes + minutes).coerceAtMost(23 * 60 + 59)
                        },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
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

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (draft.editingId != null) {
                    TextButton(
                        onClick = { onDelete(draft.editingId) }
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedButton(
                        onClick = {
                            onDuplicate(
                                QuickSlotDraft(
                                    editingId = null,
                                    module = module,
                                    type = type,
                                    dayOfWeek = dayOfWeek,
                                    startMinutes = startMinutes,
                                    endMinutes = endMinutes,
                                    room = room,
                                    isDuplicate = true
                                )
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }

                Spacer(Modifier.weight(1f))

                Button(
                    onClick = {
                        val fixedEnd = if (endMinutes <= startMinutes) {
                            (startMinutes + 90).coerceAtMost(23 * 60 + 59)
                        } else {
                            endMinutes
                        }
                        onSave(draft.editingId, module, type, dayOfWeek, startMinutes, fixedEnd, room)
                    },
                    enabled = module.isNotBlank()
                ) {
                    Text("Save")
                }
            }
        }
    }

    if (pickStart) {
        TimePickerModal(
            title = "Start time",
            initialMinutes = startMinutes,
            onConfirm = { picked ->
                startMinutes = picked
                endMinutes = (picked + currentDuration).coerceAtMost(23 * 60 + 59)
            },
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

fun WeeklySlot.toDraft(): QuickSlotDraft = QuickSlotDraft(
    editingId = id,
    module = module,
    type = type,
    dayOfWeek = dayOfWeek,
    startMinutes = startMinutes,
    endMinutes = endMinutes,
    room = room,
    isDuplicate = false
)
