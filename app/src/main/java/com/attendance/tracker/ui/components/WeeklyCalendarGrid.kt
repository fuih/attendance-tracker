package com.attendance.tracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.WeeklySlot
import com.attendance.tracker.data.formatMinutes
import com.attendance.tracker.ui.theme.StatusColors
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PositionedSlot(
    val slot: WeeklySlot,
    val columnIndex: Int,
    val totalColumns: Int
)

object CalendarGridMath {
    /** Default university week: Sunday (7) through Thursday (4). */
    val SUN_TO_THU: List<Int> = listOf(7, 1, 2, 3, 4)

    /** Full 7-day week starting Sunday. */
    val FULL_WEEK_SUN_START: List<Int> = listOf(7, 1, 2, 3, 4, 5, 6)

    /**
     * Computes the visible hour range [startHour..endHour] (inclusive of the closing boundary).
     * Defaults to 08:00..18:00 and expands if any slot falls earlier or later.
     */
    fun computeHourRange(
        slots: List<WeeklySlot>,
        defaultStartHour: Int = 8,
        defaultEndHour: Int = 18
    ): IntRange {
        if (slots.isEmpty()) return defaultStartHour..defaultEndHour
        val minSlotHour = slots.minOf { it.startMinutes / 60 }
        val maxSlotHour = slots.maxOf { ceil(it.endMinutes / 60.0).toInt() }
        val start = min(defaultStartHour, minSlotHour).coerceIn(0, 22)
        val end = max(defaultEndHour, maxSlotHour).coerceIn(start + 1, 24)
        return start..end
    }

    /**
     * Converts a vertical tap position in pixels into minutes from midnight,
     * snapped to [stepMinutes] (default 30 min) and clamped inside the grid.
     */
    fun snapTapYToMinutes(
        yPx: Float,
        hourHeightPx: Float,
        startHour: Int,
        endHour: Int,
        stepMinutes: Int = 30
    ): Int {
        if (hourHeightPx <= 0f) return startHour * 60
        val rawMinutesFromStart = (yPx / hourHeightPx) * 60f
        val snappedFromStart = floor(rawMinutesFromStart / stepMinutes).toInt() * stepMinutes
        val absoluteMinutes = startHour * 60 + snappedFromStart
        val minAllowed = startHour * 60
        val maxAllowed = (endHour * 60 - stepMinutes).coerceAtLeast(minAllowed)
        return absoluteMinutes.coerceIn(minAllowed, maxAllowed)
    }

    /**
     * Assigns side-by-side columns to overlapping slots within a single day,
     * similar to Google Calendar's week view.
     */
    fun layoutOverlappingSlots(daySlots: List<WeeklySlot>): List<PositionedSlot> {
        if (daySlots.isEmpty()) return emptyList()
        val sorted = daySlots.sortedWith(
            compareBy<WeeklySlot> { it.startMinutes }.thenByDescending { it.endMinutes }
        )

        // Group into connected overlap clusters
        val clusters = mutableListOf<MutableList<WeeklySlot>>()
        var currentCluster = mutableListOf<WeeklySlot>()
        var clusterMaxEnd = -1

        for (slot in sorted) {
            if (currentCluster.isEmpty() || slot.startMinutes < clusterMaxEnd) {
                currentCluster.add(slot)
                clusterMaxEnd = max(clusterMaxEnd, slot.endMinutes)
            } else {
                clusters.add(currentCluster)
                currentCluster = mutableListOf(slot)
                clusterMaxEnd = slot.endMinutes
            }
        }
        if (currentCluster.isNotEmpty()) {
            clusters.add(currentCluster)
        }

        val result = mutableListOf<PositionedSlot>()
        for (cluster in clusters) {
            val columnEndTimes = mutableListOf<Int>()
            val assignedCols = mutableListOf<Pair<WeeklySlot, Int>>()

            for (slot in cluster) {
                var placedCol = -1
                for (colIdx in columnEndTimes.indices) {
                    if (columnEndTimes[colIdx] <= slot.startMinutes) {
                        placedCol = colIdx
                        columnEndTimes[colIdx] = slot.endMinutes
                        break
                    }
                }
                if (placedCol == -1) {
                    placedCol = columnEndTimes.size
                    columnEndTimes.add(slot.endMinutes)
                }
                assignedCols.add(slot to placedCol)
            }

            val totalCols = columnEndTimes.size.coerceAtLeast(1)
            for ((slot, colIdx) in assignedCols) {
                result.add(PositionedSlot(slot = slot, columnIndex = colIdx, totalColumns = totalCols))
            }
        }
        return result
    }
}

@Composable
fun WeeklyCalendarGrid(
    slots: List<WeeklySlot>,
    days: List<Int>,
    onEmptySlotTap: (dayOfWeek: Int, startMinutes: Int) -> Unit,
    onSlotClick: (WeeklySlot) -> Unit,
    modifier: Modifier = Modifier,
    hourHeight: Dp = 64.dp
) {
    val hourRange = remember(slots) { CalendarGridMath.computeHourRange(slots) }
    val startHour = hourRange.first
    val endHour = hourRange.last
    val totalHours = (endHour - startHour).coerceAtLeast(1)
    val totalHeight = hourHeight * totalHours
    val timeGutterWidth = 46.dp

    val todayDow = remember { LocalDate.now().dayOfWeek.value }
    val slotsByDay = remember(slots) {
        slots.groupBy { it.dayOfWeek }.mapValues { (_, list) ->
            CalendarGridMath.layoutOverlappingSlots(list)
        }
    }

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val hourHeightPx = with(density) { hourHeight.toPx() }
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val halfHourLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)

    Column(modifier = modifier.fillMaxSize()) {
        // Sticky Day Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(timeGutterWidth))
            days.forEach { day ->
                val isToday = day == todayDow
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = if (isToday) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = weekdayShortName(day),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (isToday) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Scrollable Time Grid Body
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeight + 16.dp)
                    .padding(top = 8.dp, bottom = 8.dp)
            ) {
                // Left Time Gutter
                Box(
                    modifier = Modifier
                        .width(timeGutterWidth)
                        .height(totalHeight)
                ) {
                    for (h in startHour..endHour) {
                        val yOffset = hourHeight * (h - startHour) - 7.dp
                        Text(
                            text = "%02d:00".format(h),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 6.dp)
                                .offset(y = yOffset.coerceAtLeast(0.dp))
                        )
                    }
                }

                // Day Columns
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(totalHeight)
                ) {
                    days.forEach { day ->
                        val positioned = slotsByDay[day].orEmpty()
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pointerInput(day, startHour, endHour, hourHeightPx) {
                                    detectTapGestures { offset ->
                                        val snapped = CalendarGridMath.snapTapYToMinutes(
                                            yPx = offset.y,
                                            hourHeightPx = hourHeightPx,
                                            startHour = startHour,
                                            endHour = endHour
                                        )
                                        onEmptySlotTap(day, snapped)
                                    }
                                }
                        ) {
                            val colMaxWidth = maxWidth
                            // Grid lines (vertical divider + horizontal hour & half-hour lines)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Left column separator
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(0f, 0f),
                                    end = Offset(0f, size.height),
                                    strokeWidth = 1f
                                )
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                for (i in 0..totalHours) {
                                    val y = i * hourHeightPx
                                    drawLine(
                                        color = gridLineColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 1f
                                    )
                                    if (i < totalHours) {
                                        val halfY = y + hourHeightPx / 2f
                                        drawLine(
                                            color = halfHourLineColor,
                                            start = Offset(0f, halfY),
                                            end = Offset(size.width, halfY),
                                            strokeWidth = 1f,
                                            pathEffect = dashEffect
                                        )
                                    }
                                }
                            }

                            // Session event blocks
                            positioned.forEach { item ->
                                val slot = item.slot
                                val topMinutes = (slot.startMinutes - startHour * 60).coerceAtLeast(0)
                                val durationMinutes = (slot.endMinutes - slot.startMinutes).coerceAtLeast(30)
                                val topDp = hourHeight * (topMinutes / 60f)
                                val heightDp = (hourHeight * (durationMinutes / 60f) - 2.dp).coerceAtLeast(24.dp)
                                val subColWidth = colMaxWidth / item.totalColumns
                                val leftDp = subColWidth * item.columnIndex

                                CalendarSlotBlock(
                                    slot = slot,
                                    onClick = { onSlotClick(slot) },
                                    modifier = Modifier
                                        .offset(x = leftDp + 1.5.dp, y = topDp + 1.dp)
                                        .width((subColWidth - 3.dp).coerceAtLeast(20.dp))
                                        .height(heightDp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarSlotBlock(
    slot: WeeklySlot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (slot.type == SessionType.TD) StatusColors.TdBadge else StatusColors.TpBadge
    val bg = accent.copy(alpha = 0.16f)
    val shape = RoundedCornerShape(7.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(width = 0.75.dp, color = accent.copy(alpha = 0.45f), shape = shape)
            .clickable(onClick = onClick)
    ) {
        // Left Google Calendar-style accent bar
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accent)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 6.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "${slot.type.name} · ${slot.module}",
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val durationMin = slot.endMinutes - slot.startMinutes
            if (durationMin >= 60) {
                Text(
                    text = formatMinutes(slot.startMinutes),
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            if (durationMin >= 85 && slot.room.isNotBlank()) {
                Text(
                    text = slot.room,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
