package com.nanami.koishi.core.util

import android.app.DownloadManager
import android.content.Intent
import android.provider.DocumentsContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderOpenerTest {

    @Test
    fun normalizeRelativePathCleansSlashesAndWhitespace() {
        assertEquals("Download/Koishi", FolderOpener.normalizeRelativePath("/Download//Koishi/"))
        assertEquals(
            "Download/Koishi/WebShare",
            FolderOpener.normalizeRelativePath(" Download\\Koishi\\WebShare\\ ")
        )
        assertEquals("", FolderOpener.normalizeRelativePath("///"))
    }

    @Test
    fun buildExternalStorageDocumentIdPrefixesPrimaryVolume() {
        assertEquals(
            "primary:Download/Koishi",
            FolderOpener.buildExternalStorageDocumentId("Download/Koishi")
        )
        assertEquals(
            "primary:Download/Koishi/WebShare",
            FolderOpener.buildExternalStorageDocumentId("/Download//Koishi/WebShare/")
        )
    }

    @Test
    fun extractPrimaryRelativePathHandlesDocumentAndTreeUris() {
        assertEquals(
            "Download/Koishi",
            FolderOpener.extractPrimaryRelativePath(
                "content://com.android.externalstorage.documents/document/primary%3ADownload%2FKoishi"
            )
        )
        assertEquals(
            "Download/Koishi/WebShare",
            FolderOpener.extractPrimaryRelativePath(
                "content://com.android.externalstorage.documents/document/primary%3ADownload%2FKoishi%2FWebShare"
            )
        )
        assertEquals(
            "Download/Koishi/WebShare",
            FolderOpener.extractPrimaryRelativePath(
                "content://com.android.externalstorage.documents/tree/primary%3ADownload/document/primary%3ADownload%2FKoishi%2FWebShare"
            )
        )
        assertEquals(
            "Download/My+Folder 1",
            FolderOpener.extractPrimaryRelativePath(
                "content://com.android.externalstorage.documents/document/primary%3ADownload%2FMy+Folder%201"
            )
        )
        assertEquals(
            "Download/传输文件",
            FolderOpener.extractPrimaryRelativePath(
                "content://com.android.externalstorage.documents/document/primary%3ADownload%2F传输文件"
            )
        )
        assertEquals(
            "Download/传输文件",
            FolderOpener.extractPrimaryRelativePath(
                "content://com.android.externalstorage.documents/document/primary%3ADownload%2F%E4%BC%A0%E8%BE%93%E6%96%87%E4%BB%B6"
            )
        )
        assertNull(
            FolderOpener.extractPrimaryRelativePath(
                "content://com.android.externalstorage.documents/document/1234-5678%3ADownload%2FKoishi"
            )
        )
        assertNull(
            FolderOpener.extractPrimaryRelativePath(
                "content://com.example.other/document/primary%3ADownload%2FKoishi"
            )
        )
        assertNull(
            FolderOpener.extractPrimaryRelativePath(
                "content://com.android.externalstorage.documents/document/primary%3"
            )
        )
    }

    @Test
    fun buildAttemptPlanPrioritizesDocumentsUiWithoutInvalidReadGrant() {
        val uri = "content://com.android.externalstorage.documents/document/primary%3ADownload%2FKoishi"
        val plan = FolderOpener.buildAttemptPlan(folderUriString = uri, holdsReadGrant = false)

        assertEquals(5, plan.size)
        assertEquals("com.google.android.documentsui", plan[0].componentPackage)
        assertEquals("com.android.documentsui.files.FilesActivity", plan[0].componentClass)
        assertEquals(DocumentsContract.Document.MIME_TYPE_DIR, plan[0].mimeType)
        assertEquals(uri, plan[0].uri)
        assertFalse(plan[0].grantReadPermission)

        assertEquals("com.android.documentsui", plan[1].componentPackage)
        assertEquals("com.android.documentsui.files.FilesActivity", plan[1].componentClass)
        assertFalse(plan[1].grantReadPermission)

        assertNull(plan[2].componentPackage)
        assertEquals(Intent.ACTION_VIEW, plan[2].action)
        assertEquals(DocumentsContract.Document.MIME_TYPE_DIR, plan[2].mimeType)
        assertFalse(plan[2].grantReadPermission)

        assertNull(plan[3].componentPackage)
        assertEquals(Intent.ACTION_VIEW, plan[3].action)
        assertNull(plan[3].mimeType)
        assertFalse(plan[3].grantReadPermission)

        assertEquals(DownloadManager.ACTION_VIEW_DOWNLOADS, plan[4].action)
        assertNull(plan[4].uri)
        assertFalse(plan[4].grantReadPermission)
    }

    @Test
    fun buildAttemptPlanIncludesReadGrantOnlyWhenHeld() {
        val uri = "content://com.android.externalstorage.documents/document/primary%3ADownload%2FKoishi"
        val plan = FolderOpener.buildAttemptPlan(folderUriString = uri, holdsReadGrant = true)

        assertTrue(plan.dropLast(1).all { it.grantReadPermission })
        assertFalse(plan.last().grantReadPermission)
    }

    @Test
    fun buildAttemptPlanFallsBackToDownloadsWhenUriBlank() {
        val plan = FolderOpener.buildAttemptPlan(folderUriString = "", holdsReadGrant = false)

        assertEquals(listOf(FolderOpenAttempt(action = DownloadManager.ACTION_VIEW_DOWNLOADS)), plan)
    }
}
