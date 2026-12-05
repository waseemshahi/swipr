package com.shahi.swipr.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.shahi.swipr.domain.model.MediaDecision
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaType

@Entity(tableName = "media_decisions")
data class MediaDecisionEntity(
    @PrimaryKey
    val mediaId: Long,
    val contentUri: String,
    val displayName: String,
    val mediaType: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val dateTakenMillis: Long,
    val bucketName: String,
    val relativePath: String,
    val durationMillis: Long,
    val width: Int,
    val height: Int,
    val isScreenshot: Boolean,
    val decision: String,
    val decisionTimestamp: Long
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = mediaId,
        contentUri = contentUri,
        displayName = displayName,
        mediaType = MediaType.valueOf(mediaType),
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        dateAddedSeconds = dateAddedSeconds,
        dateTakenMillis = dateTakenMillis,
        bucketName = bucketName,
        relativePath = relativePath,
        durationMillis = durationMillis,
        width = width,
        height = height,
        isScreenshot = isScreenshot
    )

    companion object {
        fun fromMediaItem(
            item: MediaItem,
            decision: MediaDecision,
            timestamp: Long
        ): MediaDecisionEntity = MediaDecisionEntity(
            mediaId = item.id,
            contentUri = item.contentUri,
            displayName = item.displayName,
            mediaType = item.mediaType.name,
            mimeType = item.mimeType,
            sizeBytes = item.sizeBytes,
            dateAddedSeconds = item.dateAddedSeconds,
            dateTakenMillis = item.dateTakenMillis,
            bucketName = item.bucketName,
            relativePath = item.relativePath,
            durationMillis = item.durationMillis,
            width = item.width,
            height = item.height,
            isScreenshot = item.isScreenshot,
            decision = decision.name,
            decisionTimestamp = timestamp
        )
    }
}
