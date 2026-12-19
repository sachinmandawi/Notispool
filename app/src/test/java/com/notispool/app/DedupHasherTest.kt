package com.notispool.app

import com.notispool.app.domain.DedupHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DedupHasherTest {

    @Test
    fun sameBucketProducesSameHash() {
        val h1 = DedupHasher.hash("com.whatsapp|Rohan", "Hello", 1_000_000L)
        val h2 = DedupHasher.hash("com.whatsapp|Rohan", "Hello ", 1_005_000L)
        assertEquals(h1, h2)
    }

    @Test
    fun differentBucketOrTextProducesDifferentHash() {
        val h1 = DedupHasher.hash("com.whatsapp|Rohan", "Hello", 1_000_000L)
        val h2 = DedupHasher.hash("com.whatsapp|Rohan", "Hello", 1_020_000L)
        val h3 = DedupHasher.hash("com.whatsapp|Rohan", "Hello!", 1_000_000L)
        assertNotEquals(h1, h2)
        assertNotEquals(h1, h3)
    }
}
