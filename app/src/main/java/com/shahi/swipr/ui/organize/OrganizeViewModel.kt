package com.shahi.swipr.ui.organize

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shahi.swipr.data.repository.MediaRepository
import com.shahi.swipr.data.repository.SettingsRepository
import com.shahi.swipr.domain.model.AppSettings
import com.shahi.swipr.domain.model.MediaDecision
import com.shahi.swipr.domain.model.MediaFilter
import com.shahi.swipr.domain.model.MediaFolder
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.SessionStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OrganizeUiState(
    val currentItem: MediaItem? = null,
    val nextItem: MediaItem? = null,
    val stats: SessionStats = SessionStats(),
    val activeFilter: MediaFilter = MediaFilter.ALL,
    val activeSort: MediaSort = MediaSort.NEWEST_FIRST,
    val availableFolders: List<MediaFolder> = emptyList(),
    val selectedFolder: MediaFolder? = null,
    val settings: AppSettings = AppSettings(),
    val canUndo: Boolean = false,
    val isScanning: Boolean = false,
    val scanError: String? = null
)

class OrganizeViewModel(
    private val mediaRepository: MediaRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val filterOverride = MutableStateFlow<MediaFilter?>(null)
    private val sortOverride = MutableStateFlow<MediaSort?>(null)
    private val selectedFolderIdFlow = MutableStateFlow<Long?>(null)

    private val selectionControlsFlow = combine(
        filterOverride,
        sortOverride,
        selectedFolderIdFlow
    ) { filter, sort, folderId ->
        Triple(filter, sort, folderId)
    }

    private val baseFlow = combine(
        mediaRepository.discoveredMedia,
        mediaRepository.decisionsMapFlow,
        settingsRepository.settings,
        selectionControlsFlow
    ) { discovered, decisions, settings, (filterOpt, sortOpt, folderIdOpt) ->
        val activeFilter = filterOpt ?: settings.defaultFilter
        val activeSort = sortOpt ?: settings.defaultSort
        val folders = MediaRepository.buildFolders(discovered, decisions)

        val selectedFolder = if (activeFilter == MediaFilter.FOLDER) {
            folderIdOpt?.let { id -> folders.firstOrNull { it.bucketId == id } }
        } else {
            null
        }

        val filtered = MediaRepository.filterMedia(
            items = discovered,
            filter = activeFilter,
            includeVideos = settings.includeVideos,
            includeScreenshots = settings.includeScreenshots,
            folderBucketId = selectedFolder?.bucketId
        )
        val stats = MediaRepository.computeStats(filtered, decisions)
        val unreviewed = filtered.filter { (decisions[it.id] ?: MediaDecision.UNREVIEWED) == MediaDecision.UNREVIEWED }
        val sortedQueue = MediaRepository.sortMedia(unreviewed, activeSort)

        OrganizeUiState(
            currentItem = sortedQueue.firstOrNull(),
            nextItem = sortedQueue.getOrNull(1),
            stats = stats,
            activeFilter = activeFilter,
            activeSort = activeSort,
            availableFolders = folders,
            selectedFolder = selectedFolder,
            settings = settings
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<OrganizeUiState> = combine(
        baseFlow,
        mediaRepository.canUndoFlow,
        mediaRepository.isScanning,
        mediaRepository.scanError
    ) { base, canUndo, isScanning, scanError ->
        base.copy(
            canUndo = canUndo,
            isScanning = isScanning,
            scanError = scanError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = OrganizeUiState(isScanning = true)
    )

    fun keepItem(item: MediaItem) {
        viewModelScope.launch {
            mediaRepository.recordDecision(item, MediaDecision.KEEP)
        }
    }

    fun markForDeletion(item: MediaItem) {
        viewModelScope.launch {
            mediaRepository.recordDecision(item, MediaDecision.PENDING_DELETE)
        }
    }

    fun undoLastAction() {
        viewModelScope.launch {
            mediaRepository.undoLastDecision()
        }
    }

    fun selectFilter(filter: MediaFilter) {
        filterOverride.value = filter
        if (filter != MediaFilter.FOLDER) {
            selectedFolderIdFlow.value = null
        }
    }

    fun selectFolder(bucketId: Long) {
        selectedFolderIdFlow.value = bucketId
        filterOverride.value = MediaFilter.FOLDER
    }

    fun clearFolderFilter() {
        selectedFolderIdFlow.value = null
        filterOverride.value = MediaFilter.ALL
    }

    fun selectSort(sort: MediaSort) {
        sortOverride.value = sort
    }

    fun refreshMedia(hasFullAccess: Boolean) {
        viewModelScope.launch {
            mediaRepository.refreshMedia(hasFullAccess)
        }
    }

    fun resetCurrentSelection() {
        viewModelScope.launch {
            val state = uiState.value
            val settings = settingsRepository.settings.first()
            mediaRepository.resetProgressForFilter(
                filter = state.activeFilter,
                includeVideos = settings.includeVideos,
                includeScreenshots = settings.includeScreenshots,
                folderBucketId = state.selectedFolder?.bucketId
            )
        }
    }
}
