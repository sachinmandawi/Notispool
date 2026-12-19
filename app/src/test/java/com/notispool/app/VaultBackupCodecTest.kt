package com.notispool.app

import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.domain.VaultBackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultBackupCodecTest {

    @Test
    fun roundTripsJsonExportAndImport() {
        val sample = listOf(
            NotificationEntity(
                id = 1L,
                packageName = "com.whatsapp",
                appLabel = "WhatsApp",
                threadKey = "com.whatsapp|Shalini",
                title = "Shalini",
                text = "Hey there",
                postedAt = 1_766_100_000_000L,
                dedupHash = "ignored",
                isChat = true,
                isDeleted = true,
                isRead = false,
                isMatched = true,
                category = "chat"
            )
        )

        val json = VaultBackupCodec.encodeJson(sample)
        val restored = VaultBackupCodec.decodeBackup(json, setOf("com.whatsapp")) { "WhatsApp" }

        assertEquals(1, restored.size)
        val item = restored.first()
        assertEquals("com.whatsapp", item.packageName)
        assertEquals("WhatsApp", item.appLabel)
        assertEquals("com.whatsapp|Shalini", item.threadKey)
        assertEquals("Shalini", item.title)
        assertEquals("Hey there", item.text)
        assertEquals(1_766_100_000_000L, item.postedAt)
        assertTrue(item.isChat)
        assertTrue(item.isDeleted)
        assertFalse(item.isRead)
        assertTrue(item.isMatched)
        assertEquals("chat", item.category)
    }

    @Test
    fun importsLegacyJsonWithoutIsReadAsRead() {
        val legacyJson = """
            {
              "app": "Notispool",
              "items": [
                {
                  "packageName": "org.telegram.messenger",
                  "appLabel": "Telegram",
                  "title": "Dev Group",
                  "text": "Build green",
                  "postedAt": 1766000000000,
                  "category": "chat",
                  "isChat": true,
                  "isDeleted": false,
                  "isStarred": false,
                  "isMatched": false
                }
              ]
            }
        """.trimIndent()

        val restored = VaultBackupCodec.decodeBackup(legacyJson, emptySet()) { it }
        assertEquals(1, restored.size)
        assertTrue(restored.first().isRead)
        assertEquals("org.telegram.messenger|Dev Group", restored.first().threadKey)
    }

    @Test
    fun decodesReadableTxtExport() {
        val txt = VaultBackupCodec.encodeTxt(
            listOf(
                NotificationEntity(
                    packageName = "com.whatsapp",
                    appLabel = "WhatsApp",
                    threadKey = "com.whatsapp|Rohan",
                    title = "Rohan",
                    text = "Meet at 5",
                    postedAt = 1_766_100_000_000L,
                    dedupHash = "h",
                    isChat = true,
                    isDeleted = true,
                    category = "chat"
                )
            )
        )
        val restored = VaultBackupCodec.decodeBackup(txt, emptySet()) { it }
        assertEquals(1, restored.size)
        assertEquals("Rohan", restored.first().title)
        assertEquals("Meet at 5", restored.first().text)
        assertTrue(restored.first().isDeleted)
    }
}
