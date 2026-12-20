package com.notispool.app

import com.notispool.app.domain.TrashPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class TrashPolicyTest {

    @Test
    fun calculatesExpiryCutoffSevenDaysEarlier() {
        val now = 1_700_000_000_000L
        assertEquals(now - 7L * 24L * 60L * 60L * 1_000L, TrashPolicy.expiryCutoffMs(now))
    }

    @Test
    fun formatsRemainingDaysAndHoursAcrossBoundaries() {
        val now = 1_700_000_000_000L
        val hour = TrashPolicy.HOUR_MS
        val day = TrashPolicy.DAY_MS

        assertEquals(7, TrashPolicy.remainingDays(now, now))
        assertEquals("7d left", TrashPolicy.expiryLabel(now, now))

        assertEquals(7, TrashPolicy.remainingDays(now - (2L * hour), now))
        assertEquals("7d left", TrashPolicy.expiryLabel(now - (2L * hour), now))

        assertEquals(1, TrashPolicy.remainingDays(now - (6L * day), now))
        assertEquals("1d left", TrashPolicy.expiryLabel(now - (6L * day), now))

        assertEquals("23h left", TrashPolicy.expiryLabel(now - (6L * day + 60_000L), now))
        assertEquals("< 1h left", TrashPolicy.expiryLabel(now - (6L * day + 23L * hour + 30L * 60_000L), now))

        assertEquals(0, TrashPolicy.remainingDays(now - (10L * day), now))
        assertEquals("< 1h left", TrashPolicy.expiryLabel(now - (10L * day), now))
    }
}
