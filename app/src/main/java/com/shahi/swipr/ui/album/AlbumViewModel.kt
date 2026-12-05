package com.shahi.swipr.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shahi.swipr.data.repository.MediaRepository
import com.shahi.swipr.domain.model.MediaDecision
import com.shahi.swipr.domain.model.MediaFolder
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AlbumBrowseMode(val label: String) {
    ALL_MEDIA("All media"),
    FOLDERS("Folders")
}

enum class AlbumViewMode {
    GRID,
    LIST
}

data class AlbumUiState(
    val browseMode: AlbumBrowseMode = AlbumBrowseMode.ALL_MEDIA,
    val viewMode: AlbumViewMode = AlbumViewMode.GRID,
    val sort: MediaSort = MediaSort.NEWEST_FIRST,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val selectedFolder: MediaFolder? = null,
    val allItems: List<MediaItem> = emptyList(),
    val folders: List<MediaFolder> = emptyList(),
    val folderItems: List<MediaItem> = emptyList(),
    val pendingDeleteIds: Set<Long> = emptySet(),
    val totalCount: Int = 0,
    val isScanning: Boolean = false,
    val scanError: String? = null
)

class AlbumViewModel(
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val browseModeFlow = MutableStateFlow(AlbumBrowseMode.ALL_MEDIA)
    private val viewModeFlow = MutableStateFlow(AlbumViewMode.GRID)
    private val sortFlow = MutableStateFlow(MediaSort.NEWEST_FIRST)
    private val searchQueryFlow = MutableStateFlow("")
    private val searchActiveFlow = MutableStateFlow(false)
    private val selectedFolderIdFlow = MutableStateFlow<Long?>(null)

    private val filterParamsFlow = combine(
        browseModeFlow,
        viewModeFlow,
        sortFlow,
        searchQueryFlow,
        selectedFolderIdFlow
    ) { browseMode, viewMode, sort, query, folderId ->
        AlbumFilterParams(browseMode, viewMode, sort, query, folderId)
    }

    private val computedFlow = combine(
        mediaRepository.discoveredMedia,
        mediaRepository.decisionsMapFlow,
        filterParamsFlow,
        searchActiveFlow
    ) { discovered, decisions, params, searchActive ->
        val query = params.query.trim()
        val pendingDeleteIds = decisions.entries
            .filter { it.value == MediaDecision.PENDING_DELETE }
            .mapTo(HashSet()) { it.key }

        val sortedAll = MediaRepository.sortMedia(discovered, params.sort)
        val searchedAll = if (query.isEmpty()) {
            sortedAll
        } else {
            sortedAll.filter { item ->
                item.displayName.contains(query, ignoreCase = true) ||
                    item.bucketName.contains(query, ignoreCase = true)
            }
        }

        val allFolders = MediaRepository.buildFolders(discovered, decisions)
        val searchedFolders = if (query.isEmpty()) {
            allFolders
        } else {
            allFolders.filter { folder ->
                folder.name.contains(query, ignoreCase = true)
            }
        }

        val activeFolder = params.folderId?.let { id ->
            allFolders.firstOrNull { it.bucketId == id }
        }

        val folderItems = if (activeFolder != null) {
            searchedAll.filter { it.bucketId == activeFolder.bucketId }
        } else {
            emptyList()
        }

        AlbumUiState(
            browseMode = params.browseMode,
            viewMode = params.viewMode,
            sort = params.sort,
            searchQuery = params.query,
            isSearchActive = searchActive,
            selectedFolder = activeFolder,
            allItems = searchedAll,
            folders = searchedFolders,
            folderItems = folderItems,
            pendingDeleteIds = pendingDeleteIds,
            totalCount = discovered.size
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<AlbumUiState> = combine(
        computedFlow,
        mediaRepository.isScanning,
        mediaRepository.scanError
    ) { state, isScanning, scanError ->
        state.copy(
            isScanning = isScanning,
            scanError = scanError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AlbumUiState(isScanning = true)
    )

    fun setBrowseMode(mode: AlbumBrowseMode) {
        browseModeFlow.value = mode
        if (mode == AlbumBrowseMode.ALL_MEDIA) {
            selectedFolderIdFlow.value = null
        }
    }

    fun toggleViewMode() {
        viewModeFlow.value = if (viewModeFlow.value == AlbumViewMode.GRID) {
            AlbumViewMode.LIST
        } else {
            AlbumViewMode.GRID
        }
    }

    fun setSort(sort: MediaSort) {
        sortFlow.value = sort
    }

    fun setSearchActive(active: Boolean) {
        searchActiveFlow.value = active
        if (!active) {
            searchQueryFlow.value = ""
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun openFolder(bucketId: Long) {
        selectedFolderIdFlow.value = bucketId
    }

    fun closeFolder() {
        selectedFolderIdFlow.value = null
    }

    fun refreshMedia(hasFullAccess: Boolean) {
        viewModelScope.launch {
            mediaRepository.refreshMedia(hasFullAccess)
        }
    }

    private data class AlbumFilterParams(
        val browseMode: AlbumBrowseMode,
        val viewMode: AlbumViewMode,
        val sort: MediaSort,
        val query: String,
        val folderId: Long?
    )
}
