package com.melendez.caelum.util.settings

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.melendez.caelum.R
import com.melendez.caelum.colour.PaletteStyle
import com.melendez.caelum.data.AppDatabase
import com.melendez.caelum.data.entity.Settings
import com.melendez.caelum.data.repository.SettingsRepository
import com.melendez.caelum.util.HistoryViewMode
import com.melendez.caelum.util.biometric.toProtectedScreenString
import com.melendez.caelum.util.crash.CrashReporter
import com.melendez.caelum.util.crash.CrashReportingPreferences
import com.melendez.caelum.util.notification.PushPreferences
import com.melendez.caelum.util.notification.PushTopics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

val paletteStyles = listOf(
    PaletteStyle.TonalSpot,
    PaletteStyle.Spritz,
    PaletteStyle.FruitSalad,
    PaletteStyle.Vibrant,
    PaletteStyle.Monochrome,
    PaletteStyle.Expressive,
    PaletteStyle.Rainbow,
    PaletteStyle.Content,
)

@StringRes
fun paletteStyleNameRes(index: Int): Int = when (index) {
    0 -> R.string.palette_style_tonal_spot
    1 -> R.string.palette_style_spritz
    2 -> R.string.palette_style_fruit_salad
    3 -> R.string.palette_style_vibrant
    4 -> R.string.palette_style_monochrome
    5 -> R.string.palette_style_expressive
    6 -> R.string.palette_style_rainbow
    7 -> R.string.palette_style_content
    else -> R.string.palette_style_tonal_spot
}

/** Contrast options in dropdown order, matching the Theme Builder Standard / Medium / High steps. */
val contrastLevels = listOf(
    DarkThemePreference.CONTRAST_STANDARD,
    DarkThemePreference.CONTRAST_MEDIUM,
    DarkThemePreference.CONTRAST_HIGH,
)

val subjectKeys = listOf(
    "physics",
    "chemistry",
    "biology",
    "political",
    "history",
    "geography",
    "pe"
)

/**
 * Every subject that can be scored in an exam, in display order for the input and detail screens.
 */
val examSubjectKeys = listOf(
    "chinese",
    "maths",
    "foreign_language",
    "physics",
    "chemistry",
    "biology",
    "political",
    "history",
    "geography",
    "pe"
)

/**
 * Maps a subject key from either [subjectKeys] or [examSubjectKeys] to its display string. Unknown
 * keys fall back to PE, matching the historical behaviour of the onboarding selector.
 */
fun subjectKeyToStringResource(key: String): Int = when (key) {
    "chinese" -> R.string.chinese
    "maths" -> R.string.maths
    "foreign_language" -> R.string.foreign_language
    "physics" -> R.string.physics
    "chemistry" -> R.string.chemistry
    "biology" -> R.string.biology
    "political" -> R.string.political
    "history" -> R.string.history_subject
    "geography" -> R.string.geography
    else -> R.string.pe
}

fun String.toSubjectKeySet(): Set<String> =
    if (isEmpty()) emptySet() else split(',').filter { it.isNotEmpty() }.toSet()

fun Set<String>.toSubjectString(): String = joinToString(",")

class PreferenceUtil(application: Application) : AndroidViewModel(application) {
    val repository: SettingsRepository
    val settings: Flow<Settings?>

    /** Region text lives here so the field keeps cursor state across recompositions. */
    val regionState = TextFieldState(
        onTextChanged = { text -> updateRegion(text.toString()) }
    )
    private var regionLoaded = false
    private var pushStateLoaded = false
    private var crashStateLoaded = false

    init {
        val settingsDao = AppDatabase.getDatabase(application).settingsDao()
        repository = SettingsRepository(settingsDao)
        settings = repository.settings
        viewModelScope.launch {
            settings.collect { stored ->
                if (stored != null && !pushStateLoaded) {
                    pushStateLoaded = true
                    // The messaging service reads the cache synchronously, so seed it from the table
                    // and make the topic match whatever the student last chose
                    PushPreferences.cacheEnabled(getApplication(), stored.pushNotificationEnabled)
                    PushTopics.apply(stored.pushNotificationEnabled)
                }
                if (!regionLoaded && stored != null) {
                    regionLoaded = true
                    if (stored.region.isNotEmpty()) {
                        regionState.setTextAndPlaceCursorAtEnd(stored.region)
                    }
                }
                if (!crashStateLoaded && stored != null) {
                    crashStateLoaded = true
                    // Crashlytics reads the cache before this flow is collected, so keep the two in
                    // step in case the stored row was written by an older build
                    CrashReportingPreferences.cacheEnabled(
                        getApplication(),
                        stored.crashReportingEnabled
                    )
                }
            }
        }
    }

    fun modifyDarkThemePreference(
        darkThemeValue: Int,
        contrastLevel: Int
    ) {
        viewModelScope.launch {
            repository.updateDarkMode(darkThemeValue)
            repository.updateContrastLevel(contrastLevel)
        }
    }

    fun switchDynamicColor(enabled: Boolean = false) {
        viewModelScope.launch {
            repository.updateDynamicColor(enabled)
        }
    }

    fun modifyThemeSeedColor(color: Int, paletteStyle: Int) {
        viewModelScope.launch {
            repository.updateThemeColor(color)
            repository.updatePaletteStyle(paletteStyle)
        }
    }

    fun updateLanguage(language: String) {
        viewModelScope.launch {
            repository.updateLanguage(language)
        }
    }

    fun setFirstLogin(isFirstLogin: Boolean) {
        viewModelScope.launch {
            repository.updateFirstLogin(isFirstLogin)
        }
    }

    // Predictive back gesture settings method
    fun setPredictiveBackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePredictiveBack(enabled)
        }
    }

    fun updateIdentity(identity: Int) {
        viewModelScope.launch {
            repository.updateIdentity(identity)
        }
    }

    fun updateRegion(region: String) {
        viewModelScope.launch {
            repository.updateRegion(region)
        }
    }

    fun updateSelectedSubjects(subjects: Set<String>) {
        viewModelScope.launch {
            repository.updateSelectedSubjects(subjects.toSubjectString())
        }
    }

    fun updateGrade(grade: Int) {
        viewModelScope.launch {
            repository.updateGrade(grade)
        }
    }

    fun updateHistoryViewMode(mode: HistoryViewMode) {
        viewModelScope.launch {
            repository.updateHistoryViewMode(mode.value)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateHapticsEnabled(enabled)
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateBiometricLock(enabled)
            // Sharing checks depend on the biometric lock, so turning the lock off clears them
            if (!enabled) repository.updateShareAuth(false)
        }
    }

    fun setProtectedScreens(screens: Set<String>) {
        viewModelScope.launch {
            repository.updateProtectedScreens(screens.toProtectedScreenString())
        }
    }

    fun setLockTimeoutMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateLockTimeout(minutes)
        }
    }

    fun setSecureFlagEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSecureFlag(enabled)
        }
    }

    fun setShareAuthRequired(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateShareAuth(enabled)
        }
    }

    fun setCrashReportingEnabled(enabled: Boolean) {
        // Crashlytics reads the cache in App.onCreate, before the settings flow has been collected
        CrashReportingPreferences.cacheEnabled(getApplication(), enabled)
        CrashReporter.applyPreference(getApplication(), enabled)
        viewModelScope.launch { repository.updateCrashReportingEnabled(enabled) }
    }

    fun setChatNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateChatNotificationEnabled(enabled)
        }
    }

    fun setPushNotificationEnabled(enabled: Boolean) {
        // The messaging service reads the cache synchronously, before any settings flow is collected
        PushPreferences.cacheEnabled(getApplication(), enabled)
        PushTopics.apply(enabled)
        viewModelScope.launch { repository.updatePushNotificationEnabled(enabled) }
    }
}

data class DarkThemePreference(
    val darkThemeValue: Int = FOLLOW_SYSTEM,
    val contrastLevel: Int = CONTRAST_STANDARD,
) {
    companion object {
        const val FOLLOW_SYSTEM = 1
        const val ON = 2
        const val OFF = 3

        // Material 3 contrast levels, matching the Theme Builder Standard / Medium / High steps.
        const val CONTRAST_STANDARD = 0
        const val CONTRAST_MEDIUM = 1
        const val CONTRAST_HIGH = 2
    }

    fun isDarkTheme(isSystemInDarkTheme: Boolean): Boolean {
        return if (darkThemeValue == FOLLOW_SYSTEM) isSystemInDarkTheme else darkThemeValue == ON
    }

    @Composable
    fun getDarkThemeDesc(): String {
        return when (darkThemeValue) {
            FOLLOW_SYSTEM -> stringResource(R.string.follow_system)
            ON -> stringResource(R.string.on)
            else -> stringResource(R.string.off)
        }
    }
}
