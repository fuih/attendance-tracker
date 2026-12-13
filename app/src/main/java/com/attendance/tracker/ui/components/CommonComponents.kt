package com.attendance.tracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attendance.tracker.data.AttendanceStatus
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.ui.theme.StatusColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DisplayDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
private val ShortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

fun formatDisplayDate(date: LocalDate): String = date.format(DisplayDateFormatter)
fun formatShortDate(date: LocalDate): String = date.format(ShortDateFormatter)

fun weekdayFullName(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "Monday"
    2 -> "Tuesday"
    3 -> "Wednesday"
    4 -> "Thursday"
    5 -> "Friday"
    6 -> "Saturday"
    7 -> "Sunday"
    else -> "Day $dayOfWeek"
}

fun weekdayShortName(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "Mon"
    2 -> "Tue"
    3 -> "Wed"
    4 -> "Thu"
    5 -> "Fri"
    6 -> "Sat"
    7 -> "Sun"
    else -> "D$dayOfWeek"
}

fun AttendanceStatus.label(): String = when (this) {
    AttendanceStatus.ATTENDED -> "Attended"
    AttendanceStatus.ABSENT -> "Absent"
    AttendanceStatus.JUSTIFIED -> "Justified"
    AttendanceStatus.TEACHER_ABSENT -> "Teacher absent"
    AttendanceStatus.CANCELLED -> "Cancelled"
}

fun AttendanceStatus.description(): String = when (this) {
    AttendanceStatus.ATTENDED -> "Default — you attended this session"
    AttendanceStatus.ABSENT -> "Unjustified absence (counts as missed)"
    AttendanceStatus.JUSTIFIED -> "Justified absence (counted separately)"
    AttendanceStatus.TEACHER_ABSENT -> "Teacher didn't show up (not counted)"
    AttendanceStatus.CANCELLED -> "Holiday or cancelled class (not counted)"
}

fun AttendanceStatus.color(): Color = when (this) {
    AttendanceStatus.ATTENDED -> StatusColors.Attended
    AttendanceStatus.ABSENT -> StatusColors.Absent
    AttendanceStatus.JUSTIFIED -> StatusColors.Justified
    AttendanceStatus.TEACHER_ABSENT -> StatusColors.TeacherAbsent
    AttendanceStatus.CANCELLED -> StatusColors.Cancelled
}

fun AttendanceStatus.icon(): ImageVector = when (this) {
    AttendanceStatus.ATTENDED -> Icons.Outlined.CheckCircle
    AttendanceStatus.ABSENT -> Icons.Outlined.Cancel
    AttendanceStatus.JUSTIFIED -> Icons.Outlined.EventBusy
    AttendanceStatus.TEACHER_ABSENT -> Icons.Outlined.PersonOff
    AttendanceStatus.CANCELLED -> Icons.Outlined.Block
}

@Composable
fun SessionTypeBadge(type: SessionType, modifier: Modifier = Modifier) {
    val color = if (type == SessionType.TD) StatusColors.TdBadge else StatusColors.TpBadge
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = type.name,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun SmallTagBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerModal(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onConfirm(picked)
                    }
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerModal(
    title: String,
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(4.dp))
                TimePicker(state = state)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(state.hour * 60 + state.minute)
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun LabeledValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label)
        Text(text = value, fontWeight = FontWeight.SemiBold)
    }
}
