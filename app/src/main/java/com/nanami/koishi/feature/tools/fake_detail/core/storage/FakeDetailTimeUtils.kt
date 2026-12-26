package com.nanami.koishi.feature.tools.fake_detail.core.storage

import com.nanami.koishi.feature.tools.fake_detail.core.model.QqDayKind
import java.util.Locale
import kotlin.math.roundToInt

data class CodexDiffFile(
    val name: String,
    val additions: Int,
    val deletions: Int,
)

data class CountedReaction(
    val emoji: String,
    val count: Int,
)

data class VoteOptionParsed(
    val label: String,
    val votes: Int,
)

object FakeDetailTimeUtils {

    private val clockRegex = Regex("""^(\d{1,2}):(\d{2})(?:\s*([AaPp][Mm]))?$""")
    private val diffAddDelRegex = Regex("""^(.*?)\s+\+(\d{1,6})(?:\s+[-−](\d{1,6}))?\s*$""")
    private val diffDelOnlyRegex = Regex("""^(.*?)\s+[-−](\d{1,6})\s*$""")

    fun formatClock(raw: String, is24Hour: Boolean): String {
        val minutes = parseClockMinutes(raw) ?: return raw.trim().ifEmpty { "09:41" }
        val h24 = (minutes / 60) % 24
        val m = minutes % 60
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", h24, m)
        } else {
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            val amPm = if (h24 < 12) "AM" else "PM"
            String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
        }
    }

    fun formatStatusBarClock(raw: String, is24Hour: Boolean): String {
        val formatted = formatClock(raw, is24Hour)
        return formatted.replace(Regex("""\s?(AM|PM)$""", RegexOption.IGNORE_CASE), "")
    }

    fun parseClockMinutes(raw: String): Int? {
        val match = clockRegex.matchEntire(raw.trim()) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (minute !in 0..59) return null
        val suffix = match.groupValues[3].uppercase(Locale.US)
        if (suffix.isNotEmpty()) {
            if (hour !in 1..12) return null
            hour = when {
                suffix == "AM" && hour == 12 -> 0
                suffix == "PM" && hour < 12 -> hour + 12
                else -> hour
            }
        } else if (hour !in 0..23) {
            return null
        }
        return hour * 60 + minute
    }

    fun stepClock(raw: String, deltaMinutes: Int, is24Hour: Boolean): String {
        val base = parseClockMinutes(raw) ?: (9 * 60 + 41)
        val total = ((base + deltaMinutes) % (24 * 60) + 24 * 60) % (24 * 60)
        val h = total / 60
        val m = total % 60
        return formatClock(String.format(Locale.US, "%02d:%02d", h, m), is24Hour)
    }

    fun weChatVoiceWidthDp(seconds: Int): Float {
        val clamped = seconds.coerceIn(1, 60)
        return ((123f + (clamped - 1) * 1.82f) * 10f).roundToInt() / 10f
    }

    fun voiceDurationToSeconds(duration: String): Int {
        val parts = duration.trim().split(":")
        return when (parts.size) {
            2 -> ((parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0)).coerceIn(1, 3599)
            1 -> (parts[0].toIntOrNull() ?: 5).coerceIn(1, 3599)
            else -> 5
        }
    }

    fun formatQqDayHeader(day: QqDayKind, customDate: String, timeText: String, is24Hour: Boolean, isChinese: Boolean): String {
        val clock = formatClock(timeText, is24Hour)
        val prefix = when (day) {
            QqDayKind.TODAY -> ""
            QqDayKind.YESTERDAY -> if (isChinese) "昨天" else "Yesterday"
            QqDayKind.MON -> if (isChinese) "星期一" else "Monday"
            QqDayKind.TUE -> if (isChinese) "星期二" else "Tuesday"
            QqDayKind.WED -> if (isChinese) "星期三" else "Wednesday"
            QqDayKind.THU -> if (isChinese) "星期四" else "Thursday"
            QqDayKind.FRI -> if (isChinese) "星期五" else "Friday"
            QqDayKind.SAT -> if (isChinese) "星期六" else "Saturday"
            QqDayKind.SUN -> if (isChinese) "星期日" else "Sunday"
            QqDayKind.DATE -> customDate.trim()
        }
        return listOf(prefix, clock).filter { it.isNotBlank() }.joinToString(" ")
    }

    fun parseCodexDiffFiles(raw: String): List<CodexDiffFile> =
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(12)
            .map { line ->
                val addDel = diffAddDelRegex.matchEntire(line)
                if (addDel != null) {
                    CodexDiffFile(
                        name = addDel.groupValues[1].trim(),
                        additions = addDel.groupValues[2].toIntOrNull() ?: 0,
                        deletions = addDel.groupValues[3].toIntOrNull() ?: 0,
                    )
                } else {
                    val delOnly = diffDelOnlyRegex.matchEntire(line)
                    if (delOnly != null) {
                        CodexDiffFile(
                            name = delOnly.groupValues[1].trim(),
                            additions = 0,
                            deletions = delOnly.groupValues[2].toIntOrNull() ?: 0,
                        )
                    } else {
                        CodexDiffFile(name = line, additions = 0, deletions = 0)
                    }
                }
            }
            .toList()

    fun parseCountedReactions(raw: String): List<CountedReaction> =
        raw.split(",", "，")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { token ->
                val parts = token.split(Regex("""\s+""")).filter { it.isNotBlank() }
                when {
                    parts.isEmpty() -> null
                    parts.size == 1 -> CountedReaction(parts[0], 1)
                    else -> CountedReaction(
                        emoji = parts.dropLast(1).joinToString(" "),
                        count = parts.last().toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    )
                }
            }

    fun parseVoteOptions(raw: String): List<VoteOptionParsed> =
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(10)
            .mapNotNull { line ->
                val idx = line.lastIndexOf('|')
                if (idx >= 0) {
                    val label = line.substring(0, idx).trim()
                    val count = line.substring(idx + 1).trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
                    if (label.isEmpty()) null else VoteOptionParsed(label, count)
                } else {
                    VoteOptionParsed(line, 0)
                }
            }
            .toList()

    fun initialsOf(name: String, fallback: String = "U", twoLetters: Boolean = false): String {
        val parts = name.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return fallback
        if (!twoLetters) {
            return parts[0].first().uppercase()
        }
        val first = parts[0].first().uppercase()
        val second = if (parts.size > 1) {
            parts.last().first().uppercase()
        } else {
            parts[0].getOrNull(1)?.uppercase().orEmpty()
        }
        return first + second
    }

    fun fileExtensionTag(fileName: String, explicitTag: String = ""): String {
        if (explicitTag.isNotBlank()) return explicitTag.trim()
        val ext = fileName.substringAfterLast('.', "").trim()
        return if (ext.length in 1..5) ext.uppercase(Locale.US) else "FILE"
    }
}
