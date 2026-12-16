package com.nanami.koishi.feature.tools.web_share.engine

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object WebShareSecurity {

    private const val FALLBACK_FILE_NAME = "koishi_file"
    private const val MAX_FILE_NAME_LENGTH = 180
    private const val PASSCODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val TOKEN_ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    private val FILE_ID_PATTERN = Regex("^[a-zA-Z0-9_-]{8,64}$")
    private val INVALID_FILE_CHARS = Regex("[:*?\"<>|]")
    private val MULTI_UNDERSCORE = Regex("_+")
    private val random = SecureRandom()

    fun generateFileId(): String = randomString(TOKEN_ALPHABET, 16)

    fun generateToken(): String = randomString(TOKEN_ALPHABET, 32)

    fun generatePasscode(length: Int = 6): String {
        val safeLength = length.coerceIn(4, 6)
        return randomString(PASSCODE_ALPHABET, safeLength)
    }

    fun isValidFileId(fileId: String?): Boolean {
        if (fileId.isNullOrBlank()) return false
        if (fileId.contains("..") || fileId.contains('/') || fileId.contains('\\')) return false
        return FILE_ID_PATTERN.matches(fileId)
    }

    fun sanitizeFileName(rawName: String?): String {
        if (rawName.isNullOrBlank()) return FALLBACK_FILE_NAME
        var cleaned = rawName
            .filterNot { it.isISOControl() || it == '\u0000' }
            .replace('/', '_')
            .replace('\\', '_')
            .replace(INVALID_FILE_CHARS, "_")
        while (cleaned.contains("..")) {
            cleaned = cleaned.replace("..", "_")
        }
        cleaned = cleaned
            .replace(MULTI_UNDERSCORE, "_")
            .trim()
            .trimStart('.', '_', ' ')
            .trimEnd('.', ' ')
        if (cleaned.isBlank() || cleaned == "." || cleaned == "..") {
            return FALLBACK_FILE_NAME
        }
        return truncatePreservingExtension(cleaned, MAX_FILE_NAME_LENGTH)
    }

    fun resolveUniqueFileName(
        desiredName: String?,
        exists: (String) -> Boolean
    ): String {
        val sanitized = sanitizeFileName(desiredName)
        if (!exists(sanitized)) return sanitized
        val (baseName, extension) = splitNameAndExtension(sanitized)
        var index = 1
        while (true) {
            val candidate = if (extension.isEmpty()) {
                "$baseName ($index)"
            } else {
                "$baseName ($index).$extension"
            }
            if (!exists(candidate)) return candidate
            index += 1
        }
    }

    fun matchesPasscode(expected: String, provided: String?): Boolean {
        if (expected.isBlank() || provided.isNullOrBlank()) return false
        val left = expected.trim().uppercase(Locale.ROOT).toByteArray(StandardCharsets.UTF_8)
        val right = provided.trim().uppercase(Locale.ROOT).toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(left, right)
    }

    fun buildContentDisposition(fileName: String): String {
        val safeName = sanitizeFileName(fileName)
        val asciiFallback = safeName
            .map { ch -> if (ch.code in 0x20..0x7E && ch != '"' && ch != '\\' && ch != ';') ch else '_' }
            .joinToString("")
            .ifBlank { FALLBACK_FILE_NAME }
        val utf8Encoded = URLEncoder.encode(safeName, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")
        return "attachment; filename=\"$asciiFallback\"; filename*=UTF-8''$utf8Encoded"
    }

    private fun splitNameAndExtension(fileName: String): Pair<String, String> {
        val dotIndex = fileName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex >= fileName.lastIndex) {
            return fileName to ""
        }
        return fileName.substring(0, dotIndex) to fileName.substring(dotIndex + 1)
    }

    private fun truncatePreservingExtension(fileName: String, maxLength: Int): String {
        if (fileName.length <= maxLength) return fileName
        val (base, ext) = splitNameAndExtension(fileName)
        if (ext.isEmpty() || ext.length >= maxLength - 2) {
            return fileName.take(maxLength).trimEnd('.', ' ').ifBlank { FALLBACK_FILE_NAME }
        }
        val maxBaseLength = (maxLength - ext.length - 1).coerceAtLeast(1)
        val clippedBase = base.take(maxBaseLength).trimEnd('.', ' ').ifBlank { FALLBACK_FILE_NAME }
        return "$clippedBase.$ext"
    }

    private fun randomString(alphabet: String, length: Int): String {
        val chars = CharArray(length)
        for (i in 0 until length) {
            chars[i] = alphabet[random.nextInt(alphabet.length)]
        }
        return String(chars)
    }
}

enum class PasscodeAuthResult {
    AUTHORIZED,
    INVALID,
    RATE_LIMITED
}

class WebShareAuthManager(
    private val maxFailures: Int = 10,
    private val lockoutWindowMillis: Long = 60_000L,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val activeTokens = ConcurrentHashMap.newKeySet<String>()
    private val failureStates = ConcurrentHashMap<String, FailureWindow>()

    fun isAuthorized(
        passcodeEnabled: Boolean,
        activePasscode: String,
        token: String?,
        passcodeHeader: String? = null
    ): Boolean {
        if (!passcodeEnabled || activePasscode.isBlank()) return true
        if (!token.isNullOrBlank() && activeTokens.contains(token)) return true
        if (!passcodeHeader.isNullOrBlank() && WebShareSecurity.matchesPasscode(activePasscode, passcodeHeader)) {
            return true
        }
        return false
    }

    fun authenticate(
        remoteKey: String,
        passcodeEnabled: Boolean,
        activePasscode: String,
        providedPasscode: String?
    ): Pair<PasscodeAuthResult, String?> {
        if (!passcodeEnabled || activePasscode.isBlank()) {
            return PasscodeAuthResult.AUTHORIZED to null
        }
        val now = clock()
        val state = failureStates[remoteKey]
        if (state != null && now < state.lockedUntilMillis) {
            return PasscodeAuthResult.RATE_LIMITED to null
        }
        if (WebShareSecurity.matchesPasscode(activePasscode, providedPasscode)) {
            failureStates.remove(remoteKey)
            val token = WebShareSecurity.generateToken()
            activeTokens.add(token)
            return PasscodeAuthResult.AUTHORIZED to token
        }
        val nextCount = if (state == null || (state.lockedUntilMillis > 0L && now >= state.lockedUntilMillis)) {
            1
        } else {
            state.count + 1
        }
        val lockedUntil = if (nextCount >= maxFailures) now + lockoutWindowMillis else 0L
        failureStates[remoteKey] = FailureWindow(count = nextCount, lockedUntilMillis = lockedUntil)
        val result = if (nextCount >= maxFailures) {
            PasscodeAuthResult.RATE_LIMITED
        } else {
            PasscodeAuthResult.INVALID
        }
        return result to null
    }

    fun invalidateAllSessions() {
        activeTokens.clear()
        failureStates.clear()
    }

    private data class FailureWindow(
        val count: Int,
        val lockedUntilMillis: Long
    )
}
