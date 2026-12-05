package com.shahi.swipr.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahi.swipr.BuildConfig
import com.shahi.swipr.R
import com.shahi.swipr.domain.model.AccentPreset
import com.shahi.swipr.domain.model.DisplayFont
import com.shahi.swipr.domain.model.HexColorParser
import com.shahi.swipr.domain.model.MediaFilter
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.SwipeSensitivity
import com.shahi.swipr.domain.model.ThemeMode
import com.shahi.swipr.ui.components.DisplayHeading
import com.shahi.swipr.ui.components.SmallQrCode
import com.shahi.swipr.ui.components.UniformOptionGrid
import com.shahi.swipr.ui.components.pressBounce
import com.shahi.swipr.ui.theme.SwiprFonts
import com.shahi.swipr.ui.theme.SwiprTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPitchBlackDark: (Boolean) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onCustomHexChange: (String) -> Unit,
    onApplyCustomHex: () -> Unit,
    onResetAccent: () -> Unit,
    onSetDisplayFont: (DisplayFont) -> Unit,
    onResetDisplayFont: () -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetSensitivity: (SwipeSensitivity) -> Unit,
    onSetSwipeIndicator: (Boolean) -> Unit,
    onSetShowMediaInfo: (Boolean) -> Unit,
    onSetDefaultFilter: (MediaFilter) -> Unit,
    onSetDefaultSort: (MediaSort) -> Unit,
    onSetIncludeVideos: (Boolean) -> Unit,
    onSetIncludeScreenshots: (Boolean) -> Unit,
    onResetAllProgress: () -> Unit,
    onClearStatusMessage: () -> Unit
) {
    val colors = SwiprTheme.colors
    val settings = uiState.settings
    val scrollState = rememberScrollState()

    var showCustomHexEditor by remember(settings.accentPreset) {
        mutableStateOf(settings.accentPreset == AccentPreset.CUSTOM)
    }
    var showResetDialog by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showLicensesSheet by remember { mutableStateOf(false) }
    var showDeveloperSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            kotlinx.coroutines.delay(3_500L)
            onClearStatusMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DisplayHeading(
            text = "Settings",
            baseSize = 30.sp,
            color = colors.textPrimary
        )

        uiState.statusMessage?.let { msg ->
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.accent)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Appearance
        SectionHeader("Appearance")
        SettingsCard {
            Text(
                text = "Theme mode",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = settings.themeMode == mode
                    Surface(
                        onClick = { onSetThemeMode(mode) },
                        color = if (selected) colors.accent else colors.background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (mode) {
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                    ThemeMode.SYSTEM -> "System"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onAccent else colors.textPrimary
                            )
                        }
                    }
                }
            }

            SettingsDivider()
            ToggleRow(
                title = "Pitch black dark mode",
                subtitle = if (colors.isDark) {
                    "Pure OLED black surface instead of greyish dark"
                } else {
                    "Available in Dark mode only"
                },
                checked = settings.pitchBlackDark,
                enabled = colors.isDark,
                onCheckedChange = onSetPitchBlackDark
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Accent color",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccentPreset.entries.forEach { preset ->
                    val selected = settings.accentPreset == preset
                    val swatchColor = when (preset) {
                        AccentPreset.MONOCHROME -> if (colors.isDark) Color.White else Color(0xFF111111)
                        AccentPreset.CUSTOM -> HexColorParser.parseColorOrNull(uiState.customHexInput)
                            ?: colors.accent
                        else -> HexColorParser.parseColorOrNull(preset.hex ?: "#D71920") ?: colors.accent
                    }
                    val checkTint = if (swatchColor.luminance() > 0.45f) Color(0xFF111111) else Color.White

                    Surface(
                        onClick = {
                            if (preset == AccentPreset.CUSTOM) {
                                showCustomHexEditor = true
                            } else {
                                showCustomHexEditor = false
                                onSetAccentPreset(preset)
                            }
                        },
                        color = colors.background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) colors.textPrimary else colors.border
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(1.dp, colors.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            if (showCustomHexEditor || settings.accentPreset == AccentPreset.CUSTOM) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colors.border)
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Custom HEX color",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                val previewColor = uiState.previewAccentHex?.let { HexColorParser.parseColorOrNull(it) }
                val previewOnColor = if ((previewColor?.luminance() ?: 0f) > 0.45f) {
                    Color(0xFF111111)
                } else {
                    Color.White
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live preview swatch + pill
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(previewColor ?: colors.surfaceSubtle)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewColor != null) {
                            Text(
                                text = "Aa",
                                style = MaterialTheme.typography.labelLarge,
                                color = previewOnColor
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.customHexInput,
                        onValueChange = onCustomHexChange,
                        singleLine = true,
                        isError = uiState.hexError != null,
                        placeholder = { Text("#FF5500") },
                        textStyle = MaterialTheme.typography.labelLarge,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = previewColor ?: colors.accent,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (uiState.hexError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.hexError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.destructive
                    )
                } else if (previewColor != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = colors.background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, previewColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Live preview (${uiState.previewAccentHex})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(previewColor)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Keep",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = previewOnColor
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetAccent()
                            showCustomHexEditor = false
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "Reset", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                    Button(
                        onClick = onApplyCustomHex,
                        enabled = previewColor != null,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = previewColor ?: colors.accent,
                            contentColor = if (previewColor != null) previewOnColor else colors.onAccent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "Apply", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Typography
        SectionHeader("Typography")
        SettingsCard {
            Text(
                text = "Display font",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Applies to screen, folder, and section headings. Body text stays Inter.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DisplayFont.entries.forEach { font ->
                    val selected = settings.displayFont == font
                    val fontFamily = SwiprFonts.fontFamilyFor(font)
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) colors.accent else colors.border,
                        animationSpec = tween(180),
                        label = "fontBorder"
                    )
                    val containerColor by animateColorAsState(
                        targetValue = if (selected) colors.accent.copy(alpha = 0.08f) else colors.background,
                        animationSpec = tween(180),
                        label = "fontBg"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (selected && !SwiprTheme.displayStyle.reducedMotion) 1.01f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "fontScale"
                    )

                    Surface(
                        onClick = { onSetDisplayFont(font) },
                        color = containerColor,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .pressBounce()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = font.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.accent else colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                val sampleSize = when (font) {
                                    DisplayFont.COOKIE -> 24.sp
                                    DisplayFont.CAVEAT -> 22.sp
                                    DisplayFont.PATRICK_HAND -> 20.sp
                                    else -> 18.sp
                                }
                                Text(
                                    text = font.previewSample,
                                    style = TextStyle(
                                        fontFamily = fontFamily,
                                        fontSize = sampleSize,
                                        color = colors.textPrimary
                                    ),
                                    maxLines = 1
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = colors.onAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onResetDisplayFont,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Reset to default",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
            }
        }

        // Swipe
        SectionHeader("Swipe")
        SettingsCard {
            ToggleRow(
                title = "Haptic feedback",
                subtitle = "Subtle vibration on swipe and actions",
                checked = settings.hapticsEnabled,
                onCheckedChange = onSetHaptics
            )
            SettingsDivider()
            ToggleRow(
                title = "Swipe indicator",
                subtitle = "Show KEEP and DELETE badges while dragging",
                checked = settings.swipeIndicatorEnabled,
                onCheckedChange = onSetSwipeIndicator
            )
            SettingsDivider()
            ToggleRow(
                title = "Show media information",
                subtitle = "Display file type, size, and date under preview",
                checked = settings.showMediaInfo,
                onCheckedChange = onSetShowMediaInfo
            )
            SettingsDivider()
            Text(
                text = "Swipe sensitivity",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SwipeSensitivity.entries.forEach { sensitivity ->
                    val selected = settings.swipeSensitivity == sensitivity
                    Surface(
                        onClick = { onSetSensitivity(sensitivity) },
                        color = if (selected) colors.accent else colors.background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sensitivity.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onAccent else colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Media
        SectionHeader("Media")
        SettingsCard {
            Text(
                text = "Default filter",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            UniformOptionGrid(
                items = remember { MediaFilter.entries.filter { it != MediaFilter.FOLDER } },
                selectedItem = settings.defaultFilter,
                labelProvider = { it.label },
                onSelect = onSetDefaultFilter,
                columns = 2,
                itemHeight = 38.dp
            )

            SettingsDivider()

            Text(
                text = "Default sorting",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            UniformOptionGrid(
                items = MediaSort.entries,
                selectedItem = settings.defaultSort,
                labelProvider = { it.label },
                onSelect = onSetDefaultSort,
                columns = 2,
                itemHeight = 38.dp
            )

            SettingsDivider()
            ToggleRow(
                title = "Include videos",
                subtitle = "Show videos in All, Recent, and Large Files",
                checked = settings.includeVideos,
                onCheckedChange = onSetIncludeVideos
            )
            SettingsDivider()
            ToggleRow(
                title = "Include screenshots",
                subtitle = "Show screenshots in All, Photos, and Recent",
                checked = settings.includeScreenshots,
                onCheckedChange = onSetIncludeScreenshots
            )
        }

        // Progress
        SectionHeader("Progress")
        SettingsCard {
            ProgressRow("Reviewed items", uiState.stats.reviewed.toString())
            SettingsDivider()
            ProgressRow("Kept items", uiState.stats.kept.toString())
            SettingsDivider()
            ProgressRow(
                label = "Pending deletion",
                value = uiState.stats.pendingDelete.toString(),
                valueColor = if (uiState.stats.pendingDelete > 0) colors.destructive else colors.textPrimary
            )
            SettingsDivider()
            ProgressRow("Remaining items", uiState.stats.remaining.toString())
            SettingsDivider()
            OutlinedButton(
                onClick = { showResetDialog = true },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, colors.destructive),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Reset all progress",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.destructive
                )
            }
        }

        // About
        SectionHeader("About")
        val aboutContext = LocalContext.current
        var updateNotice by remember { mutableStateOf<String?>(null) }
        SettingsCard {
            ProgressRow("App name", "SWIPR")
            SettingsDivider()
            ProgressRow("Version", BuildConfig.VERSION_NAME)
            SettingsDivider()
            ActionRow(
                title = "Check for updates",
                subtitle = updateNotice ?: "Current v${BuildConfig.VERSION_NAME} · Opens GitHub Releases"
            ) {
                runCatching {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/waseemshahi/swipr/releases")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    aboutContext.startActivity(intent)
                }.onFailure {
                    updateNotice = "No browser app found to open GitHub Releases."
                }
            }
            SettingsDivider()
            ActionRow(title = "Privacy", subtitle = "Offline-first · Zero internet access") {
                showPrivacySheet = true
            }
            SettingsDivider()
            ActionRow(title = "Open-source licenses", subtitle = "AndroidX, Compose, Coil, Media3, Room, OFL Fonts") {
                showLicensesSheet = true
            }
            SettingsDivider()
            ActionRow(title = "Developer info", subtitle = "Shahi · App & support details") {
                showDeveloperSheet = true
            }
        }

        // Subtle designer signature footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Engineered by ",
                style = TextStyle(
                    fontFamily = SwiprFonts.Inter,
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            )
            Text(
                text = "Shahi",
                style = TextStyle(
                    fontFamily = SwiprFonts.Cookie,
                    fontSize = 20.sp,
                    color = colors.accent
                )
            )
        }

        Spacer(
            modifier = Modifier
                .navigationBarsPadding()
                .height(84.dp)
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Reset all progress?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This clears all kept decisions and restores any items waiting in Review back to unreviewed. No files will be deleted.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetAllProgress()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.destructive,
                        contentColor = colors.onDestructive
                    )
                ) {
                    Text("Reset", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                }
            }
        )
    }

    if (showPrivacySheet) {
        ModalBottomSheet(
            onDismissRequest = { showPrivacySheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.background)
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            DisplayHeading(text = "Privacy", baseSize = 22.sp, color = colors.textPrimary)
                            Text(
                                text = "100% offline utility",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Surface(
                        color = colors.background,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text(
                            text = "No network",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                InfoSheetCard(
                    icon = Icons.Default.WifiOff,
                    title = "Zero internet permission",
                    description = "SWIPR contains no internet permission, cloud SDKs, or background network activity."
                )
                InfoSheetCard(
                    icon = Icons.Default.Lock,
                    title = "No tracking or ads",
                    description = "No login, analytics, telemetry, or third-party trackers are included."
                )
                InfoSheetCard(
                    icon = Icons.Default.PhoneAndroid,
                    title = "Local storage only",
                    description = "All swipe decisions, undo history, and appearance preferences stay strictly on your phone."
                )
                InfoSheetCard(
                    icon = Icons.Default.DeleteOutline,
                    title = "Two-stage deletion",
                    description = "Swiping left only queues media in Review. Nothing is deleted until you confirm Android's system prompt."
                )

                Button(
                    onClick = { showPrivacySheet = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 16.dp)
                        .height(48.dp)
                ) {
                    Text("Close", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showLicensesSheet) {
        val context = LocalContext.current
        var showRawOfl by remember { mutableStateOf(false) }
        val fontNoticePreview = remember {
            runCatching {
                context.resources.openRawResource(R.raw.font_licenses).bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
        val libraries = remember {
            listOf(
                Triple("Jetpack Compose & Material 3", "AndroidX UI Toolkit", "Apache 2.0"),
                Triple("Room, DataStore & Navigation", "AndroidX Persistence & Nav", "Apache 2.0"),
                Triple("Media3 ExoPlayer", "AndroidX Video Playback", "Apache 2.0"),
                Triple("Coil Image Loading", "Thumbnail & Video Frame Loader", "Apache 2.0"),
                Triple("Kotlin & Coroutines", "JetBrains Standard & Async", "Apache 2.0"),
                Triple("Inter, Cookie, Caveat & Patrick Hand", "Google Fonts Typefaces", "SIL OFL 1.1")
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showLicensesSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.background)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        DisplayHeading(text = "Open-source", baseSize = 22.sp, color = colors.textPrimary)
                        Text(
                            text = "Libraries & font licenses",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                libraries.forEach { (name, desc, license) ->
                    Surface(
                        color = colors.background,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            Surface(
                                color = colors.surface,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text(
                                    text = license,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = { showRawOfl = !showRawOfl },
                    color = colors.background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Full SIL Open Font License notice",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (showRawOfl) "Hide" else "View",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.accent
                            )
                        }
                        AnimatedVisibility(visible = showRawOfl) {
                            Text(
                                text = fontNoticePreview.take(2400),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = { showLicensesSheet = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 16.dp)
                        .height(48.dp)
                ) {
                    Text("Close", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDeveloperSheet) {
        val devContext = LocalContext.current
        val clipboardManager = LocalClipboardManager.current
        var copiedUpi by remember { mutableStateOf(false) }
        var upiFallbackMessage by remember { mutableStateOf<String?>(null) }
        val upiId = "waseemshahi@ybl"
        val upiPayload = "upi://pay?pa=$upiId&pn=Shahi&cu=INR"

        ModalBottomSheet(
            onDismissRequest = { showDeveloperSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.background)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "S",
                            style = TextStyle(
                                fontFamily = SwiprFonts.Cookie,
                                fontSize = 28.sp,
                                color = colors.accent
                            )
                        )
                    }
                    Column {
                        DisplayHeading(text = "Shahi", baseSize = 24.sp, color = colors.textPrimary)
                        Text(
                            text = "Independent Android developer",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProgressRow("Application", "SWIPR v${BuildConfig.VERSION_NAME}")
                        HorizontalDivider(color = colors.border)
                        ProgressRow("Package", BuildConfig.APPLICATION_ID)
                    }
                }

                // Modest, subtle optional support block with small QR code
                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SmallQrCode(
                            payload = upiPayload,
                            modifier = Modifier
                                .size(92.dp)
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Support development",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Optional tip via UPI if SWIPR helped tidy your gallery.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = upiId,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Surface(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(upiId))
                                        copiedUpi = true
                                        upiFallbackMessage = null
                                    },
                                    color = colors.surface,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, if (copiedUpi) colors.accent else colors.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (copiedUpi) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = "Copy UPI ID",
                                            tint = if (copiedUpi) colors.accent else colors.textSecondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (copiedUpi) "Copied" else "Copy",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (copiedUpi) colors.accent else colors.textPrimary
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        runCatching {
                                            val payIntent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(upiPayload)
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            devContext.startActivity(payIntent)
                                        }.onFailure {
                                            upiFallbackMessage = "No UPI app found. Copy ID or scan the QR."
                                        }
                                    },
                                    color = colors.surface,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(
                                        text = "Open UPI app",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            upiFallbackMessage?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { showDeveloperSheet = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceSubtle,
                        contentColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .height(48.dp)
                ) {
                    Text("Close", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InfoSheetCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    val colors = SwiprTheme.colors
    Surface(
        color = colors.background,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    DisplayHeading(
        text = title,
        baseSize = 15.sp,
        color = SwiprTheme.colors.textSecondary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val colors = SwiprTheme.colors
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(color = SwiprTheme.colors.border)
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = SwiprTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.background,
                uncheckedBorderColor = colors.border
            )
        )
    }
}

@Composable
private fun ProgressRow(
    label: String,
    value: String,
    valueColor: Color = SwiprTheme.colors.textPrimary
) {
    val colors = SwiprTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = SwiprTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colors.textSecondary
        )
    }
}
