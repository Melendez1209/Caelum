package com.melendez.caelum.util.share

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.toColorInt

/**
 * The colours a generated share card is painted with.
 *
 * The palette is resolved from the colour scheme on screen, so a shared or printed card echoes the
 * appearance the user has chosen: the seed colour, the palette style, the contrast level, the dark
 * theme and, where the platform supports it, dynamic colour.
 */
@Immutable
data class ShareCardColors(
    val background: Int,
    val card: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outlineVariant: Int,
    val primary: Int,
    val onPrimary: Int,
    val progressTrack: Int,
    val positive: Int,
    val negative: Int,
) {

    companion object {

        // A rising comparison is green and a falling one is red, at a tone that reads on the
        // matching surface. These stay semantic rather than following the seed hue.
        private val POSITIVE_LIGHT = "#2E7D32".toColorInt()
        private val POSITIVE_DARK = "#81C784".toColorInt()
        private val NEGATIVE_LIGHT = "#C62828".toColorInt()
        private val NEGATIVE_DARK = "#EF9A9A".toColorInt()

        /** Resolves the card palette from the [scheme] the app is currently displaying. */
        fun from(scheme: ColorScheme): ShareCardColors {
            val light = scheme.surface.luminance() > 0.5f
            return ShareCardColors(
                background = scheme.surface.toArgb(),
                // A card rests on the background, so it takes the brightest tone in a light theme
                // and the lightest surface container in a dark one
                card = (if (light) scheme.surfaceContainerLowest else scheme.surfaceContainer)
                    .toArgb(),
                onSurface = scheme.onSurface.toArgb(),
                onSurfaceVariant = scheme.onSurfaceVariant.toArgb(),
                outlineVariant = scheme.outlineVariant.toArgb(),
                primary = scheme.primary.toArgb(),
                onPrimary = scheme.onPrimary.toArgb(),
                progressTrack = scheme.surfaceVariant.toArgb(),
                positive = if (light) POSITIVE_LIGHT else POSITIVE_DARK,
                negative = if (light) NEGATIVE_LIGHT else NEGATIVE_DARK,
            )
        }
    }
}
