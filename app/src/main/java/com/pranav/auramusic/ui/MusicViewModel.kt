package com.pranav.auramusic.ui

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.pranav.auramusic.data.AppTab
import com.pranav.auramusic.data.LocalStore
import com.pranav.auramusic.data.MediaStoreScanner
import com.pranav.auramusic.data.PlaybackOrigin
import com.pranav.auramusic.data.Playlist
import com.pranav.auramusic.data.Song
import com.pranav.auramusic.playback.MusicPlaybackService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalStore(application)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    val allSongs: StateFlow<List<Song>> = _allSongs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _ratings = MutableStateFlow(store.getAllRatings())
    val ratings: StateFlow<Map<Long, Int>> = _ratings.asStateFlow()

    private val _playlists = MutableStateFlow(store.getPlaylists())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentTab = MutableStateFlow(AppTab.SONGS)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _openPlaylistId = MutableStateFlow<String?>(null)
    val openPlaylistId: StateFlow<String?> = _openPlaylistId.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _currentSongId = MutableStateFlow<Long?>(null)
    val currentSongId: StateFlow<Long?> = _currentSongId.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _playbackOrigin = MutableStateFlow<PlaybackOrigin?>(null)
    val playbackOrigin: StateFlow<PlaybackOrigin?> = _playbackOrigin.asStateFlow()

    // Incremented every time the player is minimized so the origin list scrolls cleanly to current song
    private val _scrollToCurrentSignal = MutableStateFlow(0)
    val scrollToCurrentSignal: StateFlow<Int> = _scrollToCurrentSignal.asStateFlow()

    val currentSong: StateFlow<Song?> = combine(_allSongs, _currentSongId) { songs, id ->
        id?.let { target -> songs.firstOrNull { it.id == target } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val ratedSongs: StateFlow<List<Pair<Song, Int>>> = combine(_allSongs, _ratings) { songs, ratingsMap ->
        songs.mapNotNull { song ->
            val r = ratingsMap[song.id] ?: 0
            if (r in 1..5) song to r else null
        }.sortedWith(compareByDescending<Pair<Song, Int>> { it.second }.thenBy { it.first.title.lowercase() })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSearchSongs: StateFlow<List<Song>> = combine(_allSongs, _searchQuery) { songs, q ->
        val query = q.trim().lowercase()
        if (query.isEmpty()) songs
        else songs.filter {
            it.title.lowercase().contains(query) ||
                it.artist.lowercase().contains(query) ||
                it.album.lowercase().contains(query)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _shuffleEnabled.value = shuffleModeEnabled
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeatMode.value = repeatMode
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }
    }

    init {
        connectController()
        startProgressTicker()
    }

    private fun connectController() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync().also { future ->
            future.addListener(
                {
                    mediaController = runCatching { future.get() }.getOrNull()
                    mediaController?.addListener(playerListener)
                    syncFromController()
                },
                ContextCompat.getMainExecutor(context)
            )
        }
    }

    private fun syncFromController() {
        val controller = mediaController ?: return
        _currentSongId.value = controller.currentMediaItem?.mediaId?.toLongOrNull()
        _isPlaying.value = controller.isPlaying
        _durationMs.value = controller.duration.coerceAtLeast(0L)
        _positionMs.value = controller.currentPosition.coerceAtLeast(0L)
        _shuffleEnabled.value = controller.shuffleModeEnabled
        _repeatMode.value = controller.repeatMode
    }

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (true) {
                mediaController?.let { c ->
                    if (c.isPlaying) {
                        _positionMs.value = c.currentPosition.coerceAtLeast(0L)
                        _durationMs.value = c.duration.coerceAtLeast(0L)
                    }
                }
                delay(500)
            }
        }
    }

    fun loadLibrary() {
        if (_isLoading.value) return
        viewModelScope.launch {
            _isLoading.value = true
            _allSongs.value = MediaStoreScanner.scanSongs(getApplication())
            _isLoading.value = false
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
        if (tab != AppTab.PLAYLISTS) {
            _openPlaylistId.value = null
        }
    }

    fun openPlaylist(playlistId: String?) {
        _openPlaylistId.value = playlistId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun expandPlayer() {
        if (_currentSongId.value != null) {
            _isPlayerExpanded.value = true
        }
    }

    /**
     * Poweramp-style minimize: collapses the player screen straight back to the exact song list
     * that started playback and signals that list to scroll so the current track is clearly visible
     * with the next track underneath it.
     */
    fun minimizePlayerToOrigin() {
        _isPlayerExpanded.value = false
        val origin = _playbackOrigin.value
        if (origin != null) {
            when (origin) {
                PlaybackOrigin.AllSongs -> {
                    _currentTab.value = AppTab.SONGS
                    _openPlaylistId.value = null
                }
                is PlaybackOrigin.PlaylistOrigin -> {
                    _currentTab.value = AppTab.PLAYLISTS
                    _openPlaylistId.value = origin.playlistId
                }
                PlaybackOrigin.Rated -> {
                    _currentTab.value = AppTab.RATED
                    _openPlaylistId.value = null
                }
                is PlaybackOrigin.Search -> {
                    _currentTab.value = AppTab.SEARCH
                    _searchQuery.value = origin.query
                    _openPlaylistId.value = null
                }
            }
        }
        _scrollToCurrentSignal.value += 1
    }

    fun playFromList(songs: List<Song>, startIndex: Int, origin: PlaybackOrigin, shuffle: Boolean = false) {
        val controller = mediaController ?: return
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        _playbackOrigin.value = origin

        val items = songs.map { song ->
            val metadata = MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setAlbumTitle(song.album)
                .setArtworkUri(song.albumArtUri)
                .setExtras(Bundle())
                .build()
            MediaItem.Builder()
                .setMediaId(song.id.toString())
                .setUri(song.contentUri)
                .setMediaMetadata(metadata)
                .build()
        }

        controller.shuffleModeEnabled = shuffle
        controller.setMediaItems(items, if (shuffle) (0..songs.lastIndex).random() else safeIndex, 0L)
        controller.prepare()
        controller.play()
        _currentSongId.value = songs[if (shuffle) controller.currentMediaItemIndex.coerceIn(0, songs.lastIndex) else safeIndex].id
        _isPlaying.value = true
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun skipNext() {
        mediaController?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        mediaController?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
        _positionMs.value = positionMs
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleRating(songId: Long, star: Int) {
        val current = _ratings.value[songId] ?: 0
        val updated = _ratings.value.toMutableMap()
        if (current == star) {
            updated.remove(songId)
        } else {
            updated[songId] = star.coerceIn(1, 5)
        }
        _ratings.value = updated
        store.saveRatings(updated)
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val newList = _playlists.value + Playlist(id = UUID.randomUUID().toString(), name = clean, songIds = emptyList())
        _playlists.value = newList
        store.savePlaylists(newList)
    }

    fun deletePlaylist(playlistId: String) {
        val newList = _playlists.value.filterNot { it.id == playlistId }
        _playlists.value = newList
        if (_openPlaylistId.value == playlistId) _openPlaylistId.value = null
        store.savePlaylists(newList)
    }

    fun addSongToPlaylist(playlistId: String, songId: Long) {
        val newList = _playlists.value.map { pl ->
            if (pl.id == playlistId && songId !in pl.songIds) {
                pl.copy(songIds = pl.songIds + songId)
            } else pl
        }
        _playlists.value = newList
        store.savePlaylists(newList)
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long) {
        val newList = _playlists.value.map { pl ->
            if (pl.id == playlistId) pl.copy(songIds = pl.songIds.filterNot { it == songId }) else pl
        }
        _playlists.value = newList
        store.savePlaylists(newList)
    }

    override fun onCleared() {
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
