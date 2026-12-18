package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.LibraryFilter
import com.example.data.model.SortOrder
import com.example.ui.PinoraEvent
import com.example.ui.PinoraViewModel
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.CapturePreviewScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MapExplorerScreen
import com.example.ui.screens.PhotoDetailsScreen
import com.example.ui.screens.PlacesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraYellow
import kotlinx.coroutines.launch
import java.io.File

object PinoraRoutes {
    const val WELCOME = "welcome"
    const val TUTORIAL = "tutorial"
    const val TUTORIAL_REPLAY = "tutorial_replay"
    const val CAMERA = "camera"
    const val MAP = "map"
    const val LIBRARY = "library"
    const val PLACES = "places"
    const val SETTINGS = "settings"
    const val CAPTURE_PREVIEW = "capture_preview"
    const val PHOTO_DETAILS = "photo_details/{photoId}"

    fun photoDetails(id: Long): String = "photo_details/$id"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_TABS = listOf(
    TopTab(PinoraRoutes.CAMERA, "Camera", Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt),
    TopTab(PinoraRoutes.MAP, "Map", Icons.Rounded.Map, Icons.Outlined.Map),
    TopTab(PinoraRoutes.LIBRARY, "Library", Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    TopTab(PinoraRoutes.PLACES, "Places", Icons.Rounded.LocationOn, Icons.Outlined.LocationOn),
    TopTab(PinoraRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun PinoraApp(viewModel: PinoraViewModel) {
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val locationStatus by viewModel.locationStatus.collectAsStateWithLifecycle()
    val activePhotos by viewModel.activePhotos.collectAsStateWithLifecycle()
    val filteredPhotos by viewModel.filteredPhotos.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val placeGroups by viewModel.placeGroups.collectAsStateWithLifecycle()
    val pendingCapture by viewModel.pendingCapture.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessingCapture.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val storageUsage by viewModel.storageUsageBytes.collectAsStateWithLifecycle()

    if (!settingsLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(PinoraDarkBg))
        return
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val startDestination = remember {
        when {
            !settings.hasCompletedOnboarding -> PinoraRoutes.WELCOME
            !settings.hasSeenTutorial -> PinoraRoutes.TUTORIAL
            else -> PinoraRoutes.CAMERA
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PinoraEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text)
                }
                is PinoraEvent.SavedToGallery -> {
                    val res = snackbarHostState.showSnackbar(
                        message = if (event.galleryUri != null) "Saved to Pictures/PINORA" else "Saved to PINORA Library",
                        actionLabel = "OPEN",
                        duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        scope.launch {
                            viewModel.storageManager.openSavedPhoto(event.galleryUri, File(event.filePath))
                        }
                    }
                }
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showNavigationChrome = TOP_TABS.any { it.route == currentRoute }

    val navigateToTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(PinoraRoutes.CAMERA) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && showNavigationChrome

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showNavigationChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PinoraDarkBg,
                                    selectedTextColor = PinoraYellow,
                                    indicatorColor = PinoraYellow,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PinoraDarkBg,
                                    selectedTextColor = PinoraYellow,
                                    indicatorColor = PinoraYellow,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    composable(PinoraRoutes.WELCOME) {
                        WelcomeScreen(
                            onGetStarted = {
                                viewModel.completeOnboarding()
                                navController.navigate(PinoraRoutes.TUTORIAL) {
                                    popUpTo(PinoraRoutes.WELCOME) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(PinoraRoutes.TUTORIAL) {
                        TutorialScreen(
                            isReplay = false,
                            onFinish = {
                                viewModel.markTutorialSeen()
                                navController.navigate(PinoraRoutes.CAMERA) {
                                    popUpTo(PinoraRoutes.TUTORIAL) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(PinoraRoutes.TUTORIAL_REPLAY) {
                        TutorialScreen(
                            isReplay = true,
                            onFinish = { navController.popBackStack() }
                        )
                    }

                    composable(PinoraRoutes.CAMERA) {
                        CameraScreen(
                            settings = settings,
                            locationStatus = locationStatus,
                            latestPhoto = activePhotos.firstOrNull(),
                            isProcessingCapture = isProcessing,
                            createCaptureFile = { viewModel.storageManager.createCaptureFile() },
                            onStartLocation = { viewModel.startLocationTracking() },
                            onRefreshLocation = { viewModel.refreshLocationNow() },
                            onPhotoCaptured = { file, ratio ->
                                viewModel.onPhotoCaptured(file, ratio) {
                                    navController.navigate(PinoraRoutes.CAPTURE_PREVIEW)
                                }
                            },
                            onImportPhoto = { uri ->
                                viewModel.importPhotoFromPicker(uri) {
                                    navController.navigate(PinoraRoutes.CAPTURE_PREVIEW)
                                }
                            },
                            onOpenLibrary = { navigateToTab(PinoraRoutes.LIBRARY) },
                            onOpenSettings = { navigateToTab(PinoraRoutes.SETTINGS) }
                        )
                    }

                    composable(PinoraRoutes.CAPTURE_PREVIEW) {
                        val pending = pendingCapture
                        if (pending != null) {
                            CapturePreviewScreen(
                                pending = pending,
                                isProcessing = isProcessing,
                                onSave = { viewModel.savePendingCapture() },
                                onShare = { viewModel.sharePendingCapture() },
                                onRetake = {
                                    viewModel.discardPendingCaptureIfUnsaved()
                                    navController.popBackStack()
                                },
                                onCopyCoordinates = { lat, lon ->
                                    viewModel.storageManager.copyCoordinates(lat, lon)
                                },
                                onOpenInMaps = { lat, lon, label ->
                                    viewModel.storageManager.openInMaps(lat, lon, label)
                                },
                                onUpdateLocation = { name, city, country, lat, lon ->
                                    viewModel.updatePendingLocation(name, city, country, lat, lon)
                                },
                                onUpdateNotes = { viewModel.updatePendingNotes(it) },
                                onUpdateWatermark = { cfg, apply ->
                                    viewModel.updatePendingWatermark(cfg, apply)
                                },
                                onOpenSavedPhotoDetails = { photoId ->
                                    viewModel.clearPendingCapture()
                                    navController.navigate(PinoraRoutes.photoDetails(photoId)) {
                                        popUpTo(PinoraRoutes.CAPTURE_PREVIEW) { inclusive = true }
                                    }
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        }
                    }

                    composable(PinoraRoutes.MAP) {
                        MapExplorerScreen(
                            photos = activePhotos,
                            locationStatus = locationStatus,
                            onOpenPhoto = { id -> navController.navigate(PinoraRoutes.photoDetails(id)) },
                            onOpenInExternalMaps = { lat, lon, label ->
                                viewModel.storageManager.openInMaps(lat, lon, label)
                            },
                            onRefreshLocation = { viewModel.refreshLocationNow() },
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    composable(PinoraRoutes.LIBRARY) {
                        LibraryScreen(
                            photos = filteredPhotos,
                            allActivePhotos = activePhotos,
                            uiState = libraryState,
                            onSelectFilter = { viewModel.setLibraryFilter(it) },
                            onSearchChange = { viewModel.setLibrarySearch(it) },
                            onSelectCountry = { viewModel.setLibraryCountry(it) },
                            onToggleSort = {
                                val next = if (libraryState.sortOrder == SortOrder.NEWEST) SortOrder.OLDEST else SortOrder.NEWEST
                                viewModel.setLibrarySort(next)
                            },
                            onToggleViewMode = { viewModel.toggleLibraryViewMode() },
                            onOpenPhoto = { id -> navController.navigate(PinoraRoutes.photoDetails(id)) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onRestorePhoto = { viewModel.restorePhoto(it) },
                            onPermanentDelete = { viewModel.permanentlyDeletePhoto(it) },
                            onImportPhoto = { uri ->
                                viewModel.importPhotoFromPicker(uri) {
                                    navController.navigate(PinoraRoutes.CAPTURE_PREVIEW)
                                }
                            },
                            onOpenCamera = { navigateToTab(PinoraRoutes.CAMERA) },
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    composable(PinoraRoutes.PLACES) {
                        PlacesScreen(
                            placeGroups = placeGroups,
                            collections = collections,
                            onOpenPhoto = { id -> navController.navigate(PinoraRoutes.photoDetails(id)) },
                            onCreateCollection = { name, desc -> viewModel.createCollection(name, desc) },
                            onRenameCollection = { col, newName -> viewModel.renameCollection(col, newName) },
                            onDeleteCollection = { viewModel.deleteCollection(it) },
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    composable(PinoraRoutes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            storageUsageBytes = storageUsage,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onRefreshStorage = { viewModel.refreshStorageUsage() },
                            onReplayTutorial = { navController.navigate(PinoraRoutes.TUTORIAL_REPLAY) },
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    composable(
                        route = PinoraRoutes.PHOTO_DETAILS,
                        arguments = listOf(navArgument("photoId") { type = NavType.LongType })
                    ) { entry ->
                        val photoId = entry.arguments?.getLong("photoId") ?: return@composable
                        val photo by remember(photoId) { viewModel.observePhoto(photoId) }
                            .collectAsStateWithLifecycle(initialValue = null)
                        PhotoDetailsScreen(
                            photo = photo,
                            collections = collections,
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onShare = { rec, wm -> viewModel.storageManager.shareRecord(rec, wm) },
                            onExport = { rec, wm -> viewModel.exportRecordToGallery(rec, wm) },
                            onCopyCoordinates = { lat, lon -> viewModel.storageManager.copyCoordinates(lat, lon) },
                            onOpenInMaps = { lat, lon, label -> viewModel.storageManager.openInMaps(lat, lon, label) },
                            onUpdateDetails = { rec, name, city, state, country, notes, lat, lon ->
                                viewModel.updatePhotoDetails(rec, name, city, state, country, notes, lat, lon)
                            },
                            onGenerateWatermark = { rec, cfg -> viewModel.generateWatermarkForRecord(rec, cfg) },
                            onAssignCollection = { pId, cId -> viewModel.assignPhotoToCollection(pId, cId) },
                            onDelete = { viewModel.softDeletePhoto(it) },
                            onRestore = { viewModel.restorePhoto(it) }
                        )
                    }
                }
            }
        }
    }
}
