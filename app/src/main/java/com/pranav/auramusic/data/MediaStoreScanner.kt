package com.pranav.auramusic.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MediaStoreScanner {
    @Suppress("DEPRECATION")
    suspend fun scanSongs(context: Context): List<Song> = withContext(Dispatchers.IO) {
        val genreBySongId = loadGenreMap(context)
        val songs = mutableListOf<Song>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.IS_MUSIC,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 1000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")

        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Title"
                val rawArtist = cursor.getString(artistCol)
                val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                val rawAlbum = cursor.getString(albumCol)
                val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Unknown Album" else rawAlbum
                val albumId = cursor.getLong(albumIdCol)
                val duration = cursor.getLong(durationCol)
                val dateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0L
                val year = if (yearCol >= 0) cursor.getInt(yearCol).coerceAtLeast(0) else 0
                val filePath = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                val parentDir = filePath.takeIf { it.isNotBlank() }?.let { File(it).parentFile }
                val folderPath = parentDir?.absolutePath ?: "Unknown"
                val folderName = parentDir?.name?.takeIf { it.isNotBlank() } ?: "Music"
                val genre = genreBySongId[id] ?: "Unknown Genre"

                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        genre = genre,
                        year = year,
                        folderName = folderName,
                        folderPath = folderPath,
                        filePath = filePath,
                        dateAddedSec = dateAdded,
                        durationMs = duration,
                        contentUri = ContentUris.withAppendedId(collection, id),
                        albumArtUri = ContentUris.withAppendedId(albumArtBase, albumId),
                    )
                )
            }
        }
        songs
    }

    private fun loadGenreMap(context: Context): Map<Long, String> {
        val result = mutableMapOf<Long, String>()
        runCatching {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            val genreProj = arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME)
            context.contentResolver.query(genresUri, genreProj, null, null, null)?.use { gc ->
                val idCol = gc.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                val nameCol = gc.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
                while (gc.moveToNext()) {
                    val genreId = gc.getLong(idCol)
                    val genreName = gc.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                    runCatching {
                        context.contentResolver.query(
                            membersUri,
                            arrayOf(MediaStore.Audio.Genres.Members._ID),
                            null,
                            null,
                            null
                        )?.use { mc ->
                            val songIdCol = mc.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members._ID)
                            while (mc.moveToNext()) {
                                result[mc.getLong(songIdCol)] = genreName
                            }
                        }
                    }
                }
            }
        }
        return result
    }
}
