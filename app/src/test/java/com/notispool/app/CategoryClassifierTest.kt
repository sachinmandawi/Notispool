package com.notispool.app

import com.notispool.app.domain.CategoryClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryClassifierTest {

    @Test
    fun classifiesCategoriesCorrectly() {
        assertEquals(CategoryClassifier.FINANCE, CategoryClassifier.classify("com.hdfc", "₹240 debited via UPI", false))
        assertEquals(CategoryClassifier.CHAT, CategoryClassifier.classify("com.whatsapp", "Hello bhai", true))
        assertEquals(CategoryClassifier.PROMO, CategoryClassifier.classify("in.swiggy.android", "50% off with code SAVE50", false))
        assertEquals(CategoryClassifier.SOCIAL, CategoryClassifier.classify("com.instagram.android", "Rohan liked your reel", false))
        assertEquals(CategoryClassifier.SYSTEM, CategoryClassifier.classify("com.android.phone", "Missed call", false))
    }

    @Test
    fun matchesWatchKeywordsCaseInsensitively() {
        val kws = listOf("interview", "refund", "parcel")
        assertEquals("refund", CategoryClassifier.matchKeyword("Amazon", "Your REFUND is processed", kws))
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
