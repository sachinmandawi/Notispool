package com.notispool.app

import com.notispool.app.domain.CategoryClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryClassifierTest {

    @Test
    fun classifiesCategoriesCorrectly() {
        assertEquals(CategoryClassifier.FINANCE, CategoryClassifier.classify("com.hdfc", "₹240 debited via UPI", false))
        assertEquals(CategoryClassifier.FINANCE, CategoryClassifier.classify("com.sbi", "Rs 499 paid to JioFiber", false))
        assertEquals(CategoryClassifier.CHAT, CategoryClassifier.classify("com.whatsapp", "Hello bhai", true))
        assertEquals(CategoryClassifier.PROMO, CategoryClassifier.classify("in.swiggy.android", "50% off with code SAVE50", false))
        assertEquals(CategoryClassifier.SOCIAL, CategoryClassifier.classify("com.instagram.android", "Rohan liked your reel", false))
        assertEquals(CategoryClassifier.SYSTEM, CategoryClassifier.classify("com.android.phone", "Missed call", false))
    }

    @Test
    fun avoidsSubstringFalsePositivesInChatAndSystemMessages() {
        assertEquals(CategoryClassifier.CHAT, CategoryClassifier.classify("com.whatsapp", "Just a reminder for our meeting", true))
        assertEquals(CategoryClassifier.CHAT, CategoryClassifier.classify("com.whatsapp", "Cheers mate, see you in 2 hours", true))
        assertEquals(CategoryClassifier.CHAT, CategoryClassifier.classify("com.whatsapp", "That was an ideal freelance history story", true))
        assertEquals(CategoryClassifier.SYSTEM, CategoryClassifier.classify("com.app.news", "Stupid error fixed", false))
    }

    @Test
    fun matchesWatchKeywordsWithWordBoundaries() {
        val kws = listOf("interview", "refund", "parcel", "ad")
        assertEquals("refund", CategoryClassifier.matchKeyword("Amazon", "Your REFUND is processed", kws))
        assertNull(CategoryClassifier.matchKeyword("Rohan", "Bad idea, road ahead", kws))
        assertNull(CategoryClassifier.matchKeyword("Rohan", "Kal milte hain", kws))
    }

    @Test
    fun matchesIgnoredWordsAcrossTitleBodyAndLineBreaks() {
        val ignored = listOf("good morning", "sale", "promo")
        assertEquals("good morning", CategoryClassifier.matchIgnoredWord("Rohan", "☀️Good\n  morning everyone!", ignored))
        assertEquals("sale", CategoryClassifier.matchIgnoredWord("Flipkart", "Big Billion SALE starts now", ignored))
        assertEquals("promo", CategoryClassifier.matchIgnoredWord("Promo Deals", "Flat 50% off today", ignored))
        assertNull(CategoryClassifier.matchIgnoredWord("Bank Alert", "OTP 481920 for login", ignored))
    }

    @Test
    fun parsesCommaAndNewlineSeparatedTermsSafely() {
        assertEquals(
            listOf("good morning", "sale", "promo"),
            CategoryClassifier.parseTerms("  Good   Morning , sale,\npromo, a, , SALE ")
        )
    }
}
