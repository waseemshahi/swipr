package com.shahi.swipr.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.shahi.swipr.SwiprApplication
import com.shahi.swipr.ui.album.AlbumViewModel
import com.shahi.swipr.ui.organize.OrganizeViewModel
import com.shahi.swipr.ui.review.ReviewViewModel
import com.shahi.swipr.ui.settings.SettingsViewModel

class SwiprViewModelFactory(private val app: SwiprApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AlbumViewModel::class.java) -> AlbumViewModel(
                mediaRepository = app.mediaRepository
            ) as T
            modelClass.isAssignableFrom(OrganizeViewModel::class.java) -> OrganizeViewModel(
                mediaRepository = app.mediaRepository,
                settingsRepository = app.settingsRepository
            ) as T
            modelClass.isAssignableFrom(ReviewViewModel::class.java) -> ReviewViewModel(
                mediaRepository = app.mediaRepository,
                deletionManager = app.mediaDeletionManager
            ) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(
                settingsRepository = app.settingsRepository,
                mediaRepository = app.mediaRepository
            ) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
