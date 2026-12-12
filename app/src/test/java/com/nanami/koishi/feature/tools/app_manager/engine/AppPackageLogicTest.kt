package com.nanami.koishi.feature.tools.app_manager.engine

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class AppPackageLogicTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val sampleApps = listOf(
        InstalledAppInfo(
            packageName = "com.example.zeta",
            appName = "Zeta Note",
            versionName = "2.1.0",
            versionCode = 21,
            isSystemApp = false,
            isLaunchable = true,
            totalApkSizeBytes = 12_000_000L,
            baseApkPath = "/data/app/zeta/base.apk",
            splitApkPaths = listOf("/data/app/zeta/split_arm64.apk"),
            targetSdk = 35,
            minSdk = 26,
            firstInstallTimeMs = 1_000L,
            lastUpdateTimeMs = 5_000L
        ),
        InstalledAppInfo(
            packageName = "com.example.alpha",
            appName = "Alpha Reader",
            versionName = "1.0.4",
            versionCode = 14,
            isSystemApp = false,
            isLaunchable = true,
            totalApkSizeBytes = 4_000_000L,
            baseApkPath = "/data/app/alpha/base.apk",
            splitApkPaths = emptyList(),
            targetSdk = 34,
            minSdk = 26,
            firstInstallTimeMs = 3_000L,
            lastUpdateTimeMs = 3_500L
        ),
        InstalledAppInfo(
            packageName = "com.android.sysui",
            appName = "System UI",
            versionName = "15",
            versionCode = 35,
            isSystemApp = true,
            isLaunchable = false,
            totalApkSizeBytes = 32_000_000L,
            baseApkPath = "/system/priv-app/sysui/sysui.apk",
            splitApkPaths = emptyList(),
            targetSdk = 35,
            minSdk = 35,
            firstInstallTimeMs = 500L,
            lastUpdateTimeMs = 9_000L
        )
    )

    @Test
    fun filterAndSortRespectsFilterQueryAndSortOrders() {
        val userByName = AppPackageLogic.filterAndSort(
            apps = sampleApps,
            query = "",
            filterType = AppFilterType.USER,
            sortOrder = AppSortOrder.NAME
        )
        assertEquals(listOf("com.example.alpha", "com.example.zeta"), userByName.map { it.packageName })

        val systemOnly = AppPackageLogic.filterAndSort(
            apps = sampleApps,
            query = "sysui",
            filterType = AppFilterType.SYSTEM,
            sortOrder = AppSortOrder.NAME
        )
        assertEquals(listOf("com.android.sysui"), systemOnly.map { it.packageName })

        val allBySize = AppPackageLogic.filterAndSort(
            apps = sampleApps,
            query = "",
            filterType = AppFilterType.ALL,
            sortOrder = AppSortOrder.SIZE_DESC
        )
        assertEquals(
            listOf("com.android.sysui", "com.example.zeta", "com.example.alpha"),
            allBySize.map { it.packageName }
        )

        val userByInstalled = AppPackageLogic.filterAndSort(
            apps = sampleApps,
            query = "",
            filterType = AppFilterType.USER,
            sortOrder = AppSortOrder.FIRST_INSTALL_DESC
        )
        assertEquals(listOf("com.example.alpha", "com.example.zeta"), userByInstalled.map { it.packageName })

        val allByUpdated = AppPackageLogic.filterAndSort(
            apps = sampleApps,
            query = "",
            filterType = AppFilterType.ALL,
            sortOrder = AppSortOrder.LAST_UPDATE_DESC
        )
        assertEquals(
            listOf("com.android.sysui", "com.example.zeta", "com.example.alpha"),
            allByUpdated.map { it.packageName }
        )
    }

    @Test
    fun buildExportFileNameSanitizesIllegalCharsAndChoosesExtension() {
        assertEquals(
            "My_App_1_2.0.apk",
            AppPackageLogic.buildExportFileName(
                appName = "My/App:1",
                versionName = "2.0",
                packageName = "com.test.app",
                isSplit = false
            )
        )
        assertEquals(
            "Koishi_Tool_1.4.0-beta_splits.zip",
            AppPackageLogic.buildExportFileName(
                appName = "Koishi*Tool?",
                versionName = "1.4.0-beta",
                packageName = "com.nanami.koishi",
                isSplit = true
            )
        )
        assertEquals(
            "com.fallback.pkg_1.0.apk",
            AppPackageLogic.buildExportFileName(
                appName = "///",
                versionName = "",
                packageName = "com.fallback.pkg",
                isSplit = false
            )
        )
    }

    @Test
    fun formatSignatureDigestProducesColonSeparatedUppercaseHex() {
        val digest = AppPackageLogic.formatSignatureDigest("koishi".toByteArray(), "SHA-256")
        val segments = digest.split(":")
        assertEquals(32, segments.size)
        assertTrue(segments.all { it.length == 2 && it == it.uppercase() })
    }

    @Test
    fun packageSplitApksToZipIncludesBaseAndUniqueSplitEntries() {
        val baseApk = tempFolder.newFile("app.apk").apply { writeBytes("base-apk-bytes".toByteArray()) }
        val split1 = tempFolder.newFile("split_config.arm64_v8a.apk").apply { writeBytes("arm64-bytes".toByteArray()) }
        val split2 = tempFolder.newFile("base.apk").apply { writeBytes("duplicate-name-split".toByteArray()) }

        val zipOut = ByteArrayOutputStream()
        val progressSteps = mutableListOf<Float>()
        AppPackageLogic.packageSplitApksToZip(
            baseApk = baseApk,
            splitApks = listOf(split1, split2),
            outputStream = zipOut,
            onProgress = { progressSteps += it }
        )

        assertTrue(progressSteps.isNotEmpty())
        assertEquals(1f, progressSteps.last(), 0.001f)

        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(zipOut.toByteArray().inputStream()).use { zin ->
            while (true) {
                val entry = zin.nextEntry ?: break
                entries[entry.name] = zin.readBytes()
                zin.closeEntry()
            }
        }

        assertEquals(setOf("base.apk", "split_config.arm64_v8a.apk", "base_1.apk"), entries.keys)
        assertArrayEquals("base-apk-bytes".toByteArray(), entries["base.apk"])
        assertArrayEquals("arm64-bytes".toByteArray(), entries["split_config.arm64_v8a.apk"])
        assertArrayEquals("duplicate-name-split".toByteArray(), entries["base_1.apk"])
    }
}
