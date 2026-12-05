package com.shahi.swipr.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.shahi.swipr.R
import com.shahi.swipr.domain.model.AppSettings
import com.shahi.swipr.domain.model.DisplayFont
import com.shahi.swipr.domain.model.ThemeMode

object SwiprFonts {
    val Inter = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold)
    )

    val NType82Headline = FontFamily(
        Font(R.font.ntype82_headline, FontWeight.Normal),
        Font(R.font.ntype82_headline, FontWeight.Medium),
        Font(R.font.ntype82_headline, FontWeight.SemiBold)
    )

    val NType82Regular = FontFamily(
        Font(R.font.ntype82_regular, FontWeight.Normal),
        Font(R.font.ntype82_regular, FontWeight.Medium),
        Font(R.font.ntype82_regular, FontWeight.SemiBold)
    )

    val Cookie = FontFamily(
        Font(R.font.cookie_regular, FontWeight.Normal),
        Font(R.font.cookie_regular, FontWeight.Medium),
        Font(R.font.cookie_regular, FontWeight.SemiBold)
    )

    val Caveat = FontFamily(
        Font(R.font.caveat_regular, FontWeight.Normal),
        Font(R.font.caveat_regular, FontWeight.Medium),
        Font(R.font.caveat_semibold, FontWeight.SemiBold)
    )

    val PatrickHand = FontFamily(
        Font(R.font.patrick_hand_regular, FontWeight.Normal),
        Font(R.font.patrick_hand_regular, FontWeight.Medium),
        Font(R.font.patrick_hand_regular, FontWeight.SemiBold)
    )

    fun fontFamilyFor(displayFont: DisplayFont): FontFamily {
        return when (displayFont) {
            DisplayFont.NTYPE82_HEADLINE -> NType82Headline
            DisplayFont.NTYPE82_REGULAR -> NType82Regular
            DisplayFont.COOKIE -> Cookie
            DisplayFont.CAVEAT -> Caveat
            DisplayFont.PATRICK_HAND -> PatrickHand
        }
    }
}

@Immutable
data class SwiprColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val destructive: Color,
    val onDestructive: Color
)

@Immutable
data class SwiprDisplayStyle(
    val displayFont: DisplayFont = DisplayFont.NTYPE82_HEADLINE,
    val displayFontFamily: FontFamily = SwiprFonts.NType82Headline,
    val bodyFontFamily: FontFamily = SwiprFonts.Inter,
    val reducedMotion: Boolean = false
)

val LocalSwiprColors = staticCompositionLocalOf {
    SwiprColors(
        isDark = true,
        background = Color(0xFF101010),
        surface = Color(0xFF191919),
        surfaceSubtle = Color(0xFF232323),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF999999),
        border = Color(0xFF303030),
        accent = Color(0xFFD71920),
        onAccent = Color(0xFFFFFFFF),
        destructive = Color(0xFFFF4D4D),
        onDestructive = Color(0xFF101010)
    )
}

val LocalSwiprDisplayStyle = staticCompositionLocalOf {
    SwiprDisplayStyle()
}

object SwiprTheme {
    val colors: SwiprColors
        @Composable
        get() = LocalSwiprColors.current

    val displayStyle: SwiprDisplayStyle
        @Composable
        get() = LocalSwiprDisplayStyle.current
}

private fun buildSwiprTypography(displayFamily: FontFamily): Typography {
    return Typography(
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = 0.4.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = 0.3.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.2.sp
        ),
        titleLarge = TextStyle(
            fontFamily = SwiprFonts.Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = 25.sp
        ),
        titleMedium = TextStyle(
            fontFamily = SwiprFonts.Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 21.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = SwiprFonts.Inter,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = SwiprFonts.Inter,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = SwiprFonts.Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.6.sp
        ),
        labelMedium = TextStyle(
            fontFamily = SwiprFonts.Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.7.sp
        ),
        labelSmall = TextStyle(
            fontFamily = SwiprFonts.Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.6.sp
        )
    )
}

@Composable
fun SwiprTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val targetAccent = settings.resolveAccentColor(isDarkTheme = isDark)
    val targetDestructive = if (isDark) Color(0xFFFF4D4D) else Color(0xFFB91C1C)
    val targetBg = when {
        !isDark -> Color(0xFFF5F5F5)
        settings.pitchBlackDark -> Color(0xFF000000)
        else -> Color(0xFF141416)
    }
    val targetSurface = when {
        !isDark -> Color(0xFFFFFFFF)
        settings.pitchBlackDark -> Color(0xFF0B0B0C)
        else -> Color(0xFF1E1E21)
    }
    val targetSurfaceSubtle = when {
        !isDark -> Color(0xFFEBEBEB)
        settings.pitchBlackDark -> Color(0xFF161618)
        else -> Color(0xFF29292D)
    }
    val targetTextPrimary = if (isDark) Color(0xFFFFFFFF) else Color(0xFF111111)
    val targetTextSecondary = when {
        !isDark -> Color(0xFF777777)
        settings.pitchBlackDark -> Color(0xFF96969C)
        else -> Color(0xFF9E9EA6)
    }
    val targetBorder = when {
        !isDark -> Color(0xFFDDDDDD)
        settings.pitchBlackDark -> Color(0xFF242426)
        else -> Color(0xFF34343A)
    }

    val animDuration = if (reducedMotion) 0 else 240
    val colorSpec = tween<Color>(durationMillis = animDuration)

    val accent by animateColorAsState(targetAccent, colorSpec, label = "accent")
    val background by animateColorAsState(targetBg, colorSpec, label = "background")
    val surface by animateColorAsState(targetSurface, colorSpec, label = "surface")
    val surfaceSubtle by animateColorAsState(targetSurfaceSubtle, colorSpec, label = "surfaceSubtle")
    val textPrimary by animateColorAsState(targetTextPrimary, colorSpec, label = "textPrimary")
    val textSecondary by animateColorAsState(targetTextSecondary, colorSpec, label = "textSecondary")
    val border by animateColorAsState(targetBorder, colorSpec, label = "border")
    val destructive by animateColorAsState(targetDestructive, colorSpec, label = "destructive")

    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF111111) else Color(0xFFFFFFFF)
    val onDestructive = if (destructive.luminance() > 0.45f) Color(0xFF111111) else Color(0xFFFFFFFF)

    val swiprColors = SwiprColors(
        isDark = isDark,
        background = background,
        surface = surface,
        surfaceSubtle = surfaceSubtle,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        border = border,
        accent = accent,
        onAccent = onAccent,
        destructive = destructive,
        onDestructive = onDestructive
    )

    val displayFamily = SwiprFonts.fontFamilyFor(settings.displayFont)
    val displayStyle = SwiprDisplayStyle(
        displayFont = settings.displayFont,
        displayFontFamily = displayFamily,
        bodyFontFamily = SwiprFonts.Inter,
        reducedMotion = reducedMotion
    )

    val materialColors = if (isDark) {
        darkColorScheme(
            primary = swiprColors.accent,
            onPrimary = swiprColors.onAccent,
            background = swiprColors.background,
            onBackground = swiprColors.textPrimary,
            surface = swiprColors.surface,
            onSurface = swiprColors.textPrimary,
            surfaceVariant = swiprColors.surfaceSubtle,
            onSurfaceVariant = swiprColors.textSecondary,
            outline = swiprColors.border,
            error = swiprColors.destructive,
            onError = swiprColors.onDestructive
        )
    } else {
        lightColorScheme(
            primary = swiprColors.accent,
            onPrimary = swiprColors.onAccent,
            background = swiprColors.background,
            onBackground = swiprColors.textPrimary,
            surface = swiprColors.surface,
            onSurface = swiprColors.textPrimary,
            surfaceVariant = swiprColors.surfaceSubtle,
            onSurfaceVariant = swiprColors.textSecondary,
            outline = swiprColors.border,
            error = swiprColors.destructive,
            onError = swiprColors.onDestructive
        )
    }

    val typography = remember(displayFamily) { buildSwiprTypography(displayFamily) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalSwiprColors provides swiprColors,
        LocalSwiprDisplayStyle provides displayStyle
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = typography,
            content = content
        )
    }
}
