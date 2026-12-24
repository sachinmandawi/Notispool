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
        assertTrue(UpdateChecker.isNewerVersion("2.9.0", "2.9.0-rc1"))
        assertFalse(UpdateChecker.isNewerVersion("v2.8.0", "2.8.0"))
        assertFalse(UpdateChecker.isNewerVersion("2.7.1", "2.8.0"))
        assertFalse(UpdateChecker.isNewerVersion("v2.8.0-rc1", "2.8.0"))
        assertFalse(UpdateChecker.isNewerVersion("2.foo.10", "2.8.0"))
    }

    @Test
    fun parsesReleaseJsonWithTrustedGithubUrlAndRejectsUntrustedHosts() {
        val trustedJson = """
            {
              "tag_name": "v2.9.0",
              "html_url": "https://github.com/sachinmandawi/Notispool/releases/tag/v2.9.0",
              "body": "Bug fixes and polish",
              "assets": [
                {
                  "name": "Notispool-v2.9.0-signed.apk",
                  "browser_download_url": "https://github.com/sachinmandawi/Notispool/releases/download/v2.9.0/Notispool-v2.9.0-signed.apk"
                }
              ]
            }
        """.trimIndent()

        val trusted = UpdateChecker.parseReleaseResponse(trustedJson, "2.8.0") as UpdateOutcome.Available
        assertEquals("v2.9.0", trusted.latestVersion)
        assertEquals(
            "https://github.com/sachinmandawi/Notispool/releases/download/v2.9.0/Notispool-v2.9.0-signed.apk",
            trusted.downloadUrl
        )
        assertEquals("Bug fixes and polish", trusted.releaseNotes)

        val untrustedJson = """
            {
              "tag_name": "v2.9.0",
              "html_url": "https://evil.example/fake",
              "body": null,
              "assets": [
                {
                  "name": "Notispool-v2.9.0-signed.apk",
                  "browser_download_url": "http://evil.example/Notispool.apk"
                }
              ]
            }
        """.trimIndent()

        val untrusted = UpdateChecker.parseReleaseResponse(untrustedJson, "2.8.0") as UpdateOutcome.Available
        assertEquals(UpdateChecker.GITHUB_RELEASES_URL, untrusted.releaseUrl)
        assertEquals(UpdateChecker.GITHUB_RELEASES_URL, untrusted.downloadUrl)
        assertEquals("", untrusted.releaseNotes)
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

    @Test
    fun allowsOnlyExactBuyMeACoffeeSupportUrlOutsideGithub() {
        assertFalse(UpdateChecker.isAllowedGithubUrl(UpdateChecker.BUY_ME_A_COFFEE_URL))
        assertTrue(UpdateChecker.isAllowedExternalUrl(UpdateChecker.BUY_ME_A_COFFEE_URL))
        assertTrue(UpdateChecker.isAllowedExternalUrl(UpdateChecker.GITHUB_REPO_URL))
        assertFalse(UpdateChecker.isAllowedExternalUrl("https://buymeacoffee.com/someoneelse"))
        assertFalse(UpdateChecker.isAllowedExternalUrl("http://buymeacoffee.com/smandavi202"))
    }

    @Test
    fun enforcesHttpsTrustedHostsAndRejectsSpoofedUrls() {
        assertTrue(UpdateChecker.isAllowedGithubUrl("https://github.com/sachinmandawi/Notispool/releases/latest"))
        assertTrue(UpdateChecker.isAllowedGithubUrl("https://objects.githubusercontent.com/some/asset.apk"))
        assertTrue(UpdateChecker.isAllowedGithubUrl("https://release-assets.githubusercontent.com:443/a.apk"))

        assertFalse(UpdateChecker.isAllowedGithubUrl("http://github.com/sachinmandawi/Notispool/releases/latest"))
        assertFalse(UpdateChecker.isAllowedGithubUrl("https://github.com@evil.example/Notispool.apk"))
        assertFalse(UpdateChecker.isAllowedGithubUrl("https://github.com:8443/Notispool.apk"))
        assertFalse(UpdateChecker.isAllowedGithubUrl("https://evil.example/Notispool.apk"))
        assertFalse(UpdateChecker.isAllowedGithubUrl("javascript:alert(1)"))
        assertFalse(UpdateChecker.isAllowedGithubUrl(""))
    }

    @Test
    fun validatesDownloadedApkZipMagicAndExpectedLength() {
        val dir = java.nio.file.Files.createTempDirectory("notispool-apk-test").toFile()
        try {
            val missing = java.io.File(dir, "missing.apk")
            assertFalse(UpdateChecker.isValidApkFile(missing, -1L, null))

            val empty = java.io.File(dir, "empty.apk").apply { writeBytes(byteArrayOf()) }
            assertFalse(UpdateChecker.isValidApkFile(empty, 0L, null))

            val html = java.io.File(dir, "html.apk").apply { writeText("<html>error</html>") }
            assertFalse(UpdateChecker.isValidApkFile(html, html.length(), null))

            val validZip = java.io.File(dir, "valid.apk").apply {
                writeBytes(byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 0x03, 0x04, 0x14, 0x00))
            }
            assertTrue(UpdateChecker.isValidApkFile(validZip, validZip.length(), null))
            assertTrue(UpdateChecker.isValidApkFile(validZip, -1L, null))
            assertFalse(UpdateChecker.isValidApkFile(validZip, validZip.length() + 10L, "identity"))
            assertTrue(UpdateChecker.isValidApkFile(validZip, validZip.length() + 10L, "gzip"))

            val emptyZip = java.io.File(dir, "empty_zip.apk").apply {
                writeBytes(byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 0x05, 0x06))
            }
            assertTrue(UpdateChecker.isValidApkFile(emptyZip, 4L, null))
        } finally {
            dir.deleteRecursively()
        }
    }
}
