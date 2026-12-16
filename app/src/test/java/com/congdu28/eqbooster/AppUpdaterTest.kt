package com.congdu28.eqbooster

import com.congdu28.eqbooster.update.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun compareVersions_ordersSemanticAndMinorVersionsProperly() {
        assertTrue(AppUpdater.compareVersions("1.2", "1.1") > 0)
        assertTrue(AppUpdater.compareVersions("v1.10", "v1.2") > 0)
        assertTrue(AppUpdater.compareVersions("2.0", "1.9") > 0)
        assertEquals(0, AppUpdater.compareVersions("v1.2", "1.2"))
        assertTrue(AppUpdater.compareVersions("1.1", "1.2") < 0)
    }

    @Test
    fun parseLatestReleaseJson_detectsNewApkReleaseAndUpToDate() {
        val json = """
            {
              "tag_name": "v1.3",
              "name": "EQ Booster v1.3",
              "body": "Cập nhật giao diện mới",
              "html_url": "https://github.com/congdu28/EQ-Booster/releases/tag/v1.3",
              "assets": [
                {
                  "name": "EQ-Booster-v1.3.apk",
                  "size": 1200000,
                  "browser_download_url": "https://github.com/congdu28/EQ-Booster/releases/download/v1.3/EQ-Booster-v1.3.apk"
                }
              ]
            }
        """.trimIndent()

        val newer = AppUpdater.parseLatestReleaseJson(json, "1.2")
        assertNotNull(newer)
        assertTrue(newer!!.isUpdateAvailable)
        assertEquals("1.3", newer.versionName)
        assertEquals("EQ-Booster-v1.3.apk", newer.apkFileName)

        val same = AppUpdater.parseLatestReleaseJson(json, "1.3")
        assertNotNull(same)
        assertFalse(same!!.isUpdateAvailable)

        val noApk = """{"tag_name":"v1.4","assets":[{"name":"notes.txt","browser_download_url":"https://example.com/notes.txt"}]}"""
        assertNull(AppUpdater.parseLatestReleaseJson(noApk, "1.2"))

        val httpOnlyApk = """{"tag_name":"v1.9","assets":[{"name":"EQ-Booster-v1.9.apk","browser_download_url":"http://insecure.example.com/EQ.apk"}]}"""
        assertNull(AppUpdater.parseLatestReleaseJson(httpOnlyApk, "1.2"))

        assertEquals("EQ-Booster-v1.9.apk", AppUpdater.sanitizeApkFileName("../../etc/EQ-Booster-v1.9.apk", "v1.9"))
    }
}
