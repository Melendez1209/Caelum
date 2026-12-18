package com.melendez.caelum.colour

/**
 * Identifies the Material colour scheme style selected by the user. The actual tonal palettes
 * come from the matching Material colour utilities scheme so every style matches Material 3.
 */
class PaletteStyle private constructor() {
    companion object {
        val TonalSpot = PaletteStyle()
        val Spritz = PaletteStyle()
        val FruitSalad = PaletteStyle()
        val Vibrant = PaletteStyle()
        val Monochrome = PaletteStyle()
        val Expressive = PaletteStyle()
        val Rainbow = PaletteStyle()
        val Content = PaletteStyle()
    }
}
