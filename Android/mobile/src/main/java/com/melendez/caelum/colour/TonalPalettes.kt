package com.melendez.caelum.colour

import android.annotation.SuppressLint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.TonalPalette

// Wraps the restricted Material colour utilities so their official schemes back every palette.
@SuppressLint("RestrictedApi")
class TonalPalettes(
    val keyColor: Color,
    val style: PaletteStyle = PaletteStyle.TonalSpot,
    private val scheme: DynamicScheme,
) {
    private val accent1Tones = scheme.primaryPalette.toneMap(M3TonalValues)
    private val accent2Tones = scheme.secondaryPalette.toneMap(M3TonalValues)
    private val accent3Tones = scheme.tertiaryPalette.toneMap(M3TonalValues)
    private val neutral1Tones = scheme.neutralPalette.toneMap(M3SurfaceTonalValues)
    private val neutral2Tones = scheme.neutralVariantPalette.toneMap(M3TonalValues)

    infix fun accent1(tone: Double): Color =
        accent1Tones[tone] ?: scheme.primaryPalette.colorAt(tone)

    infix fun accent2(tone: Double): Color =
        accent2Tones[tone] ?: scheme.secondaryPalette.colorAt(tone)

    infix fun accent3(tone: Double): Color =
        accent3Tones[tone] ?: scheme.tertiaryPalette.colorAt(tone)

    infix fun neutral1(tone: Double): Color =
        neutral1Tones[tone] ?: scheme.neutralPalette.colorAt(tone)

    infix fun neutral2(tone: Double): Color =
        neutral2Tones[tone] ?: scheme.neutralVariantPalette.colorAt(tone)

    companion object {
        private val M3TonalValues = doubleArrayOf(
            0.0, 10.0, 20.0, 30.0, 40.0, 50.0, 60.0, 70.0, 80.0, 85.0, 90.0, 95.0, 99.0, 100.0
        )
        private val M3SurfaceTonalValues = doubleArrayOf(
            0.0,
            4.0,
            6.0,
            10.0,
            12.0,
            17.0,
            20.0,
            22.0,
            24.0,
            30.0,
            40.0,
            50.0,
            60.0,
            70.0,
            80.0,
            85.0,
            87.0,
            90.0,
            92.0,
            94.0,
            95.0,
            96.0,
            98.0,
            99.0,
            100.0
        )

        fun Color.toTonalPalettes(
            style: PaletteStyle = PaletteStyle.TonalSpot,
        ): TonalPalettes {
            val scheme = style.toDynamicScheme(
                seedHct = Hct.fromInt(toArgb()),
                isDark = false,
                contrastLevel = 0.0,
            )
            return TonalPalettes(
                keyColor = this,
                style = style,
                scheme = scheme,
            )
        }
    }
}

@SuppressLint("RestrictedApi")
private fun TonalPalette.colorAt(tone: Double): Color = Color(getHct(tone).toInt())

private fun TonalPalette.toneMap(tones: DoubleArray): Map<Double, Color> =
    tones.associateWith { tone -> colorAt(tone) }
