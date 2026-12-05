package com.shahi.swipr.data.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.shahi.swipr.domain.model.MediaItem
import com.shahi.swipr.domain.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

class MediaStoreScanner(private val context: Context) {

    private val contentResolver: ContentResolver
        get() = context.contentResolver

    suspend fun scanMedia(
        includeImages: Boolean = true,
        includeVideos: Boolean = true
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val items = ArrayList<MediaItem>(256)
        if (includeImages) {
            coroutineContext.ensureActive()
            items.addAll(queryImages())
        }
        if (includeVideos) {
            coroutineContext.ensureActive()
            items.addAll(queryVideos())
        }
        items
    }

    private suspend fun queryImages(): List<MediaItem> {
        val results = ArrayList<MediaItem>(128)
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Images.Media._ID)
            add(MediaStore.Images.Media.DISPLAY_NAME)
            add(MediaStore.Images.Media.MIME_TYPE)
            add(MediaStore.Images.Media.SIZE)
            add(MediaStore.Images.Media.DATE_ADDED)
            add(MediaStore.Images.Media.DATE_TAKEN)
            add(MediaStore.Images.Media.BUCKET_ID)
            add(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Images.Media.WIDTH)
            add(MediaStore.Images.Media.HEIGHT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Images.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = buildMediaSelection()
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        try {
            contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                val addedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val takenCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID)
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val widthCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    coroutineContext.ensureActive()
                    try {
                        val id = cursor.getLong(idCol)
                        val displayName = nameCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                        val mimeType = mimeCol.takeIf { it >= 0 }?.let { cursor.getString(it) } ?: "image/*"
                        val size = sizeCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                        val dateAdded = addedCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                        val dateTaken = takenCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                        val rawBucket = bucketCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                        val relativePath = relPathCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                        val bucket = resolveFolderName(rawBucket, relativePath)
                        val bucketId = bucketIdCol.takeIf { it >= 0 }?.let { cursor.getLong(it) }
                            ?.takeIf { it != 0L } ?: bucket.lowercase().hashCode().toLong()
                        val width = widthCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0
                        val height = heightCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0

                        val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                        val isScreenshot = detectScreenshot(displayName, bucket, relativePath)

                        results.add(
                            MediaItem(
                                id = id,
                                contentUri = uri.toString(),
                                displayName = displayName,
                                mediaType = MediaType.PHOTO,
                                mimeType = mimeType,
                                sizeBytes = size,
                                dateAddedSeconds = dateAdded,
                                dateTakenMillis = dateTaken,
                                bucketId = bucketId,
                                bucketName = bucket,
                                relativePath = relativePath,
                                durationMillis = 0L,
                                width = width,
                                height = height,
                                isScreenshot = isScreenshot
                            )
                        )
                    } catch (_: Exception) {
                        // Skip malformed row without aborting library scan
                    }
                }
            }
        } catch (_: SecurityException) {
            // Permission revoked or missing; caller handles via permission state
        } catch (_: Exception) {
            // Guard against OEM MediaStore provider issues
        }

        return results
    }

    private suspend fun queryVideos(): List<MediaItem> {
        val results = ArrayList<MediaItem>(64)
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.DATE_TAKEN)
            add(MediaStore.Video.Media.BUCKET_ID)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = buildMediaSelection()
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        try {
            contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val addedCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val takenCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_TAKEN)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    coroutineContext.ensureActive()
                    try {
                        val id = cursor.getLong(idCol)
                        val displayName = nameCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                        val mimeType = mimeCol.takeIf { it >= 0 }?.let { cursor.getString(it) } ?: "video/*"
                        val size = sizeCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                        val dateAdded = addedCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                        val dateTaken = takenCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                        val rawBucket = bucketCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                        val relativePath = relPathCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                        val bucket = resolveFolderName(rawBucket, relativePath)
                        val bucketId = bucketIdCol.takeIf { it >= 0 }?.let { cursor.getLong(it) }
                            ?.takeIf { it != 0L } ?: bucket.lowercase().hashCode().toLong()
                        val duration = durationCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0L
                        val width = widthCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0
                        val height = heightCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0

                        val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                        results.add(
                            MediaItem(
                                id = id,
                                contentUri = uri.toString(),
                                displayName = displayName,
                                mediaType = MediaType.VIDEO,
                                mimeType = mimeType,
                                sizeBytes = size,
                                dateAddedSeconds = dateAdded,
                                dateTakenMillis = dateTaken,
                                bucketId = bucketId,
                                bucketName = bucket,
                                relativePath = relativePath,
                                durationMillis = duration,
                                width = width,
                                height = height,
                                isScreenshot = false
                            )
                        )
                    } catch (_: Exception) {
                        // Skip malformed row without aborting library scan
                    }
                }
            }
        } catch (_: SecurityException) {
            // Permission revoked or missing
        } catch (_: Exception) {
            // Guard against OEM MediaStore provider issues
        }

        return results
    }

    suspend fun findExistingUris(uris: List<Uri>): Set<Uri> = withContext(Dispatchers.IO) {
        val existing = HashSet<Uri>(uris.size)
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        for (uri in uris) {
            coroutineContext.ensureActive()
            val exists = try {
                contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    cursor.moveToFirst()
                } ?: false
            } catch (_: SecurityException) {
                false
            } catch (_: Exception) {
                false
            }
            if (exists) {
                existing.add(uri)
            }
        }
        existing
    }

    private fun buildMediaSelection(): String {
        val clauses = mutableListOf("${MediaStore.MediaColumns.SIZE} > 0")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            clauses.add("${MediaStore.MediaColumns.IS_PENDING} = 0")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            clauses.add("${MediaStore.MediaColumns.IS_TRASHED} = 0")
        }
        return clauses.joinToString(" AND ")
    }

    private fun resolveFolderName(bucketName: String, relativePath: String): String {
        if (bucketName.isNotBlank()) return bucketName
        val trimmed = relativePath.trim('/')
        return trimmed.substringAfterLast('/', missingDelimiterValue = "").ifBlank { "Storage" }
    }

    private fun detectScreenshot(
        displayName: String,
        bucketName: String,
        relativePath: String
    ): Boolean {
        return relativePath.contains("screenshots", ignoreCase = true) ||
            bucketName.equals("Screenshots", ignoreCase = true) ||
            displayName.startsWith("Screenshot", ignoreCase = true)
    }
}
