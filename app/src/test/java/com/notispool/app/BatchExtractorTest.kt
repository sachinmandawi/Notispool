package com.notispool.app

import com.notispool.app.domain.BatchExtractor
import com.notispool.app.domain.DedupHasher
import com.notispool.app.domain.RawMessagingItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BatchExtractorTest {

    @Test
    fun extractsAllMessagesInBatchIncludingGroupSenders() {
        val batch = BatchExtractor.extractFromMessagingItems(
            conversationTitle = "Weekend Plan",
            baseTitle = "Weekend Plan",
            fallbackPostTimeMs = 1_766_100_000_000L,
            items = listOf(
                RawMessagingItem("Rahul", "Kahan ho?", 1_766_100_001_000L),
                RawMessagingItem("Amit", "Gate par hoon", 1_766_100_002_000L),
                RawMessagingItem("Rahul", "Aaya 2 min", 1_766_100_003_000L)
            )
        )

        assertEquals(3, batch.size)
        assertEquals("Rahul: Kahan ho?", batch[0].text)
        assertEquals("Amit: Gate par hoon", batch[1].text)
        assertEquals("Rahul: Aaya 2 min", batch[2].text)
        assertEquals("Weekend Plan", batch[0].title)
        assertEquals(1_766_100_002_000L, batch[1].postedAt)
    }

    @Test
    fun keepsSelfRepliesInsideOriginalDirectChatThread() {
        val batch = BatchExtractor.extractFromMessagingItems(
            conversationTitle = null,
            baseTitle = "Priya",
            fallbackPostTimeMs = 1_766_100_000_000L,
            items = listOf(
                RawMessagingItem("Priya", "Hi", 1_766_100_001_000L),
                RawMessagingItem("You", "Coming in 5 min", 1_766_100_002_000L)
            )
        )

        assertEquals(2, batch.size)
        assertEquals("Priya", batch[0].title)
        assertEquals("Priya", batch[1].title)
    }

    @Test
    fun disambiguatesIdenticalMessagesWithinSameBucket() {
        val batch = BatchExtractor.extractFromMessagingItems(
            conversationTitle = null,
            baseTitle = "Shalini",
            fallbackPostTimeMs = 1_766_100_000_000L,
            items = listOf(
                RawMessagingItem("Shalini", "Ok", 1_766_100_001_000L),
                RawMessagingItem("Shalini", "Ok", 1_766_100_002_000L)
            )
        )

        assertEquals(2, batch.size)
        assertEquals(0, batch[0].occurrenceIndex)
        assertEquals(1, batch[1].occurrenceIndex)

        val h1 = DedupHasher.hash("com.whatsapp|Shalini", batch[0].text, batch[0].postedAt, batch[0].occurrenceIndex)
        val h2 = DedupHasher.hash("com.whatsapp|Shalini", batch[1].text, batch[1].postedAt, batch[1].occurrenceIndex)
        assertNotEquals(h1, h2)
    }
}
