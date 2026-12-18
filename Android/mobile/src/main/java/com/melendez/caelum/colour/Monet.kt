package com.melendez.caelum.colour

import android.annotation.SuppressLint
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
import com.google.android.material.color.utilities.SchemeContent
import com.google.android.material.color.utilities.SchemeExpressive
import com.google.android.material.color.utilities.SchemeFruitSalad
import com.google.android.material.color.utilities.SchemeMonochrome
import com.google.android.material.color.utilities.SchemeNeutral
import com.google.android.material.color.utilities.SchemeRainbow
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
fun dynamicColorScheme(isLight: Boolean = !isSystemInDarkTheme()): ColorScheme =
    tonalColorScheme(LocalTonalPalettes.current, isLight)

/**
 * Builds the standard contrast scheme from explicit tonal palettes so previews and the live theme
 * share the same colour roles.
 */
fun tonalColorScheme(
    palettes: TonalPalettes,
    isLight: Boolean,
): ColorScheme = with(palettes) {
    if (isLight) {
        lightColorScheme(
            background = neutral1(98.0),
            inverseOnSurface = neutral1(95.0),
            inversePrimary = accent1(80.0),
            inverseSurface = neutral1(20.0),
            onBackground = neutral1(10.0),
            onPrimary = accent1(100.0),
            onPrimaryContainer = accent1(10.0),
            onSecondary = accent2(100.0),
            onSecondaryContainer = accent2(10.0),
            onSurface = neutral1(10.0),
            onSurfaceVariant = neutral2(30.0),
            onTertiary = accent3(100.0),
            onTertiaryContainer = accent3(10.0),
            outline = neutral2(50.0),
            outlineVariant = neutral2(80.0),
            primary = accent1(40.0),
            primaryContainer = accent1(90.0),
            scrim = neutral1(0.0),
            secondary = accent2(40.0),
            secondaryContainer = accent2(90.0),
            surface = neutral1(98.0),
            surfaceVariant = neutral2(90.0),
            tertiary = accent3(40.0),
            tertiaryContainer = accent3(90.0),
            surfaceBright = neutral1(98.0),
            surfaceDim = neutral1(87.0),
            surfaceContainerLowest = neutral1(100.0),
            surfaceContainerLow = neutral1(96.0),
            surfaceContainer = neutral1(94.0),
            surfaceContainerHigh = neutral1(92.0),
            surfaceContainerHighest = neutral1(90.0),
        )
    } else {
        darkColorScheme(
            background = neutral1(6.0),
            inverseOnSurface = neutral1(20.0),
            inversePrimary = accent1(40.0),
            inverseSurface = neutral1(90.0),
            onBackground = neutral1(90.0),
            onPrimary = accent1(20.0),
            onPrimaryContainer = accent1(90.0),
            onSecondary = accent2(20.0),
            onSecondaryContainer = accent2(90.0),
            onSurface = neutral1(90.0),
            onSurfaceVariant = neutral2(80.0),
            onTertiary = accent3(20.0),
            onTertiaryContainer = accent3(90.0),
            outline = neutral2(60.0),
            outlineVariant = neutral2(30.0),
            primary = accent1(80.0),
            primaryContainer = accent1(30.0),
            scrim = neutral1(0.0),
            secondary = accent2(80.0),
            secondaryContainer = accent2(30.0),
            surface = neutral1(6.0),
            surfaceVariant = neutral2(30.0),
            tertiary = accent3(80.0),
            tertiaryContainer = accent3(30.0),
            surfaceBright = neutral1(24.0),
            surfaceDim = neutral1(6.0),
            surfaceContainerLowest = neutral1(4.0),
            surfaceContainerLow = neutral1(10.0),
            surfaceContainer = neutral1(12.0),
            surfaceContainerHigh = neutral1(17.0),
            surfaceContainerHighest = neutral1(22.0),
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
    val styleIndex = paletteStyleIndex.coerceIn(paletteStyles.indices)
    val palettes = seedColor.toTonalPalettes(paletteStyles[styleIndex])
    val scheme = highContrastScheme(seedColor, styleIndex, contrastLevel, isLight)
    return contrastRoles(palettes, scheme).toColorScheme(isLight)
}

/**
 * Contrast variant of the system dynamic colour scheme. The seed is taken from the platform
 * dynamic scheme so the wallpaper colour survives; only the official contrast level tone curve is
 * applied, matching the non-high-contrast dynamic palette.
 */
// The Material colour utilities ship inside the Material library and are restricted to it. They
// provide the official scheme definitions and contrast curves used for exact Material 3 output.
@SuppressLint("RestrictedApi")
fun highContrastDynamicColorScheme(
    seedColor: Color,
    contrastLevel: Double,
    isLight: Boolean
): ColorScheme {
    val scheme = SchemeTonalSpot(Hct.fromInt(seedColor.toArgb()), !isLight, contrastLevel)
    return dynamicContrastRoles(scheme).toColorScheme(isLight)
}

@SuppressLint("RestrictedApi")
internal fun PaletteStyle.toDynamicScheme(
    seedHct: Hct,
    isDark: Boolean,
    contrastLevel: Double,
): DynamicScheme = when (this) {
    PaletteStyle.Spritz -> SchemeNeutral(seedHct, isDark, contrastLevel)
    PaletteStyle.FruitSalad -> SchemeFruitSalad(seedHct, isDark, contrastLevel)
    PaletteStyle.Vibrant -> SchemeVibrant(seedHct, isDark, contrastLevel)
    PaletteStyle.Monochrome -> SchemeMonochrome(seedHct, isDark, contrastLevel)
    PaletteStyle.Expressive -> SchemeExpressive(seedHct, isDark, contrastLevel)
    PaletteStyle.Rainbow -> SchemeRainbow(seedHct, isDark, contrastLevel)
    PaletteStyle.Content -> SchemeContent(seedHct, isDark, contrastLevel)
    else -> SchemeTonalSpot(seedHct, isDark, contrastLevel)
}

@SuppressLint("RestrictedApi")
private fun highContrastScheme(
    seedColor: Color,
    paletteStyleIndex: Int,
    contrastLevel: Double,
    isLight: Boolean
): DynamicScheme {
    val style = paletteStyles.getOrElse(paletteStyleIndex) { PaletteStyle.TonalSpot }
    return style.toDynamicScheme(
        seedHct = Hct.fromInt(seedColor.toArgb()),
        isDark = !isLight,
        contrastLevel = contrastLevel,
    )
}

@SuppressLint("RestrictedApi")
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

@SuppressLint("RestrictedApi")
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
