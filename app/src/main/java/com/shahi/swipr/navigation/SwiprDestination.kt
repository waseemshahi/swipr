package com.shahi.swipr.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.ui.graphics.vector.ImageVector

enum class SwiprDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    ALBUM(
        route = "album",
        label = "Album",
        icon = Icons.Outlined.PhotoLibrary
    ),
    ORGANIZE(
        route = "organize",
        label = "Organize",
        icon = Icons.Outlined.Style
    ),
    REVIEW(
        route = "review",
        label = "Review",
        icon = Icons.Outlined.DeleteOutline
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        icon = Icons.Outlined.Settings
    );

    companion object {
        fun indexOfRoute(route: String?): Int {
            return entries.indexOfFirst { it.route == route }.takeIf { it >= 0 } ?: 0
        }
    }
}
