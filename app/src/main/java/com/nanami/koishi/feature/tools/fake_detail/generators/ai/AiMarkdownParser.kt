package com.nanami.koishi.feature.tools.fake_detail.generators.ai

sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class BulletList(val items: List<String>) : MdBlock
    data class NumberedList(val items: List<Pair<Int, String>>) : MdBlock
    data class BlockQuote(val text: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object HorizontalRule : MdBlock
}

sealed interface MdInline {
    data class Plain(val text: String) : MdInline
    data class Bold(val text: String) : MdInline
    data class Italic(val text: String) : MdInline
    data class Code(val text: String) : MdInline
    data class Link(val label: String, val url: String) : MdInline
}

object AiMarkdownParser {

    private val headingRegex = Regex("""^(#{1,4})\s+(.+)$""")
    private val bulletRegex = Regex("""^\s*[-*+]\s+(.+)$""")
    private val orderedRegex = Regex("""^\s*(\d+)\.\s+(.+)$""")
    private val hrRegex = Regex("""^\s*([-*_])\1{2,}\s*$""")
    private val tableSepRegex = Regex("""^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)+\|?\s*$""")
    private val inlineRegex = Regex("""(`[^`]+`|\*\*[^*]+\*\*|\*[^*]+\*|\[[^\]]+\]\([^)]+\))""")

    fun parseBlocks(markdown: String): List<MdBlock> {
        val lines = markdown.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<MdBlock>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                i++
                continue
            }
            if (trimmed.startsWith("```")) {
                val lang = trimmed.removePrefix("```").trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size) i++
                blocks.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
                continue
            }
            if (hrRegex.matches(trimmed)) {
                blocks.add(MdBlock.HorizontalRule)
                i++
                continue
            }
            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                blocks.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim()))
                i++
                continue
            }
            if (trimmed.contains("|") && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim())) {
                val headers = splitTableRow(trimmed)
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().contains("|")) {
                    val row = splitTableRow(lines[i].trim())
                    if (row.isNotEmpty()) rows.add(row)
                    i++
                }
                blocks.add(MdBlock.Table(headers, rows))
                continue
            }
            if (trimmed.startsWith(">")) {
                val quoteLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quoteLines.add(lines[i].trim().removePrefix(">").trim())
                    i++
                }
                blocks.add(MdBlock.BlockQuote(quoteLines.joinToString("\n")))
                continue
            }
            if (bulletRegex.matches(line)) {
                val items = mutableListOf<String>()
                while (i < lines.size) {
                    val m = bulletRegex.matchEntire(lines[i]) ?: break
                    items.add(m.groupValues[1].trim())
                    i++
                }
                blocks.add(MdBlock.BulletList(items))
                continue
            }
            if (orderedRegex.matches(line)) {
                val items = mutableListOf<Pair<Int, String>>()
                while (i < lines.size) {
                    val m = orderedRegex.matchEntire(lines[i]) ?: break
                    items.add((m.groupValues[1].toIntOrNull() ?: (items.size + 1)) to m.groupValues[2].trim())
                    i++
                }
                blocks.add(MdBlock.NumberedList(items))
                continue
            }
            val paraLines = mutableListOf<String>()
            while (i < lines.size) {
                val cur = lines[i]
                val curTrim = cur.trim()
                if (curTrim.isEmpty() || curTrim.startsWith("```") || headingRegex.matches(curTrim) ||
                    hrRegex.matches(curTrim) || curTrim.startsWith(">") ||
                    bulletRegex.matches(cur) || orderedRegex.matches(cur) ||
                    (curTrim.contains("|") && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim()))
                ) {
                    break
                }
                paraLines.add(curTrim)
                i++
            }
            if (paraLines.isNotEmpty()) {
                blocks.add(MdBlock.Paragraph(paraLines.joinToString("\n")))
            } else {
                i++
            }
        }
        return blocks
    }

    fun parseInline(text: String): List<MdInline> {
        val result = mutableListOf<MdInline>()
        var cursor = 0
        inlineRegex.findAll(text).forEach { match ->
            if (match.range.first > cursor) {
                result.add(MdInline.Plain(text.substring(cursor, match.range.first)))
            }
            val token = match.value
            when {
                token.startsWith("`") && token.endsWith("`") ->
                    result.add(MdInline.Code(token.substring(1, token.length - 1)))
                token.startsWith("**") && token.endsWith("**") ->
                    result.add(MdInline.Bold(token.substring(2, token.length - 2)))
                token.startsWith("*") && token.endsWith("*") ->
                    result.add(MdInline.Italic(token.substring(1, token.length - 1)))
                token.startsWith("[") -> {
                    val closeBracket = token.indexOf("](")
                    if (closeBracket > 0) {
                        result.add(
                            MdInline.Link(
                                label = token.substring(1, closeBracket),
                                url = token.substring(closeBracket + 2, token.length - 1),
                            ),
                        )
                    } else {
                        result.add(MdInline.Plain(token))
                    }
                }
                else -> result.add(MdInline.Plain(token))
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            result.add(MdInline.Plain(text.substring(cursor)))
        }
        return result
    }

    private fun splitTableRow(raw: String): List<String> =
        raw.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }
}
