package com.melendez.caelum.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy

/**
 * The content key of the scene the back stack is currently settled on. NavDisplay renders the
 * outgoing scene above the incoming one for the duration of a pop, so the key lets a scene tell
 * whether it is the one being moved towards.
 */
internal val LocalCurrentSceneKey = compositionLocalOf<Any?> { null }

/**
 * A [SceneDecoratorStrategy] that blocks pointer input on every scene that is not the current
 * scene of the back stack.
 *
 * During a pop the outgoing scene is drawn above the incoming one and stays in the composition
 * until its exit animation is disposed. A tap landing in that window would otherwise be delivered
 * to the screen that has already been dismissed, so the outgoing scene is made non-interactive.
 */
internal fun inactiveSceneInputLock(): SceneDecoratorStrategy<NavKey> =
    SceneDecoratorStrategy { scene ->
        object : Scene<NavKey> by scene {
            override val content: @Composable () -> Unit = {
                val currentKey = LocalCurrentSceneKey.current
                val isActive = currentKey == null || scene.key == currentKey
                Box(
                    modifier =
                        if (isActive) {
                            Modifier
                        } else {
                            Modifier.pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        // Consume every change in the initial pass so the controls
                                        // hosted by the outgoing scene never see an unconsumed tap
                                        awaitPointerEvent(PointerEventPass.Initial)
                                            .changes
                                            .forEach { it.consume() }
                                    }
                                }
                            }
                        }
                ) { scene.content() }
            }
        }
    }
