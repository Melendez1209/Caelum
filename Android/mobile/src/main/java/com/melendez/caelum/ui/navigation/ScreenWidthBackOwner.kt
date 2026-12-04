package com.melendez.caelum.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.setViewTreeNavigationEventDispatcherOwner

/**
 * Bridges system back events into a private dispatcher whose progress is the finger travel as a
 * fraction of the screen width, rather than the system back affordance progress. NavDisplay only
 * sees this rewritten progress, so its predictive animation follows the finger across the full
 * screen width.
 */
@Composable
internal fun rememberScreenWidthBackOwner(
    parentOwner: NavigationEventDispatcherOwner,
    onExit: () -> Unit,
    predictiveBackEnabled: Boolean = true
): NavigationEventDispatcherOwner {
    val resources = LocalResources.current
    val view = LocalView.current
    val predictiveBackEnabledState = rememberUpdatedState(predictiveBackEnabled)
    val dispatcher =
        remember(onExit) {
            NavigationEventDispatcher { onExit() }
        }
    val owner = remember(dispatcher) {
        ScreenWidthBackOwner(dispatcher)
    }

    // Install the owner on the view tree rather than providing it through a composition local, so
    // that dialogs opened from this tree keep resolving the owner of their own window, and with it
    // their own back handling
    remember(view, owner) {
        view.setViewTreeNavigationEventDispatcherOwner(owner)
    }
    DisposableEffect(view, owner) {
        onDispose { view.setViewTreeNavigationEventDispatcherOwner(null) }
    }

    DisposableEffect(resources, parentOwner, dispatcher) {
        val input = DirectNavigationEventInput()
        dispatcher.addInput(input)

        var startX = 0f
        var swipeEdge = NavigationEvent.EDGE_LEFT

        fun rewritten(event: NavigationEvent, progress: Float) =
            NavigationEvent(
                touchX = event.touchX,
                touchY = event.touchY,
                progress = progress,
                swipeEdge = event.swipeEdge,
                frameTimeMillis = event.frameTimeMillis,
            )

        val bridge =
            object : NavigationEventHandler<NavigationEventInfo>(
                initialInfo = NavigationEventInfo.None,
                isBackEnabled = true,
            ) {
                override fun onBackStarted(event: NavigationEvent) {
                    startX = event.touchX
                    swipeEdge = event.swipeEdge
                    input.backStarted(rewritten(event, 0f))
                }

                override fun onBackProgressed(event: NavigationEvent) {
                    val widthPx = resources.displayMetrics.widthPixels.coerceAtLeast(1)
                    val travelled =
                        if (swipeEdge == NavigationEvent.EDGE_RIGHT) {
                            startX - event.touchX
                        } else {
                            event.touchX - startX
                        }
                    // With predictive back disabled the gesture must not drive the preview, so the
                    // progress is pinned to zero and NavDisplay stays on the current scene until the
                    // gesture completes.
                    val progress =
                        if (predictiveBackEnabledState.value) (travelled / widthPx).coerceIn(0f, 1f)
                        else 0f

                    input.backProgressed(rewritten(event, progress))
                }

                override fun onBackCompleted() {
                    input.backCompleted()
                }

                override fun onBackCancelled() {
                    input.backCancelled()
                }
            }

        // Keep the host default input active by registering the bridge at DEFAULT priority.
        parentOwner.navigationEventDispatcher.addHandler(
            bridge,
            NavigationEventDispatcher.PRIORITY_DEFAULT
        )
        onDispose {
            bridge.remove()
            dispatcher.removeInput(input)
            dispatcher.dispose()
        }
    }

    return owner
}

private class ScreenWidthBackOwner(
    override val navigationEventDispatcher: NavigationEventDispatcher
) : NavigationEventDispatcherOwner
