package com.picxy.music.util

import java.util.Locale

object MusicUtils {

    fun formatDuration(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSec = safe / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    fun formatRemaining(positionMs: Long, durationMs: Long): String {
        val rem = (durationMs - positionMs).coerceAtLeast(0L)
        return "-${formatDuration(rem)}"
    }

    fun extractFolderName(relativeOrDataPath: String?): String {
        if (relativeOrDataPath.isNullOrBlank()) return "Music"
        val clean = relativeOrDataPath.trimEnd('/', '\\')
        val idx = clean.lastIndexOf('/')
        return if (idx >= 0) clean.substring(idx + 1).ifBlank { "Music" } else clean
    }

    fun clampEqBandLevel(levelMb: Int, minMb: Int, maxMb: Int): Short {
        return levelMb.coerceIn(minMb, maxMb).toShort()
    }

    fun formatFreqLabel(milliHz: Int): String {
        val hz = milliHz / 1000
        return if (hz >= 1000) String.format(Locale.US, "%.1fk", hz / 1000.0) else "${hz}Hz"
    }
}
