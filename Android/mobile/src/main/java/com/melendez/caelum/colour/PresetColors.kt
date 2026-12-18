package com.melendez.caelum.colour

import androidx.compose.ui.graphics.Color
import io.material.hct.material.hct.Hct

/**
 * Curated seed colours for the appearance picker. Each seed requests HCT tone 40 and chroma 40,
 * aligning with the Material 3 source colour and Expressive primary chroma conventions. HCT
 * clamps chroma to the sRGB gamut per hue (about 34.8 at cyan hue 210), and the Material colour
 * utilities derive accessible tonal palettes for every palette style.
 */
val presetColors: List<Color> = listOf(35.0, 105.0, 140.0, 175.0, 210.0, 280.0, 315.0, 350.0)
    .map { hue -> Color(Hct.from(hue, 40.0, 40.0).toInt()) }
