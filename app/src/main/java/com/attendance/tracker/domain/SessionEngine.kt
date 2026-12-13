package com.attendance.tracker.domain

import com.attendance.tracker.data.AppData
import com.attendance.tracker.data.AttendanceStatus
import com.attendance.tracker.data.ModuleStats
import com.attendance.tracker.data.SessionInstance
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.StatsSummary
import com.attendance.tracker.data.TypeStats
import com.attendance.tracker.data.parseIsoDateOrNull
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object SessionEngine {

    fun slotSessionKey(slotId: String, originalDate: LocalDate): String =
        "$slotId|${originalDate.format(DateTimeFormatter.ISO_LOCAL_DATE)}"

    fun extraSessionKey(extraId: String): String = "extra|$extraId"

    /**
     * Generates all sessions for the configured semester by expanding weekly slots,
     * applying any one-off overrides, appending extra/make-up sessions, and attaching
     * saved attendance statuses (defaulting to ATTENDED when no record exists).
     */
    fun generateSessions(data: AppData): List<SessionInstance> {
        val result = mutableListOf<SessionInstance>()

        val semester = data.semester
        val start = parseIsoDateOrNull(semester?.startIso)
        val end = parseIsoDateOrNull(semester?.endIso)

        if (start != null && end != null && !end.isBefore(start) && data.slots.isNotEmpty()) {
            val slotsByDay = data.slots.groupBy { it.dayOfWeek }
            var current: LocalDate = start
            while (!current.isAfter(end)) {
                val daySlots = slotsByDay[current.dayOfWeek.value].orEmpty()
                for (slot in daySlots) {
                    val key = slotSessionKey(slot.id, current)
                    val ov = data.overrides[key]
                    val effDate = parseIsoDateOrNull(ov?.newDateIso) ?: current
                    val effStart = ov?.newStartMinutes ?: slot.startMinutes
                    val effEnd = ov?.newEndMinutes ?: slot.endMinutes
                    val effType = ov?.newType ?: slot.type
                    val effRoom = ov?.newRoom ?: slot.room
                    val status = data.records[key] ?: AttendanceStatus.ATTENDED
                    val rescheduled = ov != null && (
                        effDate != current ||
                            effStart != slot.startMinutes ||
                            effEnd != slot.endMinutes ||
                            effType != slot.type ||
                            effRoom != slot.room
                        )

                    result.add(
                        SessionInstance(
                            key = key,
                            slotId = slot.id,
                            extraId = null,
                            module = slot.module,
                            type = effType,
                            originalDate = current,
                            effectiveDate = effDate,
                            startMinutes = effStart,
                            endMinutes = effEnd,
                            room = effRoom,
                            status = status,
                            isRescheduled = rescheduled,
                            isExtra = false
                        )
                    )
                }
                current = current.plusDays(1)
            }
        }

        for (extra in data.extraSessions) {
            val date = parseIsoDateOrNull(extra.dateIso) ?: continue
            val key = extraSessionKey(extra.id)
            val status = data.records[key] ?: AttendanceStatus.ATTENDED
            result.add(
                SessionInstance(
                    key = key,
                    slotId = null,
                    extraId = extra.id,
                    module = extra.module,
                    type = extra.type,
                    originalDate = date,
                    effectiveDate = date,
                    startMinutes = extra.startMinutes,
                    endMinutes = extra.endMinutes,
                    room = extra.room,
                    status = status,
                    isRescheduled = false,
                    isExtra = true
                )
            )
        }

        return result.sortedWith(
            compareBy<SessionInstance> { it.effectiveDate }
                .thenBy { it.startMinutes }
                .thenBy { it.module.lowercase() }
        )
    }

    /**
     * Computes attendance statistics for all sessions on or before [today].
     * Future sessions are ignored. Teacher-absent and cancelled sessions are
     * tracked separately and excluded from held totals / missed counts.
     */
    fun computeStats(
        sessions: List<SessionInstance>,
        today: LocalDate = LocalDate.now()
    ): StatsSummary {
        val pastOrToday = sessions.filter { !it.effectiveDate.isAfter(today) }

        val byModuleKey = linkedMapOf<String, MutableList<SessionInstance>>()
        val displayNames = linkedMapOf<String, String>()

        for (s in pastOrToday) {
            val trimmed = s.module.trim()
            val norm = trimmed.lowercase()
            displayNames.putIfAbsent(norm, trimmed)
            byModuleKey.getOrPut(norm) { mutableListOf() }.add(s)
        }

        val moduleStatsList = byModuleKey.entries
            .sortedBy { it.key }
            .map { (norm, list) ->
                val td = countType(list.filter { it.type == SessionType.TD })
                val tp = countType(list.filter { it.type == SessionType.TP })
                ModuleStats(
                    module = displayNames[norm] ?: norm,
                    td = td,
                    tp = tp
                )
            }

        var totalMissedTd = 0
        var totalMissedTp = 0
        var totalUnjustified = 0
        var totalJustified = 0
        var totalTeacherAbsent = 0
        var totalCancelled = 0

        for (m in moduleStatsList) {
            totalMissedTd += m.td.totalMissed
            totalMissedTp += m.tp.totalMissed
            totalUnjustified += m.td.absent + m.tp.absent
            totalJustified += m.td.justified + m.tp.justified
            totalTeacherAbsent += m.td.teacherAbsent + m.tp.teacherAbsent
            totalCancelled += m.td.cancelled + m.tp.cancelled
        }

        return StatsSummary(
            totalMissedTd = totalMissedTd,
            totalMissedTp = totalMissedTp,
            totalUnjustified = totalUnjustified,
            totalJustified = totalJustified,
            totalTeacherAbsent = totalTeacherAbsent,
            totalCancelled = totalCancelled,
            modules = moduleStatsList
        )
    }

    private fun countType(list: List<SessionInstance>): TypeStats {
        var attended = 0
        var absent = 0
        var justified = 0
        var teacherAbsent = 0
        var cancelled = 0
        for (s in list) {
            when (s.status) {
                AttendanceStatus.ATTENDED -> attended++
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.JUSTIFIED -> justified++
                AttendanceStatus.TEACHER_ABSENT -> teacherAbsent++
                AttendanceStatus.CANCELLED -> cancelled++
            }
        }
        return TypeStats(
            attended = attended,
            absent = absent,
            justified = justified,
            teacherAbsent = teacherAbsent,
            cancelled = cancelled
        )
    }
}
