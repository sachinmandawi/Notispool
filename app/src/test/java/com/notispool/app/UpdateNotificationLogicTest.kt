package com.notispool.app

import com.notispool.app.util.UpdateNotifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateNotificationLogicTest {

    @Test
    fun intervalIsTwelveHours() {
        assertEquals(12L * 60L * 60L * 1000L, UpdateNotifier.UPDATE_CHECK_INTERVAL_MS)
    }

    @Test
    fun shouldCheckForUpdateRespectsEnabledAndTwelveHourWindow() {
        val interval = UpdateNotifier.UPDATE_CHECK_INTERVAL_MS
        val base = 1_700_000_000_000L

        assertFalse(UpdateNotifier.shouldCheckForUpdate(nowMs = base, lastCheckMs = 0L, enabled = false))
        assertFalse(UpdateNotifier.shouldCheckForUpdate(nowMs = base + interval * 2, lastCheckMs = base, enabled = false))

        assertTrue(UpdateNotifier.shouldCheckForUpdate(nowMs = base, lastCheckMs = 0L, enabled = true))
        assertFalse(UpdateNotifier.shouldCheckForUpdate(nowMs = base + interval - 1L, lastCheckMs = base, enabled = true))
        assertTrue(UpdateNotifier.shouldCheckForUpdate(nowMs = base + interval, lastCheckMs = base, enabled = true))
        assertTrue(UpdateNotifier.shouldCheckForUpdate(nowMs = base + interval + 5_000L, lastCheckMs = base, enabled = true))
        assertTrue(UpdateNotifier.shouldCheckForUpdate(nowMs = base - 10_000L, lastCheckMs = base, enabled = true))
    }

    @Test
    fun shouldNotifyForVersionChecksNewerAndDeduplicatesTag() {
        assertFalse(
            UpdateNotifier.shouldNotifyForVersion(
                latestTag = "v2.13.0",
                currentVersion = "2.12.10",
                lastNotifiedTag = null,
                enabled = false
            )
        )
        assertFalse(
            UpdateNotifier.shouldNotifyForVersion(
                latestTag = "",
                currentVersion = "2.12.10",
                lastNotifiedTag = null,
                enabled = true
            )
        )
        assertFalse(
            UpdateNotifier.shouldNotifyForVersion(
                latestTag = "v2.12.10",
                currentVersion = "2.12.10",
                lastNotifiedTag = null,
                enabled = true
            )
        )
        assertFalse(
            UpdateNotifier.shouldNotifyForVersion(
                latestTag = "v2.12.9",
                currentVersion = "2.12.10",
                lastNotifiedTag = null,
                enabled = true
            )
        )
        assertTrue(
            UpdateNotifier.shouldNotifyForVersion(
                latestTag = "v2.13.0",
                currentVersion = "2.12.10",
                lastNotifiedTag = null,
                enabled = true
            )
        )
        assertTrue(
            UpdateNotifier.shouldNotifyForVersion(
                latestTag = "v2.13.1",
                currentVersion = "2.12.10",
                lastNotifiedTag = "v2.13.0",
                enabled = true
            )
        )
        assertFalse(
            UpdateNotifier.shouldNotifyForVersion(
                latestTag = "v2.13.0",
                currentVersion = "2.12.10",
                lastNotifiedTag = "v2.13.0",
                enabled = true
            )
        )
        assertFalse(
            UpdateNotifier.shouldNotifyForVersion(
                latestTag = "v2.13.0",
                currentVersion = "2.12.10",
                lastNotifiedTag = "2.13.0",
                enabled = true
            )
        )
    }

    @Test
    fun formatVersionTagNormalizesPrefixAndBlankInput() {
        assertEquals("v2.13.1", UpdateNotifier.formatVersionTag("2.13.1"))
        assertEquals("v2.13.1", UpdateNotifier.formatVersionTag("v2.13.1"))
        assertEquals("v2.13.1", UpdateNotifier.formatVersionTag(" V2.13.1 "))
        assertEquals("v0.0.0", UpdateNotifier.formatVersionTag("   "))
    }
}
