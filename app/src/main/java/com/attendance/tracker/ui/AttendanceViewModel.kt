package com.attendance.tracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.attendance.tracker.data.AppData
import com.attendance.tracker.data.AttendanceRepository
import com.attendance.tracker.data.AttendanceStatus
import com.attendance.tracker.data.ExtraSession
import com.attendance.tracker.data.ImportedTimetable
import com.attendance.tracker.data.Semester
import com.attendance.tracker.data.SessionInstance
import com.attendance.tracker.data.SessionOverride
import com.attendance.tracker.data.SessionType
import com.attendance.tracker.data.StatsSummary
import com.attendance.tracker.data.WeeklySlot
import com.attendance.tracker.domain.SessionEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

data class UiState(
    val data: AppData = AppData(),
    val sessions: List<SessionInstance> = emptyList(),
    val stats: StatsSummary = SessionEngine.computeStats(emptyList()),
    val existingModules: List<String> = emptyList()
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AttendanceRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(buildUiState(repository.load()))
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private fun buildUiState(data: AppData): UiState {
        val sessions = SessionEngine.generateSessions(data)
        val stats = SessionEngine.computeStats(sessions, LocalDate.now())
        val modules = (data.slots.map { it.module.trim() } + data.extraSessions.map { it.module.trim() })
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
        return UiState(
            data = data,
            sessions = sessions,
            stats = stats,
            existingModules = modules
        )
    }

    private fun update(transform: (AppData) -> AppData) {
        val next = transform(_uiState.value.data)
        repository.save(next)
        _uiState.value = buildUiState(next)
    }

    fun setSemester(start: LocalDate, end: LocalDate) {
        val fmt = DateTimeFormatter.ISO_LOCAL_DATE
        val (s, e) = if (end.isBefore(start)) end to start else start to end
        update { it.copy(semester = Semester(s.format(fmt), e.format(fmt))) }
    }

    fun upsertSlot(
        id: String?,
        module: String,
        type: SessionType,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        room: String
    ) {
        val cleanModule = module.trim()
        if (cleanModule.isEmpty()) return
        val slot = WeeklySlot(
            id = id ?: UUID.randomUUID().toString(),
            module = cleanModule,
            type = type,
            dayOfWeek = dayOfWeek,
            startMinutes = startMinutes,
            endMinutes = endMinutes,
            room = room.trim()
        )
        update { current ->
            val updatedSlots = if (id == null) {
                current.slots + slot
            } else {
                current.slots.map { if (it.id == id) slot else it }
            }
            current.copy(slots = updatedSlots)
        }
    }

    fun deleteSlot(slotId: String) {
        update { current ->
            val prefix = "$slotId|"
            current.copy(
                slots = current.slots.filterNot { it.id == slotId },
                records = current.records.filterKeys { !it.startsWith(prefix) },
                overrides = current.overrides.filterKeys { !it.startsWith(prefix) }
            )
        }
    }

    fun setStatus(sessionKey: String, status: AttendanceStatus) {
        update { current ->
            val nextRecords = current.records.toMutableMap()
            if (status == AttendanceStatus.ATTENDED) {
                nextRecords.remove(sessionKey)
            } else {
                nextRecords[sessionKey] = status
            }
            current.copy(records = nextRecords)
        }
    }

    fun setOverride(sessionKey: String, override: SessionOverride) {
        update { current ->
            val nextOverrides = current.overrides.toMutableMap()
            nextOverrides[sessionKey] = override
            current.copy(overrides = nextOverrides)
        }
    }

    fun clearOverride(sessionKey: String) {
        update { current ->
            val nextOverrides = current.overrides.toMutableMap()
            nextOverrides.remove(sessionKey)
            current.copy(overrides = nextOverrides)
        }
    }

    fun upsertExtraSession(
        id: String?,
        module: String,
        type: SessionType,
        date: LocalDate,
        startMinutes: Int,
        endMinutes: Int,
        room: String
    ) {
        val cleanModule = module.trim()
        if (cleanModule.isEmpty()) return
        val extra = ExtraSession(
            id = id ?: UUID.randomUUID().toString(),
            module = cleanModule,
            type = type,
            dateIso = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
            startMinutes = startMinutes,
            endMinutes = endMinutes,
            room = room.trim()
        )
        update { current ->
            val updated = if (id == null) {
                current.extraSessions + extra
            } else {
                current.extraSessions.map { if (it.id == id) extra else it }
            }
            current.copy(extraSessions = updated)
        }
    }

    fun deleteExtraSession(extraId: String) {
        val key = SessionEngine.extraSessionKey(extraId)
        update { current ->
            current.copy(
                extraSessions = current.extraSessions.filterNot { it.id == extraId },
                records = current.records - key
            )
        }
    }

    fun importTimetable(imported: ImportedTimetable, replaceExisting: Boolean) {
        update { current ->
            val nextSemester = imported.semester ?: current.semester
            val nextSlots = if (replaceExisting) {
                imported.slots
            } else {
                current.slots + imported.slots
            }
            current.copy(
                semester = nextSemester,
                slots = nextSlots
            )
        }
    }

    fun resetAll() {
        repository.clear()
        _uiState.value = buildUiState(AppData())
    }
}
