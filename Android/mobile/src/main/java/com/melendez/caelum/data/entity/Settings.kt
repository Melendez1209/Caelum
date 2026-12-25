package com.melendez.caelum.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.melendez.caelum.util.HistoryViewMode
import com.melendez.caelum.util.settings.DarkThemePreference

@Entity(tableName = "settings")
data class Settings(
    @PrimaryKey
    val id: Int = 1, // Only one record needed
    val darkThemeValue: Int = DarkThemePreference.FOLLOW_SYSTEM,
    val contrastLevel: Int = DarkThemePreference.CONTRAST_STANDARD,
    val isDynamicColorEnabled: Boolean = true,
    val selectedLanguage: String = "",
    val themeColor: Int = 0,
    val paletteStyleIndex: Int = 0,
    val predictiveBackEnabled: Boolean = true,
    val isFirstLogin: Boolean = true,
    // Onboarding / general settings
    val identity: Int = 0,
    val region: String = "",
    val selectedSubjects: String = "",
    // Density of the history list, one of the HistoryViewMode values
    val historyViewMode: Int = HistoryViewMode.DEFAULT.value,
    val currentChatSessionId: Long = 0L,
    val grade: Int = 0,
    val hapticsEnabled: Boolean = true,
    // Privacy: gate sensitive screens behind the system biometric prompt, block screenshots on
    // them, and require verification before sharing marks
    val biometricLockEnabled: Boolean = false,
    val protectedScreens: String = "detail",
    // Minutes the app may stay in the background before the biometric gate asks again
    val lockTimeoutMinutes: Int = 15,
    val secureFlagEnabled: Boolean = false,
    val shareAuthRequired: Boolean = false,
    // Whether uncaught crashes may be reported to Firebase Crashlytics
    val crashReportingEnabled: Boolean = true,
    // Notify when an assistant reply finishes or is interrupted while the student is away from
    // the chat screen
    val chatNotificationEnabled: Boolean = true,
    // Whether the chat's per-message web search toggle was left on
    val searchEnabled: Boolean = false,
    // Receive exam reminders and app announcements over Firebase Cloud Messaging
    val pushNotificationEnabled: Boolean = true
)
