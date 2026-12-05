package com.shahi.swipr.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shahi.swipr.domain.model.AccentPreset
import com.shahi.swipr.domain.model.AppSettings
import com.shahi.swipr.domain.model.DisplayFont
import com.shahi.swipr.domain.model.MediaFilter
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.SwipeSensitivity
import com.shahi.swipr.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.swiprDataStore: DataStore<Preferences> by preferencesDataStore(name = "swipr_preferences")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PITCH_BLACK_DARK = booleanPreferencesKey("pitch_black_dark")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val DISPLAY_FONT = stringPreferencesKey("display_font")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SWIPE_SENSITIVITY = stringPreferencesKey("swipe_sensitivity")
        val SWIPE_INDICATOR_ENABLED = booleanPreferencesKey("swipe_indicator_enabled")
        val SHOW_MEDIA_INFO = booleanPreferencesKey("show_media_info")
        val DEFAULT_FILTER = stringPreferencesKey("default_filter")
        val DEFAULT_SORT = stringPreferencesKey("default_sort")
        val INCLUDE_VIDEOS = booleanPreferencesKey("include_videos")
        val INCLUDE_SCREENSHOTS = booleanPreferencesKey("include_screenshots")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AppSettings> = context.swiprDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppSettings(
                themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
                pitchBlackDark = prefs[Keys.PITCH_BLACK_DARK] ?: false,
                accentPreset = enumOrDefault(prefs[Keys.ACCENT_PRESET], AccentPreset.NOTHING_RED),
                customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: "#D71920",
                displayFont = enumOrDefault(prefs[Keys.DISPLAY_FONT], DisplayFont.NTYPE82_HEADLINE),
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                swipeSensitivity = enumOrDefault(prefs[Keys.SWIPE_SENSITIVITY], SwipeSensitivity.NORMAL),
                swipeIndicatorEnabled = prefs[Keys.SWIPE_INDICATOR_ENABLED] ?: true,
                showMediaInfo = prefs[Keys.SHOW_MEDIA_INFO] ?: true,
                defaultFilter = enumOrDefault(prefs[Keys.DEFAULT_FILTER], MediaFilter.ALL),
                defaultSort = enumOrDefault(prefs[Keys.DEFAULT_SORT], MediaSort.NEWEST_FIRST),
                includeVideos = prefs[Keys.INCLUDE_VIDEOS] ?: true,
                includeScreenshots = prefs[Keys.INCLUDE_SCREENSHOTS] ?: true,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.swiprDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPitchBlackDark(enabled: Boolean) {
        context.swiprDataStore.edit { it[Keys.PITCH_BLACK_DARK] = enabled }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.swiprDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setCustomAccentHex(normalizedHex: String) {
        context.swiprDataStore.edit {
            it[Keys.ACCENT_PRESET] = AccentPreset.CUSTOM.name
            it[Keys.CUSTOM_ACCENT_HEX] = normalizedHex
        }
    }

    suspend fun resetAccent() {
        context.swiprDataStore.edit {
            it[Keys.ACCENT_PRESET] = AccentPreset.NOTHING_RED.name
            it[Keys.CUSTOM_ACCENT_HEX] = "#D71920"
        }
    }

    suspend fun setDisplayFont(font: DisplayFont) {
        context.swiprDataStore.edit { it[Keys.DISPLAY_FONT] = font.name }
    }

    suspend fun resetDisplayFont() {
        context.swiprDataStore.edit { it[Keys.DISPLAY_FONT] = DisplayFont.NTYPE82_HEADLINE.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.swiprDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setSwipeSensitivity(sensitivity: SwipeSensitivity) {
        context.swiprDataStore.edit { it[Keys.SWIPE_SENSITIVITY] = sensitivity.name }
    }

    suspend fun setSwipeIndicatorEnabled(enabled: Boolean) {
        context.swiprDataStore.edit { it[Keys.SWIPE_INDICATOR_ENABLED] = enabled }
    }

    suspend fun setShowMediaInfo(enabled: Boolean) {
        context.swiprDataStore.edit { it[Keys.SHOW_MEDIA_INFO] = enabled }
    }

    suspend fun setDefaultFilter(filter: MediaFilter) {
        context.swiprDataStore.edit { it[Keys.DEFAULT_FILTER] = filter.name }
    }

    suspend fun setDefaultSort(sort: MediaSort) {
        context.swiprDataStore.edit { it[Keys.DEFAULT_SORT] = sort.name }
    }

    suspend fun setIncludeVideos(include: Boolean) {
        context.swiprDataStore.edit { it[Keys.INCLUDE_VIDEOS] = include }
    }

    suspend fun setIncludeScreenshots(include: Boolean) {
        context.swiprDataStore.edit { it[Keys.INCLUDE_SCREENSHOTS] = include }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.swiprDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
