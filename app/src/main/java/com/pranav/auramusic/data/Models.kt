package com.pranav.auramusic.data

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val year: Int,
    val folderName: String,
    val folderPath: String,
    val filePath: String,
    val dateAddedSec: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
)

@Immutable
data class AudioTechInfo(
    val codec: String,
    val bitDepth: String?,
    val bitrateKbps: Int?,
    val sampleRateKhz: String?,
) {
    fun toDisplayString(): String = buildList {
        add(codec.uppercase())
        bitDepth?.let { add(it) }
        bitrateKbps?.takeIf { it > 0 }?.let { add("$it kbps") }
        sampleRateKhz?.let { add("$it kHz") }
    }.joinToString("  •  ")
}

@Immutable
data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
)

@Immutable
data class MediaGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val artUri: Uri?,
    val songCount: Int,
)

@Immutable
data class LibraryCounts(
    val folders: Int = 0,
    val albums: Int = 0,
    val artists: Int = 0,
    val genres: Int = 0,
    val years: Int = 0,
)

enum class AppTab(val label: String) {
    HOME("Home"),
    SONGS("Songs"),
    PLAYLISTS("Playlists"),
    SEARCH("Search"),
}

enum class GroupType(val title: String) {
    FOLDERS("Folders"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    YEARS("Years"),
}

enum class HomeCollection(val title: String) {
    RECENTLY_ADDED("Recently Added"),
    RATINGS("Ratings"),
    MOST_PLAYED("Most Played"),
    HISTORY("History"),
    RECENTLY_PLAYED("Recently Played"),
}

sealed interface HomeDestination {
    data object Root : HomeDestination
    data class CollectionSongs(val collection: HomeCollection) : HomeDestination
    data class GroupBrowser(val groupType: GroupType) : HomeDestination
    data class GroupSongs(val groupType: GroupType, val groupKey: String, val title: String) : HomeDestination
}

sealed interface PlaybackOrigin {
    data object AllSongs : PlaybackOrigin
    data class PlaylistOrigin(val playlistId: String) : PlaybackOrigin
    data class HomeCollectionOrigin(val collection: HomeCollection) : PlaybackOrigin
    data class HomeGroupOrigin(val groupType: GroupType, val groupKey: String, val title: String) : PlaybackOrigin
    data class Search(val query: String) : PlaybackOrigin
}
