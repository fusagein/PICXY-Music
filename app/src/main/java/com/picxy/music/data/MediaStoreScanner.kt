package com.picxy.music.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import com.picxy.music.util.MusicUtils
import java.io.File

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val folderName: String,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val dateAdded: Long
)

object ArtworkCache {
    private val cache = LruCache<Long, Bitmap>(64)

    fun load(context: Context, track: AudioTrack): Bitmap? {
        cache.get(track.albumId)?.let { return it }
        val bmp = try {
            context.contentResolver.openInputStream(track.albumArtUri)?.use { input ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
                BitmapFactory.decodeStream(input, null, opts)
            }
        } catch (_: Exception) {
            null
        } ?: try {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, track.contentUri)
                val bytes = mmr.embeddedPicture
                if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
            } finally {
                runCatching { mmr.release() }
            }
        } catch (_: Exception) {
            null
        }
        if (bmp != null) {
            cache.put(track.albumId, bmp)
        }
        return bmp
    }
}

object MediaStoreScanner {

    fun scanTracks(context: Context, minDurationSec: Int = 15): List<AudioTrack> {
        val list = ArrayList<AudioTrack>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            pathCol,
            MediaStore.Audio.Media.DATE_ADDED
        )

        val minMs = minDurationSec * 1000L
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(minMs.toString())
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        try {
            context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val pathIdx = cursor.getColumnIndexOrThrow(pathCol)
                val addedIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                val artBase = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    val title = cursor.getString(titleIdx)?.ifBlank { "Untitled" } ?: "Untitled"
                    val artist = cursor.getString(artistIdx)?.takeIf { it != "<unknown>" && it.isNotBlank() } ?: "Unknown Artist"
                    val album = cursor.getString(albumIdx)?.takeIf { it != "<unknown>" && it.isNotBlank() } ?: "Unknown Album"
                    val albumId = cursor.getLong(albumIdIdx)
                    val duration = cursor.getLong(durIdx)
                    val rawPath = cursor.getString(pathIdx)
                    val folder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MusicUtils.extractFolderName(rawPath)
                    } else {
                        rawPath?.let { File(it).parentFile?.name } ?: "Music"
                    }
                    val dateAdded = cursor.getLong(addedIdx)

                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val artUri = ContentUris.withAppendedId(artBase, albumId)

                    list.add(
                        AudioTrack(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = duration,
                            folderName = folder,
                            contentUri = uri,
                            albumArtUri = artUri,
                            dateAdded = dateAdded
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
        return list
    }
}
