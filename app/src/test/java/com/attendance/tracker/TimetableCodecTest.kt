package com.attendance.tracker

import com.attendance.tracker.data.Semester
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.TimetableCodec
import com.attendance.tracker.data.WeeklySlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableCodecTest {

    @Test
    fun parsesAiWrappedMarkdownJsonWithEnglishFrenchDaysAndSkipsLectures() {
        val aiReply = """
            Here is your timetable JSON:
            ```json
            {
              "semester": {
                "start": "2026-09-15",
                "end": "2027-01-20"
              },
              "sessions": [
                {
                  "module": "Networks",
                  "type": "TD",
                  "day": "Sunday",
                  "start": "08:30",
                  "end": "10:00",
                  "room": "B12"
                },
                {
                  "module": "OS",
                  "type": "TP",
                  "day": "Mardi",
                  "start": "11h00",
                  "room": "Lab 2"
                },
                {
                  "module": "Algebra",
                  "type": "Cours",
                  "day": "Monday",
                  "start": "09:00",
                  "end": "10:30"
                }
              ]
            }
            ```
        """.trimIndent()

        val result = TimetableCodec.parseImportJson(aiReply)
        assertTrue(result.isSuccess)

        val imported = result.getOrThrow()
        assertEquals(Semester("2026-09-15", "2027-01-20"), imported.semester)
        assertEquals(2, imported.slots.size)
        assertEquals(1, imported.skippedCount)

        val first = imported.slots[0]
        assertEquals("Networks", first.module)
        assertEquals(SessionType.TD, first.type)
        assertEquals(7, first.dayOfWeek)
        assertEquals(8 * 60 + 30, first.startMinutes)
        assertEquals(10 * 60, first.endMinutes)
        assertEquals("B12", first.room)

        val second = imported.slots[1]
        assertEquals("OS", second.module)
        assertEquals(SessionType.TP, second.type)
        assertEquals(2, second.dayOfWeek) // Mardi = Tuesday = 2
        assertEquals(11 * 60, second.startMinutes)
        assertEquals(12 * 60 + 30, second.endMinutes) // defaulted to +90 min
    }

    @Test
    fun roundTripsExportAndImportCleanly() {
        val semester = Semester("2026-09-14", "2027-01-15")
        val slots = listOf(
            WeeklySlot("1", "Security", SessionType.TD, 7, 9 * 60 + 30, 11 * 60, "C4"),
            WeeklySlot("2", "Security", SessionType.TP, 3, 14 * 60, 15 * 60 + 30, "Lab 1")
        )

        val exported = TimetableCodec.exportToJson(semester, slots)
        val reimported = TimetableCodec.parseImportJson(exported).getOrThrow()

        assertNotNull(reimported.semester)
        assertEquals(semester, reimported.semester)
        assertEquals(2, reimported.slots.size)
        assertEquals("Security", reimported.slots[0].module)
        assertEquals(7, reimported.slots[0].dayOfWeek)
        assertEquals(3, reimported.slots[1].dayOfWeek)
    }
}
