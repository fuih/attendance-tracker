package com.attendance.tracker.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.util.UUID

@Serializable
private data class ExportSemesterDto(
    val start: String,
    val end: String
)

@Serializable
private data class ExportSessionDto(
    val module: String,
    val type: String,
    val day: String,
    val start: String,
    val end: String,
    val room: String = ""
)

@Serializable
private data class ExportTimetableDto(
    val semester: ExportSemesterDto? = null,
    val sessions: List<ExportSessionDto>
)

data class ImportedTimetable(
    val semester: Semester?,
    val slots: List<WeeklySlot>,
    val skippedCount: Int = 0
)

object TimetableCodec {

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = false
        ignoreUnknownKeys = true
    }

    /**
     * A ready-to-paste prompt the user can send to any AI (ChatGPT, Gemini, Claude)
     * along with a photo or text of their university timetable.
     */
    val AI_PROMPT_TEMPLATE: String = """
Convert my university timetable (attached image or text) into ONLY a valid JSON object for my TD/TP attendance tracker app.
Rules:
- Include ONLY TD and TP sessions (ignore lectures / Cours / CM).
- Return ONLY raw JSON (no explanation, no extra text).
- "day" must be one of: Sunday, Monday, Tuesday, Wednesday, Thursday, Friday, Saturday.
- "start" and "end" must be 24-hour "HH:MM" (if end time isn't shown, assume 1h 30m after start).
- "type" must be "TD" or "TP".
- "semester" is optional; include "start" and "end" as "YYYY-MM-DD" if known, otherwise omit "semester".

Exact JSON format:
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
      "module": "Networks",
      "type": "TP",
      "day": "Tuesday",
      "start": "11:00",
      "end": "12:30",
      "room": "Lab 2"
    }
  ]
}
    """.trimIndent()

    fun exportToJson(semester: Semester?, slots: List<WeeklySlot>): String {
        val dto = ExportTimetableDto(
            semester = semester?.let { ExportSemesterDto(it.startIso, it.endIso) },
            sessions = slots.map { slot ->
                ExportSessionDto(
                    module = slot.module,
                    type = slot.type.name,
                    day = isoDayToEnglish(slot.dayOfWeek),
                    start = formatMinutes(slot.startMinutes),
                    end = formatMinutes(slot.endMinutes),
                    room = slot.room
                )
            }
        )
        return prettyJson.encodeToString(dto)
    }

    /**
     * Forgiving JSON parser that handles:
     * - Markdown code fences (```json ... ```) or surrounding text from AI replies
     * - Both object format { "semester": ..., "sessions": [...] } and bare array [...]
     * - English/French day names ("Sunday", "Sun", "Dimanche") or ISO numbers (1..7)
     * - Time strings ("08:30", "8:30", "08h30") or integer minutes
     * - Skips non-TD/TP entries (e.g. "Cours") instead of failing the whole import
     */
    fun parseImportJson(rawInput: String): Result<ImportedTimetable> = runCatching {
        val cleaned = extractJsonBlock(rawInput)
        val root = prettyJson.parseToJsonElement(cleaned)

        var semester: Semester? = null
        val sessionsArray: JsonArray = when (root) {
            is JsonArray -> root
            is JsonObject -> {
                root["semester"]?.let { semEl ->
                    if (semEl is JsonObject) {
                        val s = semEl.stringField("start", "startIso", "from")
                        val e = semEl.stringField("end", "endIso", "to")
                        if (parseIsoDateOrNull(s) != null && parseIsoDateOrNull(e) != null) {
                            semester = Semester(s!!, e!!)
                        }
                    }
                }
                (root["sessions"] ?: root["slots"] ?: root["timetable"] ?: root["schedule"])?.jsonArray
                    ?: throw IllegalArgumentException("JSON must contain a \"sessions\" array.")
            }
            else -> throw IllegalArgumentException("Expected a JSON object or array.")
        }

        val parsedSlots = mutableListOf<WeeklySlot>()
        var skipped = 0

        for (item in sessionsArray) {
            val obj = item as? JsonObject ?: run { skipped++; continue }
            val module = obj.stringField("module", "subject", "name", "course")?.trim().orEmpty()
            val typeStr = obj.stringField("type", "kind", "sessionType")?.trim().orEmpty()
            val type = parseSessionType(typeStr)
            val day = parseDayOfWeek(obj["day"] ?: obj["dayOfWeek"] ?: obj["weekday"])
            val startMin = parseTimeMinutes(obj["start"] ?: obj["startTime"] ?: obj["startMinutes"])
            val endMinRaw = parseTimeMinutes(obj["end"] ?: obj["endTime"] ?: obj["endMinutes"])
            val room = obj.stringField("room", "location", "salle")?.trim().orEmpty()

            if (module.isEmpty() || type == null || day == null || startMin == null) {
                skipped++
                continue
            }

            val endMin = if (endMinRaw != null && endMinRaw > startMin) {
                endMinRaw
            } else {
                (startMin + 90).coerceAtMost(23 * 60 + 59)
            }

            parsedSlots.add(
                WeeklySlot(
                    id = UUID.randomUUID().toString(),
                    module = module,
                    type = type,
                    dayOfWeek = day,
                    startMinutes = startMin,
                    endMinutes = endMin,
                    room = room
                )
            )
        }

        if (parsedSlots.isEmpty()) {
            throw IllegalArgumentException(
                "No valid TD/TP sessions found in JSON. Make sure each session has module, type (TD/TP), day, and start time."
            )
        }

        ImportedTimetable(
            semester = semester,
            slots = parsedSlots,
            skippedCount = skipped
        )
    }

    private fun extractJsonBlock(raw: String): String {
        val trimmed = raw.trim()
        // Strip ```json ... ``` fences if present
        val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        val match = fenceRegex.find(trimmed)
        if (match != null) return match.groupValues[1].trim()

        // Otherwise locate outermost { ... } or [ ... ]
        val firstObj = trimmed.indexOf('{')
        val firstArr = trimmed.indexOf('[')
        val startIdx = listOf(firstObj, firstArr).filter { it >= 0 }.minOrNull() ?: return trimmed
        val closeChar = if (trimmed[startIdx] == '{') '}' else ']'
        val endIdx = trimmed.lastIndexOf(closeChar)
        return if (endIdx > startIdx) trimmed.substring(startIdx, endIdx + 1) else trimmed
    }

    private fun JsonObject.stringField(vararg keys: String): String? {
        for (k in keys) {
            val v = (this[k] as? JsonPrimitive)?.contentOrNull
            if (!v.isNullOrBlank()) return v
        }
        return null
    }

    private fun parseSessionType(raw: String): SessionType? = when (raw.trim().uppercase()) {
        "TD" -> SessionType.TD
        "TP", "LAB", "LABO" -> SessionType.TP
        else -> null
    }

    private fun parseDayOfWeek(el: JsonElement?): Int? {
        val prim = el as? JsonPrimitive ?: return null
        if (!prim.isString) {
            prim.intOrNull?.let { n ->
                if (n in 1..7) return n
                if (n == 0) return 7 // Sunday as 0
            }
        }
        val s = prim.contentOrNull?.trim()?.lowercase() ?: return null
        s.toIntOrNull()?.let { n ->
            if (n in 1..7) return n
            if (n == 0) return 7
        }
        return when {
            s.startsWith("mon") || s.startsWith("lun") -> 1
            s.startsWith("tue") || s.startsWith("mar") -> 2
            s.startsWith("wed") || s.startsWith("mer") -> 3
            s.startsWith("thu") || s.startsWith("jeu") -> 4
            s.startsWith("fri") || s.startsWith("ven") -> 5
            s.startsWith("sat") || s.startsWith("sam") -> 6
            s.startsWith("sun") || s.startsWith("dim") -> 7
            else -> null
        }
    }

    private fun parseTimeMinutes(el: JsonElement?): Int? {
        val prim = el as? JsonPrimitive ?: return null
        if (!prim.isString) {
            prim.intOrNull?.let { mins ->
                if (mins in 0..(23 * 60 + 59)) return mins
            }
        }
        val s = prim.contentOrNull?.trim()?.lowercase() ?: return null
        s.toIntOrNull()?.let { mins ->
            if (mins in 0..(23 * 60 + 59)) return mins
        }
        val normalized = s.replace("h", ":").replace(".", ":")
        val parts = normalized.split(":")
        val h = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    private fun isoDayToEnglish(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> "Sunday"
    }
}
