package com.melendez.caelum.ui.components

import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Blocks screenshots and recent-app previews while the content is on screen. The window flag is
 * reference counted, because several protected screens can stay composed at the same time.
 */
@Composable
fun SecureScreen(enabled: Boolean, content: @Composable () -> Unit) {
    val window = LocalActivity.current?.window
    val active = enabled && window != null

    DisposableEffect(window, active) {
        if (active) {
            window.let { SecureFlagController.acquire(it) }
        }
        onDispose {
            if (active) {
                window.let { SecureFlagController.release(it) }
            }
        }
    }

    content()
}

/** Reference-counted access to the window's FLAG_SECURE. */
internal object SecureFlagController {

    private var active = 0

    fun acquire(window: Window) {
        active++
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    fun release(window: Window) {
        active = (active - 1).coerceAtLeast(0)
        if (active == 0) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}