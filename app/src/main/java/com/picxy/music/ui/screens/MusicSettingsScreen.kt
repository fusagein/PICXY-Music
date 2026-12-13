package com.picxy.music.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.picxy.music.R
import com.picxy.music.data.MusicSettings
import com.picxy.music.ui.components.MusicIconButton
import com.picxy.music.ui.components.MusicToggle
import com.picxy.music.ui.components.TablerIcon
import com.picxy.music.ui.theme.PicxyColors

@Composable
fun MusicSettingsScreen(
    settings: MusicSettings,
    hasAudioPerm: Boolean,
    hasNotifPerm: Boolean,
    onRequestAudio: () -> Unit,
    onRequestNotif: () -> Unit,
    onUpdateSettings: (MusicSettings) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PicxyColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MusicIconButton(onClick = onBack, size = 38.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_chevron_left, tint = tint, size = 19.dp)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text("SETTINGS", style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
                    Text("PICXY Music Control", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                }
            }
            Text("v1.0.0", style = MaterialTheme.typography.labelSmall, color = PicxyColors.TextMuted)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                SectionHead(R.drawable.ic_tabler_music, "PLAYBACK & VISUALS")
                Spacer(modifier = Modifier.height(10.dp))
                CardBox {
                    SwitchRow(
                        iconRes = R.drawable.ic_tabler_photo,
                        title = "Monochrome Album Art",
                        subtitle = "Render cover art in pure black & white",
                        checked = settings.monochromeArtwork,
                        onCheckedChange = { onUpdateSettings(settings.copy(monochromeArtwork = it)) }
                    )
                    LineDiv()
                    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
                    ChipsRow(
                        iconRes = R.drawable.ic_tabler_clock,
                        title = "Playback Speed",
                        options = listOf("0.75x", "1.0x", "1.25x", "1.5x"),
                        selectedIndex = speeds.indexOfFirst { kotlin.math.abs(it - settings.playbackSpeed) < 0.05f }.coerceAtLeast(1),
                        onSelect = { onUpdateSettings(settings.copy(playbackSpeed = speeds[it])) }
                    )
                    LineDiv()
                    val minDurs = listOf(0, 15, 30, 60)
                    ChipsRow(
                        iconRes = R.drawable.ic_tabler_adjustments_horizontal,
                        title = "Hide Short Audio Clips",
                        options = listOf("Off", "<15s", "<30s", "<60s"),
                        selectedIndex = minDurs.indexOf(settings.minDurationSec).coerceAtLeast(1),
                        onSelect = { onUpdateSettings(settings.copy(minDurationSec = minDurs[it])) }
                    )
                    LineDiv()
                    SwitchRow(
                        iconRes = R.drawable.ic_tabler_sun,
                        title = "Keep Screen On in Now Playing",
                        subtitle = "Prevent sleep while viewing active track",
                        checked = settings.keepScreenOnNowPlaying,
                        onCheckedChange = { onUpdateSettings(settings.copy(keepScreenOnNowPlaying = it)) }
                    )
                    LineDiv()
                    SwitchRow(
                        iconRes = R.drawable.ic_tabler_device_mobile_vibration,
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile response on transport controls",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) }
                    )
                }
            }

            item {
                SectionHead(R.drawable.ic_tabler_shield_check, "PERMISSIONS")
                Spacer(modifier = Modifier.height(10.dp))
                CardBox {
                    PermRow(
                        iconRes = R.drawable.ic_tabler_headphones,
                        title = "Audio Library Access",
                        subtitle = "Scan device songs, albums, and folders",
                        granted = hasAudioPerm,
                        onGrant = onRequestAudio
                    )
                    LineDiv()
                    PermRow(
                        iconRes = R.drawable.ic_tabler_bell,
                        title = "Media Notification & Lock Screen",
                        subtitle = "Show media controls on lock screen",
                        granted = hasNotifPerm,
                        onGrant = onRequestNotif
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHead(@DrawableRes iconRes: Int, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TablerIcon(iconRes, tint = PicxyColors.TextSecondary, size = 15.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
    }
}

@Composable
private fun CardBox(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(PicxyColors.SurfaceDark)
            .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(22.dp))
    ) { content() }
}

@Composable
private fun LineDiv() {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(PicxyColors.Hairline))
}

@Composable
private fun SwitchRow(@DrawableRes iconRes: Int, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            TablerIcon(iconRes, tint = PicxyColors.TextSecondary, size = 18.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        MusicToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChipsRow(@DrawableRes iconRes: Int, title: String, options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TablerIcon(iconRes, tint = PicxyColors.TextSecondary, size = 18.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                        .border(1.dp, if (selected) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
                        .clickable { onSelect(idx) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) PicxyColors.PureBlack else PicxyColors.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun PermRow(@DrawableRes iconRes: Int, title: String, subtitle: String, granted: Boolean, onGrant: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted) { onGrant() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            TablerIcon(iconRes, tint = if (granted) PicxyColors.PureWhite else PicxyColors.TextSecondary, size = 18.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
            }
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (granted) PicxyColors.SurfaceElevated else PicxyColors.PureWhite)
                .border(1.dp, if (granted) PicxyColors.Hairline else PicxyColors.PureWhite, CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(if (granted) "Allowed" else "Allow", style = MaterialTheme.typography.labelSmall, color = if (granted) PicxyColors.TextSecondary else PicxyColors.PureBlack)
        }
    }
}
