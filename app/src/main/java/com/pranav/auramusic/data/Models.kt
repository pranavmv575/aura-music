package com.pranav.auramusic.data

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val year: Int,
    val folderName: String,
    val folderPath: String,
    val dateAddedSec: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
)

data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
)

data class MediaGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val artUri: Uri?,
    val songCount: Int,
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
