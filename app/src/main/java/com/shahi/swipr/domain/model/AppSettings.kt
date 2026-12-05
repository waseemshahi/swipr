package com.shahi.swipr.domain.model

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System default")
}

enum class AccentPreset(val label: String, val hex: String?) {
    NOTHING_RED("Nothing Red", "#D71920"),
    BLUE("Blue", "#2979FF"),
    GREEN("Green", "#00A86B"),
    PURPLE("Purple", "#8B5CF6"),
    ORANGE("Orange", "#FF8C42"),
    YELLOW("Yellow", "#E3B341"),
    PINK("Pink", "#EC4899"),
    MONOCHROME("Monochrome", null),
    CUSTOM("Custom", null)
}

enum class SwipeSensitivity(
    val label: String,
    val distanceThresholdFraction: Float,
    val velocityThresholdPxPerSec: Float
) {
    LOW("Low", 0.38f, 1500f),
    NORMAL("Normal", 0.27f, 1000f),
    HIGH("High", 0.17f, 650f)
}

enum class DisplayFont(val label: String, val previewSample: String) {
    NTYPE82_HEADLINE("NType82 Headline", "Keep what matters"),
    NTYPE82_REGULAR("NType82 Regular", "Keep what matters"),
    COOKIE("Cookie", "Keep what matters"),
    CAVEAT("Caveat", "Keep what matters"),
    PATRICK_HAND("Patrick Hand", "Keep what matters")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pitchBlackDark: Boolean = false,
    val accentPreset: AccentPreset = AccentPreset.NOTHING_RED,
    val customAccentHex: String = "#D71920",
    val displayFont: DisplayFont = DisplayFont.NTYPE82_HEADLINE,
    val hapticsEnabled: Boolean = true,
    val swipeSensitivity: SwipeSensitivity = SwipeSensitivity.NORMAL,
    val swipeIndicatorEnabled: Boolean = true,
    val showMediaInfo: Boolean = true,
    val defaultFilter: MediaFilter = MediaFilter.ALL,
    val defaultSort: MediaSort = MediaSort.NEWEST_FIRST,
    val includeVideos: Boolean = true,
    val includeScreenshots: Boolean = true,
    val onboardingCompleted: Boolean = false
) {
    fun resolveAccentColor(isDarkTheme: Boolean): Color {
        return when (accentPreset) {
            AccentPreset.MONOCHROME -> if (isDarkTheme) Color(0xFFFFFFFF) else Color(0xFF111111)
            AccentPreset.CUSTOM -> HexColorParser.parseColorOrNull(customAccentHex)
                ?: Color(0xFFD71920)
            else -> HexColorParser.parseColorOrNull(accentPreset.hex ?: "#D71920")
                ?: Color(0xFFD71920)
        }
    }
}

sealed interface HexValidationResult {
    data class Valid(val normalizedHex: String, val color: Color) : HexValidationResult
    data class Invalid(val message: String) : HexValidationResult
}

object HexColorParser {
    private val sixDigitHexRegex = Regex("^[0-9A-Fa-f]{6}$")

    fun validate(input: String): HexValidationResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return HexValidationResult.Invalid("Enter a 6-digit color code like #FF5500.")
        }
        val withoutHash = if (trimmed.startsWith("#")) trimmed.substring(1) else trimmed
        if (withoutHash.length != 6) {
            return HexValidationResult.Invalid("Color codes need 6 characters, like #FF5500.")
        }
        if (!sixDigitHexRegex.matches(withoutHash)) {
            return HexValidationResult.Invalid("Use only numbers 0-9 and letters A-F.")
        }
        val normalized = "#${withoutHash.uppercase()}"
        val rgb = withoutHash.toLong(16)
        val color = Color((0xFF000000L or rgb).toInt())
        return HexValidationResult.Valid(normalized, color)
    }

    fun parseColorOrNull(hex: String): Color? {
        return when (val result = validate(hex)) {
            is HexValidationResult.Valid -> result.color
            is HexValidationResult.Invalid -> null
        }
    }
}
