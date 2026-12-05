package com.shahi.swipr

import com.shahi.swipr.data.repository.MediaRepository
import com.shahi.swipr.domain.model.AppSettings
import com.shahi.swipr.domain.model.DisplayFont
import com.shahi.swipr.domain.model.MediaDecision
import com.shahi.swipr.domain.model.MediaFilter
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaSort
import com.shahi.swipr.domain.model.MediaType
import com.shahi.swipr.domain.model.formatDuration
import com.shahi.swipr.domain.model.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class MediaRepositoryLogicTest {

    private val nowMillis = 1_700_000_000_000L
    private val nowSeconds = nowMillis / 1000L

    private fun item(
        id: Long,
        type: MediaType = MediaType.PHOTO,
        size: Long = 1_000_000L,
        dateAddedSec: Long = nowSeconds,
        isScreenshot: Boolean = false,
        bucketId: Long = if (isScreenshot) 200L else 100L,
        displayName: String = "item_$id"
    ) = MediaItem(
        id = id,
        contentUri = "content://media/external/images/media/$id",
        displayName = displayName,
        mediaType = type,
        mimeType = if (type == MediaType.PHOTO) "image/jpeg" else "video/mp4",
        sizeBytes = size,
        dateAddedSeconds = dateAddedSec,
        dateTakenMillis = dateAddedSec * 1000L,
        bucketId = bucketId,
        bucketName = if (isScreenshot) "Screenshots" else "Camera",
        relativePath = if (isScreenshot) "Pictures/Screenshots/" else "DCIM/Camera/",
        durationMillis = if (type == MediaType.VIDEO) 30_000L else 0L,
        width = 1080,
        height = 1920,
        isScreenshot = isScreenshot
    )

    @Test
    fun `filterMedia handles all filters and include flags`() {
        val oldSec = nowSeconds - TimeUnit.DAYS.toSeconds(20)
        val photo = item(1, MediaType.PHOTO, size = 2_000_000L, dateAddedSec = nowSeconds)
        val video = item(2, MediaType.VIDEO, size = 12_000_000L, dateAddedSec = oldSec)
        val shot = item(3, MediaType.PHOTO, size = 500_000L, dateAddedSec = nowSeconds, isScreenshot = true)
        val all = listOf(photo, video, shot)

        assertEquals(listOf(photo, video, shot), MediaRepository.filterMedia(all, MediaFilter.ALL, true, true, nowMillis))
        assertEquals(listOf(photo, shot), MediaRepository.filterMedia(all, MediaFilter.PHOTOS, true, true, nowMillis))
        assertEquals(listOf(video), MediaRepository.filterMedia(all, MediaFilter.VIDEOS, true, true, nowMillis))
        assertEquals(listOf(shot), MediaRepository.filterMedia(all, MediaFilter.SCREENSHOTS, true, true, nowMillis))
        assertEquals(listOf(photo, shot), MediaRepository.filterMedia(all, MediaFilter.RECENT, true, true, nowMillis))
        assertEquals(listOf(video), MediaRepository.filterMedia(all, MediaFilter.LARGE_FILES, true, true, nowMillis))
        assertEquals(listOf(photo), MediaRepository.filterMedia(all, MediaFilter.ALL, includeVideos = false, includeScreenshots = false, nowMillis))
        assertEquals(listOf(shot), MediaRepository.filterMedia(all, MediaFilter.FOLDER, includeVideos = true, includeScreenshots = true, nowMillis, folderBucketId = 200L))
    }

    @Test
    fun `findSimilarItemIds detects duplicates and burst shots`() {
        val dup1 = item(1, size = 2_500_000L, bucketId = 100L, dateAddedSec = 1000L)
        val dup2 = item(2, size = 2_500_000L, bucketId = 300L, dateAddedSec = 5000L)
        val burst1 = item(3, size = 1_800_000L, bucketId = 100L, dateAddedSec = 2000L)
        val burst2 = item(4, size = 1_750_000L, bucketId = 100L, dateAddedSec = 2002L)
        val unique = item(5, size = 900_000L, bucketId = 400L, dateAddedSec = 9000L)

        val similar = MediaRepository.findSimilarItemIds(listOf(dup1, dup2, burst1, burst2, unique))
        assertEquals(setOf(1L, 2L, 3L, 4L), similar)
    }

    @Test
    fun `buildFolders groups media and computes folder progress`() {
        val cam1 = item(1, bucketId = 100L, dateAddedSec = 200L)
        val cam2 = item(2, bucketId = 100L, dateAddedSec = 300L)
        val dl = item(3, bucketId = 300L, dateAddedSec = 100L, displayName = "dl_3")
        val decisions = mapOf(1L to MediaDecision.KEEP)

        val folders = MediaRepository.buildFolders(listOf(cam1, cam2, dl), decisions)
        assertEquals(2, folders.size)
        assertEquals(100L, folders[0].bucketId)
        assertEquals(2, folders[0].itemCount)
        assertEquals(1, folders[0].reviewedCount)
        assertEquals(1, folders[0].unreviewedCount)
        assertEquals(cam2.contentUri, folders[0].thumbnailUri)
    }

    @Test
    fun `default display font is NType82 Headline with five options`() {
        assertEquals(DisplayFont.NTYPE82_HEADLINE, AppSettings().displayFont)
        assertEquals(5, DisplayFont.entries.size)
    }

    @Test
    fun `sortMedia sorts deterministically`() {
        val a = item(1, size = 300L, dateAddedSec = 100L)
        val b = item(2, size = 100L, dateAddedSec = 300L)
        val c = item(3, size = 200L, dateAddedSec = 200L)
        val items = listOf(a, b, c)

        assertEquals(listOf(b, c, a), MediaRepository.sortMedia(items, MediaSort.NEWEST_FIRST))
        assertEquals(listOf(a, c, b), MediaRepository.sortMedia(items, MediaSort.OLDEST_FIRST))
        assertEquals(listOf(a, c, b), MediaRepository.sortMedia(items, MediaSort.LARGEST_FIRST))
        assertEquals(listOf(b, c, a), MediaRepository.sortMedia(items, MediaSort.SMALLEST_FIRST))
    }

    @Test
    fun `computeStats calculates counts accurately`() {
        val items = listOf(item(1), item(2), item(3), item(4))
        val decisions = mapOf(
            1L to MediaDecision.KEEP,
            2L to MediaDecision.PENDING_DELETE,
            99L to MediaDecision.KEEP
        )
        val stats = MediaRepository.computeStats(items, decisions)
        assertEquals(4, stats.totalDiscovered)
        assertEquals(2, stats.reviewed)
        assertEquals(1, stats.kept)
        assertEquals(1, stats.pendingDelete)
        assertEquals(2, stats.remaining)
        assertEquals(0.5f, stats.progressFraction, 0.001f)
    }

    @Test
    fun `formatters output readable labels`() {
        assertEquals("0 B", formatFileSize(0L))
        assertEquals("2.0 MB", formatFileSize(2L * 1024L * 1024L))
        assertEquals("01:05", formatDuration(65_000L))
        assertEquals("1:01:01", formatDuration(3_661_000L))
    }
}
