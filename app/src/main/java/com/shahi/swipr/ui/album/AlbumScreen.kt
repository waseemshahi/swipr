package com.shahi.swipr.ui.album

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.ui.res.painterResource
import com.shahi.swipr.R
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.shahi.swipr.domain.model.MediaFolder
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.MediaType
import com.shahi.swipr.domain.model.formatFileSize
import com.shahi.swipr.permissions.MediaPermissionState
import com.shahi.swipr.ui.components.DisplayHeading
import com.shahi.swipr.ui.components.MediaPreviewDialog
import com.shahi.swipr.ui.components.UniformOptionGrid
import com.shahi.swipr.ui.components.pressBounce
import com.shahi.swipr.ui.theme.SwiprTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlbumScreen(
    uiState: AlbumUiState,
    permissionState: MediaPermissionState,
    imageLoader: ImageLoader,
    onSetBrowseMode: (AlbumBrowseMode) -> Unit,
    onToggleViewMode: () -> Unit,
    onSetSort: (MediaSort) -> Unit,
    onSetSearchActive: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenFolder: (Long) -> Unit,
    onCloseFolder: () -> Unit,
    onOrganizeFolder: (Long) -> Unit,
    onRefreshMedia: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val colors = SwiprTheme.colors
    val reducedMotion = SwiprTheme.displayStyle.reducedMotion

    var showSortSheet by remember { mutableStateOf(false) }
    var previewPair by remember { mutableStateOf<Pair<List<MediaItem>, Int>?>(null) }

    // Preserved scroll states across mode switches & back navigation
    val allGridState = rememberLazyGridState()
    val allListState = rememberLazyListState()
    val foldersGridState = rememberLazyGridState()
    val foldersListState = rememberLazyListState()
    val folderDetailGridState = rememberLazyGridState()
    val folderDetailListState = rememberLazyListState()

    BackHandler(enabled = uiState.selectedFolder != null || uiState.isSearchActive) {
        when {
            uiState.isSearchActive -> onSetSearchActive(false)
            uiState.selectedFolder != null -> onCloseFolder()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp)
    ) {
        // TOP HEADER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (uiState.selectedFolder != null) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onCloseFolder,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to folders",
                                tint = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            DisplayHeading(
                                text = uiState.selectedFolder.name,
                                baseSize = 24.sp,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${uiState.selectedFolder.itemCount} items · ${formatFileSize(uiState.selectedFolder.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DisplayHeading(
                            text = "Album",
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
                }

                // Action icon row: Search, ViewMode (Grid/List), Sort
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (uiState.selectedFolder != null) {
                        Surface(
                            onClick = { onOrganizeFolder(uiState.selectedFolder.bucketId) },
                            color = colors.accent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.pressBounce()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Style,
                                    contentDescription = null,
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Organize",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = colors.onAccent
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onSetSearchActive(!uiState.isSearchActive) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isSearchActive) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (uiState.isSearchActive) "Close search" else "Search media",
                            tint = if (uiState.isSearchActive) colors.accent else colors.textPrimary
                        )
                    }

                    IconButton(
                        onClick = onToggleViewMode,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.viewMode == AlbumViewMode.GRID) {
                                Icons.AutoMirrored.Filled.ViewList
                            } else {
                                Icons.Default.GridView
                            },
                            contentDescription = "Switch grid or list view",
                            tint = colors.textPrimary
                        )
                    }

                    IconButton(
                        onClick = { showSortSheet = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort media",
                            tint = colors.textPrimary
                        )
                    }
                }
            }

            if (uiState.isSearchActive) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = if (uiState.browseMode == AlbumBrowseMode.FOLDERS && uiState.selectedFolder == null) {
                                "Search folders..."
                            } else {
                                "Search file or folder name..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = colors.textSecondary
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (uiState.selectedFolder == null) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = colors.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, colors.border),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AlbumBrowseMode.entries.forEach { mode ->
                                val selected = uiState.browseMode == mode
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) colors.surfaceSubtle else Color.Transparent,
                                    animationSpec = tween(if (reducedMotion) 0 else 200),
                                    label = "albumModeBg"
                                )
                                val textColor by animateColorAsState(
                                    targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                                    animationSpec = tween(if (reducedMotion) 0 else 180),
                                    label = "albumModeText"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(pillBg)
                                        .clickable { onSetBrowseMode(mode) }
                                        .pressBounce()
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accent)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
                                            color = textColor
                                        )
                                    }
                                }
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
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = colors.accent
                        )
                    }
                }
            }
        }

        // CONTENT AREA
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                permissionState == MediaPermissionState.NONE -> {
                    AlbumNoPermissionCard(
                        onAllowAccess = onRequestPermission,
                        onOpenSettings = onOpenAppSettings
                    )
                }

                uiState.isScanning && uiState.totalCount == 0 -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Loading gallery...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                uiState.totalCount == 0 -> {
                    AlbumEmptyCard(
                        title = "No media",
                        subtitle = uiState.scanError
                            ?: "No accessible photos or videos found on this device.",
                        actionLabel = "Refresh",
                        onAction = onRefreshMedia
                    )
                }

                else -> {
                    val contentKey = Triple(
                        uiState.browseMode,
                        uiState.selectedFolder?.bucketId,
                        uiState.viewMode
                    )
                    AnimatedContent(
                        targetState = contentKey,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else if (targetState.second != null && initialState.second == null) {
                                (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { -it / 5 } + fadeOut(tween(180)))
                            } else if (targetState.second == null && initialState.second != null) {
                                (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(180)))
                            } else {
                                fadeIn(tween(190)) togetherWith fadeOut(tween(150))
                            }
                        },
                        label = "albumContent"
                    ) { (mode, folderId, viewMode) ->
                        when {
                            mode == AlbumBrowseMode.ALL_MEDIA -> {
                                MediaCollectionView(
                                    items = uiState.allItems,
                                    viewMode = viewMode,
                                    gridState = allGridState,
                                    listState = allListState,
                                    pendingDeleteIds = uiState.pendingDeleteIds,
                                    imageLoader = imageLoader,
                                    emptyMessage = if (uiState.searchQuery.isNotBlank()) {
                                        "No items match \"${uiState.searchQuery}\"."
                                    } else {
                                        "No photos or videos found."
                                    },
                                    onItemClick = { index ->
                                        previewPair = uiState.allItems to index
                                    }
                                )
                            }

                            folderId != null -> {
                                MediaCollectionView(
                                    items = uiState.folderItems,
                                    viewMode = viewMode,
                                    gridState = folderDetailGridState,
                                    listState = folderDetailListState,
                                    pendingDeleteIds = uiState.pendingDeleteIds,
                                    imageLoader = imageLoader,
                                    emptyMessage = if (uiState.searchQuery.isNotBlank()) {
                                        "No items match \"${uiState.searchQuery}\" in this folder."
                                    } else {
                                        "This folder has no accessible media."
                                    },
                                    onItemClick = { index ->
                                        previewPair = uiState.folderItems to index
                                    }
                                )
                            }

                            else -> {
                                FoldersCollectionView(
                                    folders = uiState.folders,
                                    viewMode = viewMode,
                                    gridState = foldersGridState,
                                    listState = foldersListState,
                                    imageLoader = imageLoader,
                                    emptyMessage = if (uiState.searchQuery.isNotBlank()) {
                                        "No folders match \"${uiState.searchQuery}\"."
                                    } else {
                                        "No folders found."
                                    },
                                    onOpenFolder = onOpenFolder
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                DisplayHeading(
                    text = "Sort media",
                    baseSize = 20.sp,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))
                UniformOptionGrid(
                    items = MediaSort.entries,
                    selectedItem = uiState.sort,
                    labelProvider = { it.label },
                    onSelect = { sort ->
                        onSetSort(sort)
                        showSortSheet = false
                    },
                    columns = 2,
                    itemHeight = 42.dp
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    previewPair?.let { (items, index) ->
        if (index in items.indices) {
            MediaPreviewDialog(
                item = items[index],
                items = items,
                initialIndex = index,
                imageLoader = imageLoader,
                onDismiss = { previewPair = null }
            )
        }
    }
}

@Composable
private fun MediaCollectionView(
    items: List<MediaItem>,
    viewMode: AlbumViewMode,
    gridState: LazyGridState,
    listState: LazyListState,
    pendingDeleteIds: Set<Long>,
    imageLoader: ImageLoader,
    emptyMessage: String,
    onItemClick: (Int) -> Unit
) {
    val colors = SwiprTheme.colors
    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = 98.dp + navBottom

    if (viewMode == AlbumViewMode.GRID) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(bottom = listBottomPadding)
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.id },
                contentType = { _, item -> item.mediaType }
            ) { index, item ->
                AlbumGridTile(
                    item = item,
                    isPendingDelete = item.id in pendingDeleteIds,
                    imageLoader = imageLoader,
                    onClick = { onItemClick(index) }
                )
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = listBottomPadding)
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.id },
                contentType = { _, item -> item.mediaType }
            ) { index, item ->
                AlbumListRow(
                    item = item,
                    isPendingDelete = item.id in pendingDeleteIds,
                    imageLoader = imageLoader,
                    onClick = { onItemClick(index) }
                )
            }
        }
    }
}

@Composable
private fun FoldersCollectionView(
    folders: List<MediaFolder>,
    viewMode: AlbumViewMode,
    gridState: LazyGridState,
    listState: LazyListState,
    imageLoader: ImageLoader,
    emptyMessage: String,
    onOpenFolder: (Long) -> Unit
) {
    val colors = SwiprTheme.colors
    if (folders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = 98.dp + navBottom

    if (viewMode == AlbumViewMode.GRID) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = listBottomPadding)
        ) {
            gridItems(
                items = folders,
                key = { it.bucketId },
                contentType = { "folder_grid" }
            ) { folder ->
                FolderGridCard(
                    folder = folder,
                    imageLoader = imageLoader,
                    onClick = { onOpenFolder(folder.bucketId) }
                )
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = listBottomPadding)
        ) {
            items(
                items = folders,
                key = { it.bucketId },
                contentType = { "folder_list" }
            ) { folder ->
                FolderListRow(
                    folder = folder,
                    imageLoader = imageLoader,
                    onClick = { onOpenFolder(folder.bucketId) }
                )
            }
        }
    }
}

@Composable
private fun AlbumGridTile(
    item: MediaItem,
    isPendingDelete: Boolean,
    imageLoader: ImageLoader,
    onClick: () -> Unit
) {
    val colors = SwiprTheme.colors
    val context = LocalContext.current
    val request = remember(item.contentUri) {
        ImageRequest.Builder(context)
            .data(item.toUri())
            .size(360)
            .crossfade(true)
            .build()
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(colors.surface)
            .border(
                width = if (isPendingDelete) 1.5.dp else 0.5.dp,
                color = if (isPendingDelete) colors.destructive else colors.border,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = request,
            imageLoader = imageLoader,
            contentDescription = item.displayName.ifEmpty { item.mediaType.name },
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (item.mediaType == MediaType.VIDEO) {
            Surface(
                color = Color(0xCC101010),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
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

        if (isPendingDelete) {
            Surface(
                color = colors.destructive,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
            ) {
                Text(
                    text = "Del",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = colors.onDestructive,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun AlbumListRow(
    item: MediaItem,
    isPendingDelete: Boolean,
    imageLoader: ImageLoader,
    onClick: () -> Unit
) {
    val colors = SwiprTheme.colors
    val context = LocalContext.current
    val request = remember(item.contentUri) {
        ImageRequest.Builder(context)
            .data(item.toUri())
            .size(200)
            .crossfade(true)
            .build()
    }

    Surface(
        onClick = onClick,
        color = colors.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isPendingDelete) colors.destructive else colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.background)
            ) {
                AsyncImage(
                    model = request,
                    imageLoader = imageLoader,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (item.mediaType == MediaType.VIDEO) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA101010)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName.ifEmpty { item.mediaType.name },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${item.bucketName} · ${item.compactInfoLine()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isPendingDelete) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = colors.destructive,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "In review",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = colors.onDestructive,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderGridCard(
    folder: MediaFolder,
    imageLoader: ImageLoader,
    onClick: () -> Unit
) {
    val colors = SwiprTheme.colors
    val context = LocalContext.current
    val request = remember(folder.thumbnailUri) {
        ImageRequest.Builder(context)
            .data(android.net.Uri.parse(folder.thumbnailUri))
            .size(160)
            .crossfade(true)
            .build()
    }

    val topSurface = if (colors.isDark) Color(0xFF171717) else Color(0xFFFFFFFF)
    val bottomTray = if (colors.isDark) Color(0xFF242424) else Color(0xFFEFEFEF)

    Surface(
        onClick = onClick,
        color = bottomTray,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.pressBounce()
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Two-tone top folder icon surface matching screenshot reference
            Surface(
                color = topSurface,
                shape = RoundedCornerShape(19.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.18f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle small cover thumbnail in top-left corner
                    AsyncImage(
                        model = request,
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                    )

                    // Item count pill in top-right corner
                    Text(
                        text = "${folder.itemCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                    )

                    // Centered crisp outline folder icon
                    Icon(
                        painter = painterResource(R.drawable.ic_swipr_folder),
                        contentDescription = folder.name,
                        tint = colors.textPrimary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(34.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DisplayHeading(
                    text = folder.name,
                    baseSize = 13.sp,
                    color = colors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun FolderListRow(
    folder: MediaFolder,
    imageLoader: ImageLoader,
    onClick: () -> Unit
) {
    val colors = SwiprTheme.colors
    val context = LocalContext.current
    val request = remember(folder.thumbnailUri) {
        ImageRequest.Builder(context)
            .data(android.net.Uri.parse(folder.thumbnailUri))
            .size(220)
            .crossfade(true)
            .build()
    }

    Surface(
        onClick = onClick,
        color = colors.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.pressBounce()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.background),
                contentAlignment = Alignment.Center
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
                    baseSize = 16.sp,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${folder.itemCount} items · ${formatFileSize(folder.totalBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_swipr_folder),
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AlbumNoPermissionCard(
    onAllowAccess: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = SwiprTheme.colors
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Allow photo and video access to browse your gallery and folders offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onAllowAccess,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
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
}

@Composable
private fun AlbumEmptyCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = SwiprTheme.colors
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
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
}
