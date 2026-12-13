package com.attendance.tracker.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Serializable
enum class SessionType {
    TD,
    TP
}

@Serializable
enum class AttendanceStatus {
    ATTENDED,
    ABSENT,
    JUSTIFIED,
    TEACHER_ABSENT,
    CANCELLED
}

@Serializable
data class WeeklySlot(
    val id: String,
    val module: String,
    val type: SessionType,
    /** ISO-8601 day of week: 1 = Monday ... 7 = Sunday */
    val dayOfWeek: Int,
    /** Minutes since midnight, e.g. 9*60 + 30 = 570 for 09:30 */
    val startMinutes: Int,
    val endMinutes: Int,
    val room: String = ""
)

@Serializable
data class SessionOverride(
    val newDateIso: String? = null,
    val newStartMinutes: Int? = null,
    val newEndMinutes: Int? = null,
    val newType: SessionType? = null,
    val newRoom: String? = null
)

@Serializable
data class ExtraSession(
    val id: String,
    val module: String,
    val type: SessionType,
    val dateIso: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val room: String = ""
)

@Serializable
data class Semester(
    val startIso: String,
    val endIso: String
)

@Serializable
data class AppData(
    val semester: Semester? = null,
    val slots: List<WeeklySlot> = emptyList(),
    /** Only stores non-ATTENDED statuses. Key = "$slotId|$originalDateIso" or "extra|$extraId" */
    val records: Map<String, AttendanceStatus> = emptyMap(),
    /** One-off changes to a generated weekly session. Key = "$slotId|$originalDateIso" */
    val overrides: Map<String, SessionOverride> = emptyMap(),
    val extraSessions: List<ExtraSession> = emptyList()
)

/**
 * A concrete session instance shown in the UI and counted in stats.
 */
data class SessionInstance(
    val key: String,
    val slotId: String?,
    val extraId: String?,
    val module: String,
    val type: SessionType,
    val originalDate: LocalDate,
    val effectiveDate: LocalDate,
    val startMinutes: Int,
    val endMinutes: Int,
    val room: String,
    val status: AttendanceStatus,
    val isRescheduled: Boolean,
    val isExtra: Boolean
)

data class TypeStats(
    val attended: Int = 0,
    val absent: Int = 0,
    val justified: Int = 0,
    val teacherAbsent: Int = 0,
    val cancelled: Int = 0
) {
    /** Total sessions that actually happened (excludes teacher absent & cancelled). */
    val heldTotal: Int get() = attended + absent + justified
    val totalMissed: Int get() = absent + justified
}

data class ModuleStats(
    val module: String,
    val td: TypeStats = TypeStats(),
    val tp: TypeStats = TypeStats()
)

data class StatsSummary(
    val totalMissedTd: Int,
    val totalMissedTp: Int,
    val totalUnjustified: Int,
    val totalJustified: Int,
    val totalTeacherAbsent: Int,
    val totalCancelled: Int,
    val modules: List<ModuleStats>
)

fun formatMinutes(minutes: Int): String {
    val clamped = minutes.coerceIn(0, 23 * 60 + 59)
    val h = clamped / 60
    val m = clamped % 60
    return "%02d:%02d".format(h, m)
}

fun parseIsoDateOrNull(iso: String?): LocalDate? {
    if (iso.isNullOrBlank()) return null
    return runCatching { LocalDate.parse(iso, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
}
