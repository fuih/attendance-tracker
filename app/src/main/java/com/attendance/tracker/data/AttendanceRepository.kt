package com.attendance.tracker.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AttendanceRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(): AppData {
        val raw = prefs.getString(KEY_DATA, null) ?: return AppData()
        return runCatching { json.decodeFromString<AppData>(raw) }.getOrDefault(AppData())
    }

    fun save(data: AppData) {
        val encoded = json.encodeToString(data)
        prefs.edit().putString(KEY_DATA, encoded).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_DATA).apply()
    }

    companion object {
        private const val PREFS_NAME = "attendance_tracker_prefs"
        private const val KEY_DATA = "app_data_v1"
    }
}
