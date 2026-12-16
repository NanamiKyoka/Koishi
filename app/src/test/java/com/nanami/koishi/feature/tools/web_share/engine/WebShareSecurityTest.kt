package com.nanami.koishi.feature.tools.web_share.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebShareSecurityTest {

    @Test
    fun sanitizeFileNameStripsSeparatorsControlCharsAndTraversal() {
        assertEquals("中文报告 2026.pdf", WebShareSecurity.sanitizeFileName("中文报告 2026.pdf"))
        val traversal = WebShareSecurity.sanitizeFileName("../../etc/passwd")
        assertFalse(traversal.contains('/'))
        assertFalse(traversal.contains('\\'))
        assertFalse(traversal.contains(".."))
        assertEquals("etc_passwd", traversal)

        val windowsTraversal = WebShareSecurity.sanitizeFileName("..\\..\\windows\\system32\\cmd.exe")
        assertFalse(windowsTraversal.contains('\\'))
        assertFalse(windowsTraversal.contains(".."))
        assertEquals("windows_system32_cmd.exe", windowsTraversal)

        assertEquals("hello_world.txt", WebShareSecurity.sanitizeFileName("hello\u0000_\n\rworld.txt"))
        assertEquals("koishi_file", WebShareSecurity.sanitizeFileName("   "))
        assertEquals("koishi_file", WebShareSecurity.sanitizeFileName(".."))
        assertEquals("koishi_file", WebShareSecurity.sanitizeFileName("..."))
        assertEquals("hidden.env", WebShareSecurity.sanitizeFileName(".hidden.env"))
    }

    @Test
    fun sanitizeFileNameTruncatesLongNamesWhilePreservingExtension() {
        val longName = "a".repeat(250) + ".tar.gz"
        val sanitized = WebShareSecurity.sanitizeFileName(longName)
        assertTrue(sanitized.length <= 180)
        assertTrue(sanitized.endsWith(".gz"))
    }

    @Test
    fun resolveUniqueFileNameAppendsSequenceOnCollision() {
        val existing = mutableSetOf("photo.jpg", "photo (1).jpg", "photo (2).jpg")
        assertEquals("photo (3).jpg", WebShareSecurity.resolveUniqueFileName("photo.jpg") { it in existing })
        assertEquals("new.png", WebShareSecurity.resolveUniqueFileName("new.png") { it in existing })

        val noExtExisting = setOf("README", "README (1)")
        assertEquals("README (2)", WebShareSecurity.resolveUniqueFileName("README") { it in noExtExisting })

        val dirtyExisting = setOf("etc_passwd")
        assertEquals(
            "etc_passwd (1)",
            WebShareSecurity.resolveUniqueFileName("../../etc/passwd") { it in dirtyExisting }
        )
    }

    @Test
    fun fileIdValidationRejectsTraversalAndInvalidCharacters() {
        val generated = WebShareSecurity.generateFileId()
        assertTrue(WebShareSecurity.isValidFileId(generated))
        assertTrue(WebShareSecurity.isValidFileId("abc12345_XYZ-9"))

        assertFalse(WebShareSecurity.isValidFileId(null))
        assertFalse(WebShareSecurity.isValidFileId(""))
        assertFalse(WebShareSecurity.isValidFileId("short"))
        assertFalse(WebShareSecurity.isValidFileId("../secret123"))
        assertFalse(WebShareSecurity.isValidFileId("abc/def12345"))
        assertFalse(WebShareSecurity.isValidFileId("abc\\def12345"))
        assertFalse(WebShareSecurity.isValidFileId("abc..def12345"))
        assertFalse(WebShareSecurity.isValidFileId("abc%2Fdef12345"))
        assertFalse(WebShareSecurity.isValidFileId("abc def12345"))
    }

    @Test
    fun contentDispositionEncodesUtf8ChineseFileNames() {
        val header = WebShareSecurity.buildContentDisposition("测试 文档.pdf")
        assertTrue(header.startsWith("attachment; filename=\""))
        assertTrue(header.contains("filename*=UTF-8''%E6%B5%8B%E8%AF%95%20%E6%96%87%E6%A1%A3.pdf"))
    }

    @Test
    fun authManagerAllowsWhenDisabledAndValidatesWhenEnabled() {
        var now = 1_000L
        val auth = WebShareAuthManager(maxFailures = 3, lockoutWindowMillis = 30_000L, clock = { now })

        // Disabled passcode always authorizes
        assertTrue(auth.isAuthorized(passcodeEnabled = false, activePasscode = "", token = null))

        // Enabled passcode rejects missing/wrong token
        assertFalse(auth.isAuthorized(passcodeEnabled = true, activePasscode = "AB12CD", token = null))
        assertFalse(auth.isAuthorized(passcodeEnabled = true, activePasscode = "AB12CD", token = "fake-token"))

        // Wrong passcode increments failures
        val (badResult, badToken) = auth.authenticate("192.168.1.20", true, "AB12CD", "WRONG1")
        assertEquals(PasscodeAuthResult.INVALID, badResult)
        assertNull(badToken)

        // Matching passcode (case-insensitive) issues valid token
        val (okResult, token) = auth.authenticate("192.168.1.20", true, "AB12CD", " ab12cd ")
        assertEquals(PasscodeAuthResult.AUTHORIZED, okResult)
        assertNotNull(token)
        assertTrue(auth.isAuthorized(passcodeEnabled = true, activePasscode = "AB12CD", token = token))

        // Invalidating sessions revokes issued tokens
        auth.invalidateAllSessions()
        assertFalse(auth.isAuthorized(passcodeEnabled = true, activePasscode = "AB12CD", token = token))

        // Rate limiting triggers after maxFailures
        assertEquals(PasscodeAuthResult.INVALID, auth.authenticate("192.168.1.21", true, "AB12CD", "111111").first)
        assertEquals(PasscodeAuthResult.INVALID, auth.authenticate("192.168.1.21", true, "AB12CD", "222222").first)
        assertEquals(PasscodeAuthResult.RATE_LIMITED, auth.authenticate("192.168.1.21", true, "AB12CD", "333333").first)
        // Even correct passcode is blocked during cooldown
        assertEquals(PasscodeAuthResult.RATE_LIMITED, auth.authenticate("192.168.1.21", true, "AB12CD", "AB12CD").first)
        // After cooldown expires, valid passcode succeeds
        now += 31_000L
        assertEquals(PasscodeAuthResult.AUTHORIZED, auth.authenticate("192.168.1.21", true, "AB12CD", "AB12CD").first)
    }

    @Test
    fun generatePasscodeLengthWithinFourToSix() {
        val code4 = WebShareSecurity.generatePasscode(4)
        val code6 = WebShareSecurity.generatePasscode(6)
        assertEquals(4, code4.length)
        assertEquals(6, code6.length)
        assertTrue(code6.all { it.isLetterOrDigit() })
    }
}
