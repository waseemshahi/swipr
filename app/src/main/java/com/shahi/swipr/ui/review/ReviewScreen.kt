package com.shahi.swipr.ui.review

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaType
import com.shahi.swipr.domain.model.formatFileSize
import com.shahi.swipr.ui.components.DisplayHeading
import com.shahi.swipr.ui.components.MediaPreviewDialog
import com.shahi.swipr.ui.components.pressBounce
import com.shahi.swipr.ui.theme.SwiprTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReviewScreen(
    uiState: ReviewUiState,
    imageLoader: ImageLoader,
    onToggleSelect: (Long) -> Unit,
    onToggleSelectAll: () -> Unit,
    onRestoreSelected: () -> Unit,
    onRestoreSingle: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    onDeleteSingle: (MediaItem) -> Unit,
    onClearStatusMessage: () -> Unit
) {
    val colors = SwiprTheme.colors
    var previewItem by remember { mutableStateOf<MediaItem?>(null) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    var confirmSingleDelete by remember { mutableStateOf<MediaItem?>(null) }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            kotlinx.coroutines.delay(4_000L)
            onClearStatusMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp)
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DisplayHeading(
                    text = "Review",
                    baseSize = 30.sp,
                    color = colors.textPrimary
                )

                if (uiState.items.isNotEmpty()) {
                    Surface(
                        onClick = onToggleSelectAll,
                        color = if (uiState.allSelected) colors.accent else colors.surface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (uiState.allSelected) colors.accent else colors.border),
                        modifier = Modifier.pressBounce()
                    ) {
                        Text(
                            text = if (uiState.allSelected) "Clear all" else "Select all",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.allSelected) colors.onAccent else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val countText = when (uiState.items.size) {
                0 -> "0 items to delete"
                1 -> "1 item to delete · ${formatFileSize(uiState.totalBytes)}"
                else -> "${uiState.items.size} items to delete · ${formatFileSize(uiState.totalBytes)}"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                if (uiState.selectedIds.isNotEmpty()) {
                    Text(
                        text = "${uiState.selectedIds.size} selected (${formatFileSize(uiState.selectedBytes)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.destructive
                    )
                }
            }
        }

        // Status message banner (deletion outcome / restoration / cancellation)
        uiState.statusMessage?.let { message ->
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onClearStatusMessage) {
                        Text(
                            text = "Ok",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.accent
                        )
                    }
                }
            }
        }

        if (uiState.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DisplayHeading(
                            text = "Clean",
                            baseSize = 22.sp,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Nothing waiting for deletion.",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Items you swipe left on Organize will appear here for final review.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(
                    items = uiState.items,
                    key = { it.id },
                    contentType = { it.mediaType }
                ) { item ->
                    val selected = item.id in uiState.selectedIds
                    ReviewGridTile(
                        item = item,
                        selected = selected,
                        imageLoader = imageLoader,
                        onPreview = {
                            if (uiState.selectedIds.isNotEmpty()) {
                                onToggleSelect(item.id)
                            } else {
                                previewItem = item
                            }
                        },
                        onLongPress = { onToggleSelect(item.id) },
                        onToggleSelect = { onToggleSelect(item.id) }
                    )
                }
            }

            // Bottom action bar
            val hasSelection = uiState.selectedIds.isNotEmpty()
            val actionCount = if (hasSelection) uiState.selectedIds.size else 0

            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onRestoreSelected,
                        enabled = hasSelection && !uiState.isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (hasSelection) colors.border else colors.border.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            tint = if (hasSelection) colors.textPrimary else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (actionCount > 0) "Restore ($actionCount)" else "Restore",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hasSelection) colors.textPrimary else colors.textSecondary
                        )
                    }

                    Button(
                        onClick = { confirmBulkDelete = true },
                        enabled = hasSelection && !uiState.isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.destructive,
                            contentColor = colors.onDestructive,
                            disabledContainerColor = colors.surfaceSubtle,
                            disabledContentColor = colors.textSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        if (uiState.isDeleting) {
                            CircularProgressIndicator(
                                color = colors.onDestructive,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (actionCount > 0) "Delete ($actionCount)" else "Delete",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    // Two-stage permanent deletion confirmation dialog
    if (confirmBulkDelete) {
        val count = uiState.selectedIds.size
        val title = if (count == 1) "Delete 1 item?" else "Delete $count items?"
        AlertDialog(
            onDismissRequest = { confirmBulkDelete = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "This will remove these items from your phone. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBulkDelete = false
                        onDeleteSelected()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.destructive,
                        contentColor = colors.onDestructive
                    )
                ) {
                    Text(text = "Delete", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBulkDelete = false }) {
                    Text(text = "Cancel", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                }
            }
        )
    }

    confirmSingleDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmSingleDelete = null },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(text = "Delete 1 item?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "This will remove this item from your phone. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmSingleDelete = null
                        previewItem = null
                        onDeleteSingle(target)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.destructive,
                        contentColor = colors.onDestructive
                    )
                ) {
                    Text(text = "Delete", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSingleDelete = null }) {
                    Text(text = "Cancel", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                }
            }
        )
    }

    previewItem?.let { item ->
        MediaPreviewDialog(
            item = item,
            imageLoader = imageLoader,
            onDismiss = { previewItem = null },
            onRestore = {
                previewItem = null
                onRestoreSingle(item.id)
            },
            onDelete = {
                confirmSingleDelete = item
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReviewGridTile(
    item: MediaItem,
    selected: Boolean,
    imageLoader: ImageLoader,
    onPreview: () -> Unit,
    onLongPress: () -> Unit,
    onToggleSelect: () -> Unit
) {
    val colors = SwiprTheme.colors
    val context = LocalContext.current

    val request = remember(item.contentUri) {
        ImageRequest.Builder(context)
            .data(item.toUri())
            .size(360)
            .build()
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colors.destructive else colors.border,
                shape = RoundedCornerShape(8.dp)
            )
            .combinedClickable(
                onClick = onPreview,
                onLongClick = onLongPress
            )
    ) {
        AsyncImage(
            model = request,
            imageLoader = imageLoader,
            contentDescription = item.displayName.ifEmpty { item.mediaType.name },
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.destructive.copy(alpha = 0.20f))
            )
        }

        // Video indicator
        if (item.mediaType == MediaType.VIDEO) {
            Surface(
                color = Color(0xCC101010),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = item.formattedDuration(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }

        // Accessible 48dp selection touch target in top-right corner
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(44.dp)
                .clickable(onClick = onToggleSelect)
                .semantics {
                    contentDescription = if (selected) "Deselect item" else "Select item"
                },
            contentAlignment = Alignment.TopEnd
        ) {
            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.destructive else Color(0x99101010))
                    .border(
                        width = 1.5.dp,
                        color = if (selected) colors.destructive else Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = colors.onDestructive,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
