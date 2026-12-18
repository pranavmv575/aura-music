package com.pranav.auramusic.data

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
)

data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
)

enum class AppTab(val label: String) {
    SONGS("Songs"),
    PLAYLISTS("Playlists"),
    RATED("Rated"),
    SEARCH("Search"),
}

sealed interface PlaybackOrigin {
    data object AllSongs : PlaybackOrigin
    data class PlaylistOrigin(val playlistId: String) : PlaybackOrigin
    data object Rated : PlaybackOrigin
    data class Search(val query: String) : PlaybackOrigin
}
