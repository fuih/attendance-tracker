package com.attendance.tracker

import com.attendance.tracker.data.AppData
import com.attendance.tracker.data.AttendanceStatus
import com.attendance.tracker.data.ExtraSession
import com.attendance.tracker.data.Semester
import com.attendance.tracker.data.SessionOverride
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.WeeklySlot
import com.attendance.tracker.domain.SessionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SessionEngineTest {

    @Test
    fun generatesCorrectWeekdaysInclusiveOfBoundsAndDefaultsToAttended() {
        // 2026-09-14 is Monday, 2026-09-27 is Sunday (2 full weeks)
        val data = AppData(
            semester = Semester("2026-09-14", "2026-09-27"),
            slots = listOf(
                WeeklySlot("s1", "Networks", SessionType.TD, dayOfWeek = 1, startMinutes = 510, endMinutes = 600),
                WeeklySlot("s2", "Networks", SessionType.TP, dayOfWeek = 3, startMinutes = 600, endMinutes = 720)
            )
        )

        val sessions = SessionEngine.generateSessions(data)
        assertEquals(4, sessions.size)
        assertEquals(LocalDate.of(2026, 9, 14), sessions[0].effectiveDate)
        assertEquals(LocalDate.of(2026, 9, 16), sessions[1].effectiveDate)
        assertEquals(LocalDate.of(2026, 9, 21), sessions[2].effectiveDate)
        assertEquals(LocalDate.of(2026, 9, 23), sessions[3].effectiveDate)
        assertTrue(sessions.all { it.status == AttendanceStatus.ATTENDED })
    }

    @Test
    fun appliesOneOffOverrideWithoutAffectingOtherWeeks() {
        val keyWeek1 = SessionEngine.slotSessionKey("s1", LocalDate.of(2026, 9, 14))
        val data = AppData(
            semester = Semester("2026-09-14", "2026-09-27"),
            slots = listOf(
                WeeklySlot("s1", "OS", SessionType.TD, dayOfWeek = 1, startMinutes = 510, endMinutes = 600, room = "B1")
            ),
            records = mapOf(keyWeek1 to AttendanceStatus.ABSENT),
            overrides = mapOf(
                keyWeek1 to SessionOverride(
                    newDateIso = "2026-09-15",
                    newStartMinutes = 840,
                    newEndMinutes = 930,
                    newType = SessionType.TP,
                    newRoom = "Lab 3"
                )
            )
        )

        val sessions = SessionEngine.generateSessions(data)
        assertEquals(2, sessions.size)

        val moved = sessions[0]
        assertTrue(moved.isRescheduled)
        assertEquals(LocalDate.of(2026, 9, 15), moved.effectiveDate)
        assertEquals(SessionType.TP, moved.type)
        assertEquals("Lab 3", moved.room)
        assertEquals(AttendanceStatus.ABSENT, moved.status)

        val untouched = sessions[1]
        assertFalse(untouched.isRescheduled)
        assertEquals(LocalDate.of(2026, 9, 21), untouched.effectiveDate)
        assertEquals(SessionType.TD, untouched.type)
        assertEquals("B1", untouched.room)
        assertEquals(AttendanceStatus.ATTENDED, untouched.status)
    }

    @Test
    fun includesExtraSessionsAndComputesStatsExcludingFutureTeacherAbsentAndCancelled() {
        val s1Key1 = SessionEngine.slotSessionKey("s1", LocalDate.of(2026, 9, 14)) // ABSENT
        val s1Key2 = SessionEngine.slotSessionKey("s1", LocalDate.of(2026, 9, 21)) // TEACHER_ABSENT
        val s2Key1 = SessionEngine.slotSessionKey("s2", LocalDate.of(2026, 9, 16)) // JUSTIFIED
        val s2Key2 = SessionEngine.slotSessionKey("s2", LocalDate.of(2026, 9, 23)) // CANCELLED
        val extraKey = SessionEngine.extraSessionKey("e1") // ATTENDED (default)

        val data = AppData(
            semester = Semester("2026-09-14", "2026-10-04"),
            slots = listOf(
                WeeklySlot("s1", "Networks", SessionType.TD, dayOfWeek = 1, startMinutes = 510, endMinutes = 600),
                WeeklySlot("s2", "Networks", SessionType.TP, dayOfWeek = 3, startMinutes = 600, endMinutes = 720)
            ),
            records = mapOf(
                s1Key1 to AttendanceStatus.ABSENT,
                s1Key2 to AttendanceStatus.TEACHER_ABSENT,
                s2Key1 to AttendanceStatus.JUSTIFIED,
                s2Key2 to AttendanceStatus.CANCELLED
            ),
            extraSessions = listOf(
                ExtraSession("e1", "Networks", SessionType.TD, "2026-09-18", 900, 990, "C2")
            )
        )

        val sessions = SessionEngine.generateSessions(data)
        // Evaluate as of 2026-09-25: week 3 (Sep 28 & Sep 30) is in the future and must not be counted.
        val stats = SessionEngine.computeStats(sessions, today = LocalDate.of(2026, 9, 25))

        assertEquals(1, stats.modules.size)
        val net = stats.modules.first()
        assertEquals("Networks", net.module)

        // TD past sessions: Sep 14 (ABSENT), Sep 18 extra (ATTENDED), Sep 21 (TEACHER_ABSENT)
        assertEquals(1, net.td.attended)
        assertEquals(1, net.td.absent)
        assertEquals(0, net.td.justified)
        assertEquals(1, net.td.teacherAbsent)
        assertEquals(2, net.td.heldTotal) // excludes teacherAbsent

        // TP past sessions: Sep 16 (JUSTIFIED), Sep 23 (CANCELLED)
        assertEquals(0, net.tp.attended)
        assertEquals(0, net.tp.absent)
        assertEquals(1, net.tp.justified)
        assertEquals(1, net.tp.cancelled)
        assertEquals(1, net.tp.heldTotal) // excludes cancelled

        assertEquals(1, stats.totalMissedTd)
        assertEquals(1, stats.totalMissedTp)
        assertEquals(1, stats.totalUnjustified)
        assertEquals(1, stats.totalJustified)
        assertEquals(1, stats.totalTeacherAbsent)
        assertEquals(1, stats.totalCancelled)
        assertEquals(AttendanceStatus.ATTENDED, sessions.first { it.key == extraKey }.status)
    }
}
