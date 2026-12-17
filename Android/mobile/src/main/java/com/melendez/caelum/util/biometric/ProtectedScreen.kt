package com.melendez.caelum.util.biometric

/**
 * Screens that can be protected by the biometric gate. The stored value is a comma separated list
 * of these keys, so adding a screen only needs a new entry here and a row in the settings page.
 */
object ProtectedScreen {
    const val DETAIL = "detail"
    const val HISTORY = "history"
    const val PROPHETS = "prophets"

    val all = listOf(DETAIL, HISTORY, PROPHETS)
}

fun String.toProtectedScreenSet(): Set<String> =
    if (isEmpty()) emptySet() else split(',').filter { it.isNotEmpty() }.toSet()

fun Set<String>.toProtectedScreenString(): String = joinToString(",")