package com.nanami.koishi.feature.tools.text_apps.password

import java.security.SecureRandom
import kotlin.math.log2

enum class PasswordCharset(val characters: String, val ambiguous: String) {
    UPPERCASE("ABCDEFGHIJKLMNOPQRSTUVWXYZ", "IO"),
    LOWERCASE("abcdefghijklmnopqrstuvwxyz", "l"),
    DIGITS("0123456789", "01"),
    SYMBOLS("!@#$%^&*()-_=+[]{};:,.<>?", "")
}

data class PasswordOptions(
    val length: Int = 16,
    val charsets: Set<PasswordCharset> = PasswordCharset.entries.toSet(),
    val excludeAmbiguous: Boolean = false,
    val requireEachClass: Boolean = true
)

enum class PasswordStrength { WEAK, FAIR, GOOD, STRONG, EXCELLENT }

enum class PasswordIssue { NO_CHARSET }

object PasswordEngine {

    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 128

    private val random = SecureRandom()

    fun validate(options: PasswordOptions): PasswordIssue? =
        if (options.charsets.isEmpty()) PasswordIssue.NO_CHARSET else null

    fun generate(options: PasswordOptions): Result<String> = runCatching {
        val issue = validate(options)
        require(issue == null) { "invalid password options: $issue" }

        val length = options.length.coerceIn(MIN_LENGTH, MAX_LENGTH)
        val pools = options.charsets.sortedBy { it.ordinal }.map { pool(it, options.excludeAmbiguous) }
        val combined = pools.flatMap { it.toList() }

        val characters = MutableList(length) { index ->
            if (options.requireEachClass && index < pools.size) {
                val classPool = pools[index]
                classPool[random.nextInt(classPool.size)]
            } else {
                combined[random.nextInt(combined.size)]
            }
        }
        shuffleInPlace(characters)
        characters.joinToString(separator = "")
    }

    fun pool(charset: PasswordCharset, excludeAmbiguous: Boolean): CharArray =
        if (excludeAmbiguous) {
            charset.characters.filterNot { it in charset.ambiguous }.toCharArray()
        } else {
            charset.characters.toCharArray()
        }

    fun entropyBits(options: PasswordOptions): Double {
        val poolSize = options.charsets.sumOf { pool(it, options.excludeAmbiguous).size }
        if (poolSize < 2) return 0.0
        val length = options.length.coerceIn(MIN_LENGTH, MAX_LENGTH)
        return length * log2(poolSize.toDouble())
    }

    fun strength(entropyBits: Double): PasswordStrength = when {
        entropyBits < 40.0 -> PasswordStrength.WEAK
        entropyBits < 60.0 -> PasswordStrength.FAIR
        entropyBits < 80.0 -> PasswordStrength.GOOD
        entropyBits < 100.0 -> PasswordStrength.STRONG
        else -> PasswordStrength.EXCELLENT
    }

    private fun shuffleInPlace(characters: MutableList<Char>) {
        for (index in characters.lastIndex downTo 1) {
            val swapWith = random.nextInt(index + 1)
            val value = characters[index]
            characters[index] = characters[swapWith]
            characters[swapWith] = value
        }
    }
}
