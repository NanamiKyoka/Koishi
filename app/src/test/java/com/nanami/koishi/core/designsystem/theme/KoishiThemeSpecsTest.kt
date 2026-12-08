package com.nanami.koishi.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickAccentStyle
import com.nanami.klickui.theme.KlickThemeSpec
import com.nanami.koishi.core.model.ToolCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class KoishiThemeSpecsTest {

    @Test
    fun allTenThemesResolveAcrossLightDarkAndAmoledWithValidContrast() {
        val monetSampleSeeds = listOf(
            Color(0xFF3A86FF),
            Color(0xFFFF6B6B),
            Color(0xFF2EC4B6),
            Color(0xFFE0B43A),
            Color(0xFF6B7280),
        )
        val specs = buildList {
            AppTheme.entries.forEach { theme ->
                add(theme.name to theme.toKlickThemeSpec())
            }
            monetSampleSeeds.forEachIndexed { index, seed ->
                add(
                    "MONET_SEED_$index" to KlickThemeSpec(
                        brand = seed,
                        canvasTint = seed,
                        accentStyle = KlickAccentStyle.Standard,
                    ),
                )
            }
        }
        val modes = listOf(
            false to false,
            true to false,
            true to true,
        )

        for ((label, spec) in specs) {
            for ((dark, amoled) in modes) {
                val colors = spec.resolveColors(darkTheme = dark, amoled = amoled)
                val context = "theme=$label dark=$dark amoled=$amoled"

                assertEquals(dark, colors.isDark)
                assertEquals(dark && amoled, colors.isAmoled)

                if (dark && amoled) {
                    assertEquals("AMOLED canvas should be pure black ($context)", Color.Black, colors.canvas)
                    assertNotEquals("AMOLED surface should separate from black ($context)", Color.Black, colors.surface)
                    assertNotEquals("AMOLED shadow should remain visible ($context)", Color.Black, colors.shadow)
                } else if (!dark) {
                    assertFalse(colors.isAmoled)
                }

                listOf(
                    colors.canvas,
                    colors.surface,
                    colors.surfaceSubtle,
                    colors.surfaceElevated,
                ).forEach { bg ->
                    assertTrue(
                        "onSurface contrast failed ($context)",
                        contrastRatio(colors.onSurface, bg) >= 7.0f,
                    )
                    assertTrue(
                        "onSurfaceMuted contrast failed ($context)",
                        contrastRatio(colors.onSurfaceMuted, bg) >= 4.5f,
                    )
                }

                assertTrue(
                    "onPrimary contrast failed ($context)",
                    contrastRatio(colors.onPrimary, colors.primary) >= 4.5f,
                )
                assertTrue(
                    "onPrimaryContainer contrast failed ($context)",
                    contrastRatio(colors.onPrimaryContainer, colors.primaryContainer) >= 4.5f,
                )
                assertTrue(
                    "onError contrast failed ($context)",
                    contrastRatio(colors.onError, colors.error) >= 4.5f,
                )
                assertTrue(
                    "onInverseSurface contrast failed ($context)",
                    contrastRatio(colors.onInverseSurface, colors.inverseSurface) >= 7.0f,
                )
                assertTrue(
                    "outlineFocus contrast failed ($context)",
                    contrastRatio(colors.outlineFocus, colors.surface) >= 3.0f,
                )

                for (accent in KlickAccent.entries) {
                    val bg = accent.resolve(colors)
                    val fg = colors.contentColorFor(bg)
                    assertTrue(
                        "accent $accent contrast failed ($context)",
                        contrastRatio(bg, fg) >= 4.5f,
                    )
                }

                for (category in ToolCategory.entries) {
                    val bg = category.toKlickAccent().resolve(colors)
                    val fg = colors.contentColorFor(bg)
                    assertTrue(
                        "category $category accent contrast failed ($context)",
                        contrastRatio(bg, fg) >= 4.5f,
                    )
                }
            }
        }
    }

    @Test
    fun monochromeSpecUsesMonochromeStyleAndAchromaticPalette() {
        val spec = AppTheme.MONOCHROME.toKlickThemeSpec()
        assertEquals(KlickAccentStyle.Monochrome, spec.accentStyle)

        val light = spec.resolveColors(darkTheme = false, amoled = false)
        val dark = spec.resolveColors(darkTheme = true, amoled = false)
        val amoled = spec.resolveColors(darkTheme = true, amoled = true)

        listOf(light, dark, amoled).forEach { colors ->
            assertEquals(KlickAccentStyle.Monochrome, colors.accentStyle)
            val chromaticAccents = listOf(
                colors.accents.yellow,
                colors.accents.coral,
                colors.accents.mint,
                colors.accents.blue,
                colors.accents.purple,
                colors.accents.electricPurple,
            )
            chromaticAccents.forEach { color ->
                assertTrue(maxChannelDelta(color) < 0.01f)
            }
            assertEquals(6, chromaticAccents.toSet().size)
        }
    }

    @Test
    fun themeSpecsMatchExpectedAccentStylesAndDistinctSeeds() {
        assertEquals(10, AppTheme.entries.size)
        assertEquals(KlickAccentStyle.Standard, AppTheme.KOISHI.toKlickThemeSpec().accentStyle)
        assertEquals(KlickAccentStyle.Soft, AppTheme.CATPPUCCIN.toKlickThemeSpec().accentStyle)
        assertEquals(KlickAccentStyle.Soft, AppTheme.NORD.toKlickThemeSpec().accentStyle)
        assertEquals(KlickAccentStyle.Standard, AppTheme.TOKYO_NIGHT.toKlickThemeSpec().accentStyle)
        assertEquals(KlickAccentStyle.Standard, AppTheme.GRUVBOX.toKlickThemeSpec().accentStyle)
        assertEquals(KlickAccentStyle.Soft, AppTheme.ROSE_PINE.toKlickThemeSpec().accentStyle)
        assertEquals(KlickAccentStyle.Soft, AppTheme.EVERFOREST.toKlickThemeSpec().accentStyle)
        assertEquals(KlickAccentStyle.Standard, AppTheme.LAVENDER.toKlickThemeSpec().accentStyle)
        assertEquals(KlickAccentStyle.Monochrome, AppTheme.MONOCHROME.toKlickThemeSpec().accentStyle)

        val fixedThemes = AppTheme.entries.filter { it != AppTheme.MONET }
        val distinctBrands = fixedThemes.map { it.toKlickThemeSpec().brand }.toSet()
        assertEquals(fixedThemes.size, distinctBrands.size)
    }

    private fun contrastRatio(first: Color, second: Color): Float {
        val l1 = first.luminance()
        val l2 = second.luminance()
        return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
    }

    private fun maxChannelDelta(color: Color): Float {
        val maxVal = maxOf(color.red, color.green, color.blue)
        val minVal = minOf(color.red, color.green, color.blue)
        return maxVal - minVal
    }
}
