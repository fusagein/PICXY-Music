package com.picxy.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.picxy.music.R
import com.picxy.music.data.AudioTrack
import com.picxy.music.data.CustomPlaylist
import com.picxy.music.data.MusicSettings
import com.picxy.music.playback.MusicPlayerController
import com.picxy.music.ui.components.MiniPlayerBar
import com.picxy.music.ui.components.MusicIconButton
import com.picxy.music.ui.components.TablerIcon
import com.picxy.music.ui.components.TrackArtwork
import com.picxy.music.ui.theme.InterFontFamily
import com.picxy.music.ui.theme.PicxyColors
import com.picxy.music.util.MusicUtils

enum class LibraryTab(val label: String) {
    TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists")
}

private data class GroupDrill(val title: String, val tracks: List<AudioTrack>)

@Composable
fun MusicHomeScreen(
    tracks: List<AudioTrack>,
    favorites: Set<Long>,
    playlists: List<CustomPlaylist>,
    settings: MusicSettings,
    player: MusicPlayerController,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.TRACKS) }
    var search by remember { mutableStateOf("") }
    var drillGroup by remember { mutableStateOf<GroupDrill?>(null) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    BackHandler(enabled = drillGroup != null) { drillGroup = null }

    val filteredTracks = remember(tracks, search) {
        if (search.isBlank()) tracks
        else {
            val q = search.trim().lowercase()
            tracks.filter {
                it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q)
            }
        }
    }

    val albums = remember(tracks) { tracks.groupBy { it.album }.toSortedMap(String.CASE_INSENSITIVE_ORDER) }
    val artists = remember(tracks) { tracks.groupBy { it.artist }.toSortedMap(String.CASE_INSENSITIVE_ORDER) }
    val folders = remember(tracks) { tracks.groupBy { it.folderName }.toSortedMap(String.CASE_INSENSITIVE_ORDER) }

    Box(modifier = Modifier.fillMaxSize()) {
        val glassBackdrop = rememberLayerBackdrop {
            drawRect(PicxyColors.PureBlack)
            drawContent()
        }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(glassBackdrop)
            .background(PicxyColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                if (drillGroup != null) {
                    MusicIconButton(onClick = { drillGroup = null }, size = 36.dp) { tint ->
                        TablerIcon(R.drawable.ic_tabler_chevron_left, tint = tint, size = 18.dp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("PICXY MUSIC", style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = drillGroup?.title ?: "Library (${tracks.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PicxyColors.PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tracks.isNotEmpty()) {
                    MusicIconButton(
                        onClick = {
                            val source = drillGroup?.tracks ?: filteredTracks
                            if (source.isNotEmpty()) {
                                player.playQueue(source.shuffled(), 0, settings.playbackSpeed)
                            }
                        },
                        size = 36.dp
                    ) { tint -> TablerIcon(R.drawable.ic_tabler_arrows_shuffle, tint = tint, size = 17.dp) }
                }
                MusicIconButton(onClick = onRescan, size = 36.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_refresh, tint = tint, size = 17.dp)
                }
                MusicIconButton(onClick = onOpenSettings, size = 36.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_settings, tint = tint, size = 18.dp)
                }
            }
        }

        if (!hasAudioPermission) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(PicxyColors.SurfaceDark)
                        .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(24.dp))
                        .padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TablerIcon(R.drawable.ic_tabler_headphones, tint = PicxyColors.PureWhite, size = 34.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Music Library Access", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Allow audio access so PICXY Music can scan your local tracks, albums, artists, and folders natively.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PicxyColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(CircleShape)
                            .background(PicxyColors.PureWhite)
                            .clickable { onRequestPermission() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Allow Audio Access", style = MaterialTheme.typography.labelLarge, color = PicxyColors.PureBlack)
                    }
                }
            }
        } else {
            if (drillGroup == null) {
                // Search Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(PicxyColors.SurfaceDark)
                        .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TablerIcon(R.drawable.ic_tabler_search, tint = PicxyColors.TextMuted, size = 17.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = InterFontFamily, fontSize = 14.sp, color = PicxyColors.PureWhite),
                        cursorBrush = SolidColor(PicxyColors.PureWhite),
                        decorationBox = { inner ->
                            if (search.isEmpty()) Text("Search songs, albums, artists...", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextMuted)
                            inner()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (search.isNotEmpty()) {
                        TablerIcon(R.drawable.ic_tabler_x, tint = PicxyColors.TextSecondary, size = 15.dp, modifier = Modifier.clickable { search = "" })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 5 Library Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryTab.entries.forEach { tab ->
                        val active = tab == selectedTab
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) PicxyColors.PureWhite else PicxyColors.SurfaceDark)
                                .border(1.dp, if (active) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
                                .clickable { selectedTab = tab }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(tab.label, style = MaterialTheme.typography.labelSmall, color = if (active) PicxyColors.PureBlack else PicxyColors.TextSecondary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main List Area
            Box(modifier = Modifier.weight(1f)) {
                val activeDrill = drillGroup
                if (activeDrill != null) {
                    TrackListView(
                        list = activeDrill.tracks,
                        currentTrackId = player.currentTrack?.id,
                        monochrome = settings.monochromeArtwork,
                        onTrackTap = { idx -> player.playQueue(activeDrill.tracks, idx, settings.playbackSpeed) }
                    )
                } else {
                    when (selectedTab) {
                        LibraryTab.TRACKS -> TrackListView(
                            list = filteredTracks,
                            currentTrackId = player.currentTrack?.id,
                            monochrome = settings.monochromeArtwork,
                            onTrackTap = { idx -> player.playQueue(filteredTracks, idx, settings.playbackSpeed) }
                        )

                        LibraryTab.ALBUMS -> GroupListView(
                            iconRes = R.drawable.ic_tabler_disc,
                            groups = albums.entries.map { it.key to it.value },
                            onSelect = { name, list -> drillGroup = GroupDrill(name, list) }
                        )

                        LibraryTab.ARTISTS -> GroupListView(
                            iconRes = R.drawable.ic_tabler_user,
                            groups = artists.entries.map { it.key to it.value },
                            onSelect = { name, list -> drillGroup = GroupDrill(name, list) }
                        )

                        LibraryTab.FOLDERS -> GroupListView(
                            iconRes = R.drawable.ic_tabler_folder,
                            groups = folders.entries.map { it.key to it.value },
                            onSelect = { name, list -> drillGroup = GroupDrill(name, list) }
                        )

                        LibraryTab.PLAYLISTS -> {
                            val favTracks = tracks.filter { favorites.contains(it.id) }
                            val trackMap = remember(tracks) { tracks.associateBy { it.id } }
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(PicxyColors.SurfaceDark)
                                            .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(18.dp))
                                            .clickable { drillGroup = GroupDrill("Favorites", favTracks) }
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TablerIcon(R.drawable.ic_tabler_heart, tint = PicxyColors.PureWhite, size = 20.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text("Favorites", style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                                                Text("${favTracks.size} tracks", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
                                            }
                                        }
                                        TablerIcon(R.drawable.ic_tabler_chevron_right, tint = PicxyColors.TextMuted, size = 18.dp)
                                    }
                                }

                                items(playlists, key = { it.id }) { pl ->
                                    val plTracks = pl.trackIds.mapNotNull { trackMap[it] }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(PicxyColors.SurfaceDark)
                                            .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(18.dp))
                                            .clickable { drillGroup = GroupDrill(pl.name, plTracks) }
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TablerIcon(R.drawable.ic_tabler_playlist, tint = PicxyColors.PureWhite, size = 20.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                                                Text("${plTracks.size} tracks", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeletePlaylist(pl.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            TablerIcon(R.drawable.ic_tabler_trash, tint = PicxyColors.TextMuted, size = 15.dp)
                                        }
                                    }
                                }

                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(PicxyColors.SurfaceElevated)
                                            .border(1.dp, PicxyColors.SubtleBorder, RoundedCornerShape(18.dp))
                                            .clickable { showNewPlaylistDialog = true }
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TablerIcon(R.drawable.ic_tabler_plus, tint = PicxyColors.PureWhite, size = 17.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Create Playlist", style = MaterialTheme.typography.labelLarge, color = PicxyColors.PureWhite)
                                    }
                                }
                            }
                        }
                    }
                }
            }

        }
    }

        // Docked Floating Mini-Player (Liquid Glass overlay)
        val activeTrack = player.currentTrack
        if (activeTrack != null) {
            val frac = if (player.durationMs > 0L) player.positionMs.toFloat() / player.durationMs.toFloat() else 0f
            MiniPlayerBar(
                track = activeTrack,
                isPlaying = player.isPlaying,
                progressFraction = frac,
                monochrome = settings.monochromeArtwork,
                onOpenNowPlaying = onOpenNowPlaying,
                onPlayPause = { player.togglePlayPause() },
                onNext = { player.skipNext() },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                glassBackdrop = glassBackdrop
            )
        }
    }

    if (showNewPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            containerColor = PicxyColors.SurfaceDark,
            titleContentColor = PicxyColors.PureWhite,
            title = { Text("New Playlist", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { if (it.length <= 32) newPlaylistName = it },
                    placeholder = { Text("Playlist name", color = PicxyColors.TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PicxyColors.PureWhite,
                        unfocusedBorderColor = PicxyColors.Hairline,
                        focusedTextColor = PicxyColors.PureWhite,
                        unfocusedTextColor = PicxyColors.PureWhite,
                        cursorColor = PicxyColors.PureWhite
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) onCreatePlaylist(newPlaylistName.trim())
                    newPlaylistName = ""
                    showNewPlaylistDialog = false
                }) { Text("Create", color = PicxyColors.PureWhite) }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Cancel", color = PicxyColors.TextSecondary) }
            }
        )
    }
}

@Composable
private fun TrackListView(
    list: List<AudioTrack>,
    currentTrackId: Long?,
    monochrome: Boolean,
    onTrackTap: (Int) -> Unit
) {
    if (list.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TablerIcon(R.drawable.ic_tabler_music, tint = PicxyColors.TextMuted, size = 34.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text("No tracks found", style = MaterialTheme.typography.titleMedium, color = PicxyColors.TextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Add MP3, FLAC, M4A, or WAV files to your device", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextMuted)
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(list, key = { _, t -> t.id }) { idx, track ->
            val playing = track.id == currentTrackId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (playing) PicxyColors.SurfaceElevated else PicxyColors.SurfaceDark)
                    .border(1.dp, if (playing) PicxyColors.PureWhite else PicxyColors.Hairline, RoundedCornerShape(18.dp))
                    .clickable { onTrackTap(idx) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtwork(track = track, monochrome = monochrome, cornerRadius = 11.dp, modifier = Modifier.size(44.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("${track.artist} · ${track.album}", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = MusicUtils.formatDuration(track.durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (playing) PicxyColors.PureWhite else PicxyColors.TextMuted
                )
            }
        }
    }
}

@Composable
private fun GroupListView(
    iconRes: Int,
    groups: List<Pair<String, List<AudioTrack>>>,
    onSelect: (String, List<AudioTrack>) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(groups, key = { it.first }) { (name, items) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PicxyColors.SurfaceDark)
                    .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(18.dp))
                    .clickable { onSelect(name, items) }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    TablerIcon(iconRes, tint = PicxyColors.PureWhite, size = 20.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${items.size} tracks", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
                    }
                }
                TablerIcon(R.drawable.ic_tabler_chevron_right, tint = PicxyColors.TextMuted, size = 18.dp)
            }
        }
    }
}
