package com.melendez.caelum.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.melendez.caelum.data.entity.Settings
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun getSettings(): Flow<Settings?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun getSettingsSync(): Settings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateSettings(settings: Settings)

    @Query("UPDATE settings SET darkThemeValue = :darkThemeValue WHERE id = 1")
    suspend fun updateDarkMode(darkThemeValue: Int)

    @Query("UPDATE settings SET contrastLevel = :level WHERE id = 1")
    suspend fun updateContrastLevel(level: Int)

    @Query("UPDATE settings SET isDynamicColorEnabled = :isDynamicColor WHERE id = 1")
    suspend fun updateDynamicColor(isDynamicColor: Boolean)

    @Query("UPDATE settings SET selectedLanguage = :language WHERE id = 1")
    suspend fun updateLanguage(language: String)

    @Query("UPDATE settings SET themeColor = :color WHERE id = 1")
    suspend fun updateThemeColor(color: Int)

    @Query("UPDATE settings SET paletteStyleIndex = :index WHERE id = 1")
    suspend fun updatePaletteStyle(index: Int)

    // Predictive back gesture related queries
    @Query("UPDATE settings SET predictiveBackEnabled = :enabled WHERE id = 1")
    suspend fun updatePredictiveBack(enabled: Boolean)

    // First login tracking
    @Query("UPDATE settings SET isFirstLogin = :isFirstLogin WHERE id = 1")
    suspend fun updateFirstLogin(isFirstLogin: Boolean)

    @Query("UPDATE settings SET identity = :identity WHERE id = 1")
    suspend fun updateIdentity(identity: Int)

    @Query("UPDATE settings SET region = :region WHERE id = 1")
    suspend fun updateRegion(region: String)

    @Query("UPDATE settings SET selectedSubjects = :subjects WHERE id = 1")
    suspend fun updateSelectedSubjects(subjects: String)

    @Query("UPDATE settings SET historyViewMode = :mode WHERE id = 1")
    suspend fun updateHistoryViewMode(mode: Int)

    @Query("UPDATE settings SET currentChatSessionId = :sessionId WHERE id = 1")
    suspend fun updateCurrentChatSession(sessionId: Long)

    @Query("UPDATE settings SET grade = :grade WHERE id = 1")
    suspend fun updateGrade(grade: Int)

    @Query("UPDATE settings SET hapticsEnabled = :enabled WHERE id = 1")
    suspend fun updateHapticsEnabled(enabled: Boolean)

    @Query("UPDATE settings SET biometricLockEnabled = :enabled WHERE id = 1")
    suspend fun updateBiometricLock(enabled: Boolean)

    @Query("UPDATE settings SET protectedScreens = :screens WHERE id = 1")
    suspend fun updateProtectedScreens(screens: String)

    @Query("UPDATE settings SET lockTimeoutMinutes = :minutes WHERE id = 1")
    suspend fun updateLockTimeout(minutes: Int)

    @Query("UPDATE settings SET secureFlagEnabled = :enabled WHERE id = 1")
    suspend fun updateSecureFlag(enabled: Boolean)

    @Query("UPDATE settings SET shareAuthRequired = :enabled WHERE id = 1")
    suspend fun updateShareAuth(enabled: Boolean)

    @Query("UPDATE settings SET crashReportingEnabled = :enabled WHERE id = 1")
    suspend fun updateCrashReportingEnabled(enabled: Boolean)

    @Query("UPDATE settings SET chatNotificationEnabled = :enabled WHERE id = 1")
    suspend fun updateChatNotificationEnabled(enabled: Boolean)

    @Query("UPDATE settings SET pushNotificationEnabled = :enabled WHERE id = 1")
    suspend fun updatePushNotificationEnabled(enabled: Boolean)

    @Query("UPDATE settings SET searchEnabled = :enabled WHERE id = 1")
    suspend fun updateSearchEnabled(enabled: Boolean)
}
