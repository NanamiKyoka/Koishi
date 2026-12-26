package com.nanami.koishi.feature.tools.fake_detail

import com.nanami.koishi.core.data.storage.ToolStorageJson
import com.nanami.koishi.feature.tools.fake_detail.canvas.AndroidBrandSpecs
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailUiIcon
import com.nanami.koishi.feature.tools.fake_detail.core.model.AndroidBrand
import com.nanami.koishi.feature.tools.fake_detail.core.model.BrandId
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailStorageData
import com.nanami.koishi.feature.tools.fake_detail.core.model.GeneratorId
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqDayKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.ScreenPreset
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailTimeUtils
import com.nanami.koishi.feature.tools.fake_detail.generators.ai.AiMarkdownParser
import com.nanami.koishi.feature.tools.fake_detail.generators.ai.MdBlock
import com.nanami.koishi.feature.tools.fake_detail.generators.ai.MdInline
import com.nanami.koishi.feature.tools.fake_detail.registry.FakeDetailRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeDetailEngineTest {

    @Test
    fun registryContainsExpectedBrandsAndGenerators() {
        assertEquals(7, FakeDetailRegistry.brands.size)
        assertEquals(10, FakeDetailRegistry.generators.size)
        assertEquals(BrandId.entries.size, FakeDetailRegistry.brands.map { it.id }.toSet().size)
        assertEquals(GeneratorId.entries.size, FakeDetailRegistry.generators.map { it.id }.toSet().size)
        assertEquals(
            BrandId.entries.size,
            FakeDetailRegistry.brands.map { it.brandIconRes }.filter { it != 0 }.toSet().size,
        )
        assertTrue(FakeDetailRegistry.brandOf(BrandId.CHATGPT).tintBrandIcon)
        assertEquals(
            FakeDetailUiIcon.entries.size,
            FakeDetailUiIcon.entries.map { it.resId }.filter { it != 0 }.toSet().size,
        )

        FakeDetailRegistry.generators.forEach { spec ->
            assertTrue(spec.defaultViewport in spec.supportedViewports)
            assertTrue(spec.titleZh.isNotBlank())
            assertTrue(spec.titleEn.isNotBlank())
            assertTrue(spec.exportPrefix.isNotBlank())
        }
    }

    @Test
    fun allDefaultProjectsRoundTripSerialize() {
        val projects = GeneratorId.entries.map { id ->
            FakeDetailRegistry.createDefaultProject(id, isChinese = true)
        } + GeneratorId.entries.map { id ->
            FakeDetailRegistry.createDefaultProject(id, isChinese = false)
        }
        val storage = FakeDetailStorageData(
            projects = projects,
            activeProjectIds = projects.take(10).associate { it.generatorId.name to it.id },
            lastGeneratorId = GeneratorId.CODEX_CHAT,
        )

        val encoded = ToolStorageJson.instance.encodeToString(FakeDetailStorageData.serializer(), storage)
        val decoded = ToolStorageJson.instance.decodeFromString(FakeDetailStorageData.serializer(), encoded)

        assertEquals(storage.projects.size, decoded.projects.size)
        assertEquals(storage.activeProjectIds, decoded.activeProjectIds)
        assertEquals(storage.lastGeneratorId, decoded.lastGeneratorId)
        storage.projects.zip(decoded.projects).forEach { (expected, actual) ->
            assertEquals(expected.generatorId, actual.generatorId)
            assertEquals(expected.payload, actual.payload)
        }
    }

    @Test
    fun displaySettingsClampsLogicalSizeAndFontScale() {
        val desktop = DisplaySettings(viewport = ViewportMode.DESKTOP)
        assertEquals(1100 to 680, desktop.resolvedLogicalSize())

        val customLow = DisplaySettings(
            viewport = ViewportMode.IOS,
            screenPreset = ScreenPreset.CUSTOM,
            customWidth = 100,
            customHeight = 200,
            fontSizePx = 4,
        )
        assertEquals(300 to 480, customLow.resolvedLogicalSize())
        assertEquals(10f / 15f, customLow.resolvedFontScale(), 0.001f)

        val customHigh = DisplaySettings(
            viewport = ViewportMode.ANDROID,
            screenPreset = ScreenPreset.CUSTOM,
            customWidth = 900,
            customHeight = 3000,
            fontSizePx = 40,
        )
        assertEquals(430 to 1400, customHigh.resolvedLogicalSize())
        assertEquals(25f / 15f, customHigh.resolvedFontScale(), 0.001f)
    }

    @Test
    fun allAndroidBrandsHaveSpecs() {
        AndroidBrand.entries.forEach { brand ->
            val spec = AndroidBrandSpecs.of(brand)
            assertEquals(brand, spec.brand)
            assertTrue(spec.label.isNotBlank())
        }
    }

    @Test
    fun timeUtilsFormatAndStepClock() {
        assertEquals("09:41", FakeDetailTimeUtils.formatClock("9:41", is24Hour = true))
        assertEquals("9:41 AM", FakeDetailTimeUtils.formatClock("09:41", is24Hour = false))
        assertEquals("2:05 PM", FakeDetailTimeUtils.formatClock("14:05", is24Hour = false))
        assertEquals("14:05", FakeDetailTimeUtils.formatClock("2:05 PM", is24Hour = true))
        assertEquals("00:05", FakeDetailTimeUtils.stepClock("23:58", 7, is24Hour = true))
        assertEquals("昨天 18:20", FakeDetailTimeUtils.formatQqDayHeader(QqDayKind.YESTERDAY, "", "18:20", true, true))
        assertEquals("2026-04-01 08:30", FakeDetailTimeUtils.formatQqDayHeader(QqDayKind.DATE, "2026-04-01", "8:30", true, false))
    }

    @Test
    fun timeUtilsParsesDiffReactionsVotesAndVoiceWidth() {
        assertEquals(123f, FakeDetailTimeUtils.weChatVoiceWidthDp(1), 0.1f)
        assertTrue(FakeDetailTimeUtils.weChatVoiceWidthDp(60) > FakeDetailTimeUtils.weChatVoiceWidthDp(10))

        val diffs = FakeDetailTimeUtils.parseCodexDiffFiles("src/Auth.kt +42 -12\nREADME.md -5\nbuild.gradle.kts +8")
        assertEquals(3, diffs.size)
        assertEquals("src/Auth.kt", diffs[0].name)
        assertEquals(42, diffs[0].additions)
        assertEquals(12, diffs[0].deletions)
        assertEquals(0, diffs[1].additions)
        assertEquals(5, diffs[1].deletions)
        assertEquals(8, diffs[2].additions)

        val reactions = FakeDetailTimeUtils.parseCountedReactions("👍 5, 😂 2，🔥")
        assertEquals(3, reactions.size)
        assertEquals(5, reactions[0].count)
        assertEquals(2, reactions[1].count)
        assertEquals(1, reactions[2].count)

        val votes = FakeDetailTimeUtils.parseVoteOptions("Hotpot | 12\nBBQ | 7\nSushi")
        assertEquals(3, votes.size)
        assertEquals(12, votes[0].votes)
        assertEquals(7, votes[1].votes)
        assertEquals(0, votes[2].votes)

        assertEquals("AM", FakeDetailTimeUtils.initialsOf("Alex Morgan", twoLetters = true))
        assertEquals("PDF", FakeDetailTimeUtils.fileExtensionTag("report.pdf"))
    }

    @Test
    fun markdownParserHandlesBlocksAndInlineFormatting() {
        val sample = """
            ## Summary
            Use **bold**, *italic*, `inline`, and [docs](https://example.com).

            - First
            - Second

            1. Step A
            2. Step B

            > Quoted insight

            | Key | Value |
            |---|---|
            | Mode | Offline |

            ```kotlin
            val ok = true
            ```

            ---
        """.trimIndent()

        val blocks = AiMarkdownParser.parseBlocks(sample)
        assertTrue(blocks[0] is MdBlock.Heading)
        assertTrue(blocks[1] is MdBlock.Paragraph)
        assertTrue(blocks[2] is MdBlock.BulletList)
        assertTrue(blocks[3] is MdBlock.NumberedList)
        assertTrue(blocks[4] is MdBlock.BlockQuote)
        assertTrue(blocks[5] is MdBlock.Table)
        assertTrue(blocks[6] is MdBlock.CodeBlock)
        assertTrue(blocks[7] is MdBlock.HorizontalRule)

        val table = blocks[5] as MdBlock.Table
        assertEquals(listOf("Key", "Value"), table.headers)
        assertEquals(listOf(listOf("Mode", "Offline")), table.rows)

        val inlines = AiMarkdownParser.parseInline("Use **bold**, *italic*, `code`, and [link](https://a.b).")
        assertTrue(inlines.any { it == MdInline.Bold("bold") })
        assertTrue(inlines.any { it == MdInline.Italic("italic") })
        assertTrue(inlines.any { it == MdInline.Code("code") })
        assertTrue(inlines.any { it == MdInline.Link("link", "https://a.b") })
    }
}
