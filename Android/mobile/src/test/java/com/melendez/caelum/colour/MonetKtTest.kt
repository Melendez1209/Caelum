package com.melendez.caelum.colour

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.melendez.caelum.colour.TonalPalettes.Companion.toTonalPalettes
import io.material.hct.material.hct.Hct
import org.junit.Assert.assertEquals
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
}
