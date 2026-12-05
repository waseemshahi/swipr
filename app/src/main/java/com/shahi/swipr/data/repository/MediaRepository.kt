package com.shahi.swipr.data.repository

import com.shahi.swipr.data.database.MediaDecisionDao
import com.shahi.swipr.data.database.MediaDecisionEntity
import com.shahi.swipr.data.media.MediaStoreScanner
import com.shahi.swipr.domain.model.MediaDecision
import com.shahi.swipr.domain.model.MediaFilter
import com.shahi.swipr.domain.model.MediaFolder
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.MediaType
import com.shahi.swipr.domain.model.SessionStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class MediaRepository(
    private val scanner: MediaStoreScanner,
    private val dao: MediaDecisionDao
) {
    private val actionMutex = Mutex()

    private val _discoveredMedia = MutableStateFlow<List<MediaItem>>(emptyList())
    val discoveredMedia: StateFlow<List<MediaItem>> = _discoveredMedia.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    val decisionsMapFlow: Flow<Map<Long, MediaDecision>> = dao.observeAllDecisions()
        .map { list ->
            list.associate { entity ->
                val decision = runCatching { MediaDecision.valueOf(entity.decision) }
                    .getOrDefault(MediaDecision.UNREVIEWED)
                entity.mediaId to decision
            }
        }

    val pendingDeleteItemsFlow: Flow<List<MediaItem>> = combine(
        _discoveredMedia,
        dao.observeByDecision(MediaDecision.PENDING_DELETE.name)
    ) { discovered, entities ->
        val discoveredById = discovered.associateBy { it.id }
        entities.map { entity ->
            discoveredById[entity.mediaId] ?: entity.toMediaItem()
        }
    }

    val canUndoFlow: Flow<Boolean> = dao.observeUndoCount().map { it > 0 }

    suspend fun refreshMedia(hasFullAccess: Boolean) {
        _isScanning.value = true
        _scanError.value = null
        try {
            val items = scanner.scanMedia(includeImages = true, includeVideos = true)
            _discoveredMedia.value = items

            if (hasFullAccess) {
                reconcileMissingItems(items)
            }
        } catch (_: SecurityException) {
            _scanError.value = "Media permission is required to load your photos and videos."
        } catch (_: Exception) {
            _scanError.value = "Could not load your media library. Pull or tap refresh to try again."
        } finally {
            _isScanning.value = false
        }
    }

    private suspend fun reconcileMissingItems(scannedItems: List<MediaItem>) = withContext(Dispatchers.IO) {
        val scannedIds = scannedItems.mapTo(HashSet(scannedItems.size)) { it.id }
        val stored = dao.getAllDecisions()
        val missingEntities = stored.filter { it.mediaId !in scannedIds }
        if (missingEntities.isEmpty()) return@withContext

        // Double-check against ContentResolver before cleaning up so we never lose valid decisions.
        val stillExisting = scanner.findExistingUris(missingEntities.map { android.net.Uri.parse(it.contentUri) })
        val confirmedGoneIds = missingEntities
            .filter { android.net.Uri.parse(it.contentUri) !in stillExisting }
            .map { it.mediaId }

        if (confirmedGoneIds.isNotEmpty()) {
            dao.resetMediaIds(confirmedGoneIds)
        }
    }

    suspend fun recordDecision(item: MediaItem, newDecision: MediaDecision) {
        actionMutex.withLock {
            withContext(Dispatchers.IO) {
                val existing = dao.getById(item.id)
                val previous = existing?.let {
                    runCatching { MediaDecision.valueOf(it.decision) }.getOrDefault(MediaDecision.UNREVIEWED)
                } ?: MediaDecision.UNREVIEWED

                if (previous == newDecision) return@withContext

                val entity = MediaDecisionEntity.fromMediaItem(
                    item = item,
                    decision = newDecision,
                    timestamp = System.currentTimeMillis()
                )
                dao.recordDecisionWithUndo(entity, previous)
            }
        }
    }

    suspend fun undoLastDecision(): Boolean {
        return actionMutex.withLock {
            withContext(Dispatchers.IO) {
                val latest = dao.getLatestUndo() ?: return@withContext false
                val previous = runCatching {
                    MediaDecision.valueOf(latest.previousDecision)
                }.getOrDefault(MediaDecision.UNREVIEWED)

                if (previous == MediaDecision.UNREVIEWED) {
                    dao.deleteDecisionById(latest.mediaId)
                } else {
                    val existing = dao.getById(latest.mediaId)
                    if (existing != null) {
                        dao.upsertDecision(
                            existing.copy(
                                decision = previous.name,
                                decisionTimestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }
                dao.deleteUndoById(latest.id)
                true
            }
        }
    }

    suspend fun restorePendingDeletes(mediaIds: List<Long>) {
        if (mediaIds.isEmpty()) return
        actionMutex.withLock {
            withContext(Dispatchers.IO) {
                dao.restoreFromPendingDelete(mediaIds)
            }
        }
    }

    suspend fun removeDeletedItems(deletedIds: List<Long>) {
        if (deletedIds.isEmpty()) return
        actionMutex.withLock {
            withContext(Dispatchers.IO) {
                val idSet = deletedIds.toHashSet()
                dao.resetMediaIds(deletedIds)
                _discoveredMedia.value = _discoveredMedia.value.filterNot { it.id in idSet }
            }
        }
    }

    suspend fun resetProgressForFilter(
        filter: MediaFilter,
        includeVideos: Boolean,
        includeScreenshots: Boolean,
        folderBucketId: Long? = null
    ) {
        actionMutex.withLock {
            withContext(Dispatchers.IO) {
                val matchingIds = filterMedia(
                    items = _discoveredMedia.value,
                    filter = filter,
                    includeVideos = includeVideos,
                    includeScreenshots = includeScreenshots,
                    folderBucketId = folderBucketId
                ).map { it.id }

                if (filter == MediaFilter.ALL && includeVideos && includeScreenshots) {
                    dao.resetAll()
                } else {
                    dao.resetMediaIds(matchingIds)
                }
            }
        }
    }

    suspend fun resetAllProgress() {
        actionMutex.withLock {
            withContext(Dispatchers.IO) {
                dao.resetAll()
            }
        }
    }

    companion object {
        private const val LARGE_FILE_THRESHOLD_BYTES = 5L * 1024L * 1024L // 5 MB
        private const val RECENT_WINDOW_DAYS = 7L

        fun filterMedia(
            items: List<MediaItem>,
            filter: MediaFilter,
            includeVideos: Boolean,
            includeScreenshots: Boolean,
            nowMillis: Long = System.currentTimeMillis(),
            folderBucketId: Long? = null
        ): List<MediaItem> {
            val recentCutoffSeconds = (nowMillis - TimeUnit.DAYS.toMillis(RECENT_WINDOW_DAYS)) / 1000L
            val similarIds = if (filter == MediaFilter.SIMILAR) findSimilarItemIds(items) else emptySet()

            return items.filter { item ->
                if (!includeVideos && item.mediaType == MediaType.VIDEO &&
                    filter != MediaFilter.VIDEOS && filter != MediaFilter.FOLDER
                ) {
                    return@filter false
                }
                if (!includeScreenshots && item.isScreenshot &&
                    filter != MediaFilter.SCREENSHOTS && filter != MediaFilter.FOLDER
                ) {
                    return@filter false
                }

                when (filter) {
                    MediaFilter.ALL -> true
                    MediaFilter.PHOTOS -> item.mediaType == MediaType.PHOTO
                    MediaFilter.VIDEOS -> item.mediaType == MediaType.VIDEO
                    MediaFilter.SCREENSHOTS -> item.isScreenshot
                    MediaFilter.RECENT -> item.dateAddedSeconds >= recentCutoffSeconds
                    MediaFilter.LARGE_FILES -> item.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES
                    MediaFilter.SIMILAR -> item.id in similarIds
                    MediaFilter.FOLDER -> folderBucketId != null && item.bucketId == folderBucketId
                }
            }
        }

        /**
         * Identifies exact-size duplicates across folders and rapid burst shots
         * taken within 4 seconds with matching resolution, 100% offline in O(N log N).
         */
        fun findSimilarItemIds(items: List<MediaItem>): Set<Long> {
            val photos = items.filter { it.mediaType == MediaType.PHOTO }
            if (photos.size < 2) return emptySet()

            val result = HashSet<Long>()

            // 1. Exact file size + resolution duplicates (e.g. saved twice or copied across folders)
            photos.filter { it.sizeBytes > 0L && it.width > 0 && it.height > 0 }
                .groupBy { Triple(it.sizeBytes, it.width, it.height) }
                .values
                .forEach { group ->
                    if (group.size >= 2) {
                        group.forEach { result.add(it.id) }
                    }
                }

            // 2. Burst / rapid-fire shots in the same folder with matching dimensions within 4s
            photos.groupBy { Triple(it.bucketId, it.width, it.height) }
                .values
                .forEach { group ->
                    if (group.size < 2) return@forEach
                    val sorted = group.sortedBy { it.effectiveDateMillis }
                    for (i in 0 until sorted.lastIndex) {
                        val a = sorted[i]
                        val b = sorted[i + 1]
                        val timeDiff = kotlin.math.abs(b.effectiveDateMillis - a.effectiveDateMillis)
                        val maxBytes = maxOf(a.sizeBytes, b.sizeBytes).coerceAtLeast(1L)
                        val sizeDiffRatio = kotlin.math.abs(a.sizeBytes - b.sizeBytes).toFloat() / maxBytes.toFloat()
                        if (timeDiff in 0L..4_000L && sizeDiffRatio <= 0.35f) {
                            result.add(a.id)
                            result.add(b.id)
                        }
                    }
                }

            return result
        }

        fun sortMedia(items: List<MediaItem>, sort: MediaSort): List<MediaItem> {
            return when (sort) {
                MediaSort.NEWEST_FIRST -> items.sortedWith(
                    compareByDescending<MediaItem> { it.effectiveDateMillis }.thenByDescending { it.id }
                )
                MediaSort.OLDEST_FIRST -> items.sortedWith(
                    compareBy<MediaItem> { it.effectiveDateMillis }.thenBy { it.id }
                )
                MediaSort.LARGEST_FIRST -> items.sortedWith(
                    compareByDescending<MediaItem> { it.sizeBytes }.thenByDescending { it.id }
                )
                MediaSort.SMALLEST_FIRST -> items.sortedWith(
                    compareBy<MediaItem> { it.sizeBytes }.thenBy { it.id }
                )
                MediaSort.FILENAME_ASC -> items.sortedWith(
                    compareBy<MediaItem> { it.displayName.lowercase() }.thenBy { it.id }
                )
            }
        }

        fun buildFolders(
            items: List<MediaItem>,
            decisions: Map<Long, MediaDecision> = emptyMap()
        ): List<MediaFolder> {
            if (items.isEmpty()) return emptyList()
            return items.groupBy { it.bucketId }
                .map { (bucketId, group) ->
                    val sortedNewest = group.sortedWith(
                        compareByDescending<MediaItem> { it.effectiveDateMillis }.thenByDescending { it.id }
                    )
                    val cover = sortedNewest.first()
                    var reviewed = 0
                    var unreviewed = 0
                    var totalBytes = 0L
                    for (entry in group) {
                        totalBytes += entry.sizeBytes.coerceAtLeast(0L)
                        val decision = decisions[entry.id] ?: MediaDecision.UNREVIEWED
                        if (decision == MediaDecision.UNREVIEWED) {
                            unreviewed++
                        } else {
                            reviewed++
                        }
                    }
                    MediaFolder(
                        bucketId = bucketId,
                        name = cover.bucketName.ifBlank { "Storage" },
                        relativePath = cover.relativePath,
                        itemCount = group.size,
                        reviewedCount = reviewed,
                        unreviewedCount = unreviewed,
                        thumbnailUri = cover.contentUri,
                        latestDateMillis = cover.effectiveDateMillis,
                        totalBytes = totalBytes
                    )
                }
                .sortedWith(
                    compareByDescending<MediaFolder> { it.latestDateMillis }
                        .thenBy { it.name.lowercase() }
                )
        }

        fun computeStats(
            items: List<MediaItem>,
            decisions: Map<Long, MediaDecision>
        ): SessionStats {
            var kept = 0
            var pendingDelete = 0
            var remaining = 0
            for (item in items) {
                when (decisions[item.id] ?: MediaDecision.UNREVIEWED) {
                    MediaDecision.KEEP -> kept++
                    MediaDecision.PENDING_DELETE -> pendingDelete++
                    MediaDecision.UNREVIEWED -> remaining++
                }
            }
            val reviewed = kept + pendingDelete
            return SessionStats(
                totalDiscovered = items.size,
                reviewed = reviewed,
                kept = kept,
                pendingDelete = pendingDelete,
                remaining = remaining
            )
        }
    }
}
