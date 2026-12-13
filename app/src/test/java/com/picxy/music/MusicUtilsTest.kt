package com.picxy.music

import com.picxy.music.util.MusicUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicUtilsTest {

    @Test
    fun durationAndRemaining_formatAccurately() {
        assertEquals("0:00", MusicUtils.formatDuration(0L))
        assertEquals("3:45", MusicUtils.formatDuration(225_000L))
        assertEquals("1:02:05", MusicUtils.formatDuration(3_725_000L))
        assertEquals("-1:15", MusicUtils.formatRemaining(150_000L, 225_000L))
    }

    @Test
    fun folderExtraction_handlesAndroidRelativePaths() {
        assertEquals("Downloads", MusicUtils.extractFolderName("Music/Downloads/"))
        assertEquals("FLAC", MusicUtils.extractFolderName("Audio/FLAC"))
        assertEquals("Music", MusicUtils.extractFolderName(null))
    }

    @Test
    fun eqHelpers_clampAndFormatFrequencies() {
        assertEquals(1500.toShort(), MusicUtils.clampEqBandLevel(2500, -1500, 1500))
        assertEquals((-1500).toShort(), MusicUtils.clampEqBandLevel(-5000, -1500, 1500))
        assertEquals("60Hz", MusicUtils.formatFreqLabel(60_000))
        assertEquals("3.6k", MusicUtils.formatFreqLabel(3_600_000))
    }
}
