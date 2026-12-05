package com.shahi.swipr.domain.model

import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

enum class MediaType {
    PHOTO,
    VIDEO
}

enum class MediaDecision {
    UNREVIEWED,
    KEEP,
    PENDING_DELETE
}

enum class MediaFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    SCREENSHOTS("Screenshots"),
    RECENT("Recent"),
    LARGE_FILES("Large files"),
    SIMILAR("Similar"),
    FOLDER("Folder")
}

enum class MediaSort(val label: String) {
    NEWEST_FIRST("Newest first"),
    OLDEST_FIRST("Oldest first"),
    LARGEST_FIRST("Largest first"),
    SMALLEST_FIRST("Smallest first"),
    FILENAME_ASC("Filename A–Z")
}

data class MediaItem(
    val id: Long,
    val contentUri: String,
    val displayName: String,
    val mediaType: MediaType,
    val mimeType: String,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val dateTakenMillis: Long,
    val bucketId: Long = 0L,
    val bucketName: String,
    val relativePath: String,
    val durationMillis: Long,
    val width: Int,
    val height: Int,
    val isScreenshot: Boolean
) {
    fun toUri(): Uri = Uri.parse(contentUri)

    val effectiveDateMillis: Long
        get() = if (dateTakenMillis > 0L) dateTakenMillis else dateAddedSeconds * 1000L

    fun formattedSize(): String = formatFileSize(sizeBytes)

    fun formattedDuration(): String = formatDuration(durationMillis)

    fun formattedDate(): String {
        val millis = effectiveDateMillis
        if (millis <= 0L) return ""
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun compactInfoLine(): String {
        val typeLabel = when (mediaType) {
            MediaType.PHOTO -> "Photo"
            MediaType.VIDEO -> "Video"
        }
        val parts = mutableListOf(typeLabel)
        if (sizeBytes > 0L) parts += formattedSize()
        if (mediaType == MediaType.VIDEO && durationMillis > 0L) parts += formattedDuration()
        val date = formattedDate()
        if (date.isNotEmpty()) parts += date
        return parts.joinToString(" · ")
    }
}

data class MediaFolder(
    val bucketId: Long,
    val name: String,
    val relativePath: String,
    val itemCount: Int,
    val reviewedCount: Int,
    val unreviewedCount: Int,
    val thumbnailUri: String,
    val latestDateMillis: Long,
    val totalBytes: Long
)

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
    val value = bytes / 1024.0.pow(digitGroups.toDouble())
    return if (digitGroups == 0) {
        "$bytes B"
    } else {
        String.format(Locale.US, "%.1f %s", value, units[digitGroups])
    }
}

fun formatDuration(durationMillis: Long): String {
    if (durationMillis <= 0L) return "0:00"
    val totalSeconds = durationMillis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
