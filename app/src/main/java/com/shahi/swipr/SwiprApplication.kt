package com.shahi.swipr

import android.app.Application
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.shahi.swipr.data.database.SwiprDatabase
import com.shahi.swipr.data.datastore.SettingsDataStore
import com.shahi.swipr.data.media.MediaDeletionManager
import com.shahi.swipr.data.media.MediaStoreScanner
import com.shahi.swipr.data.repository.MediaRepository
import com.shahi.swipr.data.repository.SettingsRepository

class SwiprApplication : Application() {

    val database by lazy { SwiprDatabase.getInstance(this) }
    val settingsDataStore by lazy { SettingsDataStore(this) }
    val settingsRepository by lazy { SettingsRepository(settingsDataStore) }
    val mediaStoreScanner by lazy { MediaStoreScanner(this) }
    val mediaDeletionManager by lazy { MediaDeletionManager(this, mediaStoreScanner) }
    val mediaRepository by lazy {
        MediaRepository(
            scanner = mediaStoreScanner,
            dao = database.mediaDecisionDao()
        )
    }

    val imageLoader: ImageLoader by lazy {
        ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .allowRgb565(true)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("swipr_thumb_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .crossfade(120)
            .build()
    }
}
