package com.parcel.installer

import com.parcel.installer.data.CompatibilityStatus
import com.parcel.installer.data.InstallActionKind
import com.parcel.installer.data.InstalledVersionInfo
import com.parcel.installer.data.PackageFormat
import com.parcel.installer.data.ShizukuManager
import com.parcel.installer.data.SplitCategory
import com.parcel.installer.data.SplitClassifier
import com.parcel.installer.data.StorageScanner
import com.parcel.installer.data.VersionComparator
import com.parcel.installer.data.VirusTotalClient
import com.parcel.installer.util.ByteFormatter
import com.parcel.installer.util.ZipSafety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ParcelCoreTest {

    @get:Rule
    val tempDir = TemporaryFolder()

    @Test
    fun classifiesBaseAndAbiSplits() {
        val base = SplitClassifier.classify(
            entryName = "base.apk",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            deviceDensityDpi = 440,
            deviceLanguage = "en"
        )
        assertEquals(SplitCategory.BASE, base.category)
        assertEquals(CompatibilityStatus.REQUIRED, base.compatibility)
        assertTrue(base.recommended)

        val primaryAbi = SplitClassifier.classify(
            entryName = "split_config.arm64_v8a.apk",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            deviceDensityDpi = 440,
            deviceLanguage = "en"
        )
        assertEquals(SplitCategory.ABI, primaryAbi.category)
        assertEquals("arm64-v8a", primaryAbi.qualifier)
        assertEquals(CompatibilityStatus.MATCH, primaryAbi.compatibility)
        assertTrue(primaryAbi.recommended)

        val otherAbi = SplitClassifier.classify(
            entryName = "split_config.x86_64.apk",
            supportedAbis = listOf("arm64-v8a"),
            deviceDensityDpi = 440,
            deviceLanguage = "en"
        )
        assertEquals(SplitCategory.ABI, otherAbi.category)
        assertEquals(CompatibilityStatus.OPTIONAL_OTHER, otherAbi.compatibility)
        assertFalse(otherAbi.recommended)
    }

    @Test
    fun classifiesDensityAndLanguageSplits() {
        val xxhdpi = SplitClassifier.classify(
            entryName = "config.xxhdpi.apk",
            supportedAbis = listOf("arm64-v8a"),
            deviceDensityDpi = 480,
            deviceLanguage = "fr"
        )
        assertEquals(SplitCategory.DENSITY, xxhdpi.category)
        assertTrue(xxhdpi.recommended)

        val mdpi = SplitClassifier.classify(
            entryName = "config.mdpi.apk",
            supportedAbis = listOf("arm64-v8a"),
            deviceDensityDpi = 480,
            deviceLanguage = "fr"
        )
        assertEquals(SplitCategory.DENSITY, mdpi.category)
        assertFalse(mdpi.recommended)

        val fr = SplitClassifier.classify(
            entryName = "split_config.fr.apk",
            supportedAbis = listOf("arm64-v8a"),
            deviceDensityDpi = 480,
            deviceLanguage = "fr"
        )
        assertEquals(SplitCategory.LANGUAGE, fr.category)
        assertEquals(CompatibilityStatus.MATCH, fr.compatibility)
        assertTrue(fr.recommended)

        val enFallback = SplitClassifier.classify(
            entryName = "split_config.en.apk",
            supportedAbis = listOf("arm64-v8a"),
            deviceDensityDpi = 480,
            deviceLanguage = "fr"
        )
        assertEquals(SplitCategory.LANGUAGE, enFallback.category)
        assertTrue(enFallback.recommended)

        val ja = SplitClassifier.classify(
            entryName = "split_config.ja.apk",
            supportedAbis = listOf("arm64-v8a"),
            deviceDensityDpi = 480,
            deviceLanguage = "fr"
        )
        assertEquals(SplitCategory.LANGUAGE, ja.category)
        assertFalse(ja.recommended)
    }

    @Test
    fun detectsZipSlipTraversal() {
        val target = tempDir.newFolder("extract")
        val ok = ZipSafety.safeResolve(target, "splits/base.apk")
        assertTrue(ok.canonicalPath.startsWith(target.canonicalPath + File.separator))

        var threw = false
        try {
            ZipSafety.safeResolve(target, "../../evil.apk")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected Zip Slip traversal to throw", threw)
    }

    @Test
    fun comparesVersionsCorrectly() {
        assertEquals(InstallActionKind.NEW_INSTALL, VersionComparator.compare(10L, null))
        assertEquals(
            InstallActionKind.UPDATE,
            VersionComparator.compare(20L, InstalledVersionInfo("1.0", 10L))
        )
        assertEquals(
            InstallActionKind.REINSTALL,
            VersionComparator.compare(10L, InstalledVersionInfo("1.0", 10L))
        )
        assertEquals(
            InstallActionKind.DOWNGRADE,
            VersionComparator.compare(5L, InstalledVersionInfo("1.0", 10L))
        )
    }

    @Test
    fun formatsBytesReadable() {
        assertEquals("0 B", ByteFormatter.format(0))
        assertEquals("512 B", ByteFormatter.format(512))
        assertEquals("1.0 KB", ByteFormatter.format(1024))
        assertEquals("2.5 MB", ByteFormatter.format((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun detectsSupportedScannerFormats() {
        assertEquals(PackageFormat.APK, StorageScanner.detectSupportedFormat("app-release.apk"))
        assertEquals(PackageFormat.APKS, StorageScanner.detectSupportedFormat("Bundle.APKS"))
        assertEquals(PackageFormat.XAPK, StorageScanner.detectSupportedFormat("game.xapk"))
        assertEquals(PackageFormat.APKM, StorageScanner.detectSupportedFormat("update.apkm"))
        assertNull(StorageScanner.detectSupportedFormat("photo.jpg"))
        assertNull(StorageScanner.detectSupportedFormat("archive.tar.gz"))
    }

    @Test
    fun parsesVirusTotalReportJson() {
        val sampleHash = "a".repeat(64)
        val cleanJson = """
            {
              "data": {
                "attributes": {
                  "type_description": "Android",
                  "reputation": 12,
                  "last_analysis_stats": {
                    "malicious": 0,
                    "suspicious": 0,
                    "harmless": 5,
                    "undetected": 61,
                    "timeout": 1
                  }
                }
              }
            }
        """.trimIndent()
        val clean = VirusTotalClient.parseFileReportJson(sampleHash, cleanJson)
        assertTrue(clean.isClean)
        assertEquals(0, clean.flaggedCount)
        assertEquals(67, clean.totalEngines)
        assertEquals(12, clean.reputation)
        assertEquals("https://www.virustotal.com/gui/file/$sampleHash", clean.permalink)

        val flaggedJson = """
            {
              "data": {
                "attributes": {
                  "last_analysis_stats": {
                    "malicious": 4,
                    "suspicious": 2,
                    "harmless": 0,
                    "undetected": 60,
                    "timeout": 0
                  }
                }
              }
            }
        """.trimIndent()
        val flagged = VirusTotalClient.parseFileReportJson(sampleHash, flaggedJson)
        assertFalse(flagged.isClean)
        assertEquals(6, flagged.flaggedCount)
        assertEquals(66, flagged.totalEngines)
    }

    @Test
    fun parsesShizukuSessionId() {
        assertEquals(123456, ShizukuManager.parseSessionId("Success: created install session [123456]"))
        assertEquals(7, ShizukuManager.parseSessionId("created [7]"))
        assertNull(ShizukuManager.parseSessionId("ERROR(1): Failure [INSTALL_FAILED_INTERNAL_ERROR]"))
        assertNull(ShizukuManager.parseSessionId("no session id"))
    }
}
