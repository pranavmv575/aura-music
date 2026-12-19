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
import com.pranav.auramusic.data.AudioMetadataReader
import com.pranav.auramusic.data.AudioTechInfo
import com.pranav.auramusic.data.GroupType
import com.pranav.auramusic.data.HomeCollection
import com.pranav.auramusic.data.HomeDestination
import com.pranav.auramusic.data.LibraryCounts
import com.pranav.auramusic.data.LocalStore
import com.pranav.auramusic.data.MediaGroup
import com.pranav.auramusic.data.MediaStoreScanner
import com.pranav.auramusic.data.PlaybackOrigin
import com.pranav.auramusic.data.Playlist
import com.pranav.auramusic.data.Song
import com.pranav.auramusic.playback.MusicPlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalStore(application)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var lastRecordedSongId: Long? = null
    private var sleepTimerJob: Job? = null
    private var techInfoJob: Job? = null

    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    val allSongs: StateFlow<List<Song>> = _allSongs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _ratings = MutableStateFlow(store.getAllRatings())
    val ratings: StateFlow<Map<Long, Int>> = _ratings.asStateFlow()

    private val _playCounts = MutableStateFlow(store.getPlayCounts())
    val playCounts: StateFlow<Map<Long, Int>> = _playCounts.asStateFlow()

    private val _historyIds = MutableStateFlow(store.getHistory())
    private val _playlists = MutableStateFlow(store.getPlaylists())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _homeDestination = MutableStateFlow<HomeDestination>(HomeDestination.Root)
    val homeDestination: StateFlow<HomeDestination> = _homeDestination.asStateFlow()

    private val _openPlaylistId = MutableStateFlow<String?>(null)
    val openPlaylistId: StateFlow<String?> = _openPlaylistId.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _currentSongId = MutableStateFlow<Long?>(null)
    val currentSongId: StateFlow<Long?> = _currentSongId.asStateFlow()

    private val _queuePosition = MutableStateFlow(0)
    val queuePosition: StateFlow<Int> = _queuePosition.asStateFlow()

    private val _queueSize = MutableStateFlow(0)
    val queueSize: StateFlow<Int> = _queueSize.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    // Collected ONLY inside SeekBarSection so the whole app NEVER recomposes on progress ticks!
    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _currentTechInfo = MutableStateFlow<AudioTechInfo?>(null)
    val currentTechInfo: StateFlow<AudioTechInfo?> = _currentTechInfo.asStateFlow()

    private val _sleepTimerRemainingSec = MutableStateFlow(0)
    val sleepTimerRemainingSec: StateFlow<Int> = _sleepTimerRemainingSec.asStateFlow()

    private val _stopAfterCurrentTrack = MutableStateFlow(false)
    val stopAfterCurrentTrack: StateFlow<Boolean> = _stopAfterCurrentTrack.asStateFlow()

    private val _visualizerEnabled = MutableStateFlow(false)
    val visualizerEnabled: StateFlow<Boolean> = _visualizerEnabled.asStateFlow()

    private val _playbackOrigin = MutableStateFlow<PlaybackOrigin?>(null)
    private val _scrollToCurrentSignal = MutableStateFlow(0)
    val scrollToCurrentSignal: StateFlow<Int> = _scrollToCurrentSignal.asStateFlow()

    val currentSong: StateFlow<Song?> = combine(_allSongs, _currentSongId) { songs, id ->
        id?.let { target -> songs.firstOrNull { it.id == target } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val libraryCounts: StateFlow<LibraryCounts> = _allSongs.map { songs ->
        LibraryCounts(
            folders = songs.map { it.folderPath }.distinct().size,
            albums = songs.map { it.album }.distinct().size,
            artists = songs.map { it.artist }.distinct().size,
            genres = songs.map { it.genre }.distinct().size,
            years = songs.map { it.year }.distinct().size,
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryCounts())

    val recentlyAddedSongs: StateFlow<List<Song>> = _allSongs.map { songs ->
        songs.sortedByDescending { it.dateAddedSec }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ratedSongs: StateFlow<List<Song>> = combine(_allSongs, _ratings) { songs, ratingsMap ->
        songs.mapNotNull { song ->
            val r = ratingsMap[song.id] ?: 0
            if (r in 1..5) song to r else null
        }.sortedWith(compareByDescending<Pair<Song, Int>> { it.second }.thenBy { it.first.title.lowercase() })
            .map { it.first }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mostPlayedSongs: StateFlow<List<Song>> = combine(_allSongs, _playCounts) { songs, counts ->
        songs.mapNotNull { song ->
            val c = counts[song.id] ?: 0
            if (c > 0) song to c else null
        }.sortedWith(compareByDescending<Pair<Song, Int>> { it.second }.thenBy { it.first.title.lowercase() })
            .map { it.first }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historySongs: StateFlow<List<Song>> = combine(_allSongs, _historyIds) { songs, ids ->
        val map = songs.associateBy { it.id }
        ids.mapNotNull { map[it] }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedSongs: StateFlow<List<Song>> = combine(_allSongs, _historyIds) { songs, ids ->
        val map = songs.associateBy { it.id }
        ids.distinct().mapNotNull { map[it] }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSearchSongs: StateFlow<List<Song>> = combine(_allSongs, _searchQuery) { songs, q ->
        val query = q.trim().lowercase()
        if (query.isEmpty()) songs
        else songs.filter {
            it.title.lowercase().contains(query) ||
                it.artist.lowercase().contains(query) ||
                it.album.lowercase().contains(query) ||
                it.genre.lowercase().contains(query)
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (_stopAfterCurrentTrack.value && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                _stopAfterCurrentTrack.value = false
                mediaController?.pause()
            }
            val newId = mediaItem?.mediaId?.toLongOrNull()
            if (newId != null && newId != lastRecordedSongId) {
                recordPlay(newId)
            }
            syncFromController()
            refreshTechInfoForCurrentSong()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) { _isPlaying.value = isPlaying }
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { _shuffleEnabled.value = shuffleModeEnabled }
        override fun onRepeatModeChanged(repeatMode: Int) { _repeatMode.value = repeatMode }
        override fun onPlaybackStateChanged(playbackState: Int) { syncFromController() }
    }

    init {
        connectController()
        startProgressTicker()
        viewModelScope.launch {
            currentSong.collect { song ->
                if (song != null) refreshTechInfoForSong(song) else _currentTechInfo.value = null
            }
        }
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
        _queueSize.value = controller.mediaItemCount
        _queuePosition.value = if (controller.mediaItemCount > 0) controller.currentMediaItemIndex + 1 else 0
        _isPlaying.value = controller.isPlaying
        _durationMs.value = controller.duration.coerceAtLeast(0L)
        _positionMs.value = controller.currentPosition.coerceAtLeast(0L)
        _shuffleEnabled.value = controller.shuffleModeEnabled
        _repeatMode.value = controller.repeatMode
    }

    private fun refreshTechInfoForCurrentSong() {
        currentSong.value?.let { refreshTechInfoForSong(it) }
    }

    private fun refreshTechInfoForSong(song: Song) {
        techInfoJob?.cancel()
        techInfoJob = viewModelScope.launch {
            _currentTechInfo.value = AudioMetadataReader.readTechInfo(getApplication(), song)
        }
    }

    suspend fun loadLyrics(song: Song): String? = AudioMetadataReader.loadLyricsForSong(song)

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (true) {
                if (_isPlayerExpanded.value) {
                    mediaController?.let { c ->
                        if (c.isPlaying) {
                            _positionMs.value = c.currentPosition.coerceAtLeast(0L)
                            val dur = c.duration.coerceAtLeast(0L)
                            if (dur > 0L) _durationMs.value = dur
                        }
                    }
                }
                delay(400)
            }
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        _stopAfterCurrentTrack.value = false
        if (minutes <= 0) {
            _sleepTimerRemainingSec.value = 0
            return
        }
        _sleepTimerRemainingSec.value = minutes * 60
        sleepTimerJob = viewModelScope.launch {
            while (_sleepTimerRemainingSec.value > 0) {
                delay(1000)
                _sleepTimerRemainingSec.value = (_sleepTimerRemainingSec.value - 1).coerceAtLeast(0)
            }
            mediaController?.pause()
        }
    }

    fun setStopAfterCurrentTrack(enabled: Boolean) {
        sleepTimerJob?.cancel()
        _sleepTimerRemainingSec.value = 0
        _stopAfterCurrentTrack.value = enabled
    }

    fun toggleVisualizer() { _visualizerEnabled.value = !_visualizerEnabled.value }

    fun openAlbumForCurrentSong() {
        val song = currentSong.value ?: return
        _isPlayerExpanded.value = false
        _currentTab.value = AppTab.HOME
        _homeDestination.value = HomeDestination.GroupSongs(GroupType.ALBUMS, song.album, song.album)
    }

    private fun recordPlay(songId: Long) {
        lastRecordedSongId = songId
        val newCounts = _playCounts.value.toMutableMap()
        newCounts[songId] = (newCounts[songId] ?: 0) + 1
        _playCounts.value = newCounts
        store.savePlayCounts(newCounts)

        val newHistory = (listOf(songId) + _historyIds.value).take(200)
        _historyIds.value = newHistory
        store.saveHistory(newHistory)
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
        if (tab != AppTab.PLAYLISTS) _openPlaylistId.value = null
    }

    fun setHomeDestination(destination: HomeDestination) { _homeDestination.value = destination }

    fun navigateHomeBack(): Boolean = when (val current = _homeDestination.value) {
        HomeDestination.Root -> false
        is HomeDestination.CollectionSongs, is HomeDestination.GroupBrowser -> {
            _homeDestination.value = HomeDestination.Root
            true
        }
        is HomeDestination.GroupSongs -> {
            _homeDestination.value = HomeDestination.GroupBrowser(current.groupType)
            true
        }
    }

    fun openPlaylist(playlistId: String?) { _openPlaylistId.value = playlistId }
    fun updateSearchQuery(query: String) { _searchQuery.value = query }

    fun expandPlayer() {
        if (_currentSongId.value != null) {
            syncFromController()
            _isPlayerExpanded.value = true
        }
    }

    fun revealOriginListWithoutClosing() {
        val origin = _playbackOrigin.value ?: return
        when (origin) {
            PlaybackOrigin.AllSongs -> {
                if (_currentTab.value != AppTab.SONGS) _currentTab.value = AppTab.SONGS
                _openPlaylistId.value = null
            }
            is PlaybackOrigin.PlaylistOrigin -> {
                if (_currentTab.value != AppTab.PLAYLISTS) _currentTab.value = AppTab.PLAYLISTS
                if (_openPlaylistId.value != origin.playlistId) _openPlaylistId.value = origin.playlistId
            }
            is PlaybackOrigin.HomeCollectionOrigin -> {
                if (_currentTab.value != AppTab.HOME) _currentTab.value = AppTab.HOME
                val target = HomeDestination.CollectionSongs(origin.collection)
                if (_homeDestination.value != target) _homeDestination.value = target
            }
            is PlaybackOrigin.HomeGroupOrigin -> {
                if (_currentTab.value != AppTab.HOME) _currentTab.value = AppTab.HOME
                val target = HomeDestination.GroupSongs(origin.groupType, origin.groupKey, origin.title)
                if (_homeDestination.value != target) _homeDestination.value = target
            }
            is PlaybackOrigin.Search -> {
                if (_currentTab.value != AppTab.SEARCH) _currentTab.value = AppTab.SEARCH
                if (_searchQuery.value != origin.query) _searchQuery.value = origin.query
            }
        }
        _scrollToCurrentSignal.value += 1
    }

    fun minimizePlayerToOrigin() {
        _isPlayerExpanded.value = false
        revealOriginListWithoutClosing()
    }

    fun groupsFor(groupType: GroupType, songs: List<Song>): List<MediaGroup> = when (groupType) {
        GroupType.FOLDERS -> songs.groupBy { it.folderPath }.map { (path, list) ->
            MediaGroup(path, list.first().folderName, "${list.size} songs", list.first().albumArtUri, list.size)
        }.sortedBy { it.title.lowercase() }

        GroupType.ALBUMS -> songs.groupBy { it.album }.map { (album, list) ->
            MediaGroup(album, album, "${list.first().artist}  •  ${list.size} songs", list.first().albumArtUri, list.size)
        }.sortedBy { it.title.lowercase() }

        GroupType.ARTISTS -> songs.groupBy { it.artist }.map { (artist, list) ->
            MediaGroup(artist, artist, "${list.size} songs", list.first().albumArtUri, list.size)
        }.sortedBy { it.title.lowercase() }

        GroupType.GENRES -> songs.groupBy { it.genre }.map { (genre, list) ->
            MediaGroup(genre, genre, "${list.size} songs", list.first().albumArtUri, list.size)
        }.sortedBy { it.title.lowercase() }

        GroupType.YEARS -> songs.groupBy { it.year }.map { (year, list) ->
            MediaGroup(year.toString(), if (year > 0) year.toString() else "Unknown Year", "${list.size} songs", list.first().albumArtUri, list.size)
        }.sortedByDescending { it.key.toIntOrNull() ?: 0 }
    }

    fun songsInGroup(groupType: GroupType, groupKey: String, songs: List<Song>): List<Song> = when (groupType) {
        GroupType.FOLDERS -> songs.filter { it.folderPath == groupKey }
        GroupType.ALBUMS -> songs.filter { it.album == groupKey }
        GroupType.ARTISTS -> songs.filter { it.artist == groupKey }
        GroupType.GENRES -> songs.filter { it.genre == groupKey }
        GroupType.YEARS -> songs.filter { it.year.toString() == groupKey }
    }

    fun playFromList(songs: List<Song>, startIndex: Int, origin: PlaybackOrigin, shuffle: Boolean = false) {
        val controller = mediaController ?: return
        if (songs.isEmpty()) return
        val safeIndex = if (shuffle) (0..songs.lastIndex).random() else startIndex.coerceIn(0, songs.lastIndex)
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
        controller.setMediaItems(items, safeIndex, 0L)
        controller.prepare()
        controller.play()
        val playingId = songs[safeIndex].id
        _currentSongId.value = playingId
        _queueSize.value = songs.size
        _queuePosition.value = safeIndex + 1
        _isPlaying.value = true
        recordPlay(playingId)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun skipNext() { mediaController?.seekToNextMediaItem() }
    fun skipPrevious() { mediaController?.seekToPreviousMediaItem() }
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
        if (current == star) updated.remove(songId) else updated[songId] = star.coerceIn(1, 5)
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
            if (pl.id == playlistId && songId !in pl.songIds) pl.copy(songIds = pl.songIds + songId) else pl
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
        sleepTimerJob?.cancel()
        techInfoJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
