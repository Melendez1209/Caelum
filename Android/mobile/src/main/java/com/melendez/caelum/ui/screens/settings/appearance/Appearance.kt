package com.melendez.caelum.ui.screens.settings.appearance

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.material.color.DynamicColors
import com.melendez.caelum.R
import com.melendez.caelum.colour.PaletteStyle
import com.melendez.caelum.colour.TonalPalettes.Companion.toTonalPalettes
import com.melendez.caelum.colour.presetColors
import com.melendez.caelum.ui.components.Haptics.select
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.LocalDynamicColorSwitch
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.PreferenceDropdown
import com.melendez.caelum.ui.components.PreferenceItem
import com.melendez.caelum.ui.components.PreferenceSubtitle
import com.melendez.caelum.ui.components.PreferenceSwitch
import com.melendez.caelum.ui.components.SharedTopBar
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.Screens
import com.melendez.caelum.ui.theme.DEFAULT_SEED_COLOR
import com.melendez.caelum.ui.theme.caelumColorScheme
import com.melendez.caelum.util.settings.DarkThemePreference
import com.melendez.caelum.util.settings.PreferenceUtil
import com.melendez.caelum.util.settings.contrastLevels
import com.melendez.caelum.util.settings.paletteStyleNameRes
import com.melendez.caelum.util.settings.paletteStyles
import com.melendez.caelum.util.settings.toDisplayName
import io.material.hct.material.hct.Hct

// Fixed sizes with centred wrapping keep both pickers compact and consistent across orientations
private val presetColorSize = 56.dp
private val paletteStyleCardSize = 72.dp
private val pickerSpacing = 14.dp
private val pickerHorizontalPadding = 12.dp

/**
 * Sweep gradient stops for the custom colour entry, derived in HCT with the Material Expressive
 * accent chroma so the disc stays vivid and readable in both light and dark themes.
 */
private val customColorWheelColors = listOf(0.0, 60.0, 120.0, 180.0, 240.0, 300.0, 360.0)
    .map { hue -> Color(Hct.from(hue, 48.0, 40.0).toInt()) }

@Composable
fun Appearance(navigator: Navigator) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenType = LocalScreenType.current
    Column {
        SharedTopBar(
            title = stringResource(R.string.look_and_feel),
            screenType = screenType,
            navController = navigator,
            scrollBehavior = scrollBehavior
        )
        Appearance_Content(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            navigator = navigator
        )
    }
}

@Suppress("DEPRECATION")
@SuppressLint("MissingPermission", "MutableCollectionMutableState", "MemberExtensionConflict")
@Composable
fun Appearance_Content(modifier: Modifier, navigator: Navigator) {
    val preferenceUtil: PreferenceUtil = viewModel()
    val settings = preferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkThemePreference = DarkThemePreference(
        darkThemeValue = settings.value?.darkThemeValue
            ?: DarkThemePreference.FOLLOW_SYSTEM,
        contrastLevel = settings.value?.contrastLevel
            ?: DarkThemePreference.CONTRAST_STANDARD
    )
    val isDarkTheme = darkThemePreference.isDarkTheme(isSystemInDarkTheme)
    val currentColorValue =
        settings.value?.themeColor?.takeIf { it != 0 } ?: DEFAULT_SEED_COLOR
    val currentColor = Color(currentColorValue).copy(alpha = 1f)
    val paletteStyleIndex = (settings.value?.paletteStyleIndex ?: 0)
        .coerceIn(paletteStyles.indices)
    val isDynamicColorEnabled = LocalDynamicColorSwitch.current
    val colorScheme = caelumColorScheme(
        seedColor = currentColorValue,
        paletteStyleIndex = paletteStyleIndex,
        contrastLevel = darkThemePreference.contrastLevel,
        darkTheme = isDarkTheme,
        dynamicColorEnabled = isDynamicColorEnabled,
    )
    var showCustomColorSheet by rememberSaveable { mutableStateOf(false) }

    if (showCustomColorSheet) {
        CustomColorSheet(
            initialSeedColor = currentColorValue,
            paletteStyleIndex = paletteStyleIndex,
            contrastLevel = darkThemePreference.contrastLevel,
            darkTheme = isDarkTheme,
            onDismiss = { showCustomColorSheet = false },
            onApply = { color ->
                preferenceUtil.switchDynamicColor(enabled = false)
                preferenceUtil.modifyThemeSeedColor(color.toArgb(), paletteStyleIndex)
                showCustomColorSheet = false
            }
        )
    }

    LazyColumn(modifier = modifier) {
        item {
            ThemePreviewCard(
                colorScheme = colorScheme,
                dynamicColorEnabled = isDynamicColorEnabled,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        item {
            PreferenceSubtitle(text = stringResource(R.string.preset_colors))
        }
        item {
            ColorPickerGrid(
                selectedColor = currentColor,
                isDynamicColorEnabled = isDynamicColorEnabled,
                onPresetSelect = { color ->
                    preferenceUtil.switchDynamicColor(enabled = false)
                    preferenceUtil.modifyThemeSeedColor(color.toArgb(), paletteStyleIndex)
                },
                onCustomClick = { showCustomColorSheet = true }
            )
        }
        item {
            PreferenceSubtitle(text = stringResource(R.string.palette_style))
        }
        item {
            PaletteStyleGrid(
                seedColor = currentColor,
                selectedStyleIndex = paletteStyleIndex,
                isDynamicColorEnabled = isDynamicColorEnabled,
                onSelect = { index ->
                    preferenceUtil.switchDynamicColor(enabled = false)
                    preferenceUtil.modifyThemeSeedColor(currentColor.toArgb(), index)
                }
            )
        }
        if (DynamicColors.isDynamicColorAvailable()) {
            item {
                PreferenceSwitch(
                    title = stringResource(id = R.string.dynamic_color),
                    description = stringResource(id = R.string.dynamic_color_desc),
                    icon = Icons.Rounded.Colorize,
                    isChecked = isDynamicColorEnabled,
                    onClick = {
                        preferenceUtil.switchDynamicColor(enabled = !isDynamicColorEnabled)
                    },
                )
            }
        }
        item {
            PreferenceDropdown(
                title = stringResource(id = R.string.dark_theme),
                icon = if (isDarkTheme)
                    Icons.Rounded.DarkMode
                else Icons.Rounded.LightMode,
                description = darkThemePreference.getDarkThemeDesc(),
                options = listOf(
                    stringResource(id = R.string.follow_system),
                    stringResource(id = R.string.on),
                    stringResource(id = R.string.off),
                ),
                selectedIndex = darkThemePreference.darkThemeValue - DarkThemePreference.FOLLOW_SYSTEM,
                onSelected = { index ->
                    preferenceUtil.modifyDarkThemePreference(
                        DarkThemePreference.FOLLOW_SYSTEM + index,
                        darkThemePreference.contrastLevel
                    )
                },
            )
        }
        item {
            PreferenceDropdown(
                title = stringResource(id = R.string.contrast),
                description = stringResource(id = R.string.contrast_desc),
                icon = Icons.Rounded.Contrast,
                options = listOf(
                    stringResource(id = R.string.contrast_standard),
                    stringResource(id = R.string.contrast_medium),
                    stringResource(id = R.string.contrast_high),
                ),
                selectedIndex =
                    contrastLevels.indexOf(darkThemePreference.contrastLevel).coerceAtLeast(0),
                onSelected = { index ->
                    preferenceUtil.modifyDarkThemePreference(
                        darkThemePreference.darkThemeValue,
                        contrastLevels[index]
                    )
                },
            )
        }

        // Add predictive back gesture settings item(Android 14+)
        if (Build.VERSION.SDK_INT >= 34) {
            item {
                PreferenceSwitch(
                    title = stringResource(id = R.string.predictive_back),
                    description = stringResource(id = R.string.predictive_back_desc),
                    icon = Icons.Outlined.Gesture,
                    isChecked = settings.value?.predictiveBackEnabled ?: true,
                    onClick = {
                        preferenceUtil.setPredictiveBackEnabled(
                            !(settings.value?.predictiveBackEnabled ?: true)
                        )
                    }
                )
            }
        }
        item {
            val hapticsEnabled = settings.value?.hapticsEnabled ?: true
            val hapticFeedback = LocalHapticFeedback.current
            PreferenceSwitch(
                title = stringResource(id = R.string.haptics_feedback),
                description = stringResource(id = R.string.haptics_feedback_desc),
                icon = Icons.Rounded.Vibration,
                isChecked = hapticsEnabled,
                hapticFeedback = false,
                onClick = {
                    val enabling = !hapticsEnabled
                    if (enabling) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
                    }
                    preferenceUtil.setHapticsEnabled(enabling)
                }
            )
        }
        item {
            PreferenceItem(
                title = stringResource(R.string.language),
                icon = Icons.Rounded.Language,
                description = LocalConfiguration.current.locales[0].toDisplayName(),
            ) {
                navigator.navigate(Screens.Language)
            }
        }
    }
}

@Composable
private fun ColorPickerGrid(
    selectedColor: Color,
    isDynamicColorEnabled: Boolean,
    onPresetSelect: (Color) -> Unit,
    onCustomClick: () -> Unit,
) {
    val haptics = rememberEnabledHaptics()
    val entries: List<Color?> = presetColors + listOf(null)
    val isCustomSelected = !isDynamicColorEnabled &&
            presetColors.none { it.toArgb() == selectedColor.toArgb() }
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = pickerHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(
            pickerSpacing,
            Alignment.CenterHorizontally
        ),
        verticalArrangement = Arrangement.spacedBy(pickerSpacing)
    ) {
        entries.forEach { color ->
            if (color == null) {
                CustomColorButton(
                    modifier = Modifier.size(presetColorSize),
                    isSelected = isCustomSelected,
                    onClick = {
                        haptics?.tap()
                        onCustomClick()
                    },
                )
            } else {
                val isSelected = !isDynamicColorEnabled &&
                        color.toArgb() == selectedColor.toArgb()
                PresetColorButton(
                    modifier = Modifier.size(presetColorSize),
                    color = color,
                    isSelected = isSelected,
                    onClick = {
                        haptics?.select()
                        onPresetSelect(color)
                    },
                )
            }
        }
    }
}

@Composable
private fun CustomColorButton(
    modifier: Modifier = Modifier,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Brush.sweepGradient(colors = customColorWheelColors))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            )
            .clickable(
                onClickLabel = stringResource(R.string.custom_color),
                onClick = onClick,
            )
            .semantics { selected = isSelected },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Brush,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.fillMaxSize(0.44f),
        )
    }
}

@Composable
private fun PresetColorButton(
    modifier: Modifier = Modifier,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val checkTint = if (color.luminance() > 0.5f) Color.Black else Color.White
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            )
            .clickable(
                onClickLabel = stringResource(R.string.preset_colors),
                onClick = onClick,
            )
            .semantics { selected = isSelected },
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = checkTint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PaletteStyleGrid(
    seedColor: Color,
    selectedStyleIndex: Int,
    isDynamicColorEnabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    val haptics = rememberEnabledHaptics()
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = pickerHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(
            pickerSpacing,
            Alignment.CenterHorizontally
        ),
        verticalArrangement = Arrangement.spacedBy(pickerSpacing)
    ) {
        paletteStyles.forEachIndexed { index, style ->
            PaletteStyleButton(
                modifier = Modifier.width(paletteStyleCardSize),
                seedColor = seedColor,
                style = style,
                styleName = stringResource(paletteStyleNameRes(index)),
                isSelected = !isDynamicColorEnabled && selectedStyleIndex == index,
                onClick = {
                    haptics?.select()
                    onSelect(index)
                },
            )
        }
    }
}

@Composable
private fun PaletteStyleButton(
    modifier: Modifier = Modifier,
    seedColor: Color,
    style: PaletteStyle,
    styleName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val palettes = remember(seedColor, style) { seedColor.toTonalPalettes(style) }
    val indicatorSize by animateDpAsState(
        targetValue = if (isSelected) 24.dp else 0.dp,
        label = "indicatorSize",
    )
    val iconSize by animateDpAsState(
        targetValue = if (isSelected) 16.dp else 0.dp,
        label = "iconSize",
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier
                .size(paletteStyleCardSize)
                .semantics { selected = isSelected },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            onClick = onClick,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palettes.accent1(80.0)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(24.dp)
                            .background(palettes.accent2(90.0)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(24.dp)
                            .background(palettes.accent3(60.0)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(indicatorSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(iconSize),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = styleName,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(device = "id:pixel_9_pro")
@Composable
fun Settings_Preview() {
    val navigationState = remember {
        com.melendez.caelum.ui.navigation.NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    Appearance(
        navigator = Navigator(navigationState)
    )
}
