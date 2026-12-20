package com.notispool.app

import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.domain.VaultBackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultBackupCodecTest {

    @Test
    fun roundTripsJsonExportAndImportWithFlagsAndDuplicates() {
        val sample = listOf(
            NotificationEntity(
                id = 1L,
                packageName = "com.whatsapp",
                appLabel = "WhatsApp",
                threadKey = "com.whatsapp|Shalini",
                title = "Shalini",
                text = "Ok",
                postedAt = 1_766_100_001_000L,
                dedupHash = "ignored1",
                isChat = true,
                isDeleted = true,
                isStarred = true,
                isRead = false,
                isDigestMuted = true,
                isMatched = true,
                category = "chat"
            ),
            NotificationEntity(
                id = 2L,
                packageName = "com.whatsapp",
                appLabel = "WhatsApp",
                threadKey = "com.whatsapp|Shalini",
                title = "Shalini",
                text = "Ok",
                postedAt = 1_766_100_002_000L,
                dedupHash = "ignored2",
                isChat = true,
                isRead = false,
                category = "bogus_category"
            )
        )

        val json = VaultBackupCodec.encodeJson(sample)
        val restored = VaultBackupCodec.decodeBackup(json, setOf("com.whatsapp")) { "WhatsApp" }

        assertEquals(2, restored.size)
        val first = restored[0]
        assertTrue(first.isChat)
        assertTrue(first.isDeleted)
        assertTrue(first.isStarred)
        assertFalse(first.isRead)
        assertTrue(first.isDigestMuted)
        assertTrue(first.isMatched)
        assertEquals("chat", first.category)
        assertEquals("chat", restored[1].category)
        assertNotEquals(first.dedupHash, restored[1].dedupHash)
    }

    @Test
    fun ignoresExplicitJsonNullFields() {
        val json = """
            {
              "app": "Notispool",
              "items": [
                {
                  "packageName": null,
                  "title": "Valid",
                  "text": "Should skip"
                },
                {
                  "packageName": "org.telegram.messenger",
                  "appLabel": null,
                  "threadKey": null,
                  "title": "Dev Group",
                  "text": "Build green",
                  "postedAt": 1766000000000,
                  "category": null
                }
              ]
            }
        """.trimIndent()

        val restored = VaultBackupCodec.decodeBackup(json, setOf("org.telegram.messenger")) { "Telegram" }
        assertEquals(1, restored.size)
        assertEquals("Telegram", restored.first().appLabel)
        assertEquals("org.telegram.messenger|Dev Group", restored.first().threadKey)
        assertEquals("chat", restored.first().category)
        assertTrue(restored.first().isRead)
    }

    @Test
    fun decodesReadableTxtExportAndSanitizesCrLf() {
        val txt = VaultBackupCodec.encodeTxt(
            listOf(
                NotificationEntity(
                    packageName = "com.whatsapp",
                    appLabel = "WhatsApp",
                    threadKey = "com.whatsapp|Rohan",
                    title = "Rohan\r\nBoss",
                    text = "Meet at 5\r\nBring docs",
                    postedAt = 1_766_100_000_000L,
                    dedupHash = "h",
                    isChat = true,
                    isDeleted = true,
                    isDigestMuted = true,
                    isStarred = true,
                    category = "chat"
                )
            )
        )
        val restored = VaultBackupCodec.decodeBackup(txt, emptySet()) { it }
        assertEquals(1, restored.size)
        assertEquals("Rohan  Boss", restored.first().title)
        assertEquals("Meet at 5  Bring docs", restored.first().text)
        assertTrue(restored.first().isDeleted)
        assertTrue(restored.first().isDigestMuted)
        assertTrue(restored.first().isStarred)
    }
}
