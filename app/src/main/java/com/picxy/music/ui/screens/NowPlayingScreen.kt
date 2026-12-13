package com.picxy.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.picxy.music.R
import com.picxy.music.data.CustomPlaylist
import com.picxy.music.data.MusicSettings
import com.picxy.music.playback.MusicPlayerController
import com.picxy.music.ui.components.EqualizerSheetContent
import com.picxy.music.ui.components.MusicIconButton
import com.picxy.music.ui.components.TablerIcon
import com.picxy.music.ui.components.TrackArtwork
import com.picxy.music.ui.theme.PicxyColors
import com.picxy.music.util.MusicUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    player: MusicPlayerController,
    settings: MusicSettings,
    isFavorite: Boolean,
    playlists: List<CustomPlaylist>,
    onToggleFavorite: (Long) -> Unit,
    onAddTrackToPlaylist: (playlistId: String, trackId: Long) -> Unit,
    onUpdateEq: (enabled: Boolean, preset: String, bass: Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val track = player.currentTrack
    if (track == null) {
        onBack()
        return
    }

    var showQueueSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }

    val artScale by animateFloatAsState(
        targetValue = if (player.isPlaying) 1.0f else 0.90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "art_scale"
    )

    val hasSleep = player.sleepEndRealtimeMs > 0L || player.sleepEndOfTrack
    val sleepLabel = when {
        player.sleepEndOfTrack -> "End of track"
        player.sleepEndRealtimeMs > 0L -> {
            val rem = (player.sleepEndRealtimeMs - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            MusicUtils.formatDuration(rem)
        }
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PicxyColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MusicIconButton(onClick = onBack, size = 38.dp) { tint ->
                TablerIcon(R.drawable.ic_tabler_chevron_down, tint = tint, size = 19.dp)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = PicxyColors.TextSecondary)
                if (sleepLabel != null) {
                    Text("Sleep · $sleepLabel", style = MaterialTheme.typography.labelSmall, color = PicxyColors.PureWhite)
                }
            }

            MusicIconButton(onClick = { showQueueSheet = true }, size = 38.dp) { tint ->
                TablerIcon(R.drawable.ic_tabler_list, tint = tint, size = 18.dp)
            }
        }

        // Hero Square Album Artwork with Apple-style Play/Pause spring scale
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .aspectRatio(1f)
                .scale(artScale),
            contentAlignment = Alignment.Center
        ) {
            TrackArtwork(
                track = track,
                monochrome = settings.monochromeArtwork,
                cornerRadius = 26.dp,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Track Title + Scrubber + Transport + Bottom Tools
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = PicxyColors.PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${track.artist} · ${track.album}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PicxyColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                MusicIconButton(
                    onClick = { onToggleFavorite(track.id) },
                    filled = isFavorite,
                    size = 40.dp
                ) { tint ->
                    TablerIcon(R.drawable.ic_tabler_heart, tint = tint, size = 18.dp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Scrubber Slider
            val dur = player.durationMs.coerceAtLeast(1L)
            Slider(
                value = player.positionMs.coerceIn(0L, dur).toFloat(),
                onValueChange = { player.seekTo(it.toLong()) },
                valueRange = 0f..dur.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = PicxyColors.PureWhite,
                    activeTrackColor = PicxyColors.PureWhite,
                    inactiveTrackColor = PicxyColors.Hairline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = MusicUtils.formatDuration(player.positionMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = PicxyColors.TextSecondary
                )
                Text(
                    text = MusicUtils.formatRemaining(player.positionMs, dur),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = PicxyColors.TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MusicIconButton(
                    onClick = { player.toggleShuffle() },
                    filled = player.shuffleEnabled,
                    size = 42.dp
                ) { tint -> TablerIcon(R.drawable.ic_tabler_arrows_shuffle, tint = tint, size = 18.dp) }

                MusicIconButton(onClick = { player.skipPrevious() }, size = 50.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_player_skip_back, tint = tint, size = 21.dp)
                }

                MusicIconButton(onClick = { player.togglePlayPause() }, filled = true, size = 68.dp) { tint ->
                    TablerIcon(
                        if (player.isPlaying) R.drawable.ic_tabler_player_pause else R.drawable.ic_tabler_player_play,
                        tint = tint,
                        size = 26.dp
                    )
                }

                MusicIconButton(onClick = { player.skipNext() }, size = 50.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_player_skip_forward, tint = tint, size = 21.dp)
                }

                MusicIconButton(
                    onClick = { player.cycleRepeatMode() },
                    filled = player.repeatMode != Player.REPEAT_MODE_OFF,
                    size = 42.dp
                ) { tint ->
                    TablerIcon(
                        if (player.repeatMode == Player.REPEAT_MODE_ONE) R.drawable.ic_tabler_repeat_once else R.drawable.ic_tabler_repeat,
                        tint = tint,
                        size = 18.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Utility Dock: EQ, Sleep Timer, Add to Playlist
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DockActionPill(R.drawable.ic_tabler_adjustments_horizontal, "EQ", active = settings.eqEnabled) {
                    showEqSheet = true
                }
                DockActionPill(R.drawable.ic_tabler_moon, sleepLabel ?: "Sleep", active = hasSleep) {
                    showSleepSheet = true
                }
                DockActionPill(R.drawable.ic_tabler_playlist_add, "Playlist", active = false) {
                    showPlaylistSheet = true
                }
            }
        }
    }

    if (showEqSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEqSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PicxyColors.SurfaceDark,
            contentColor = PicxyColors.PureWhite
        ) {
            EqualizerSheetContent(
                eqEnabled = settings.eqEnabled,
                presetName = settings.eqPresetName,
                bassBoost = settings.bassBoostStrength,
                onToggleEq = { onUpdateEq(it, settings.eqPresetName, settings.bassBoostStrength) },
                onSelectPreset = { onUpdateEq(settings.eqEnabled, it, settings.bassBoostStrength) },
                onBassChange = { onUpdateEq(settings.eqEnabled, settings.eqPresetName, it) }
            )
        }
    }

    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PicxyColors.SurfaceDark,
            contentColor = PicxyColors.PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                Spacer(modifier = Modifier.height(6.dp))
                listOf("Off" to 0, "15 minutes" to 15, "30 minutes" to 30, "45 minutes" to 45, "60 minutes" to 60).forEach { (label, mins) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PicxyColors.SurfaceElevated)
                            .clickable {
                                if (mins == 0) player.clearSleepTimer() else player.setSleepTimerMinutes(mins)
                                showSleepSheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PicxyColors.SurfaceElevated)
                        .clickable {
                            player.setSleepEndOfTrack()
                            showSleepSheet = false
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text("End of current track", style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                }
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PicxyColors.SurfaceDark,
            contentColor = PicxyColors.PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("Up Next (${player.queue.size})", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(player.queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, item ->
                        val active = idx == player.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                                .clickable {
                                    player.jumpToQueueIndex(idx)
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) PicxyColors.PureBlack else PicxyColors.PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (active) PicxyColors.PureBlack.copy(alpha = 0.65f) else PicxyColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = MusicUtils.formatDuration(item.durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (active) PicxyColors.PureBlack else PicxyColors.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPlaylistSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlaylistSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PicxyColors.SurfaceDark,
            contentColor = PicxyColors.PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Add to Playlist", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                Spacer(modifier = Modifier.height(6.dp))
                if (playlists.isEmpty()) {
                    Text("Create a playlist in the Playlists tab first.", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
                } else {
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PicxyColors.SurfaceElevated)
                                .clickable {
                                    onAddTrackToPlaylist(pl.id, track.id)
                                    showPlaylistSheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                            Text("${pl.trackIds.size} tracks", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockActionPill(iconRes: Int, label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) PicxyColors.PureWhite else PicxyColors.SurfaceDark)
            .border(1.dp, if (active) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TablerIcon(iconRes, tint = if (active) PicxyColors.PureBlack else PicxyColors.PureWhite, size = 15.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) PicxyColors.PureBlack else PicxyColors.OffWhite)
    }
}
