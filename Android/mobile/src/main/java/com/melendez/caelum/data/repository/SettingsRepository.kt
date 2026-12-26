package com.melendez.caelum.data.repository

import com.melendez.caelum.data.dao.SettingsDao
import com.melendez.caelum.data.entity.Settings
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val settingsDao: SettingsDao) {

    val settings: Flow<Settings?> = settingsDao.getSettings()

    suspend fun currentSettings(): Settings? = settingsDao.getSettingsSync()

    suspend fun initializeSettings() {
        // Check if settings exist, if not create default settings
        val existingSettings = settingsDao.getSettingsSync()
        if (existingSettings == null) {
            // Create default settings with id = 1
            val defaultSettings = Settings()
            settingsDao.updateSettings(defaultSettings)
        }
    }

    suspend fun updateDarkMode(isDarkMode: Int) {
        settingsDao.updateDarkMode(isDarkMode)
    }

    suspend fun updateContrastLevel(level: Int) {
        settingsDao.updateContrastLevel(level)
    }

    suspend fun updateDynamicColor(isDynamicColor: Boolean) {
        settingsDao.updateDynamicColor(isDynamicColor)
    }

    suspend fun updateThemeColor(color: Int) {
        settingsDao.updateThemeColor(color)
    }

    suspend fun updatePaletteStyle(index: Int) {
        settingsDao.updatePaletteStyle(index)
    }

    suspend fun updatePredictiveBack(enabled: Boolean) {
        settingsDao.updatePredictiveBack(enabled)
    }

    suspend fun updateLanguage(language: String) {
        settingsDao.updateLanguage(language)
    }

    suspend fun updateFirstLogin(isFirstLogin: Boolean) {
        settingsDao.updateFirstLogin(isFirstLogin)
    }

    suspend fun updateIdentity(identity: Int) {
        settingsDao.updateIdentity(identity)
    }

    suspend fun updateRegion(region: String) {
        settingsDao.updateRegion(region)
    }

    suspend fun updateSelectedSubjects(subjects: String) {
        settingsDao.updateSelectedSubjects(subjects)
    }

    suspend fun updateHistoryViewMode(mode: Int) {
        settingsDao.updateHistoryViewMode(mode)
    }

    suspend fun updateCurrentChatSession(sessionId: Long) {
        settingsDao.updateCurrentChatSession(sessionId)
    }

    suspend fun updateGrade(grade: Int) {
        settingsDao.updateGrade(grade)
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        settingsDao.updateHapticsEnabled(enabled)
    }

    suspend fun updateBiometricLock(enabled: Boolean) {
        settingsDao.updateBiometricLock(enabled)
    }

    suspend fun updateProtectedScreens(screens: String) {
        settingsDao.updateProtectedScreens(screens)
    }

    suspend fun updateLockTimeout(minutes: Int) {
        settingsDao.updateLockTimeout(minutes)
    }

    suspend fun updateSecureFlag(enabled: Boolean) {
        settingsDao.updateSecureFlag(enabled)
    }

    suspend fun updateShareAuth(enabled: Boolean) {
        settingsDao.updateShareAuth(enabled)
    }

    suspend fun updateCrashReportingEnabled(enabled: Boolean) {
        settingsDao.updateCrashReportingEnabled(enabled)
    }

    suspend fun updateChatNotificationEnabled(enabled: Boolean) {
        settingsDao.updateChatNotificationEnabled(enabled)
    }

    suspend fun updatePushNotificationEnabled(enabled: Boolean) {
        settingsDao.updatePushNotificationEnabled(enabled)
    }

    suspend fun updateSearchEnabled(enabled: Boolean) {
        settingsDao.updateSearchEnabled(enabled)
    }
}
