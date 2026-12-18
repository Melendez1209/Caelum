@file:Suppress("DEPRECATION")

package com.melendez.caelum.ui.theme

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Build
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDirection
import androidx.core.view.ViewCompat
import com.google.android.material.color.MaterialColors
import com.melendez.caelum.colour.LocalTonalPalettes
import com.melendez.caelum.colour.TonalPalettes.Companion.toTonalPalettes
import com.melendez.caelum.colour.highContrastColorScheme
import com.melendez.caelum.colour.highContrastDynamicColorScheme
import com.melendez.caelum.colour.tonalColorScheme
import com.melendez.caelum.ui.components.LocalDynamicColorSwitch
import com.melendez.caelum.ui.components.LocalFixedColorRoles
import com.melendez.caelum.ui.components.LocalPaletteStyleIndex
import com.melendez.caelum.ui.components.LocalSeedColor
import com.melendez.caelum.util.settings.DarkThemePreference
import com.melendez.caelum.util.settings.paletteStyles

fun Color.applyOpacity(enabled: Boolean): Color {
    return if (enabled) this else this.copy(alpha = 0.62f)
}

/**
 * Maps the stored Standard / Medium / High contrast setting to the Material color utilities
 * contrast level (0.0 / 0.5 / 1.0).
 */
private fun Int.toContrastLevel(): Double = this * 0.5

@Composable
@ReadOnlyComposable
fun Color.harmonizeWith(other: Color) =
    Color(MaterialColors.harmonize(this.toArgb(), other.toArgb()))

@Composable
@ReadOnlyComposable
fun Color.harmonizeWithPrimary(): Color =
    this.harmonizeWith(other = MaterialTheme.colorScheme.primary)

@Composable
fun caelumColorScheme(
    seedColor: Int,
    paletteStyleIndex: Int,
    contrastLevel: Int,
    darkTheme: Boolean,
    dynamicColorEnabled: Boolean = LocalDynamicColorSwitch.current,
): ColorScheme {
    val context = LocalContext.current
    val styleIndex = paletteStyleIndex.coerceIn(paletteStyles.indices)
    val contrast = contrastLevel.toContrastLevel()
    val staticScheme = remember(seedColor, styleIndex, contrastLevel, darkTheme) {
        seedColorScheme(
            seedColor = seedColor,
            paletteStyleIndex = styleIndex,
            contrastLevel = contrastLevel,
            darkTheme = darkTheme
        )
    }
    val canUseDynamic = dynamicColorEnabled &&
            !LocalInspectionMode.current &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return if (canUseDynamic) {
        val dynamicScheme =
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (contrastLevel > DarkThemePreference.CONTRAST_STANDARD) {
            highContrastDynamicColorScheme(
                seedColor = dynamicScheme.primary,
                contrastLevel = contrast,
                isLight = !darkTheme
            )
        } else {
            dynamicScheme
        }
    } else {
        staticScheme
    }
}

/**
 * Builds the app colour scheme from a seed colour without dynamic system colours, so previews
 * and the live theme share the same palette generation.
 */
fun seedColorScheme(
    seedColor: Int,
    paletteStyleIndex: Int,
    contrastLevel: Int,
    darkTheme: Boolean,
): ColorScheme {
    val styleIndex = paletteStyleIndex.coerceIn(paletteStyles.indices)
    return if (contrastLevel > DarkThemePreference.CONTRAST_STANDARD) {
        highContrastColorScheme(
            seedColor = Color(seedColor),
            paletteStyleIndex = styleIndex,
            contrastLevel = contrastLevel.toContrastLevel(),
            isLight = !darkTheme
        )
    } else {
        tonalColorScheme(
            palettes = Color(seedColor).toTonalPalettes(paletteStyles[styleIndex]),
            isLight = !darkTheme
        )
    }
}

@SuppressLint("MemberExtensionConflict")
@Composable
fun CaelumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    contrastLevel: Int = DarkThemePreference.CONTRAST_STANDARD,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val context = view.context as? Activity

    LaunchedEffect(darkTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (darkTheme) {
                view.windowInsetsController?.setSystemBarsAppearance(
                    0,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            } else {
                view.windowInsetsController?.setSystemBarsAppearance(
                    APPEARANCE_LIGHT_STATUS_BARS,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            }
        }
    }

    val seedColor = LocalSeedColor.current.takeIf { it != 0 } ?: DEFAULT_SEED_COLOR
    val colorScheme = caelumColorScheme(
        seedColor = seedColor,
        paletteStyleIndex = LocalPaletteStyleIndex.current,
        contrastLevel = contrastLevel,
        darkTheme = darkTheme,
    )

    val textStyle =
        LocalTextStyle.current.copy(
            lineBreak = LineBreak.Paragraph,
            textDirection = TextDirection.Content,
        )

    val tonalPalettes = LocalTonalPalettes.current

    if (!view.isInEditMode) {
        SideEffect {
            context?.window?.statusBarColor = colorScheme.surface.hashCode()
            context?.window?.navigationBarColor = colorScheme.surface.hashCode()
            ViewCompat.getWindowInsetsController(view)?.isAppearanceLightStatusBars
        }
    }

    CompositionLocalProvider(
        LocalFixedColorRoles provides FixedColorRoles.fromTonalPalettes(tonalPalettes),
        LocalTextStyle provides textStyle
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
