package com.shahi.swipr.ui.review

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shahi.swipr.data.media.DeletePreparation
import com.shahi.swipr.data.media.LegacyDeleteStep
import com.shahi.swipr.data.media.MediaDeletionManager
import com.shahi.swipr.data.repository.MediaRepository
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.formatFileSize
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReviewUiState(
    val items: List<MediaItem> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
    val totalBytes: Long = 0L,
    val selectedBytes: Long = 0L,
    val isDeleting: Boolean = false,
    val statusMessage: String? = null
) {
    val allSelected: Boolean
        get() = items.isNotEmpty() && selectedIds.size == items.size
}

class ReviewViewModel(
    private val mediaRepository: MediaRepository,
    private val deletionManager: MediaDeletionManager
) : ViewModel() {

    private val selectedIdsFlow = MutableStateFlow<Set<Long>>(emptySet())
    private val isDeletingFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val _intentSenderChannel = Channel<IntentSender>(Channel.BUFFERED)
    val intentSenderEvents = _intentSenderChannel.receiveAsFlow()

    private var pendingRequestedItems: List<MediaItem> = emptyList()
    private var pendingDirectlyDeleted: List<MediaItem> = emptyList()
    private var pendingAlreadyGone: List<MediaItem> = emptyList()
    private var legacyQueue: MutableList<LegacyDeleteStep> = mutableListOf()
    private var currentLegacyStep: LegacyDeleteStep? = null
    private var legacyDeletedItems: MutableList<MediaItem> = mutableListOf()

    val uiState: StateFlow<ReviewUiState> = combine(
        mediaRepository.pendingDeleteItemsFlow,
        selectedIdsFlow,
        isDeletingFlow,
        statusMessageFlow
    ) { items, selectedIds, isDeleting, statusMsg ->
        val validIds = items.mapTo(HashSet(items.size)) { it.id }
        val sanitizedSelection = selectedIds.filterTo(HashSet()) { it in validIds }
        val totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val selectedBytes = items.filter { it.id in sanitizedSelection }.sumOf { it.sizeBytes.coerceAtLeast(0L) }

        ReviewUiState(
            items = items,
            selectedIds = sanitizedSelection,
            totalBytes = totalBytes,
            selectedBytes = selectedBytes,
            isDeleting = isDeleting,
            statusMessage = statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ReviewUiState()
    )

    fun toggleSelection(mediaId: Long) {
        val current = selectedIdsFlow.value
        selectedIdsFlow.value = if (mediaId in current) current - mediaId else current + mediaId
    }

    fun toggleSelectAll() {
        val items = uiState.value.items
        if (items.isEmpty()) return
        selectedIdsFlow.value = if (uiState.value.allSelected) {
            emptySet()
        } else {
            items.mapTo(HashSet(items.size)) { it.id }
        }
    }

    fun restoreSelected() {
        val ids = uiState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            mediaRepository.restorePendingDeletes(ids)
            selectedIdsFlow.value = emptySet()
            val label = if (ids.size == 1) "1 item restored." else "${ids.size} items restored."
            statusMessageFlow.value = label
        }
    }

    fun restoreSingle(mediaId: Long) {
        viewModelScope.launch {
            mediaRepository.restorePendingDeletes(listOf(mediaId))
            selectedIdsFlow.value = selectedIdsFlow.value - mediaId
            statusMessageFlow.value = "Item restored."
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun deleteSelected() {
        val state = uiState.value
        val targets = state.items.filter { it.id in state.selectedIds }
        if (targets.isEmpty() || state.isDeleting) return
        startDeleteFlow(targets)
    }

    fun deleteSingle(item: MediaItem) {
        if (uiState.value.isDeleting) return
        startDeleteFlow(listOf(item))
    }

    private fun startDeleteFlow(targets: List<MediaItem>) {
        viewModelScope.launch {
            isDeletingFlow.value = true
            statusMessageFlow.value = null
            when (val prep = deletionManager.prepareDeletion(targets)) {
                is DeletePreparation.Error -> {
                    isDeletingFlow.value = false
                    statusMessageFlow.value = prep.message
                }
                is DeletePreparation.Ready -> {
                    pendingAlreadyGone = prep.alreadyGoneItems
                    pendingDirectlyDeleted = prep.directlyDeletedItems
                    pendingRequestedItems = prep.itemsRequiringConsent
                    legacyQueue = prep.legacyQueue.toMutableList()
                    legacyDeletedItems.clear()

                    val immediateDeleted = prep.alreadyGoneItems + prep.directlyDeletedItems
                    if (immediateDeleted.isNotEmpty()) {
                        mediaRepository.removeDeletedItems(immediateDeleted.map { it.id })
                        selectedIdsFlow.value = selectedIdsFlow.value - immediateDeleted.map { it.id }.toSet()
                    }

                    val sender = prep.intentSender
                    if (sender == null) {
                        isDeletingFlow.value = false
                        val freed = immediateDeleted.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                        statusMessageFlow.value = formatSuccessMessage(immediateDeleted.size, freed)
                    } else if (legacyQueue.isNotEmpty()) {
                        val first = legacyQueue.removeAt(0)
                        currentLegacyStep = first
                        _intentSenderChannel.send(first.intentSender)
                    } else {
                        currentLegacyStep = null
                        _intentSenderChannel.send(sender)
                    }
                }
            }
        }
    }

    fun onSystemDeleteResult(resultOk: Boolean) {
        viewModelScope.launch {
            val legacyStep = currentLegacyStep
            if (legacyStep != null) {
                if (resultOk && deletionManager.retryLegacySingleDelete(legacyStep.item)) {
                    legacyDeletedItems.add(legacyStep.item)
                }
                if (legacyQueue.isNotEmpty()) {
                    val next = legacyQueue.removeAt(0)
                    currentLegacyStep = next
                    _intentSenderChannel.send(next.intentSender)
                    return@launch
                }
                currentLegacyStep = null
                finalizeLegacyDeletion()
                return@launch
            }

            // Android 11+ MediaStore.createDeleteRequest verification
            val requested = pendingRequestedItems
            val (verifiedDeleted, stillPresent) = deletionManager.verifyDeletedItems(requested)

            val allRemoved = pendingAlreadyGone + pendingDirectlyDeleted + verifiedDeleted
            if (allRemoved.isNotEmpty()) {
                mediaRepository.removeDeletedItems(allRemoved.map { it.id })
                selectedIdsFlow.value = selectedIdsFlow.value - allRemoved.map { it.id }.toSet()
            }

            val freed = allRemoved.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            statusMessageFlow.value = when {
                allRemoved.isNotEmpty() && stillPresent.isEmpty() -> {
                    formatSuccessMessage(allRemoved.size, freed)
                }
                allRemoved.isNotEmpty() && stillPresent.isNotEmpty() -> {
                    "Deleted ${allRemoved.size} of ${allRemoved.size + stillPresent.size} items. ${stillPresent.size} kept in Review."
                }
                !resultOk -> {
                    "Deletion cancelled. Nothing was removed."
                }
                else -> {
                    "Could not delete the selected items. Please try again."
                }
            }

            pendingAlreadyGone = emptyList()
            pendingDirectlyDeleted = emptyList()
            pendingRequestedItems = emptyList()
            isDeletingFlow.value = false
        }
    }

    private suspend fun finalizeLegacyDeletion() {
        val allRemoved = pendingAlreadyGone + pendingDirectlyDeleted + legacyDeletedItems
        if (allRemoved.isNotEmpty()) {
            mediaRepository.removeDeletedItems(allRemoved.map { it.id })
            selectedIdsFlow.value = selectedIdsFlow.value - allRemoved.map { it.id }.toSet()
        }
        val totalRequested = pendingAlreadyGone.size + pendingDirectlyDeleted.size + pendingRequestedItems.size
        val remainingCount = (totalRequested - allRemoved.size).coerceAtLeast(0)
        val freed = allRemoved.sumOf { it.sizeBytes.coerceAtLeast(0L) }

        statusMessageFlow.value = when {
            allRemoved.isNotEmpty() && remainingCount == 0 -> formatSuccessMessage(allRemoved.size, freed)
            allRemoved.isNotEmpty() && remainingCount > 0 ->
                "Deleted ${allRemoved.size} of $totalRequested items. $remainingCount kept in Review."
            else -> "Deletion cancelled. Nothing was removed."
        }

        pendingAlreadyGone = emptyList()
        pendingDirectlyDeleted = emptyList()
        pendingRequestedItems = emptyList()
        legacyDeletedItems.clear()
        isDeletingFlow.value = false
    }

    private fun formatSuccessMessage(count: Int, freedBytes: Long): String {
        val itemWord = if (count == 1) "item" else "items"
        return if (freedBytes > 0L) {
            "Deleted $count $itemWord (${formatFileSize(freedBytes)} freed)."
        } else {
            "Deleted $count $itemWord."
        }
    }
}
