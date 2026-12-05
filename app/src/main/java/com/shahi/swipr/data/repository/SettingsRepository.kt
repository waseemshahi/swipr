package com.shahi.swipr.data.repository

import com.shahi.swipr.data.datastore.SettingsDataStore
import com.shahi.swipr.domain.model.AccentPreset
import com.shahi.swipr.domain.model.AppSettings
import com.shahi.swipr.domain.model.DisplayFont
import com.shahi.swipr.domain.model.MediaFilter
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.SwipeSensitivity
import com.shahi.swipr.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {
    val settings: Flow<AppSettings> = dataStore.settingsFlow

    suspend fun setThemeMode(mode: ThemeMode) = dataStore.setThemeMode(mode)
    suspend fun setPitchBlackDark(enabled: Boolean) = dataStore.setPitchBlackDark(enabled)
    suspend fun setAccentPreset(preset: AccentPreset) = dataStore.setAccentPreset(preset)
    suspend fun setCustomAccentHex(normalizedHex: String) = dataStore.setCustomAccentHex(normalizedHex)
    suspend fun resetAccent() = dataStore.resetAccent()
    suspend fun setDisplayFont(font: DisplayFont) = dataStore.setDisplayFont(font)
    suspend fun resetDisplayFont() = dataStore.resetDisplayFont()
    suspend fun setHapticsEnabled(enabled: Boolean) = dataStore.setHapticsEnabled(enabled)
    suspend fun setSwipeSensitivity(sensitivity: SwipeSensitivity) = dataStore.setSwipeSensitivity(sensitivity)
    suspend fun setSwipeIndicatorEnabled(enabled: Boolean) = dataStore.setSwipeIndicatorEnabled(enabled)
    suspend fun setShowMediaInfo(enabled: Boolean) = dataStore.setShowMediaInfo(enabled)
    suspend fun setDefaultFilter(filter: MediaFilter) = dataStore.setDefaultFilter(filter)
    suspend fun setDefaultSort(sort: MediaSort) = dataStore.setDefaultSort(sort)
    suspend fun setIncludeVideos(include: Boolean) = dataStore.setIncludeVideos(include)
    suspend fun setIncludeScreenshots(include: Boolean) = dataStore.setIncludeScreenshots(include)
    suspend fun setOnboardingCompleted(completed: Boolean) = dataStore.setOnboardingCompleted(completed)
}
