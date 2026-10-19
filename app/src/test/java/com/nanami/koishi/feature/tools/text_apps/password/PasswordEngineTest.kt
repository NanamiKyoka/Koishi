package com.nanami.koishi.feature.tools.text_apps.password

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.log2

class PasswordEngineTest {

    private val allCharsets = PasswordCharset.entries.toSet()

    @Test
    fun generateHonoursRequestedLength() {
        for (length in listOf(4, 8, 16, 32, 64, 128)) {
            val password = PasswordEngine.generate(PasswordOptions(length = length)).getOrThrow()
            assertEquals("length $length", length, password.length)
        }
    }

    @Test
    fun clampsLengthToSupportedRange() {
        val tooShort = PasswordEngine.generate(
            PasswordOptions(length = 1, charsets = setOf(PasswordCharset.DIGITS))
        ).getOrThrow()
        assertEquals(PasswordEngine.MIN_LENGTH, tooShort.length)

        val tooLong = PasswordEngine.generate(
            PasswordOptions(length = 4096, charsets = setOf(PasswordCharset.DIGITS))
        ).getOrThrow()
        assertEquals(PasswordEngine.MAX_LENGTH, tooLong.length)
    }

    @Test
    fun everySelectedClassAppearsAtLeastOnce() {
        repeat(200) {
            val password = PasswordEngine.generate(
                PasswordOptions(length = 12, charsets = allCharsets, requireEachClass = true)
            ).getOrThrow()

            PasswordCharset.entries.forEach { charset ->
                val pool = PasswordEngine.pool(charset, excludeAmbiguous = false)
                assertTrue(
                    "missing ${charset.name} in $password",
                    password.any { it in pool }
                )
            }
        }
    }

    @Test
    fun onlySelectedCharsetsAreUsed() {
        repeat(50) {
            val password = PasswordEngine.generate(
                PasswordOptions(
                    length = 24,
                    charsets = setOf(PasswordCharset.LOWERCASE, PasswordCharset.DIGITS),
                    requireEachClass = false
                )
            ).getOrThrow()

            val allowed = PasswordEngine.pool(PasswordCharset.LOWERCASE, false) +
                PasswordEngine.pool(PasswordCharset.DIGITS, false)
            assertTrue(password.all { it in allowed })
        }
    }

    @Test
    fun excludesAmbiguousCharacters() {
        val forbidden = PasswordCharset.entries
            .flatMap { it.ambiguous.toList() }
            .toSet()
        assertTrue(forbidden.isNotEmpty())

        repeat(200) {
            val password = PasswordEngine.generate(
                PasswordOptions(length = 32, charsets = allCharsets, excludeAmbiguous = true)
            ).getOrThrow()
            assertTrue(
                "ambiguous character leaked into $password",
                password.none { it in forbidden }
            )
        }
    }

    @Test
    fun symbolPoolExcludesQuotesAndBackslash() {
        val symbols = PasswordEngine.pool(PasswordCharset.SYMBOLS, excludeAmbiguous = false)
        assertTrue(symbols.none { it == '"' || it == '\'' || it == '\\' })
        assertTrue(symbols.all { it.code in 0x21..0x7E })
    }

    @Test
    fun failsWithoutCharset() {
        val result = PasswordEngine.generate(PasswordOptions(charsets = emptySet()))
        assertTrue(result.isFailure)
        assertEquals(
            PasswordIssue.NO_CHARSET,
            PasswordEngine.validate(PasswordOptions(charsets = emptySet()))
        )
    }

    @Test
    fun generateSucceedsWithAnyNonEmptyCharset() {
        val options = PasswordOptions(length = 3, charsets = allCharsets, requireEachClass = true)
        assertEquals(4, PasswordEngine.generate(options).getOrThrow().length)
        assertEquals(null, PasswordEngine.validate(options))
    }

    @Test
    fun generatesDifferentPasswordsAcrossCalls() {
        val options = PasswordOptions(length = 32)
        val samples = List(20) { PasswordEngine.generate(options).getOrThrow() }
        assertEquals(20, samples.toSet().size)
    }

    @Test
    fun shuffleMovesRequiredCharactersAwayFromPrefix() {
        val options = PasswordOptions(length = 8, charsets = allCharsets, requireEachClass = true)
        val firstCharClasses = List(200) {
            val password = PasswordEngine.generate(options).getOrThrow()
            PasswordCharset.entries.first { password.first() in PasswordEngine.pool(it, false) }
        }
        assertNotEquals(1, firstCharClasses.toSet().size)
    }

    @Test
    fun entropyMatchesPoolSize() {
        val options = PasswordOptions(length = 16, charsets = setOf(PasswordCharset.LOWERCASE))
        assertEquals(16 * log2(26.0), PasswordEngine.entropyBits(options), 1e-9)
    }

    @Test
    fun entropyShrinksWhenAmbiguousCharactersAreExcluded() {
        val base = PasswordOptions(length = 20)
        val excluded = base.copy(excludeAmbiguous = true)
        assertTrue(PasswordEngine.entropyBits(excluded) < PasswordEngine.entropyBits(base))
    }

    @Test
    fun entropyIsZeroForSingleCharacterPool() {
        assertEquals(0.0, PasswordEngine.entropyBits(PasswordOptions(charsets = emptySet())), 1e-9)
    }

    @Test
    fun strengthBucketsFollowEntropyThresholds() {
        assertEquals(PasswordStrength.WEAK, PasswordEngine.strength(0.0))
        assertEquals(PasswordStrength.WEAK, PasswordEngine.strength(39.9))
        assertEquals(PasswordStrength.FAIR, PasswordEngine.strength(40.0))
        assertEquals(PasswordStrength.GOOD, PasswordEngine.strength(60.0))
        assertEquals(PasswordStrength.STRONG, PasswordEngine.strength(80.0))
        assertEquals(PasswordStrength.EXCELLENT, PasswordEngine.strength(100.0))
    }

    @Test
    fun defaultOptionsAreStrong() {
        val strength = PasswordEngine.strength(PasswordEngine.entropyBits(PasswordOptions()))
        assertTrue(strength >= PasswordStrength.GOOD)
    }
}
