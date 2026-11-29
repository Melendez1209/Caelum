package com.melendez.caelum.util.settings

import com.melendez.caelum.util.settings.DarkThemePreference.Companion.FOLLOW_SYSTEM
import com.melendez.caelum.util.settings.DarkThemePreference.Companion.OFF
import com.melendez.caelum.util.settings.DarkThemePreference.Companion.ON
import org.junit.Assert.assertEquals
import org.junit.Test

class DarkThemePreferenceTest {

    @Test
    fun followSystemUsesSystemDarkTheme() {
        assertEquals(true, DarkThemePreference(FOLLOW_SYSTEM).isDarkTheme(isSystemInDarkTheme = true))
        assertEquals(false, DarkThemePreference(FOLLOW_SYSTEM).isDarkTheme(isSystemInDarkTheme = false))
    }

    @Test
    fun onAlwaysUsesDarkTheme() {
        assertEquals(true, DarkThemePreference(ON).isDarkTheme(isSystemInDarkTheme = true))
        assertEquals(true, DarkThemePreference(ON).isDarkTheme(isSystemInDarkTheme = false))
    }

    @Test
    fun offAlwaysUsesLightTheme() {
        assertEquals(false, DarkThemePreference(OFF).isDarkTheme(isSystemInDarkTheme = true))
        assertEquals(false, DarkThemePreference(OFF).isDarkTheme(isSystemInDarkTheme = false))
    }
}
