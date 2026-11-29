@file:Suppress("DEPRECATION")

package com.melendez.caelum.ui.theme

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Build
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDirection
import androidx.core.view.ViewCompat
import com.google.android.material.color.MaterialColors
import com.melendez.caelum.colour.LocalTonalPalettes
import com.melendez.caelum.colour.dynamicColorScheme
import com.melendez.caelum.colour.highContrastColorScheme
import com.melendez.caelum.colour.highContrastDynamicColorScheme
import com.melendez.caelum.ui.components.LocalDynamicColorSwitch
import com.melendez.caelum.ui.components.LocalFixedColorRoles
import com.melendez.caelum.ui.components.LocalPaletteStyleIndex
import com.melendez.caelum.ui.components.LocalSeedColor
import com.melendez.caelum.util.settings.DarkThemePreference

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

@SuppressLint("MemberExtensionConflict")
@Composable
fun CaelumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    contrastLevel: Int = DarkThemePreference.CONTRAST_STANDARD,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val isDynamicColorEnabled = LocalDynamicColorSwitch.current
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

    // Select different colour schemes depending on whether dynamic colours are enabled or not
    val contrast = contrastLevel.toContrastLevel()
    val colorScheme =
        if (contrastLevel > DarkThemePreference.CONTRAST_STANDARD) {
            // Contrast levels follow the Material Theme Builder Standard / Medium / High steps and
            // apply to both light and dark themes. The dynamic colour path keeps the system colour
            // as its seed; the custom palette path keeps the app's own tonal palettes.
            if (isDynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && context != null) {
                val dynamicSeed =
                    if (darkTheme) dynamicDarkColorScheme(context).primary
                    else dynamicLightColorScheme(context).primary
                highContrastDynamicColorScheme(
                    seedColor = dynamicSeed,
                    contrastLevel = contrast,
                    isLight = !darkTheme
                )
            } else {
                highContrastColorScheme(
                    seedColor = Color(seedColor),
                    paletteStyleIndex = LocalPaletteStyleIndex.current,
                    contrastLevel = contrast,
                    isLight = !darkTheme
                )
            }
        } else if (isDynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && context != null) {
            // Use the dynamic colours provided by the system
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            // Using custom colour schemes
            dynamicColorScheme(!darkTheme)
        }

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