package com.picxy.music

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.picxy.music.data.AudioTrack
import com.picxy.music.data.CustomPlaylist
import com.picxy.music.data.MediaStoreScanner
import com.picxy.music.data.MusicSettings
import com.picxy.music.data.MusicStorage
import com.picxy.music.playback.MusicPlayerController
import com.picxy.music.ui.components.ProvideMusicHaptics
import com.picxy.music.ui.screens.MusicHomeScreen
import com.picxy.music.ui.screens.MusicSettingsScreen
import com.picxy.music.ui.screens.NowPlayingScreen
import com.picxy.music.ui.theme.PicxyMusicTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

private enum class MusicRoute {
    HOME, NOW_PLAYING, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            PicxyMusicTheme {
                PicxyMusicApp(activity = this)
            }
        }
    }
}

@Composable
private fun PicxyMusicApp(activity: ComponentActivity) {
    val context = LocalContext.current
    val storage = remember { MusicStorage(context) }
    val player = remember { MusicPlayerController(context) }

    var settings by remember { mutableStateOf(storage.loadSettings()) }
    var favorites by remember { mutableStateOf(storage.loadFavoriteIds()) }
    var playlists by remember { mutableStateOf(storage.loadPlaylists()) }
    var tracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var route by remember { mutableStateOf(MusicRoute.HOME) }
    var scanTrigger by remember { mutableIntStateOf(0) }

    fun audioPermName(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    fun checkAudio(): Boolean = ContextCompat.checkSelfPermission(context, audioPermName()) == PackageManager.PERMISSION_GRANTED
    fun checkNotif(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    var hasAudio by remember { mutableStateOf(checkAudio()) }
    var hasNotif by remember { mutableStateOf(checkNotif()) }

    DisposableEffect(Unit) {
        player.connect()
        onDispose { player.disconnect() }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasAudio = checkAudio()
        hasNotif = checkNotif()
    }

    // Smooth 250ms playback scrubber + sleep timer poller
    LaunchedEffect(player.isPlaying, player.sleepEndRealtimeMs) {
        while (player.isPlaying || player.sleepEndRealtimeMs > 0L) {
            player.pollFrame()
            delay(250L)
        }
    }

    // Scan local audio library on IO dispatcher
    LaunchedEffect(hasAudio, settings.minDurationSec, scanTrigger) {
        if (!hasAudio) {
            tracks = emptyList()
            return@LaunchedEffect
        }
        tracks = withContext(Dispatchers.IO) {
            MediaStoreScanner.scanTracks(context, settings.minDurationSec)
        }
    }

    DisposableEffect(settings.keepScreenOnNowPlaying, route) {
        if (settings.keepScreenOnNowPlaying && route == MusicRoute.NOW_PLAYING) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudio = granted
        if (granted) scanTrigger++
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotif = granted
    }

    fun updateSettings(updated: MusicSettings) {
        settings = updated
        storage.saveSettings(updated)
        player.setPlaybackSpeed(updated.playbackSpeed)
    }

    BackHandler(enabled = route == MusicRoute.SETTINGS) { route = MusicRoute.HOME }

    ProvideMusicHaptics(enabled = settings.hapticsEnabled) {
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                if (targetState == MusicRoute.NOW_PLAYING) {
                    (slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(240))) togetherWith fadeOut(tween(160))
                } else if (initialState == MusicRoute.NOW_PLAYING) {
                    fadeIn(tween(200)) togetherWith (slideOutVertically(tween(220)) { it / 4 } + fadeOut(tween(180)))
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                }
            },
            label = "music_nav"
        ) { current ->
            when (current) {
                MusicRoute.HOME -> MusicHomeScreen(
                    tracks = tracks,
                    favorites = favorites,
                    playlists = playlists,
                    settings = settings,
                    player = player,
                    hasAudioPermission = hasAudio,
                    onRequestPermission = {
                        audioLauncher.launch(audioPermName())
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotif) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onRescan = { scanTrigger++ },
                    onCreatePlaylist = { name ->
                        val next = playlists + CustomPlaylist(UUID.randomUUID().toString(), name, emptyList())
                        playlists = next
                        storage.savePlaylists(next)
                    },
                    onDeletePlaylist = { id ->
                        val next = playlists.filterNot { it.id == id }
                        playlists = next
                        storage.savePlaylists(next)
                    },
                    onOpenNowPlaying = { route = MusicRoute.NOW_PLAYING },
                    onOpenSettings = { route = MusicRoute.SETTINGS }
                )

                MusicRoute.NOW_PLAYING -> NowPlayingScreen(
                    player = player,
                    settings = settings,
                    isFavorite = player.currentTrack?.id?.let { favorites.contains(it) } == true,
                    playlists = playlists,
                    onToggleFavorite = { trackId ->
                        val next = if (favorites.contains(trackId)) favorites - trackId else favorites + trackId
                        favorites = next
                        storage.saveFavoriteIds(next)
                    },
                    onAddTrackToPlaylist = { plId, trackId ->
                        val next = playlists.map { pl ->
                            if (pl.id == plId && !pl.trackIds.contains(trackId)) {
                                pl.copy(trackIds = pl.trackIds + trackId)
                            } else pl
                        }
                        playlists = next
                        storage.savePlaylists(next)
                    },
                    onUpdateEq = { enabled, preset, bass ->
                        updateSettings(settings.copy(eqEnabled = enabled, eqPresetName = preset, bassBoostStrength = bass))
                    },
                    onBack = { route = MusicRoute.HOME }
                )

                MusicRoute.SETTINGS -> MusicSettingsScreen(
                    settings = settings,
                    hasAudioPerm = hasAudio,
                    hasNotifPerm = hasNotif,
                    onRequestAudio = { audioLauncher.launch(audioPermName()) },
                    onRequestNotif = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onUpdateSettings = { updateSettings(it) },
                    onBack = { route = MusicRoute.HOME }
                )
            }
        }
    }
}
