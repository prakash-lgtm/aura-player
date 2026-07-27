package com.auraplayer.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.auraplayer.app.core.permissions.MediaPermissionPolicy
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.settings.ThemeMode
import com.auraplayer.app.service.AudioPlayerController
import com.auraplayer.app.ui.components.MiniPlayer
import com.auraplayer.app.ui.screens.home.HomeScreen
import com.auraplayer.app.ui.screens.library.LibraryScreen
import com.auraplayer.app.ui.screens.player.AudioPlayerScreen
import com.auraplayer.app.ui.screens.player.VideoPlayerScreen
import com.auraplayer.app.ui.screens.playlist.PlaylistScreen
import com.auraplayer.app.ui.screens.settings.SettingsScreen
import com.auraplayer.app.ui.screens.vault.VaultScreen
import com.auraplayer.app.ui.theme.AuraPlayerTheme
import com.auraplayer.app.ui.viewmodel.LibraryViewModel
import com.auraplayer.app.ui.viewmodel.SettingsViewModel
import com.auraplayer.app.ui.viewmodel.VaultViewModel
import dagger.hilt.android.AndroidEntryPoint
import androidx.fragment.app.FragmentActivity
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var audioPlayerController: AudioPlayerController

    private val _incomingMedia = MutableStateFlow<Uri?>(null)
    private val incomingMedia = _incomingMedia.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIncomingMedia(intent)
        setContent {
            val incomingUri by incomingMedia.collectAsStateWithLifecycle()
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val useDarkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            AuraPlayerTheme(
                darkTheme = useDarkTheme,
                dynamicColor = settings.dynamicColor
            ) {
                AuraPlayerContent(
                    audioPlayerController = audioPlayerController,
                    incomingUri = incomingUri,
                    onIncomingConsumed = { _incomingMedia.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIncomingMedia(intent)
    }

    private fun captureIncomingMedia(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        if (uri.scheme == "content" || uri.scheme == "file") {
            _incomingMedia.value = uri
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuraPlayerContent(
    audioPlayerController: AudioPlayerController,
    incomingUri: Uri?,
    onIncomingConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val vm: LibraryViewModel = hiltViewModel()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val appMessage by vm.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var mediaAccess by remember { mutableStateOf(MediaPermissionPolicy.currentState(context)) }
    var showPermissionExplanation by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        mediaAccess = MediaPermissionPolicy.currentState(context)
        vm.refresh(
            includeAudio = mediaAccess.canReadAudio,
            includeVideo = mediaAccess.canReadVideo || mediaAccess.hasSelectedVideoAccess
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        mediaAccess = MediaPermissionPolicy.currentState(context)
    }

    fun requestPlaybackNotificationAccessIfNeeded() {
        mediaAccess = MediaPermissionPolicy.currentState(context)
        MediaPermissionPolicy.notificationPermissionIfNeeded(mediaAccess)?.let {
            notificationLauncher.launch(it)
        }
    }

    fun openMedia(uri: Uri) {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        vm.addDocument(uri) { item ->
            requestPlaybackNotificationAccessIfNeeded()
            if (item.isVideo) {
                navController.navigate(videoPlayerRoute(item.id))
            } else {
                audioPlayerController.playItem(item)
                navController.navigate(ROUTE_AUDIO_PLAYER)
            }
        }
    }

    val documentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(::openMedia)
    }

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { selected ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    selected,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }.onSuccess {
                mediaAccess = MediaPermissionPolicy.currentState(context)
                vm.addFolderSource(
                    uri = selected,
                    includeAudio = mediaAccess.canReadAudio,
                    includeVideo = mediaAccess.canReadVideo ||
                        mediaAccess.hasSelectedVideoAccess
                )
            }
        }
    }

    fun requestLibraryScan() {
        mediaAccess = MediaPermissionPolicy.currentState(context)
        val missing = MediaPermissionPolicy.missingLibraryPermissions(mediaAccess)
        if (missing.isEmpty() || vm.folderSourceUris.value.isNotEmpty()) {
            vm.refresh(
                includeAudio = mediaAccess.canReadAudio,
                includeVideo = mediaAccess.canReadVideo || mediaAccess.hasSelectedVideoAccess
            )
        } else {
            showPermissionExplanation = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mediaAccess = MediaPermissionPolicy.currentState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(incomingUri) {
        incomingUri?.let {
            openMedia(it)
            onIncomingConsumed()
        }
    }

    LaunchedEffect(appMessage) {
        appMessage?.let { message ->
            vm.dismissMessage()
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val bottomNavItems = listOf(
        NavigationDestination(ROUTE_HOME, "Home", Icons.Default.Home),
        NavigationDestination(ROUTE_LIBRARY, "Library", Icons.Default.LibraryMusic),
        NavigationDestination(
            ROUTE_PLAYLISTS,
            "Playlists",
            Icons.AutoMirrored.Filled.PlaylistPlay
        ),
        NavigationDestination(ROUTE_VAULT, "Vault", Icons.Default.Lock),
        NavigationDestination(ROUTE_SETTINGS, "Settings", Icons.Default.Settings)
    )
    val mainRoutes = bottomNavItems.map(NavigationDestination::route)
    val showBottomBar = currentRoute in mainRoutes
    val showMiniPlayer = currentRoute in mainRoutes

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                if (showMiniPlayer) {
                    MiniPlayer(
                        playerController = audioPlayerController,
                        onExpand = { navController.navigate(ROUTE_AUDIO_PLAYER) }
                    )
                }
                if (showBottomBar) {
                    NavigationBar {
                        bottomNavItems.forEach { destination ->
                            NavigationBarItem(
                                selected = currentRoute == destination.route,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        destination.icon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = { Text(destination.label) }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    onPlayAudio = { item ->
                        requestPlaybackNotificationAccessIfNeeded()
                        audioPlayerController.playItem(item)
                        navController.navigate(ROUTE_AUDIO_PLAYER)
                    },
                    onPlayVideo = { item ->
                        requestPlaybackNotificationAccessIfNeeded()
                        navController.navigate(videoPlayerRoute(item.id))
                    },
                    onNavigateToLibrary = { navController.navigate(ROUTE_LIBRARY) },
                    onRequestScan = ::requestLibraryScan,
                    vm = vm
                )
            }
            composable(ROUTE_LIBRARY) {
                LibraryScreen(
                    onPlayAudio = { item ->
                        requestPlaybackNotificationAccessIfNeeded()
                        audioPlayerController.playItem(item)
                        navController.navigate(ROUTE_AUDIO_PLAYER)
                    },
                    onPlayVideo = { item ->
                        requestPlaybackNotificationAccessIfNeeded()
                        navController.navigate(videoPlayerRoute(item.id))
                    },
                    onRequestScan = ::requestLibraryScan,
                    onOpenDocument = {
                        documentLauncher.launch(arrayOf("*/*"))
                    },
                    onAddFolder = { folderLauncher.launch(null) },
                    vm = vm
                )
            }
            composable(ROUTE_PLAYLISTS) {
                PlaylistScreen(
                    onPlayPlaylist = { items ->
                        if (items.isNotEmpty()) {
                            requestPlaybackNotificationAccessIfNeeded()
                            audioPlayerController.playQueue(items, 0)
                            navController.navigate(ROUTE_AUDIO_PLAYER)
                        }
                    },
                    onPlaySong = { song, queue ->
                        requestPlaybackNotificationAccessIfNeeded()
                        audioPlayerController.playQueue(
                            queue,
                            queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                        )
                        navController.navigate(ROUTE_AUDIO_PLAYER)
                    },
                    vm = vm
                )
            }
            composable(ROUTE_SETTINGS) { SettingsScreen() }
            composable(ROUTE_VAULT) {
                VaultScreen(
                    onPlayAudio = { item ->
                        requestPlaybackNotificationAccessIfNeeded()
                        audioPlayerController.playItem(item)
                        navController.navigate(ROUTE_AUDIO_PLAYER)
                    },
                    onPlayVideo = { item ->
                        requestPlaybackNotificationAccessIfNeeded()
                        navController.navigate(
                            vaultVideoPlayerRoute(item.id.removePrefix("vault:"))
                        )
                    }
                )
            }
            composable(ROUTE_AUDIO_PLAYER) {
                AudioPlayerScreen(
                    playerController = audioPlayerController,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = ROUTE_VIDEO_PLAYER,
                arguments = listOf(navArgument(ARG_MEDIA_ID) { type = NavType.StringType })
            ) { backStackEntry ->
                val mediaId = backStackEntry.arguments?.getString(ARG_MEDIA_ID)
                var videoItem by remember(mediaId) { mutableStateOf<MediaItemEntity?>(null) }
                LaunchedEffect(mediaId) {
                    mediaId?.let { vm.loadMedia(it) { loaded -> videoItem = loaded } }
                }
                videoItem?.let { item ->
                    VideoPlayerScreen(
                        item = item,
                        playerController = audioPlayerController,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(
                route = ROUTE_VAULT_VIDEO_PLAYER,
                arguments = listOf(navArgument(ARG_VAULT_ID) { type = NavType.StringType })
            ) { backStackEntry ->
                val vaultId = backStackEntry.arguments?.getString(ARG_VAULT_ID)
                val vaultViewModel: VaultViewModel = hiltViewModel()
                var vaultVideo by remember(vaultId) { mutableStateOf<MediaItemEntity?>(null) }
                LaunchedEffect(vaultId) {
                    vaultId?.let {
                        vaultViewModel.loadItem(it) { loaded ->
                            vaultVideo = loaded?.asMediaItem()
                        }
                    }
                }
                vaultVideo?.let { item ->
                    VideoPlayerScreen(
                        item = item,
                        playerController = audioPlayerController,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    if (showPermissionExplanation) {
        AlertDialog(
            onDismissRequest = { showPermissionExplanation = false },
            title = { Text("Allow media library access?") },
            text = {
                Text(
                    "AuraPlayer needs audio and video access only to build your on-device " +
                        "library. Files and listening history stay on this device. You can " +
                        "instead use Open file without granting full-library access."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionExplanation = false
                        val missing = MediaPermissionPolicy.missingLibraryPermissions(mediaAccess)
                        if (missing.isNotEmpty()) permissionLauncher.launch(missing)
                    }
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionExplanation = false }) {
                    Text("Not now")
                }
            }
        )
    }
}

private data class NavigationDestination(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private const val ROUTE_HOME = "home"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_PLAYLISTS = "playlists"
private const val ROUTE_VAULT = "vault"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_AUDIO_PLAYER = "audio_player"
private const val ARG_MEDIA_ID = "mediaId"
private const val ROUTE_VIDEO_PLAYER = "video_player/{$ARG_MEDIA_ID}"
private const val ARG_VAULT_ID = "vaultId"
private const val ROUTE_VAULT_VIDEO_PLAYER = "vault_video/{$ARG_VAULT_ID}"

private fun videoPlayerRoute(mediaId: String): String =
    "video_player/${Uri.encode(mediaId)}"

private fun vaultVideoPlayerRoute(vaultId: String): String =
    "vault_video/${Uri.encode(vaultId)}"
