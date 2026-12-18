package com.melendez.caelum.ui.screens.settings.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.Haptics.confirm
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.theme.seedColorScheme
import io.material.hct.material.hct.Hct
import kotlin.math.roundToInt

private const val MAX_CHROMA = 60f

/**
 * Bottom sheet with hue and chroma sliders for building a custom seed colour. Changes are
 * previewed live and only written to the settings when the user applies them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomColorSheet(
    initialSeedColor: Int,
    paletteStyleIndex: Int,
    contrastLevel: Int,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onApply: (Color) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val haptics = rememberEnabledHaptics()
    val initialHct = remember(initialSeedColor) { Hct.fromInt(initialSeedColor) }
    var hue by rememberSaveable(initialSeedColor) {
        mutableFloatStateOf(initialHct.hue.roundToInt().toFloat())
    }
    var chroma by rememberSaveable(initialSeedColor) {
        mutableFloatStateOf(initialHct.chroma.roundToInt().toFloat().coerceIn(0f, MAX_CHROMA))
    }
    val draftColor = remember(hue, chroma) {
        Color(Hct.from(hue.toDouble(), chroma.toDouble(), 40.0).toInt())
    }
    val draftScheme = remember(draftColor, paletteStyleIndex, contrastLevel, darkTheme) {
        seedColorScheme(
            seedColor = draftColor.toArgb(),
            paletteStyleIndex = paletteStyleIndex,
            contrastLevel = contrastLevel,
            darkTheme = darkTheme
        )
    }
    val hueState = remember(initialSeedColor) {
        SliderState(value = hue, steps = 0, trackRange = 0f..360f)
    }
    val chromaState = remember(initialSeedColor) {
        SliderState(value = chroma, steps = 0, trackRange = 0f..MAX_CHROMA)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.custom_color),
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.custom_color_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            ThemePreviewCard(colorScheme = draftScheme)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.hue),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${hue.roundToInt()}°",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                state = hueState,
                onValueChange = { value ->
                    val rounded = value.roundToInt().coerceIn(0, 360).toFloat()
                    hue = rounded
                    hueState.value = rounded
                },
                thumb = { SliderThumb() },
                track = { HueTrack() },
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.chroma),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${chroma.roundToInt()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                state = chromaState,
                onValueChange = { value ->
                    val rounded = value.roundToInt().coerceIn(0, MAX_CHROMA.toInt()).toFloat()
                    chroma = rounded
                    chromaState.value = rounded
                },
                thumb = { SliderThumb() },
                track = { ChromaTrack(hue = hue) },
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics?.tap()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        haptics?.confirm()
                        onApply(draftColor)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(R.string.apply))
                }
            }
        }
    }
}

@Composable
private fun SliderThumb() {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

@Composable
private fun HueTrack() {
    val colors = remember {
        (0..360 step 30).map { hue ->
            Color(Hct.from(hue.toDouble(), 48.0, 60.0).toInt())
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(colors)),
    )
}

@Composable
private fun ChromaTrack(hue: Float) {
    val colors = remember(hue) {
        listOf(0.0, 10.0, 20.0, 30.0, 40.0, 50.0, 60.0).map { chroma ->
            Color(Hct.from(hue.toDouble(), chroma, 50.0).toInt())
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(colors)),
    )
}
