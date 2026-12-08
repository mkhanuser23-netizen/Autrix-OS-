package com.autrix

import com.autrix.update.compareVersions
import com.autrix.update.parseLatestRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
    private fun release(tag: String, prerelease: Boolean = false, asset: String = "autrix.apk", url: String = "https://github.com/x/y/releases/download/$tag/$asset") = """
        {"tag_name":"$tag","draft":false,"prerelease":$prerelease,"name":"AUTRIX","assets":[
          {"name":"$asset","size":2081014,"browser_download_url":"$url","digest":"sha256:ABCDEF"},
          {"name":"autrix-full-debug.apk","size":14735519,"browser_download_url":"https://github.com/x/y/releases/download/$tag/autrix-full-debug.apk"}
        ]}
    """.trimIndent()

    @Test fun versionsCompareNumberByNumber() {
        assertTrue(compareVersions("0.10.0", "0.9.9") > 0)
        assertTrue(compareVersions("v0.4.0", "0.3.0") > 0)
        assertEquals(0, compareVersions("v0.4.0", "0.4"))
        assertTrue(compareVersions("0.3.0", "0.4.0") < 0)
        assertEquals(0, compareVersions("1.2.0-beta", "1.2.0"))
    }

    @Test fun newerReleaseIsOfferedWithItsDigest() {
        val u = parseLatestRelease(release("v0.5.0"), installed = "0.4.0", assetName = "autrix.apk")!!
        assertEquals("0.5.0", u.version)
        assertEquals(2081014, u.sizeBytes)
        assertEquals("abcdef", u.sha256)
        assertTrue(u.url.endsWith("/autrix.apk"))
    }

    @Test fun sameOrOlderOrPreReleaseIsNotOffered() {
        assertNull(parseLatestRelease(release("v0.4.0"), "0.4.0", "autrix.apk"))
        assertNull(parseLatestRelease(release("v0.3.0"), "0.4.0", "autrix.apk"))
        assertNull(parseLatestRelease(release("v0.9.0", prerelease = true), "0.4.0", "autrix.apk"))
    }

    @Test fun eachEditionGetsItsOwnFile() {
        val full = parseLatestRelease(release("v0.5.0"), "0.4.0", "autrix-full-debug.apk")!!
        assertTrue(full.url.endsWith("/autrix-full-debug.apk"))
        assertNull(full.sha256)
    }

    @Test fun missingFileOrForeignAddressIsRefused() {
        assertThrows(IllegalStateException::class.java) { parseLatestRelease(release("v0.5.0", asset = "other.apk"), "0.4.0", "autrix.apk") }
        assertThrows(IllegalStateException::class.java) { parseLatestRelease(release("v0.5.0", url = "https://evil.example/autrix.apk"), "0.4.0", "autrix.apk") }
    }
}
