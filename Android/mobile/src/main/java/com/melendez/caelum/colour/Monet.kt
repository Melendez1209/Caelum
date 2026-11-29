package com.melendez.caelum.colour

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.android.material.color.utilities.DynamicColor
import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.SchemeFruitSalad
import com.google.android.material.color.utilities.SchemeMonochrome
import com.google.android.material.color.utilities.SchemeNeutral
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.SchemeVibrant
import com.melendez.caelum.colour.TonalPalettes.Companion.toTonalPalettes
import com.melendez.caelum.util.settings.paletteStyles

val LocalTonalPalettes = staticCompositionLocalOf {
    Color(0xFF007FAC).toTonalPalettes()
}

inline val Number.a1: Color
    @Composable
    get() = LocalTonalPalettes.current accent1 toDouble()

inline val Number.a2: Color
    @Composable get() = LocalTonalPalettes.current accent2 toDouble()

inline val Number.a3: Color
    @Composable get() = LocalTonalPalettes.current accent3 toDouble()

inline val Number.n1: Color
    @Composable get() = LocalTonalPalettes.current neutral1 toDouble()

inline val Number.n2: Color
    @Composable get() = LocalTonalPalettes.current neutral2 toDouble()

@Composable
fun dynamicColorScheme(isLight: Boolean = !isSystemInDarkTheme()): ColorScheme {
    return if (isLight) {
        lightColorScheme(
            background = 98.n1,
            inverseOnSurface = 95.n1,
            inversePrimary = 80.a1,
            inverseSurface = 20.n1,
            onBackground = 10.n1,
            onPrimary = 100.a1,
            onPrimaryContainer = 10.a1,
            onSecondary = 100.a2,
            onSecondaryContainer = 10.a2,
            onSurface = 10.n1,
            onSurfaceVariant = 30.n2,
            onTertiary = 100.a3,
            onTertiaryContainer = 10.a3,
            outline = 50.n2,
            outlineVariant = 80.n2,
            primary = 40.a1,
            primaryContainer = 90.a1,
            scrim = 0.n1,
            secondary = 40.a2,
            secondaryContainer = 90.a2,
            surface = 98.n1,
            surfaceVariant = 90.n2,
            tertiary = 40.a3,
            tertiaryContainer = 90.a3,
            surfaceBright = 98.n1,
            surfaceDim = 87.n1,
            surfaceContainerLowest = 100.n1,
            surfaceContainerLow = 96.n1,
            surfaceContainer = 94.n1,
            surfaceContainerHigh = 92.n1,
            surfaceContainerHighest = 90.n1,
        )
    } else {
        darkColorScheme(
            background = 6.n1,
            inverseOnSurface = 20.n1,
            inversePrimary = 40.a1,
            inverseSurface = 90.n1,
            onBackground = 90.n1,
            onPrimary = 20.a1,
            onPrimaryContainer = 90.a1,
            onSecondary = 20.a2,
            onSecondaryContainer = 90.a2,
            onSurface = 90.n1,
            onSurfaceVariant = 80.n2,
            onTertiary = 20.a3,
            onTertiaryContainer = 90.a3,
            outline = 60.n2,
            outlineVariant = 30.n2,
            primary = 80.a1,
            primaryContainer = 30.a1,
            scrim = 0.n1,
            secondary = 80.a2,
            secondaryContainer = 30.a2,
            surface = 6.n1,
            surfaceVariant = 30.n2,
            tertiary = 80.a3,
            tertiaryContainer = 30.a3,
            surfaceBright = 24.n1,
            surfaceDim = 6.n1,
            surfaceContainerLowest = 4.n1,
            surfaceContainerLow = 10.n1,
            surfaceContainer = 12.n1,
            surfaceContainerHigh = 17.n1,
            surfaceContainerHighest = 22.n1,
        )
    }
}

/**
 * Material 3 contrast scheme for the Standard / Medium / High steps. The official material
 * utilities supply the contrast level tone curve; the colours themselves come from the app's own
 * tonal palettes so the palette style and seed colour stay exactly the same as the standard theme.
 * The palette style index matches [com.melendez.caelum.util.settings.paletteStyles].
 */
fun highContrastColorScheme(
    seedColor: Color,
    paletteStyleIndex: Int,
    contrastLevel: Double,
    isLight: Boolean
): ColorScheme {
    val palettes = seedColor.toTonalPalettes(paletteStyles[paletteStyleIndex])
    val scheme = highContrastScheme(seedColor, paletteStyleIndex, contrastLevel, isLight)
    return contrastRoles(palettes, scheme).toColorScheme(isLight)
}

/**
 * Contrast variant of the system dynamic colour scheme. The seed is taken from the platform
 * dynamic scheme so the wallpaper colour survives; only the official contrast level tone curve is
 * applied, matching the non-high-contrast dynamic palette.
 */
fun highContrastDynamicColorScheme(
    seedColor: Color,
    contrastLevel: Double,
    isLight: Boolean
): ColorScheme {
    val scheme = SchemeTonalSpot(Hct.fromInt(seedColor.toArgb()), !isLight, contrastLevel)
    return dynamicContrastRoles(scheme).toColorScheme(isLight)
}

private fun highContrastScheme(
    seedColor: Color,
    paletteStyleIndex: Int,
    contrastLevel: Double,
    isLight: Boolean
): DynamicScheme {
    val hct = Hct.fromInt(seedColor.toArgb())
    val isDark = !isLight
    return when (paletteStyleIndex) {
        // Spritz maps to the neutral scheme.
        1 -> SchemeNeutral(hct, isDark, contrastLevel)
        2 -> SchemeFruitSalad(hct, isDark, contrastLevel)
        3 -> SchemeVibrant(hct, isDark, contrastLevel)
        4 -> SchemeMonochrome(hct, isDark, contrastLevel)
        else -> SchemeTonalSpot(hct, isDark, contrastLevel)
    }
}

private fun contrastRoles(palettes: TonalPalettes, scheme: DynamicScheme): ContrastRoles {
    val materialColors = MaterialDynamicColors()

    fun tone(color: DynamicColor) = color.getTone(scheme)

    return ContrastRoles(
        primary = palettes.accent1(tone(materialColors.primary())),
        onPrimary = palettes.accent1(tone(materialColors.onPrimary())),
        primaryContainer = palettes.accent1(tone(materialColors.primaryContainer())),
        onPrimaryContainer = palettes.accent1(tone(materialColors.onPrimaryContainer())),
        secondary = palettes.accent2(tone(materialColors.secondary())),
        onSecondary = palettes.accent2(tone(materialColors.onSecondary())),
        secondaryContainer = palettes.accent2(tone(materialColors.secondaryContainer())),
        onSecondaryContainer = palettes.accent2(tone(materialColors.onSecondaryContainer())),
        tertiary = palettes.accent3(tone(materialColors.tertiary())),
        onTertiary = palettes.accent3(tone(materialColors.onTertiary())),
        tertiaryContainer = palettes.accent3(tone(materialColors.tertiaryContainer())),
        onTertiaryContainer = palettes.accent3(tone(materialColors.onTertiaryContainer())),
        error = Color(materialColors.error().getArgb(scheme)),
        onError = Color(materialColors.onError().getArgb(scheme)),
        errorContainer = Color(materialColors.errorContainer().getArgb(scheme)),
        onErrorContainer = Color(materialColors.onErrorContainer().getArgb(scheme)),
        background = palettes.neutral1(tone(materialColors.background())),
        onBackground = palettes.neutral1(tone(materialColors.onBackground())),
        surface = palettes.neutral1(tone(materialColors.surface())),
        onSurface = palettes.neutral1(tone(materialColors.onSurface())),
        surfaceVariant = palettes.neutral2(tone(materialColors.surfaceVariant())),
        onSurfaceVariant = palettes.neutral2(tone(materialColors.onSurfaceVariant())),
        outline = palettes.neutral2(tone(materialColors.outline())),
        outlineVariant = palettes.neutral2(tone(materialColors.outlineVariant())),
        scrim = Color(materialColors.scrim().getArgb(scheme)),
        inverseSurface = palettes.neutral1(tone(materialColors.inverseSurface())),
        inverseOnSurface = palettes.neutral1(tone(materialColors.inverseOnSurface())),
        inversePrimary = palettes.accent1(tone(materialColors.inversePrimary())),
        surfaceDim = palettes.neutral1(tone(materialColors.surfaceDim())),
        surfaceBright = palettes.neutral1(tone(materialColors.surfaceBright())),
        surfaceContainerLowest = palettes.neutral1(tone(materialColors.surfaceContainerLowest())),
        surfaceContainerLow = palettes.neutral1(tone(materialColors.surfaceContainerLow())),
        surfaceContainer = palettes.neutral1(tone(materialColors.surfaceContainer())),
        surfaceContainerHigh = palettes.neutral1(tone(materialColors.surfaceContainerHigh())),
        surfaceContainerHighest = palettes.neutral1(tone(materialColors.surfaceContainerHighest())),
    )
}

private fun dynamicContrastRoles(scheme: DynamicScheme): ContrastRoles =
    ContrastRoles(
        primary = Color(scheme.primary),
        onPrimary = Color(scheme.onPrimary),
        primaryContainer = Color(scheme.primaryContainer),
        onPrimaryContainer = Color(scheme.onPrimaryContainer),
        secondary = Color(scheme.secondary),
        onSecondary = Color(scheme.onSecondary),
        secondaryContainer = Color(scheme.secondaryContainer),
        onSecondaryContainer = Color(scheme.onSecondaryContainer),
        tertiary = Color(scheme.tertiary),
        onTertiary = Color(scheme.onTertiary),
        tertiaryContainer = Color(scheme.tertiaryContainer),
        onTertiaryContainer = Color(scheme.onTertiaryContainer),
        error = Color(scheme.error),
        onError = Color(scheme.onError),
        errorContainer = Color(scheme.errorContainer),
        onErrorContainer = Color(scheme.onErrorContainer),
        background = Color(scheme.background),
        onBackground = Color(scheme.onBackground),
        surface = Color(scheme.surface),
        onSurface = Color(scheme.onSurface),
        surfaceVariant = Color(scheme.surfaceVariant),
        onSurfaceVariant = Color(scheme.onSurfaceVariant),
        outline = Color(scheme.outline),
        outlineVariant = Color(scheme.outlineVariant),
        scrim = Color(scheme.scrim),
        inverseSurface = Color(scheme.inverseSurface),
        inverseOnSurface = Color(scheme.inverseOnSurface),
        inversePrimary = Color(scheme.inversePrimary),
        surfaceDim = Color(scheme.surfaceDim),
        surfaceBright = Color(scheme.surfaceBright),
        surfaceContainerLowest = Color(scheme.surfaceContainerLowest),
        surfaceContainerLow = Color(scheme.surfaceContainerLow),
        surfaceContainer = Color(scheme.surfaceContainer),
        surfaceContainerHigh = Color(scheme.surfaceContainerHigh),
        surfaceContainerHighest = Color(scheme.surfaceContainerHighest),
    )

private data class ContrastRoles(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val scrim: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,
    val surfaceDim: Color,
    val surfaceBright: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
)

private fun ContrastRoles.toColorScheme(isLight: Boolean): ColorScheme =
    if (isLight) {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = scrim,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            inversePrimary = inversePrimary,
            surfaceDim = surfaceDim,
            surfaceBright = surfaceBright,
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
        )
    } else {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = scrim,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            inversePrimary = inversePrimary,
            surfaceDim = surfaceDim,
            surfaceBright = surfaceBright,
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
        )
    }
