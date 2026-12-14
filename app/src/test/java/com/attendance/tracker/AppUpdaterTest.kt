package com.attendance.tracker

import com.attendance.tracker.data.AppUpdater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(AppUpdater.isNewerVersion("v1.2.0", "1.1.0"))
        assertTrue(AppUpdater.isNewerVersion("v2.0.0", "1.9.9"))
        assertTrue(AppUpdater.isNewerVersion("1.1.1", "1.1.0"))
        assertTrue(AppUpdater.isNewerVersion("v1.2", "1.1.9"))

        assertFalse(AppUpdater.isNewerVersion("v1.2.0", "1.2.0"))
        assertFalse(AppUpdater.isNewerVersion("1.2.0", "v1.2.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.1.0", "1.2.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.0.9", "1.1.0"))
    }
}
