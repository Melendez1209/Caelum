package com.melendez.caelum.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Semantic wrappers around the platform haptic constants, so call sites read as the interaction
 * they belong to. All entry points use the official Compose feedback types, which degrade to a
 * light effect on devices without dedicated ones.
 */
object Haptics {
    /** A light touch for navigation and completed events. */
    fun HapticFeedback.tap() = performHapticFeedback(HapticFeedbackType.KeyboardTap)

    /** Moving between discrete choices, such as a radio group. */
    fun HapticFeedback.select() = performHapticFeedback(HapticFeedbackType.SegmentTick)

    /** Toggling a switch, with a distinct effect for each end state. */
    fun HapticFeedback.toggle(enabled: Boolean) =
        performHapticFeedback(
            if (enabled) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
        )

    /** Committing an action, such as saving scores or sending a message. */
    fun HapticFeedback.confirm() = performHapticFeedback(HapticFeedbackType.Confirm)

    /** A rejected or failed interaction, such as a location lookup that came back empty. */
    fun HapticFeedback.reject() = performHapticFeedback(HapticFeedbackType.Reject)

    /** Starting a long-press action, such as entering multiselect. */
    fun HapticFeedback.longPress() = performHapticFeedback(HapticFeedbackType.LongPress)
}

/**
 * Returns the ambient haptic feedback provider while the setting is enabled, or null when haptics
 * are switched off, so call sites can simply invoke `haptics?.tap()`.
 */
@Composable
fun rememberEnabledHaptics(): HapticFeedback? =
    if (LocalHapticsEnabled.current) LocalHapticFeedback.current else null
