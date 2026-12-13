package com.picxy.music.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CustomPlaylist(
    val id: String,
    val name: String,
    val trackIds: List<Long>
)

data class MusicSettings(
    val monochromeArtwork: Boolean = false,
    val minDurationSec: Int = 15,
    val playbackSpeed: Float = 1.0f,
    val keepScreenOnNowPlaying: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqPresetName: String = "Flat",
    val bassBoostStrength: Int = 0 // 0..1000
)

class MusicStorage(context: Context) {
    private val prefs = context.getSharedPreferences("picxy_music_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): MusicSettings {
        return MusicSettings(
            monochromeArtwork = prefs.getBoolean("mono_art", false),
            minDurationSec = prefs.getInt("min_dur_sec", 15),
            playbackSpeed = prefs.getFloat("speed", 1.0f),
            keepScreenOnNowPlaying = prefs.getBoolean("keep_screen_on", false),
            hapticsEnabled = prefs.getBoolean("haptics", true),
            eqEnabled = prefs.getBoolean("eq_enabled", false),
            eqPresetName = prefs.getString("eq_preset", "Flat") ?: "Flat",
            bassBoostStrength = prefs.getInt("bass_boost", 0)
        )
    }

    fun saveSettings(s: MusicSettings) {
        prefs.edit()
            .putBoolean("mono_art", s.monochromeArtwork)
            .putInt("min_dur_sec", s.minDurationSec)
            .putFloat("speed", s.playbackSpeed)
            .putBoolean("keep_screen_on", s.keepScreenOnNowPlaying)
            .putBoolean("haptics", s.hapticsEnabled)
            .putBoolean("eq_enabled", s.eqEnabled)
            .putString("eq_preset", s.eqPresetName)
            .putInt("bass_boost", s.bassBoostStrength)
            .apply()
    }

    fun loadFavoriteIds(): Set<Long> {
        val raw = prefs.getString("favorites_json", null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            buildSet { for (i in 0 until arr.length()) add(arr.getLong(i)) }
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun saveFavoriteIds(ids: Set<Long>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString("favorites_json", arr.toString()).apply()
    }

    fun loadPlaylists(): List<CustomPlaylist> {
        val raw = prefs.getString("playlists_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val idsArr = o.optJSONArray("trackIds") ?: JSONArray()
                    val ids = buildList { for (j in 0 until idsArr.length()) add(idsArr.getLong(j)) }
                    add(CustomPlaylist(o.getString("id"), o.getString("name"), ids))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePlaylists(list: List<CustomPlaylist>) {
        val arr = JSONArray()
        list.forEach { pl ->
            val ids = JSONArray()
            pl.trackIds.forEach { ids.put(it) }
            arr.put(JSONObject().apply {
                put("id", pl.id)
                put("name", pl.name)
                put("trackIds", ids)
            })
        }
        prefs.edit().putString("playlists_json", arr.toString()).apply()
    }
}
