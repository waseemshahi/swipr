package com.shahi.swipr.data.media

import android.app.RecoverableSecurityException
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.shahi.swipr.domain.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface DeletePreparation {
    data class Ready(
        val alreadyGoneItems: List<MediaItem>,
        val directlyDeletedItems: List<MediaItem>,
        val itemsRequiringConsent: List<MediaItem>,
        val intentSender: IntentSender?,
        val legacyQueue: List<LegacyDeleteStep> = emptyList()
    ) : DeletePreparation

    data class Error(val message: String) : DeletePreparation
}

data class LegacyDeleteStep(
    val item: MediaItem,
    val intentSender: IntentSender
)

class MediaDeletionManager(
    private val context: Context,
    private val scanner: MediaStoreScanner
) {
    private val contentResolver get() = context.contentResolver

    suspend fun prepareDeletion(items: List<MediaItem>): DeletePreparation = withContext(Dispatchers.IO) {
        if (items.isEmpty()) {
            return@withContext DeletePreparation.Error("No items selected for deletion.")
        }

        val existingUris = scanner.findExistingUris(items.map { it.toUri() })
        val alreadyGone = items.filter { it.toUri() !in existingUris }
        val existingItems = items.filter { it.toUri() in existingUris }

        if (existingItems.isEmpty()) {
            return@withContext DeletePreparation.Ready(
                alreadyGoneItems = alreadyGone,
                directlyDeletedItems = emptyList(),
                itemsRequiringConsent = emptyList(),
                intentSender = null
            )
        }

        val directlyDeleted = mutableListOf<MediaItem>()
        val remainingItems = mutableListOf<MediaItem>()

        // Direct delete is permitted when SWIPR owns the media item (or on API < 30 with write access).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            for (item in existingItems) {
                val uri = item.toUri()
                if (isOwnedByApp(uri)) {
                    val deleted = tryDirectDelete(uri)
                    if (deleted) {
                        directlyDeleted.add(item)
                    } else {
                        remainingItems.add(item)
                    }
                } else {
                    remainingItems.add(item)
                }
            }

            if (remainingItems.isEmpty()) {
                return@withContext DeletePreparation.Ready(
                    alreadyGoneItems = alreadyGone,
                    directlyDeletedItems = directlyDeleted,
                    itemsRequiringConsent = emptyList(),
                    intentSender = null
                )
            }

            return@withContext try {
                val pendingIntent = MediaStore.createDeleteRequest(
                    contentResolver,
                    remainingItems.map { it.toUri() }
                )
                DeletePreparation.Ready(
                    alreadyGoneItems = alreadyGone,
                    directlyDeletedItems = directlyDeleted,
                    itemsRequiringConsent = remainingItems,
                    intentSender = pendingIntent.intentSender
                )
            } catch (e: Exception) {
                DeletePreparation.Error("Unable to open the system delete confirmation. Please try again.")
            }
        } else {
            // Android 10 (API 29) scoped storage path
            val legacyQueue = mutableListOf<LegacyDeleteStep>()
            for (item in existingItems) {
                try {
                    val rows = contentResolver.delete(item.toUri(), null, null)
                    if (rows > 0) {
                        directlyDeleted.add(item)
                    } else {
                        remainingItems.add(item)
                    }
                } catch (recoverable: RecoverableSecurityException) {
                    legacyQueue.add(
                        LegacyDeleteStep(
                            item = item,
                            intentSender = recoverable.userAction.actionIntent.intentSender
                        )
                    )
                    remainingItems.add(item)
                } catch (_: Exception) {
                    remainingItems.add(item)
                }
            }

            DeletePreparation.Ready(
                alreadyGoneItems = alreadyGone,
                directlyDeletedItems = directlyDeleted,
                itemsRequiringConsent = remainingItems,
                intentSender = legacyQueue.firstOrNull()?.intentSender,
                legacyQueue = legacyQueue
            )
        }
    }

    suspend fun retryLegacySingleDelete(item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        tryDirectDelete(item.toUri())
    }

    suspend fun verifyDeletedItems(requestedItems: List<MediaItem>): Pair<List<MediaItem>, List<MediaItem>> =
        withContext(Dispatchers.IO) {
            val stillExisting = scanner.findExistingUris(requestedItems.map { it.toUri() })
            val deleted = requestedItems.filter { it.toUri() !in stillExisting }
            val remaining = requestedItems.filter { it.toUri() in stillExisting }
            deleted to remaining
        }

    private fun isOwnedByApp(uri: Uri): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.OWNER_PACKAGE_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val owner = cursor.getString(0)
                    owner == context.packageName
                } else {
                    false
                }
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun tryDirectDelete(uri: Uri): Boolean {
        return try {
            contentResolver.delete(uri, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }
}
