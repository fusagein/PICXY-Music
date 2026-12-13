package com.picxy.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import com.picxy.music.util.MusicUtils

data class EqBandInfo(
    val index: Short,
    val label: String,
    val levelMb: Short
)

data class EqState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val minMb: Short = -1500,
    val maxMb: Short = 1500,
    val bands: List<EqBandInfo> = emptyList(),
    val bassBoostStrength: Int = 0, // 0..1000
    val activePreset: String = "Flat"
)

object AudioFxManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0

    val studioPresets: Map<String, List<Int>> = linkedMapOf(
        "Flat" to listOf(0, 0, 0, 0, 0),
        "Bass" to listOf(600, 350, 0, 100, 200),
        "Vocal" to listOf(-200, 150, 450, 300, -100),
        "Acoustic" to listOf(300, 200, 100, 250, 350),
        "Electronic" to listOf(500, 200, -150, 250, 450),
        "Loudness" to listOf(450, 150, -100, 150, 400)
    )

    fun attachToSession(sessionId: Int, enabled: Boolean, bassStrength: Int) {
        if (sessionId <= 0 || sessionId == attachedSessionId) return
        release()
        attachedSessionId = sessionId
        try {
            equalizer = Equalizer(0, sessionId).apply {
                this.enabled = enabled
            }
            bassBoost = BassBoost(0, sessionId).apply {
                this.enabled = enabled && bassStrength > 0
                if (strengthSupported) {
                    setStrength(bassStrength.coerceIn(0, 1000).toShort())
                }
            }
        } catch (_: Exception) {
            release()
        }
    }

    fun readState(presetName: String): EqState {
        val eq = equalizer ?: return EqState(available = false, activePreset = presetName)
        return try {
            val range = eq.bandLevelRange
            val minMb = range[0]
            val maxMb = range[1]
            val count = eq.numberOfBands.toInt()
            val bands = (0 until count).map { i ->
                val band = i.toShort()
                EqBandInfo(
                    index = band,
                    label = MusicUtils.formatFreqLabel(eq.getCenterFreq(band)),
                    levelMb = eq.getBandLevel(band)
                )
            }
            val bass = runCatching { bassBoost?.roundedStrength?.toInt() ?: 0 }.getOrDefault(0)
            EqState(
                available = true,
                enabled = eq.enabled,
                minMb = minMb,
                maxMb = maxMb,
                bands = bands,
                bassBoostStrength = bass,
                activePreset = presetName
            )
        } catch (_: Exception) {
            EqState(available = false)
        }
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = enabled && bb.roundedStrength > 0
            }
        }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Int) {
        val eq = equalizer ?: return
        runCatching {
            val range = eq.bandLevelRange
            eq.setBandLevel(bandIndex, MusicUtils.clampEqBandLevel(levelMb, range[0].toInt(), range[1].toInt()))
        }
    }

    fun applyPreset(name: String) {
        val eq = equalizer ?: return
        val curve = studioPresets[name] ?: return
        runCatching {
            val range = eq.bandLevelRange
            val count = eq.numberOfBands.toInt()
            for (i in 0 until count) {
                val target = curve.getOrElse(i) { 0 }
                eq.setBandLevel(i.toShort(), MusicUtils.clampEqBandLevel(target, range[0].toInt(), range[1].toInt()))
            }
        }
    }

    fun setBassBoost(strength: Int) {
        val bb = bassBoost ?: return
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bb.enabled = (equalizer?.enabled == true) && clamped > 0
            if (bb.strengthSupported) {
                bb.setStrength(clamped.toShort())
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        attachedSessionId = 0
    }
}
