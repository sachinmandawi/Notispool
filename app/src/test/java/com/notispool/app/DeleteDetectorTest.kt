package com.notispool.app

import com.notispool.app.domain.DeleteDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteDetectorTest {

    @Test
    fun detectsStandardDeletedMarkers() {
        assertTrue(DeleteDetector.isDeletedMarker("This message was deleted"))
        assertTrue(DeleteDetector.isDeletedMarker("You deleted this message."))
        assertTrue(DeleteDetector.isDeletedMarker("Rohan unsent a message"))
        assertTrue(DeleteDetector.isDeletedMarker("Rohan: This message was deleted"))
        assertTrue(DeleteDetector.isDeletedMarker("🚫 This message was deleted"))
        assertTrue(DeleteDetector.isDeletedMarker("Message deleted"))
        assertTrue(DeleteDetector.isDeletedMarker("यह संदेश मिटाया गया"))
    }

    @Test
    fun ignoresNormalMessagesAndQuotedSentences() {
        assertFalse(DeleteDetector.isDeletedMarker("Kal milte hain 6 baje"))
        assertFalse(DeleteDetector.isDeletedMarker("Order delivered at front gate"))
        assertFalse(DeleteDetector.isDeletedMarker("I accidentally deleted a message"))
        assertFalse(DeleteDetector.isDeletedMarker("Why did it say message deleted?"))
        assertFalse(DeleteDetector.isDeletedMarker(""))
    }

    @Test
    fun detectsAndroidSensitiveRedaction() {
        assertTrue(DeleteDetector.isRedactedSensitive("Sensitive notification content hidden"))
        assertTrue(DeleteDetector.isRedactedSensitive("Contents hidden"))
        assertFalse(DeleteDetector.isRedactedSensitive("Hey, check this out"))
        assertFalse(DeleteDetector.isRedactedSensitive("The article has content hidden behind paywall"))
    }
}
