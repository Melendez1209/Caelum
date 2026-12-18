package com.melendez.caelum.colour

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.melendez.caelum.colour.TonalPalettes.Companion.toTonalPalettes
import com.melendez.caelum.ui.theme.seedColorScheme
import com.melendez.caelum.util.settings.contrastLevels
import com.melendez.caelum.util.settings.paletteStyles
import io.material.hct.material.hct.Hct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MonetKtTest {

    @Test
    fun highContrastKeepsSeedHueAndChroma() {
        val seed = Color(0xFFA3D48D)
        val standardPrimary = seed.toTonalPalettes(PaletteStyle.TonalSpot).accent1(80.0)
        val highContrastPrimary = highContrastColorScheme(
            seedColor = seed,
            paletteStyleIndex = 0,
            contrastLevel = 1.0,
            isLight = false
        ).primary

        val standardHct = Hct.fromInt(standardPrimary.toArgb())
        val highContrastHct = Hct.fromInt(highContrastPrimary.toArgb())

        // The high contrast scheme must reuse the app palette, so hue and chroma stay the same and
        // only the tone changes. The small tolerance covers the 8-bit round trip through Color.
        assertEquals(standardHct.hue, highContrastHct.hue, 1.0)
        assertEquals(standardHct.chroma, highContrastHct.chroma, 0.5)
    }

    @Test
    fun paletteStyleOrderPreservesExistingIndices() {
        assertEquals(8, paletteStyles.size)
        assertSame(PaletteStyle.TonalSpot, paletteStyles[0])
        assertSame(PaletteStyle.Spritz, paletteStyles[1])
        assertSame(PaletteStyle.FruitSalad, paletteStyles[2])
        assertSame(PaletteStyle.Vibrant, paletteStyles[3])
        assertSame(PaletteStyle.Monochrome, paletteStyles[4])
        assertSame(PaletteStyle.Expressive, paletteStyles[5])
        assertSame(PaletteStyle.Rainbow, paletteStyles[6])
        assertSame(PaletteStyle.Content, paletteStyles[7])
    }

    @Test
    fun allPaletteStylesProduceSchemesForEveryContrastAndTheme() {
        val seed = Color(0xFFA3D48D).toArgb()
        for (index in paletteStyles.indices) {
            for (contrastLevel in listOf(0, 1, 2)) {
                for (darkTheme in listOf(false, true)) {
                    val scheme = seedColorScheme(
                        seedColor = seed,
                        paletteStyleIndex = index,
                        contrastLevel = contrastLevel,
                        darkTheme = darkTheme
                    )
                    assertEquals(1f, scheme.primary.alpha)
                    assertNotEquals(scheme.primary, scheme.onPrimary)
                }
            }
        }
    }

    @Test
    fun paletteStylesProduceDistinctPalettes() {
        presetColors.forEach { seed ->
            val signatures = paletteStyles.map { style ->
                val palettes = seed.toTonalPalettes(style)
                // Compare several tones because tone 80 saturation can clip styles to one sRGB value
                listOf(
                    palettes.accent1(40.0),
                    palettes.accent1(80.0),
                    palettes.accent2(40.0),
                    palettes.accent3(40.0),
                )
            }
            assertEquals(paletteStyles.size, signatures.toSet().size)
        }
    }

    @Test
    fun presetColorsAreEightDistinctSeedColors() {
        assertEquals(8, presetColors.size)
        assertEquals(8, presetColors.map { it.toArgb() }.toSet().size)
        presetColors.forEach { color ->
            assertEquals(1f, color.alpha)
        }
    }

    @Test
    fun presetColorsFollowMaterial3SeedConventions() {
        val expectedHues = listOf(35.0, 105.0, 140.0, 175.0, 210.0, 280.0, 315.0, 350.0)
        assertEquals(expectedHues.size, presetColors.size)
        presetColors.forEachIndexed { index, color ->
            val hct = Hct.fromInt(color.toArgb())
            assertEquals("alpha $index", 0xFF, color.toArgb() ushr 24)
            assertEquals("hue $index", expectedHues[index], hct.hue, 1.0)
            assertEquals("tone $index", 40.0, hct.tone, 1.0)
            // Seeded chroma 40 is clamped by the sRGB gamut per hue (about 34.8 at hue 210)
            assertTrue("chroma $index was ${hct.chroma}", hct.chroma in 34.0..41.0)
        }
    }

    @Test
    fun presetColorsMeetMaterialContrastAcrossPaletteStyles() {
        presetColors.forEach { color ->
            paletteStyles.indices.forEach { styleIndex ->
                contrastLevels.forEach { contrastLevel ->
                    listOf(false, true).forEach { darkTheme ->
                        val scheme = seedColorScheme(
                            seedColor = color.toArgb(),
                            paletteStyleIndex = styleIndex,
                            contrastLevel = contrastLevel,
                            darkTheme = darkTheme
                        )
                        assertContrast(scheme.primary, scheme.onPrimary)
                        assertContrast(scheme.primaryContainer, scheme.onPrimaryContainer)
                        assertContrast(scheme.secondary, scheme.onSecondary)
                        assertContrast(scheme.secondaryContainer, scheme.onSecondaryContainer)
                        assertContrast(scheme.tertiary, scheme.onTertiary)
                        assertContrast(scheme.tertiaryContainer, scheme.onTertiaryContainer)
                        assertContrast(scheme.surface, scheme.onSurface)
                        assertContrast(scheme.surfaceVariant, scheme.onSurfaceVariant)
                        assertContrast(scheme.inverseSurface, scheme.inverseOnSurface)
                    }
                }
            }
        }
    }

    private fun assertContrast(background: Color, foreground: Color) {
        val lighter = maxOf(background.luminance(), foreground.luminance()) + 0.05f
        val darker = minOf(background.luminance(), foreground.luminance()) + 0.05f
        val ratio = lighter / darker
        assertTrue("Expected at least 4.5:1 contrast but was $ratio", ratio >= 4.5f)
    }

    @Test
    fun customHueChromaSeedDrivesTheme() {
        val draft = Color(Hct.from(210.0, 32.0, 40.0).toInt())
        val draftHct = Hct.fromInt(draft.toArgb())
        assertEquals(210.0, draftHct.hue, 2.0)
        assertEquals(32.0, draftHct.chroma, 2.0)

        val scheme = seedColorScheme(
            seedColor = draft.toArgb(),
            paletteStyleIndex = 5,
            contrastLevel = 0,
            darkTheme = false
        )
        val otherHue = Color(Hct.from(30.0, 32.0, 40.0).toInt())
        val otherScheme = seedColorScheme(
            seedColor = otherHue.toArgb(),
            paletteStyleIndex = 5,
            contrastLevel = 0,
            darkTheme = false
        )
        assertNotEquals(scheme.primary, otherScheme.primary)
    }
}
