package com.picxy.music.playback

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.picxy.music.data.AudioTrack

@Stable
class MusicPlayerController(private val context: Context) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    var queue by mutableStateOf<List<AudioTrack>>(emptyList())
    var currentIndex by mutableIntStateOf(-1)
    var isPlaying by mutableStateOf(false)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var shuffleEnabled by mutableStateOf(false)
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)

    var sleepEndRealtimeMs by mutableLongStateOf(0L)
    var sleepEndOfTrack by mutableStateOf(false)

    val currentTrack: AudioTrack?
        get() = queue.getOrNull(currentIndex)

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val c = controller ?: return
            if (sleepEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                sleepEndOfTrack = false
                c.pause()
            }
            syncFromPlayer()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(enabled: Boolean) {
            shuffleEnabled = enabled
        }

        override fun onRepeatModeChanged(mode: Int) {
            repeatMode = mode
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    controller = future.get().also { c ->
                        c.addListener(listener)
                        syncFromPlayer()
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playQueue(tracks: List<AudioTrack>, startIndex: Int, speed: Float = 1.0f) {
        val c = controller ?: return
        if (tracks.isEmpty()) return
        queue = tracks
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        val mediaItems = tracks.map { t ->
            MediaItem.Builder()
                .setMediaId(t.id.toString())
                .setUri(t.contentUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(t.title)
                        .setArtist(t.artist)
                        .setAlbumTitle(t.album)
                        .setArtworkUri(t.albumArtUri)
                        .build()
                )
                .build()
        }
        c.setMediaItems(mediaItems, safeIdx, 0L)
        c.setPlaybackSpeed(speed)
        c.prepare()
        c.play()
        currentIndex = safeIdx
        durationMs = tracks[safeIdx].durationMs
        positionMs = 0L
        isPlaying = true
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun skipNext() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) c.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val c = controller ?: return
        if (c.currentPosition > 3500L) {
            c.seekTo(0L)
            positionMs = 0L
        } else if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
        } else {
            c.seekTo(0L)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val c = controller ?: return
        if (index in queue.indices) {
            c.seekTo(index, 0L)
            c.play()
            syncFromPlayer()
        }
    }

    fun seekTo(ms: Long) {
        val c = controller ?: return
        val clamped = ms.coerceIn(0L, durationMs.coerceAtLeast(1L))
        c.seekTo(clamped)
        positionMs = clamped
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        shuffleEnabled = c.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val c = controller ?: return
        val next = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        c.repeatMode = next
        repeatMode = next
    }

    fun setPlaybackSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepEndOfTrack = false
        sleepEndRealtimeMs = if (minutes > 0) {
            android.os.SystemClock.elapsedRealtime() + minutes * 60_000L
        } else {
            0L
        }
    }

    fun setSleepEndOfTrack() {
        sleepEndRealtimeMs = 0L
        sleepEndOfTrack = true
    }

    fun clearSleepTimer() {
        sleepEndRealtimeMs = 0L
        sleepEndOfTrack = false
    }

    fun pollFrame() {
        val c = controller ?: return
        positionMs = c.currentPosition.coerceAtLeast(0L)
        val d = c.duration
        if (d > 0L) durationMs = d
        if (sleepEndRealtimeMs > 0L && android.os.SystemClock.elapsedRealtime() >= sleepEndRealtimeMs) {
            sleepEndRealtimeMs = 0L
            c.pause()
        }
    }

    private fun syncFromPlayer() {
        val c = controller ?: return
        isPlaying = c.isPlaying
        shuffleEnabled = c.shuffleModeEnabled
        repeatMode = c.repeatMode
        val idx = c.currentMediaItemIndex
        if (idx in queue.indices) {
            currentIndex = idx
        }
        val d = c.duration
        durationMs = if (d > 0L) d else (currentTrack?.durationMs ?: 0L)
        positionMs = c.currentPosition.coerceAtLeast(0L)
    }

    fun disconnect() {
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
