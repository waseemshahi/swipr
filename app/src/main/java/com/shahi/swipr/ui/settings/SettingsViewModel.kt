package com.shahi.swipr.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shahi.swipr.data.repository.MediaRepository
import com.shahi.swipr.data.repository.SettingsRepository
import com.shahi.swipr.domain.model.AccentPreset
import com.shahi.swipr.domain.model.AppSettings
import com.shahi.swipr.domain.model.DisplayFont
import com.shahi.swipr.domain.model.HexColorParser
import com.shahi.swipr.domain.model.HexValidationResult
import com.shahi.swipr.domain.model.MediaFilter
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.SessionStats
import com.shahi.swipr.domain.model.SwipeSensitivity
import com.shahi.swipr.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val stats: SessionStats = SessionStats(),
    val customHexInput: String = "#D71920",
    val hexError: String? = null,
    val previewAccentHex: String? = null,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val hexInputFlow = MutableStateFlow<String?>(null)
    private val hexErrorFlow = MutableStateFlow<String?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val statsFlow = combine(
        mediaRepository.discoveredMedia,
        mediaRepository.decisionsMapFlow
    ) { discovered, decisions ->
        MediaRepository.computeStats(discovered, decisions)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        statsFlow,
        hexInputFlow,
        hexErrorFlow,
        statusMessageFlow
    ) { settings, stats, hexInputOpt, hexError, statusMessage ->
        val input = hexInputOpt ?: settings.customAccentHex
        val validation = HexColorParser.validate(input)
        val previewHex = (validation as? HexValidationResult.Valid)?.normalizedHex

        SettingsUiState(
            settings = settings,
            stats = stats,
            customHexInput = input,
            hexError = hexError,
            previewAccentHex = previewHex,
            statusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setPitchBlackDark(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setPitchBlackDark(enabled) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch {
            hexErrorFlow.value = null
            settingsRepository.setAccentPreset(preset)
        }
    }

    fun onCustomHexInputChanged(value: String) {
        val cleaned = value.take(7)
        hexInputFlow.value = cleaned
        hexErrorFlow.value = when (val result = HexColorParser.validate(cleaned)) {
            is HexValidationResult.Valid -> null
            is HexValidationResult.Invalid -> if (cleaned.isEmpty()) null else result.message
        }
    }

    fun applyCustomHex() {
        val currentInput = hexInputFlow.value ?: uiState.value.settings.customAccentHex
        when (val result = HexColorParser.validate(currentInput)) {
            is HexValidationResult.Valid -> {
                hexInputFlow.value = result.normalizedHex
                hexErrorFlow.value = null
                viewModelScope.launch {
                    settingsRepository.setCustomAccentHex(result.normalizedHex)
                    statusMessageFlow.value = "Accent color updated to ${result.normalizedHex}."
                }
            }
            is HexValidationResult.Invalid -> {
                hexErrorFlow.value = result.message
            }
        }
    }

    fun resetAccent() {
        hexInputFlow.value = "#D71920"
        hexErrorFlow.value = null
        viewModelScope.launch {
            settingsRepository.resetAccent()
            statusMessageFlow.value = "Accent color reset to Nothing Red."
        }
    }

    fun setDisplayFont(font: DisplayFont) {
        viewModelScope.launch {
            settingsRepository.setDisplayFont(font)
        }
    }

    fun resetDisplayFont() {
        viewModelScope.launch {
            settingsRepository.resetDisplayFont()
            statusMessageFlow.value = "Display font reset to NType82 Headline."
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setSwipeSensitivity(sensitivity: SwipeSensitivity) {
        viewModelScope.launch { settingsRepository.setSwipeSensitivity(sensitivity) }
    }

    fun setSwipeIndicatorEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSwipeIndicatorEnabled(enabled) }
    }

    fun setShowMediaInfo(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowMediaInfo(enabled) }
    }

    fun setDefaultFilter(filter: MediaFilter) {
        viewModelScope.launch { settingsRepository.setDefaultFilter(filter) }
    }

    fun setDefaultSort(sort: MediaSort) {
        viewModelScope.launch { settingsRepository.setDefaultSort(sort) }
    }

    fun setIncludeVideos(include: Boolean) {
        viewModelScope.launch { settingsRepository.setIncludeVideos(include) }
    }

    fun setIncludeScreenshots(include: Boolean) {
        viewModelScope.launch { settingsRepository.setIncludeScreenshots(include) }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            mediaRepository.resetAllProgress()
            statusMessageFlow.value = "Organization progress reset."
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }
}
