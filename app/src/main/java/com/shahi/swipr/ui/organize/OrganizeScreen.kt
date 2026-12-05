package com.shahi.swipr.ui.organize

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.res.painterResource
import com.shahi.swipr.R
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.shahi.swipr.domain.model.MediaFilter
import com.shahi.swipr.domain.model.MediaFolder
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.MediaType
import com.shahi.swipr.permissions.MediaPermissionState
import com.shahi.swipr.playback.SwiprVideoPlayer
import com.shahi.swipr.ui.components.DisplayHeading
import com.shahi.swipr.ui.components.MediaPreviewDialog
import com.shahi.swipr.ui.components.UniformOptionGrid
import com.shahi.swipr.ui.components.pressBounce
import com.shahi.swipr.ui.theme.SwiprTheme
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrganizeScreen(
    uiState: OrganizeUiState,
    permissionState: MediaPermissionState,
    imageLoader: ImageLoader,
    onKeepItem: (MediaItem) -> Unit,
    onDeleteItem: (MediaItem) -> Unit,
    onUndo: () -> Unit,
    onSelectFilter: (MediaFilter) -> Unit,
    onSelectFolder: (Long) -> Unit,
    onClearFolderFilter: () -> Unit,
    onSelectSort: (MediaSort) -> Unit,
    onResetSelection: () -> Unit,
    onRefreshMedia: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onNavigateToReview: () -> Unit
) {
    val colors = SwiprTheme.colors
    val reducedMotion = SwiprTheme.displayStyle.reducedMotion
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var showFilterSheet by remember { mutableStateOf(false) }
    var showFolderPickerInSheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<MediaItem?>(null) }

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.stats.progressFraction,
        animationSpec = if (reducedMotion) tween(0) else spring(stiffness = Spring.StiffnessMediumLow),
        label = "organizeProgress"
    )

    val currentItem = uiState.currentItem
    val cardOffsetX = remember(currentItem?.id) { Animatable(0f) }
    var isAnimatingDecision by remember(currentItem?.id) { mutableStateOf(false) }

    fun triggerSwipeDecision(item: MediaItem, keep: Boolean, screenWidthPx: Float) {
        if (isAnimatingDecision) return
        isAnimatingDecision = true
        if (uiState.settings.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        scope.launch {
            val targetX = if (keep) screenWidthPx * 1.35f else -screenWidthPx * 1.35f
            cardOffsetX.animateTo(
                targetValue = targetX,
                animationSpec = tween(durationMillis = 190)
            )
            if (keep) onKeepItem(item) else onDeleteItem(item)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp)
    ) {
        // TOP BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DisplayHeading(
                        text = "Organize",
                        baseSize = 30.sp,
                        color = colors.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                }

                // Filter selector chip
                Surface(
                    onClick = {
                        showFolderPickerInSheet = uiState.activeFilter == MediaFilter.FOLDER
                        showFilterSheet = true
                    },
                    color = colors.surface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.activeFilter == MediaFilter.FOLDER) {
                            Icon(
                                painter = painterResource(R.drawable.ic_swipr_folder),
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        val chipLabel = if (uiState.activeFilter == MediaFilter.FOLDER && uiState.selectedFolder != null) {
                            uiState.selectedFolder.name
                        } else {
                            uiState.activeFilter.label
                        }
                        Text(
                            text = chipLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Change filter",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Minimal progress bar + counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape),
                    color = colors.accent,
                    trackColor = colors.border
                )
                val currentOrdinal = if (currentItem != null) {
                    (uiState.stats.reviewed + 1).coerceAtMost(uiState.stats.totalDiscovered)
                } else {
                    uiState.stats.reviewed
                }
                Text(
                    text = formatCounter(currentOrdinal, uiState.stats.totalDiscovered),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }

            if (uiState.activeFilter == MediaFilter.FOLDER && uiState.selectedFolder != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            DisplayHeading(
                                text = uiState.selectedFolder.name,
                                baseSize = 15.sp,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${uiState.stats.reviewed} / ${uiState.stats.totalDiscovered} reviewed · ${uiState.stats.remaining} remaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = {
                                    showFolderPickerInSheet = true
                                    showFilterSheet = true
                                }
                            ) {
                                Text(
                                    text = "Switch",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                            TextButton(onClick = onClearFolderFilter) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }
            }

            if (permissionState == MediaPermissionState.PARTIAL) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    onClick = onRequestPermission,
                    color = colors.surface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Showing selected photos & videos only",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "Add more",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.accent
                        )
                    }
                }
            }
        }

        // CENTER STAGE
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val cardWidthPx = with(density) { maxWidth.toPx() }
            val edgeGuardPx = with(density) { 20.dp.toPx() }

            when {
                permissionState == MediaPermissionState.NONE -> {
                    NoPermissionState(
                        onAllowAccess = onRequestPermission,
                        onOpenSettings = onOpenAppSettings
                    )
                }

                uiState.isScanning && uiState.stats.totalDiscovered == 0 -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Loading your media...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                uiState.scanError != null && uiState.stats.totalDiscovered == 0 -> {
                    EmptyMessageCard(
                        title = "Unable to load media",
                        subtitle = uiState.scanError,
                        actionLabel = "Try again",
                        onAction = onRefreshMedia
                    )
                }

                uiState.activeFilter == MediaFilter.FOLDER && uiState.selectedFolder == null -> {
                    FolderSelectionCard(
                        folders = uiState.availableFolders,
                        imageLoader = imageLoader,
                        onSelectFolder = onSelectFolder,
                        onClearFilter = onClearFolderFilter
                    )
                }

                uiState.stats.totalDiscovered == 0 -> {
                    EmptyMessageCard(
                        title = "No media",
                        headline = "No photos or videos found.",
                        subtitle = if (uiState.activeFilter == MediaFilter.ALL) {
                            "Check that your phone has photos or videos, or allow access in your phone settings."
                        } else {
                            "No items match ${uiState.activeFilter.label}. Switch filters or refresh your library."
                        },
                        actionLabel = if (uiState.activeFilter != MediaFilter.ALL) "Show all" else "Refresh",
                        onAction = {
                            if (uiState.activeFilter != MediaFilter.ALL) {
                                onSelectFilter(MediaFilter.ALL)
                            } else {
                                onRefreshMedia()
                            }
                        }
                    )
                }

                currentItem == null -> {
                    AllDoneCard(
                        reviewed = uiState.stats.reviewed,
                        kept = uiState.stats.kept,
                        pendingDelete = uiState.stats.pendingDelete,
                        onStartAgain = { showResetConfirm = true },
                        onOpenReview = onNavigateToReview
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Subtle next card behind active card
                            uiState.nextItem?.let { next ->
                                MediaCardSurface(
                                    item = next,
                                    imageLoader = imageLoader,
                                    isInteractive = false,
                                    onOpenFullscreen = {},
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 0.96f
                                            scaleY = 0.96f
                                            alpha = 0.55f
                                        }
                                )
                            }

                            var crossedThreshold by remember(currentItem.id) { mutableStateOf(false) }

                            val swipeFraction = (cardOffsetX.value / (cardWidthPx * 0.45f)).coerceIn(-1f, 1f)
                            val thresholdDistance = cardWidthPx * uiState.settings.swipeSensitivity.distanceThresholdFraction
                            val velocityThreshold = uiState.settings.swipeSensitivity.velocityThresholdPxPerSec

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .offset { IntOffset(cardOffsetX.value.roundToInt(), 0) }
                                    .graphicsLayer {
                                        rotationZ = (cardOffsetX.value / cardWidthPx) * 8f
                                    }
                                    .pointerInput(currentItem.id, uiState.settings.swipeSensitivity, uiState.settings.hapticsEnabled) {
                                        val velocityTracker = VelocityTracker()
                                        var gestureIgnored = false

                                        detectHorizontalDragGestures(
                                            onDragStart = { startOffset ->
                                                // Respect system edge back gestures
                                                gestureIgnored = startOffset.x < edgeGuardPx ||
                                                    startOffset.x > (size.width - edgeGuardPx)
                                                crossedThreshold = false
                                                velocityTracker.resetTracking()
                                            },
                                            onHorizontalDrag = { change, dragAmount ->
                                                if (gestureIgnored || isAnimatingDecision) return@detectHorizontalDragGestures
                                                change.consume()
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                scope.launch {
                                                    cardOffsetX.snapTo(cardOffsetX.value + dragAmount)
                                                    val nowCrossed = abs(cardOffsetX.value) >= thresholdDistance
                                                    if (nowCrossed && !crossedThreshold) {
                                                        crossedThreshold = true
                                                        if (uiState.settings.hapticsEnabled) {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    } else if (!nowCrossed) {
                                                        crossedThreshold = false
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                if (gestureIgnored || isAnimatingDecision) return@detectHorizontalDragGestures
                                                scope.launch {
                                                    cardOffsetX.animateTo(
                                                        0f,
                                                        spring(stiffness = Spring.StiffnessMediumLow)
                                                    )
                                                }
                                            },
                                            onDragEnd = {
                                                if (gestureIgnored || isAnimatingDecision) return@detectHorizontalDragGestures
                                                val velocityX = velocityTracker.calculateVelocity().x
                                                val currentX = cardOffsetX.value
                                                val shouldKeep = currentX > thresholdDistance ||
                                                    (velocityX > velocityThreshold && currentX > 24f)
                                                val shouldDelete = currentX < -thresholdDistance ||
                                                    (velocityX < -velocityThreshold && currentX < -24f)

                                                when {
                                                    shouldKeep -> triggerSwipeDecision(currentItem, keep = true, cardWidthPx)
                                                    shouldDelete -> triggerSwipeDecision(currentItem, keep = false, cardWidthPx)
                                                    else -> {
                                                        scope.launch {
                                                            cardOffsetX.animateTo(
                                                                0f,
                                                                spring(
                                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                                    stiffness = Spring.StiffnessMedium
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
                            ) {
                                MediaCardSurface(
                                    item = currentItem,
                                    imageLoader = imageLoader,
                                    isInteractive = true,
                                    onOpenFullscreen = { previewItem = currentItem },
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Swipe feedback stamps (KEEP vs DELETE visually distinct)
                                if (uiState.settings.swipeIndicatorEnabled && abs(swipeFraction) > 0.12f) {
                                    val indicatorAlpha = ((abs(swipeFraction) - 0.12f) / 0.55f).coerceIn(0f, 1f)
                                    if (swipeFraction > 0f) {
                                        Surface(
                                            color = colors.accent.copy(alpha = 0.94f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.5.dp, colors.onAccent),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(20.dp)
                                                .graphicsLayer { alpha = indicatorAlpha }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = colors.onAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Keep",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.onAccent
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            color = colors.surface.copy(alpha = 0.96f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(2.dp, colors.destructive),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(20.dp)
                                                .graphicsLayer { alpha = indicatorAlpha }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = colors.destructive,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Delete",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.destructive
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Secondary media metadata
                        if (uiState.settings.showMediaInfo) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = currentItem.compactInfoLine(),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                maxLines = 1
                            )
                        }

                        // Bottom Action Controls (positioned cleanly above floating nav pill)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(bottom = 84.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SwipeActionButton(
                                icon = Icons.AutoMirrored.Filled.Undo,
                                label = "Undo",
                                enabled = uiState.canUndo && !isAnimatingDecision,
                                borderColor = colors.border,
                                containerColor = colors.surface,
                                contentColor = colors.textPrimary,
                                onClick = onUndo
                            )

                            SwipeActionButton(
                                icon = Icons.Default.Close,
                                label = "Delete",
                                enabled = !isAnimatingDecision,
                                borderColor = colors.destructive,
                                containerColor = colors.surface,
                                contentColor = colors.destructive,
                                sizeDp = 62,
                                onClick = { triggerSwipeDecision(currentItem, keep = false, cardWidthPx) }
                            )

                            SwipeActionButton(
                                icon = Icons.Default.Check,
                                label = "Keep",
                                enabled = !isAnimatingDecision,
                                borderColor = colors.accent,
                                containerColor = colors.accent,
                                contentColor = colors.onAccent,
                                sizeDp = 62,
                                onClick = { triggerSwipeDecision(currentItem, keep = true, cardWidthPx) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Filter & Sort bottom sheet
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                DisplayHeading(
                    text = "Filter",
                    baseSize = 20.sp,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))
                UniformOptionGrid(
                    items = MediaFilter.entries,
                    selectedItem = uiState.activeFilter,
                    labelProvider = { it.label },
                    onSelect = { filter ->
                        if (filter == MediaFilter.FOLDER) {
                            onSelectFilter(MediaFilter.FOLDER)
                            showFolderPickerInSheet = true
                        } else {
                            onSelectFilter(filter)
                            showFolderPickerInSheet = false
                            showFilterSheet = false
                        }
                    },
                    columns = 2,
                    itemHeight = 42.dp
                )

                if (showFolderPickerInSheet || uiState.activeFilter == MediaFilter.FOLDER) {
                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = colors.border)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DisplayHeading(
                            text = "Select folder",
                            baseSize = 18.sp,
                            color = colors.textPrimary
                        )
                        if (uiState.selectedFolder != null) {
                            TextButton(
                                onClick = {
                                    onClearFolderFilter()
                                    showFolderPickerInSheet = false
                                    showFilterSheet = false
                                }
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    if (uiState.availableFolders.isEmpty()) {
                        Text(
                            text = "No accessible folders found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.availableFolders.forEach { folder ->
                                val isSelected = uiState.selectedFolder?.bucketId == folder.bucketId
                                FolderPickerRow(
                                    folder = folder,
                                    selected = isSelected,
                                    imageLoader = imageLoader,
                                    onClick = {
                                        onSelectFolder(folder.bucketId)
                                        showFilterSheet = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = colors.border)
                Spacer(modifier = Modifier.height(16.dp))

                DisplayHeading(
                    text = "Sort",
                    baseSize = 20.sp,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                UniformOptionGrid(
                    items = MediaSort.entries,
                    selectedItem = uiState.activeSort,
                    labelProvider = { it.label },
                    onSelect = { sort ->
                        onSelectSort(sort)
                        showFilterSheet = false
                    },
                    columns = 2,
                    itemHeight = 42.dp
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(text = "Start again?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "This will clear your kept and pending-deletion decisions for ${uiState.activeFilter.label} so you can review these items again.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetSelection()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text(text = "Start again", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(text = "Cancel", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                }
            }
        )
    }

    previewItem?.let { item ->
        MediaPreviewDialog(
            item = item,
            imageLoader = imageLoader,
            onDismiss = { previewItem = null }
        )
    }
}

@Composable
private fun MediaCardSurface(
    item: MediaItem,
    imageLoader: ImageLoader,
    isInteractive: Boolean,
    onOpenFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SwiprTheme.colors
    val context = LocalContext.current
    var playInlineVideo by remember(item.id) { mutableStateOf(false) }

    Surface(
        modifier = modifier,
        color = colors.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.border)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (colors.isDark) Color(0xFF0A0A0A) else Color(0xFFEAEAEA))
        ) {
            if (item.mediaType == MediaType.VIDEO && playInlineVideo && isInteractive) {
                SwiprVideoPlayer(
                    videoUri = item.toUri(),
                    modifier = Modifier.fillMaxSize(),
                    startPlaying = true
                )
            } else {
                val request = remember(item.contentUri) {
                    ImageRequest.Builder(context)
                        .data(item.toUri())
                        .size(1440)
                        .build()
                }
                AsyncImage(
                    model = request,
                    imageLoader = imageLoader,
                    contentDescription = item.displayName.ifEmpty { item.mediaType.name },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isInteractive && item.mediaType == MediaType.PHOTO) {
                                Modifier.clickable { onOpenFullscreen() }
                            } else {
                                Modifier
                            }
                        )
                )

                if (item.mediaType == MediaType.VIDEO) {
                    // Centered play button (never auto-plays)
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC101010))
                            .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                            .then(
                                if (isInteractive) {
                                    Modifier.clickable { playInlineVideo = true }
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    // Duration badge
                    Surface(
                        color = Color(0xCC101010),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = item.formattedDuration(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isInteractive) {
                IconButton(
                    onClick = onOpenFullscreen,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x99101010))
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Full screen preview",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    borderColor: Color,
    containerColor: Color,
    contentColor: Color,
    sizeDp: Int = 52,
    onClick: () -> Unit
) {
    val colors = SwiprTheme.colors
    val alpha = if (enabled) 1f else 0.35f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer { this.alpha = alpha }
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            color = containerColor,
            shape = CircleShape,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .size(sizeDp.dp)
                .pressBounce()
                .semantics { contentDescription = label }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun NoPermissionState(
    onAllowAccess: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = SwiprTheme.colors
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DisplayHeading(text = "Access needed", baseSize = 20.sp, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Allow photo and video access to start organizing your gallery offline.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAllowAccess,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Allow media access", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Open app settings", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun EmptyMessageCard(
    title: String,
    headline: String? = null,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = SwiprTheme.colors
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DisplayHeading(text = title, baseSize = 20.sp, color = colors.textPrimary)
            if (headline != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.border)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun AllDoneCard(
    reviewed: Int,
    kept: Int,
    pendingDelete: Int,
    onStartAgain: () -> Unit,
    onOpenReview: () -> Unit
) {
    val colors = SwiprTheme.colors
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DisplayHeading(
                text = "All done!",
                baseSize = 24.sp,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "You've reviewed everything in this selection.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatColumn(label = "Reviewed", value = reviewed.toString())
                StatColumn(label = "Kept", value = kept.toString())
                StatColumn(
                    label = "Delete",
                    value = pendingDelete.toString(),
                    valueColor = if (pendingDelete > 0) colors.destructive else colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (pendingDelete > 0) {
                Button(
                    onClick = onOpenReview,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Review deletions", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedButton(
                onClick = onStartAgain,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Start again", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    valueColor: Color = SwiprTheme.colors.textPrimary
) {
    val colors = SwiprTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}

@Composable
private fun FolderSelectionCard(
    folders: List<MediaFolder>,
    imageLoader: ImageLoader,
    onSelectFolder: (Long) -> Unit,
    onClearFilter: () -> Unit
) {
    val colors = SwiprTheme.colors
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DisplayHeading(
                    text = "Folders",
                    baseSize = 20.sp,
                    color = colors.textPrimary
                )
                TextButton(onClick = onClearFilter) {
                    Text(
                        text = "All media",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent
                    )
                }
            }
            Text(
                text = "Select a folder to organize its photos and videos.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (folders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No accessible folders found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(folders, key = { it.bucketId }) { folder ->
                        FolderPickerRow(
                            folder = folder,
                            selected = false,
                            imageLoader = imageLoader,
                            onClick = { onSelectFolder(folder.bucketId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderPickerRow(
    folder: MediaFolder,
    selected: Boolean,
    imageLoader: ImageLoader,
    onClick: () -> Unit
) {
    val colors = SwiprTheme.colors
    val context = LocalContext.current
    val request = remember(folder.thumbnailUri) {
        ImageRequest.Builder(context)
            .data(android.net.Uri.parse(folder.thumbnailUri))
            .size(160)
            .build()
    }

    Surface(
        onClick = onClick,
        color = colors.background,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surface)
            ) {
                AsyncImage(
                    model = request,
                    imageLoader = imageLoader,
                    contentDescription = folder.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                DisplayHeading(
                    text = folder.name,
                    baseSize = 15.sp,
                    color = colors.textPrimary
                )
                Text(
                    text = "${folder.reviewedCount} / ${folder.itemCount} reviewed · ${folder.unreviewedCount} remaining",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_swipr_folder),
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatCounter(current: Int, total: Int): String {
    val digits = total.toString().length.coerceAtLeast(3)
    return String.format(Locale.US, "%0${digits}d / %0${digits}d", current, total)
}
