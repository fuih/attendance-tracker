package com.attendance.tracker

import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.WeeklySlot
import com.attendance.tracker.ui.components.CalendarGridMath
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarGridMathTest {

    @Test
    fun snapsTapOffsetToThirtyMinuteMarksAndClampsWithinBounds() {
        val hourHeightPx = 120f // 2px per minute
        // 0px -> 08:00 (480)
        assertEquals(8 * 60, CalendarGridMath.snapTapYToMinutes(0f, hourHeightPx, 8, 18))
        // 59px (~29.5 min) -> snaps down to 08:00 (480)
        assertEquals(8 * 60, CalendarGridMath.snapTapYToMinutes(59f, hourHeightPx, 8, 18))
        // 65px (~32.5 min) -> 08:30 (510)
        assertEquals(8 * 60 + 30, CalendarGridMath.snapTapYToMinutes(65f, hourHeightPx, 8, 18))
        // 180px (90 min) -> 09:30 (570)
        assertEquals(9 * 60 + 30, CalendarGridMath.snapTapYToMinutes(180f, hourHeightPx, 8, 18))
        // Beyond bottom -> clamps to 17:30 (1050)
        assertEquals(17 * 60 + 30, CalendarGridMath.snapTapYToMinutes(5000f, hourHeightPx, 8, 18))
        // Negative tap -> clamps to 08:00 (480)
        assertEquals(8 * 60, CalendarGridMath.snapTapYToMinutes(-50f, hourHeightPx, 8, 18))
    }

    @Test
    fun computesDynamicHourRangeWhenSlotsFallOutsideDefault() {
        assertEquals(8..18, CalendarGridMath.computeHourRange(emptyList()))

        val slots = listOf(
            WeeklySlot("1", "Math", SessionType.TD, 7, 7 * 60 + 30, 9 * 60),
            WeeklySlot("2", "Networks", SessionType.TP, 1, 18 * 60, 19 * 60 + 30)
        )
        assertEquals(7..20, CalendarGridMath.computeHourRange(slots))
    }

    @Test
    fun layoutsOverlappingSlotsSideBySideAndNonOverlappingFullWidth() {
        val a = WeeklySlot("a", "OS", SessionType.TD, 1, 8 * 60, 9 * 60 + 30)
        val b = WeeklySlot("b", "Networks", SessionType.TP, 1, 9 * 60, 10 * 60 + 30)
        val c = WeeklySlot("c", "DB", SessionType.TD, 1, 13 * 60, 14 * 60 + 30)

        val positioned = CalendarGridMath.layoutOverlappingSlots(listOf(a, b, c))
            .associateBy { it.slot.id }

        assertEquals(2, positioned["a"]!!.totalColumns)
        assertEquals(0, positioned["a"]!!.columnIndex)
        assertEquals(2, positioned["b"]!!.totalColumns)
        assertEquals(1, positioned["b"]!!.columnIndex)

        // Separate cluster later in the day gets full width
        assertEquals(1, positioned["c"]!!.totalColumns)
        assertEquals(0, positioned["c"]!!.columnIndex)
    }
}
