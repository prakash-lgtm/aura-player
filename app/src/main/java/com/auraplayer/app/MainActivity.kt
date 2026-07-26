package com.auraplayer.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.auraplayer.app.data.local.entity.MediaItemEntity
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
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var audioPlayerController: AudioPlayerController

    private val requiredPermissions: Array<String>
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* permissions handled in UI */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request permissions
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())

        setContent {
            AuraPlayerTheme {
                AuraPlayerApp(audioPlayerController)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraPlayerApp(audioPlayerController: AudioPlayerController) {
    val navController = rememberNavController()
    val vm: LibraryViewModel = hiltViewModel()
    var currentVideoItem by remember { mutableStateOf<MediaItemEntity?>(null) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        Triple("home", "Home", Icons.Default.Home),
        Triple("library", "Library", Icons.Default.LibraryMusic),
        Triple("playlists", "Playlists", Icons.Default.PlaylistPlay),
        Triple("vault", "Vault", Icons.Default.Lock),
        Triple("settings", "Settings", Icons.Default.Settings)
    )

    val showBottomBar = currentRoute in listOf("home", "library", "playlists", "vault", "settings")
    val showMiniPlayer = currentRoute in listOf("home", "library", "playlists", "vault", "settings")

    Scaffold(
        bottomBar = {
            Column {
                if (showMiniPlayer) {
                    MiniPlayer(
                        playerController = audioPlayerController,
                        onExpand = { navController.navigate("audio_player") }
                    )
                }
                if (showBottomBar) {
                    NavigationBar {
                        bottomNavItems.forEach { (route, label, icon) ->
                            NavigationBarItem(
                                selected = currentRoute == route,
                                onClick = {
                                    navController.navigate(route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(icon, null) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    onPlayAudio = { item ->
                        vm.playerController.playItem(item)
                        navController.navigate("audio_player")
                    },
                    onPlayVideo = { item ->
                        currentVideoItem = item
                        navController.navigate("video_player")
                    },
                    onNavigateToLibrary = { navController.navigate("library") }
                )
            }
            composable("library") {
                LibraryScreen(
                    onPlayAudio = { item ->
                        vm.playerController.playItem(item)
                        navController.navigate("audio_player")
                    },
                    onPlayVideo = { item ->
                        currentVideoItem = item
                        navController.navigate("video_player")
                    }
                )
            }
            composable("playlists") {
                PlaylistScreen(
                    onPlayPlaylist = { items ->
                        if (items.isNotEmpty()) {
                            vm.playerController.playQueue(items, 0)
                            navController.navigate("audio_player")
                        }
                    },
                    onPlaySong = { song, queue ->
                        vm.playerController.playQueue(queue, queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0))
                        navController.navigate("audio_player")
                    }
                )
            }
            composable("vault") { VaultScreen() }
            composable("settings") { SettingsScreen() }
            composable("audio_player") {
                AudioPlayerScreen(
                    playerController = audioPlayerController,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("video_player") {
                currentVideoItem?.let { item ->
                    VideoPlayerScreen(
                        item = item,
                        playerController = audioPlayerController,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
