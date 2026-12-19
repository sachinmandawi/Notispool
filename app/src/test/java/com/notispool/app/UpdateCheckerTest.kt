package com.notispool.app

import com.notispool.app.util.UpdateChecker
import com.notispool.app.util.UpdateOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(UpdateChecker.isNewerVersion("v2.9.0", "2.8.0"))
        assertTrue(UpdateChecker.isNewerVersion("2.8.1", "2.8.0"))
        assertTrue(UpdateChecker.isNewerVersion("3.0.0", "2.8.0"))
        assertFalse(UpdateChecker.isNewerVersion("v2.8.0", "2.8.0"))
        assertFalse(UpdateChecker.isNewerVersion("2.7.1", "2.8.0"))
        assertFalse(UpdateChecker.isNewerVersion("v2.8.0-rc1", "2.8.0"))
    }

    @Test
    fun parsesReleaseJsonWithApkAssetAndFallback() {
        val json = """
            {
              "tag_name": "v2.9.0",
              "html_url": "https://github.com/sachinmandawi/Notispool/releases/tag/v2.9.0",
              "body": "Bug fixes and polish",
              "assets": [
                {
                  "name": "Notispool-v2.9.0-signed.apk",
                  "browser_download_url": "https://example.com/Notispool-v2.9.0-signed.apk"
                }
              ]
            }
        """.trimIndent()

        val outcome = UpdateChecker.parseReleaseResponse(json, "2.8.0")
        assertTrue(outcome is UpdateOutcome.Available)
        val avail = outcome as UpdateOutcome.Available
        assertEquals("v2.9.0", avail.latestVersion)
        assertEquals("https://example.com/Notispool-v2.9.0-signed.apk", avail.downloadUrl)
        assertEquals("Bug fixes and polish", avail.releaseNotes)
    }

    @Test
    fun buildsPrefilledGitHubNewIssueUrl() {
        val url = UpdateChecker.buildBugReportUrl(
            versionName = "2.8.0",
            versionCode = 20,
            manufacturer = "Xiaomi",
            model = "23124RN87I",
            sdkInt = 35,
            androidRelease = "15",
            permEnabled = true,
            listenerConnected = false
        )
        assertTrue(url.startsWith("https://github.com/sachinmandawi/Notispool/issues/new?"))
        assertTrue(url.contains("title="))
        assertTrue(url.contains("body="))
        assertTrue(url.contains("2.8.0"))
        assertTrue(url.contains("23124RN87I"))
    }
}
