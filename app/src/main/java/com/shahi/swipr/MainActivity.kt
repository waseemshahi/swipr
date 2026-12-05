package com.shahi.swipr

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shahi.swipr.domain.model.AppSettings
import com.shahi.swipr.navigation.SwiprDestination
import com.shahi.swipr.permissions.MediaPermissionHelper
import com.shahi.swipr.permissions.MediaPermissionState
import com.shahi.swipr.ui.SwiprViewModelFactory
import com.shahi.swipr.ui.album.AlbumScreen
import com.shahi.swipr.ui.album.AlbumViewModel
import com.shahi.swipr.ui.onboarding.OnboardingScreen
import com.shahi.swipr.ui.organize.OrganizeScreen
import com.shahi.swipr.ui.organize.OrganizeViewModel
import com.shahi.swipr.ui.review.ReviewScreen
import com.shahi.swipr.ui.review.ReviewViewModel
import com.shahi.swipr.ui.settings.SettingsScreen
import com.shahi.swipr.ui.settings.SettingsViewModel
import com.shahi.swipr.ui.theme.SwiprTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SwiprApplication
        val factory = SwiprViewModelFactory(app)

        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            SwiprTheme(settings = settings) {
                SwiprRoot(app = app, factory = factory)
            }
        }
    }
}

@Composable
private fun SwiprRoot(
    app: SwiprApplication,
    factory: SwiprViewModelFactory
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val albumViewModel: AlbumViewModel = viewModel(factory = factory)
    val organizeViewModel: OrganizeViewModel = viewModel(factory = factory)
    val reviewViewModel: ReviewViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

    val albumState by albumViewModel.uiState.collectAsStateWithLifecycle()
    val organizeState by organizeViewModel.uiState.collectAsStateWithLifecycle()
    val reviewState by reviewViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    var permissionState by remember {
        mutableStateOf(MediaPermissionHelper.checkPermissionState(context))
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val updated = MediaPermissionHelper.checkPermissionState(context)
        permissionState = updated
        if (updated == MediaPermissionState.NONE) {
            permissionDeniedOnce = true
        } else {
            permissionDeniedOnce = false
            scope.launch {
                app.settingsRepository.setOnboardingCompleted(true)
            }
            organizeViewModel.refreshMedia(hasFullAccess = updated == MediaPermissionState.FULL)
        }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        reviewViewModel.onSystemDeleteResult(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(Unit) {
        reviewViewModel.intentSenderEvents.collect { sender ->
            deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    // Refresh permissions and MediaStore on resume so external changes are reflected safely
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val updated = MediaPermissionHelper.checkPermissionState(context)
                permissionState = updated
                if (updated != MediaPermissionState.NONE) {
                    organizeViewModel.refreshMedia(hasFullAccess = updated == MediaPermissionState.FULL)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val showOnboarding = !organizeState.settings.onboardingCompleted &&
        permissionState == MediaPermissionState.NONE

    if (showOnboarding) {
        OnboardingScreen(
            permissionDeniedMessage = permissionDeniedOnce,
            onRequestPermission = {
                permissionLauncher.launch(MediaPermissionHelper.requiredPermissions())
            },
            onOpenAppSettings = {
                context.startActivity(MediaPermissionHelper.createAppSettingsIntent(context))
            }
        )
        return
    }

    // Ensure onboardingCompleted is persisted once media access is granted
    LaunchedEffect(permissionState) {
        if (permissionState != MediaPermissionState.NONE && !organizeState.settings.onboardingCompleted) {
            app.settingsRepository.setOnboardingCompleted(true)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SwiprDestination.ALBUM.route

    val colors = SwiprTheme.colors
    val reducedMotion = SwiprTheme.displayStyle.reducedMotion

    fun navigateToDestination(destination: SwiprDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            NavHost(
                navController = navController,
                startDestination = SwiprDestination.ALBUM.route,
                enterTransition = {
                    if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        val from = SwiprDestination.indexOfRoute(initialState.destination.route)
                        val to = SwiprDestination.indexOfRoute(targetState.destination.route)
                        val forward = to >= from
                        slideInHorizontally(tween(220)) { width ->
                            if (forward) width / 6 else -width / 6
                        } + fadeIn(tween(200))
                    }
                },
                exitTransition = {
                    if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        val from = SwiprDestination.indexOfRoute(initialState.destination.route)
                        val to = SwiprDestination.indexOfRoute(targetState.destination.route)
                        val forward = to >= from
                        slideOutHorizontally(tween(180)) { width ->
                            if (forward) -width / 8 else width / 8
                        } + fadeOut(tween(160))
                    }
                }
            ) {
                composable(SwiprDestination.ALBUM.route) {
                    AlbumScreen(
                        uiState = albumState,
                        permissionState = permissionState,
                        imageLoader = app.imageLoader,
                        onSetBrowseMode = albumViewModel::setBrowseMode,
                        onToggleViewMode = albumViewModel::toggleViewMode,
                        onSetSort = albumViewModel::setSort,
                        onSetSearchActive = albumViewModel::setSearchActive,
                        onSearchQueryChange = albumViewModel::onSearchQueryChange,
                        onOpenFolder = albumViewModel::openFolder,
                        onCloseFolder = albumViewModel::closeFolder,
                        onOrganizeFolder = { bucketId ->
                            organizeViewModel.selectFolder(bucketId)
                            navigateToDestination(SwiprDestination.ORGANIZE)
                        },
                        onRefreshMedia = {
                            albumViewModel.refreshMedia(permissionState == MediaPermissionState.FULL)
                        },
                        onRequestPermission = {
                            permissionLauncher.launch(MediaPermissionHelper.requiredPermissions())
                        },
                        onOpenAppSettings = {
                            context.startActivity(MediaPermissionHelper.createAppSettingsIntent(context))
                        }
                    )
                }

                composable(SwiprDestination.ORGANIZE.route) {
                    OrganizeScreen(
                        uiState = organizeState,
                        permissionState = permissionState,
                        imageLoader = app.imageLoader,
                        onKeepItem = organizeViewModel::keepItem,
                        onDeleteItem = organizeViewModel::markForDeletion,
                        onUndo = organizeViewModel::undoLastAction,
                        onSelectFilter = organizeViewModel::selectFilter,
                        onSelectFolder = organizeViewModel::selectFolder,
                        onClearFolderFilter = organizeViewModel::clearFolderFilter,
                        onSelectSort = organizeViewModel::selectSort,
                        onResetSelection = organizeViewModel::resetCurrentSelection,
                        onRefreshMedia = {
                            organizeViewModel.refreshMedia(permissionState == MediaPermissionState.FULL)
                        },
                        onRequestPermission = {
                            permissionLauncher.launch(MediaPermissionHelper.requiredPermissions())
                        },
                        onOpenAppSettings = {
                            context.startActivity(MediaPermissionHelper.createAppSettingsIntent(context))
                        },
                        onNavigateToReview = {
                            navigateToDestination(SwiprDestination.REVIEW)
                        }
                    )
                }

                composable(SwiprDestination.REVIEW.route) {
                    ReviewScreen(
                        uiState = reviewState,
                        imageLoader = app.imageLoader,
                        onToggleSelect = reviewViewModel::toggleSelection,
                        onToggleSelectAll = reviewViewModel::toggleSelectAll,
                        onRestoreSelected = reviewViewModel::restoreSelected,
                        onRestoreSingle = reviewViewModel::restoreSingle,
                        onDeleteSelected = reviewViewModel::deleteSelected,
                        onDeleteSingle = reviewViewModel::deleteSingle,
                        onClearStatusMessage = reviewViewModel::clearStatusMessage
                    )
                }

                composable(SwiprDestination.SETTINGS.route) {
                    SettingsScreen(
                        uiState = settingsState,
                        onSetThemeMode = settingsViewModel::setThemeMode,
                        onSetPitchBlackDark = settingsViewModel::setPitchBlackDark,
                        onSetAccentPreset = settingsViewModel::setAccentPreset,
                        onCustomHexChange = settingsViewModel::onCustomHexInputChanged,
                        onApplyCustomHex = settingsViewModel::applyCustomHex,
                        onResetAccent = settingsViewModel::resetAccent,
                        onSetDisplayFont = settingsViewModel::setDisplayFont,
                        onResetDisplayFont = settingsViewModel::resetDisplayFont,
                        onSetHaptics = settingsViewModel::setHapticsEnabled,
                        onSetSensitivity = settingsViewModel::setSwipeSensitivity,
                        onSetSwipeIndicator = settingsViewModel::setSwipeIndicatorEnabled,
                        onSetShowMediaInfo = settingsViewModel::setShowMediaInfo,
                        onSetDefaultFilter = settingsViewModel::setDefaultFilter,
                        onSetDefaultSort = settingsViewModel::setDefaultSort,
                        onSetIncludeVideos = settingsViewModel::setIncludeVideos,
                        onSetIncludeScreenshots = settingsViewModel::setIncludeScreenshots,
                        onResetAllProgress = settingsViewModel::resetAllProgress,
                        onClearStatusMessage = settingsViewModel::clearStatusMessage
                    )
                }
            }
        }

        // True floating overlay so content scrolls visibly around all 4 sides
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            SwiprBottomBar(
                currentRoute = currentRoute,
                pendingDeleteCount = reviewState.items.size,
                onSelectDestination = ::navigateToDestination
            )
        }
    }
}

@Composable
private fun SwiprBottomBar(
    currentRoute: String,
    pendingDeleteCount: Int,
    onSelectDestination: (SwiprDestination) -> Unit
) {
    val colors = SwiprTheme.colors
    val reducedMotion = SwiprTheme.displayStyle.reducedMotion

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 36.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = colors.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(30.dp),
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = 12.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SwiprDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) colors.surfaceSubtle else Color.Transparent,
                        animationSpec = tween(if (reducedMotion) 0 else 200),
                        label = "navPill"
                    )
                    val itemWeight by animateFloatAsState(
                        targetValue = if (selected) 1.85f else 1f,
                        animationSpec = tween(if (reducedMotion) 0 else 220),
                        label = "navWeight"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) colors.accent else colors.textSecondary,
                        animationSpec = tween(if (reducedMotion) 0 else 180),
                        label = "navTint"
                    )

                    Box(
                        modifier = Modifier
                            .weight(itemWeight)
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pillColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectDestination(destination) }
                            .semantics { contentDescription = destination.label },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (destination == SwiprDestination.REVIEW && pendingDeleteCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 10.dp)
                                            .clip(CircleShape)
                                            .background(colors.destructive)
                                            .padding(horizontal = 4.dp, vertical = 0.5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (pendingDeleteCount > 99) "99+" else pendingDeleteCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onDestructive
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = selected,
                                enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(180)) + expandHorizontally(tween(200)),
                                exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(120)) + shrinkHorizontally(tween(180))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = destination.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
