package com.shahi.swipr.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaType
import com.shahi.swipr.playback.SwiprVideoPlayer
import com.shahi.swipr.ui.theme.SwiprTheme

@Composable
fun MediaPreviewDialog(
    item: MediaItem,
    imageLoader: ImageLoader,
    onDismiss: () -> Unit,
    items: List<MediaItem> = listOf(item),
    initialIndex: Int = 0,
    onRestore: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val colors = SwiprTheme.colors
    val context = LocalContext.current
    val safeItems = if (items.isEmpty()) listOf(item) else items
    val clampedInitial = initialIndex.coerceIn(0, safeItems.lastIndex)
    val pagerState = rememberPagerState(initialPage = clampedInitial, pageCount = { safeItems.size })
    val activeItem = safeItems[pagerState.currentPage]

    var activeScale by remember { mutableFloatStateOf(1f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeScale <= 1.05f && safeItems.size > 1,
                key = { page -> safeItems[page].id },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageItem = safeItems[page]
                if (pageItem.mediaType == MediaType.VIDEO) {
                    SwiprVideoPlayer(
                        videoUri = pageItem.toUri(),
                        modifier = Modifier.fillMaxSize(),
                        startPlaying = false
                    )
                } else {
                    var scale by remember(pageItem.id) { mutableFloatStateOf(1f) }
                    var offset by remember(pageItem.id) { mutableStateOf(Offset.Zero) }

                    val request = remember(pageItem.contentUri) {
                        ImageRequest.Builder(context)
                            .data(pageItem.toUri())
                            .size(2048)
                            .build()
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(pageItem.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.2f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.4f
                                        }
                                        if (page == pagerState.currentPage) {
                                            activeScale = scale
                                        }
                                    }
                                )
                            }
                            .pointerInput(pageItem.id) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    if (page == pagerState.currentPage) {
                                        activeScale = newScale
                                    }
                                    if (newScale <= 1.01f) {
                                        offset = Offset.Zero
                                    } else {
                                        offset += pan
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = request,
                            imageLoader = imageLoader,
                            contentDescription = pageItem.displayName.ifEmpty { "Media preview" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    }
                }
            }

            // Top bar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(Color(0x99000000))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeItem.displayName.ifEmpty { activeItem.mediaType.name },
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    val subtitle = if (safeItems.size > 1) {
                        "${pagerState.currentPage + 1}/${safeItems.size} · ${activeItem.compactInfoLine()}"
                    } else {
                        activeItem.compactInfoLine()
                    }
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0x88181818))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close preview",
                        tint = Color.White
                    )
                }
            }

            // Optional action footer for Review screen
            if (onRestore != null || onDelete != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .background(Color(0xCC101010))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (onRestore != null) {
                        OutlinedButton(
                            onClick = onRestore,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Restore", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (onDelete != null) {
                        Button(
                            onClick = onDelete,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.destructive,
                                contentColor = colors.onDestructive
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Delete", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
