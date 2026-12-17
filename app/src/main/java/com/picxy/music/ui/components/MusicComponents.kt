package com.picxy.music.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.picxy.music.R
import com.picxy.music.data.ArtworkCache
import com.picxy.music.data.AudioTrack
import com.picxy.music.playback.AudioFxManager
import com.picxy.music.ui.theme.PicxyColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LocalMusicHaptics = compositionLocalOf { true }

@Composable
fun ProvideMusicHaptics(enabled: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMusicHaptics provides enabled, content = content)
}

@Composable
fun TablerIcon(
    @DrawableRes resId: Int,
    tint: Color = PicxyColors.PureWhite,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painterResource(resId),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun MusicIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    filled: Boolean = false,
    enabled: Boolean = true,
    content: @Composable (Color) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalMusicHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.91f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
        label = "m_ic_s"
    )
    val bg = when {
        !enabled -> PicxyColors.SurfaceDark
        filled -> PicxyColors.PureWhite
        else -> PicxyColors.SurfaceElevated
    }
    val tint = when {
        !enabled -> PicxyColors.TextMuted
        filled -> PicxyColors.PureBlack
        else -> PicxyColors.PureWhite
    }

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (filled && enabled) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        content(tint)
    }
}

@Composable
fun MusicToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalMusicHaptics.current
    val track by animateColorAsState(if (checked) PicxyColors.PureWhite else PicxyColors.SurfaceElevated, tween(200), label = "mt")
    val thumb by animateColorAsState(if (checked) PicxyColors.PureBlack else PicxyColors.TextSecondary, tween(200), label = "mth")
    val off by animateDpAsState(if (checked) 22.dp else 3.dp, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "mo")

    Box(
        modifier = Modifier
            .size(48.dp, 28.dp)
            .clip(CircleShape)
            .background(track)
            .border(1.dp, if (checked) PicxyColors.PureWhite else PicxyColors.SubtleBorder, CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(modifier = Modifier.offset(x = off).size(22.dp).clip(CircleShape).background(thumb))
    }
}

@Composable
fun TrackArtwork(
    track: AudioTrack,
    monochrome: Boolean,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var img by remember(track.albumId) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(track.albumId) {
        img = withContext(Dispatchers.IO) { ArtworkCache.load(context, track)?.asImageBitmap() }
    }

    val colorFilter = remember(monochrome) {
        if (monochrome) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(PicxyColors.SurfaceElevated)
            .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        val loaded = img
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = track.album,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            TablerIcon(R.drawable.ic_tabler_disc, tint = PicxyColors.TextMuted, size = 22.dp)
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: AudioTrack,
    isPlaying: Boolean,
    progressFraction: Float,
    monochrome: Boolean,
    onOpenNowPlaying: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    glassBackdrop: Backdrop? = null
) {
    val glassShape = RoundedCornerShape(20.dp)
    val containerModifier = if (glassBackdrop != null) {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .drawBackdrop(
                backdrop = glassBackdrop,
                shape = { glassShape },
                effects = {
                    vibrancy()
                    blur(6f.dp.toPx())
                    lens(14f.dp.toPx(), 26f.dp.toPx())
                },
                onDrawSurface = { drawRect(PicxyColors.SurfaceElevated.copy(alpha = 0.6f)) }
            )
            .clip(glassShape)
    } else {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(glassShape)
            .background(PicxyColors.SurfaceElevated)
            .border(1.dp, PicxyColors.SubtleBorder, glassShape)
    }
    Column(
        modifier = containerModifier.clickable { onOpenNowPlaying() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(track = track, monochrome = monochrome, cornerRadius = 10.dp, modifier = Modifier.size(42.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                MusicIconButton(onClick = onPlayPause, filled = true, size = 36.dp) { tint ->
                    TablerIcon(if (isPlaying) R.drawable.ic_tabler_player_pause else R.drawable.ic_tabler_player_play, tint = tint, size = 16.dp)
                }
                MusicIconButton(onClick = onNext, size = 36.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_player_skip_forward, tint = tint, size = 16.dp)
                }
            }
        }
        // Thin hairline progress bar
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(PicxyColors.Hairline)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                    .height(2.dp)
                    .background(PicxyColors.PureWhite)
            )
        }
    }
}

@Composable
fun EqualizerSheetContent(
    eqEnabled: Boolean,
    presetName: String,
    bassBoost: Int,
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onBassChange: (Int) -> Unit
) {
    var refreshKey by remember { mutableStateOf(0) }
    val state = remember(eqEnabled, presetName, bassBoost, refreshKey) {
        AudioFxManager.readState(presetName)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Equalizer & Bass", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                Text("Native 5-Band Hardware Audio FX", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
            }
            MusicToggle(checked = eqEnabled, onCheckedChange = {
                AudioFxManager.setEnabled(it)
                onToggleEq(it)
                refreshKey++
            })
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!state.available) {
            Text(
                text = "Start playing a track to attach the native hardware equalizer.",
                style = MaterialTheme.typography.bodyMedium,
                color = PicxyColors.TextSecondary
            )
        } else {
            // Studio Preset Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AudioFxManager.studioPresets.keys.forEach { name ->
                    val active = name == presetName
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                            .border(1.dp, if (active) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
                            .clickable {
                                AudioFxManager.applyPreset(name)
                                onSelectPreset(name)
                                refreshKey++
                            }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(name, style = MaterialTheme.typography.labelSmall, color = if (active) PicxyColors.PureBlack else PicxyColors.TextSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5 Frequency Band Sliders
            state.bands.forEach { band ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = band.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = PicxyColors.TextSecondary,
                        modifier = Modifier.width(46.dp)
                    )
                    Slider(
                        value = band.levelMb.toFloat(),
                        onValueChange = {
                            AudioFxManager.setBandLevel(band.index, it.toInt())
                            refreshKey++
                        },
                        enabled = eqEnabled,
                        valueRange = state.minMb.toFloat()..state.maxMb.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = PicxyColors.PureWhite,
                            activeTrackColor = PicxyColors.PureWhite,
                            inactiveTrackColor = PicxyColors.Hairline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${band.levelMb / 100}dB",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = PicxyColors.OffWhite,
                        modifier = Modifier.width(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bass Boost Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Bass Boost", style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                Text("${bassBoost / 10}%", style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = PicxyColors.PureWhite)
            }
            Slider(
                value = bassBoost.toFloat(),
                onValueChange = {
                    val v = it.toInt()
                    AudioFxManager.setBassBoost(v)
                    onBassChange(v)
                },
                enabled = eqEnabled,
                valueRange = 0f..1000f,
                colors = SliderDefaults.colors(
                    thumbColor = PicxyColors.PureWhite,
                    activeTrackColor = PicxyColors.PureWhite,
                    inactiveTrackColor = PicxyColors.Hairline
                )
            )
        }
    }
}
