package com.melendez.caelum.ui.screens

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed class Screens : NavKey {
    @Serializable
    data object Main : NavKey

    @Serializable
    data object Settings : NavKey

    @Serializable
    data object General : NavKey

    @Serializable
    data object Appearance : NavKey

    @Serializable
    data object Language : NavKey

    @Serializable
    data class DRP(
        val examId: Long = 0L,
        val startDate: Long = 0L,
        val endDate: Long = 0L
    ) : NavKey

    @Serializable
    data class Inputting(
        val startDate: Long = 0L,
        val endDate: Long = 0L,
        val examId: Long = 0L
    ) : NavKey

    @Serializable
    data object About : NavKey

    @Serializable
    data object Signin : NavKey

    /** Exam detail screen for the single exam identified by [examId]. */
    @Serializable
    data class Detail(val examId: Long = 0L) : NavKey

    /** Assistant chat. A non-zero [examId] links the session to that exam's scores, and a non-zero
     * [sessionId] opens that conversation (used when the student taps a reply notification). */
    @Serializable
    data class Prophets(val examId: Long = 0L, val sessionId: Long = 0L) : NavKey

    @Serializable
    data object LlmSettings : NavKey

    @Serializable
    data object Privacy : NavKey

    @Serializable
    data object Biometric : NavKey

    @Serializable
    data object Credits : NavKey

    @Serializable
    data object Guide : NavKey
}
