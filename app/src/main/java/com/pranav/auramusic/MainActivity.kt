package com.pranav.auramusic

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import coil.Coil
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.ImageRequest
import com.pranav.auramusic.data.AppTab
import com.pranav.auramusic.data.AudioTechInfo
import com.pranav.auramusic.data.GroupType
import com.pranav.auramusic.data.HomeCollection
import com.pranav.auramusic.data.HomeDestination
import com.pranav.auramusic.data.LibraryCounts
import com.pranav.auramusic.data.MediaGroup
import com.pranav.auramusic.data.PlaybackOrigin
import com.pranav.auramusic.data.Playlist
import com.pranav.auramusic.data.Song
import com.pranav.auramusic.ui.AuraMusicTheme
import com.pranav.auramusic.ui.MusicViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar
import java.util.Locale
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Coil.setImageLoader {
            ImageLoader.Builder(applicationContext)
                .allowRgb565(true)
                .crossfade(false)
                .memoryCache {
                    MemoryCache.Builder(applicationContext)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(applicationContext.cacheDir.resolve("album_art_cache"))
                        .maxSizeBytes(64L * 1024L * 1024L)
                        .build()
                }
                .build()
        }
        enableEdgeToEdge()
        setContent {
            AuraMusicTheme {
                AuraMusicApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuraMusicApp(vm: MusicViewModel = viewModel()) {
    val context = LocalContext.current
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) vm.loadLibrary()
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) vm.loadLibrary()
    }

    val allSongs by vm.allSongs.collectAsState()
    val libraryCounts by vm.libraryCounts.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val ratings by vm.ratings.collectAsState()
    val playCounts by vm.playCounts.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val recentlyAddedSongs by vm.recentlyAddedSongs.collectAsState()
    val ratedSongs by vm.ratedSongs.collectAsState()
    val mostPlayedSongs by vm.mostPlayedSongs.collectAsState()
    val historySongs by vm.historySongs.collectAsState()
    val recentlyPlayedSongs by vm.recentlyPlayedSongs.collectAsState()
    val searchQuery by vm.searchQuery.collectAsState()
    val filteredSearchSongs by vm.filteredSearchSongs.collectAsState()
    val currentTab by vm.currentTab.collectAsState()
    val homeDestination by vm.homeDestination.collectAsState()
    val openPlaylistId by vm.openPlaylistId.collectAsState()
    val isPlayerExpanded by vm.isPlayerExpanded.collectAsState()
    val currentSong by vm.currentSong.collectAsState()
    val scope = rememberCoroutineScope()
    val playerProgress = remember { Animatable(0f) }
    var originRevealedForDrag by remember { mutableStateOf(false) }

    LaunchedEffect(isPlayerExpanded, currentSong != null) {
        val target = if (isPlayerExpanded && currentSong != null) 1f else 0f
        if (playerProgress.targetValue != target) {
            playerProgress.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        if (target == 1f) originRevealedForDrag = false
    }
    val currentSongId by vm.currentSongId.collectAsState()
    val queuePosition by vm.queuePosition.collectAsState()
    val queueSize by vm.queueSize.collectAsState()
    val isPlaying by vm.isPlaying.collectAsState()
    val shuffleEnabled by vm.shuffleEnabled.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()
    val currentTechInfo by vm.currentTechInfo.collectAsState()
    val sleepTimerRemainingSec by vm.sleepTimerRemainingSec.collectAsState()
    val stopAfterCurrentTrack by vm.stopAfterCurrentTrack.collectAsState()
    val visualizerEnabled by vm.visualizerEnabled.collectAsState()
    val scrollSignal by vm.scrollToCurrentSignal.collectAsState()

    var songForPlaylistDialog by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = isPlayerExpanded) { vm.minimizePlayerToOrigin() }
    BackHandler(enabled = !isPlayerExpanded && currentTab == AppTab.HOME && homeDestination != HomeDestination.Root) {
        vm.navigateHomeBack()
    }
    BackHandler(enabled = !isPlayerExpanded && currentTab == AppTab.PLAYLISTS && openPlaylistId != null) {
        vm.openPlaylist(null)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        if (!hasPermission) {
            PermissionScreen(onGrant = { permissionLauncher.launch(audioPermission) })
        } else {
            Scaffold(
                topBar = {
                    val activePlaylist = playlists.firstOrNull { it.id == openPlaylistId }
                    when {
                        currentTab == AppTab.HOME && homeDestination != HomeDestination.Root -> {
                            val title = when (val d = homeDestination) {
                                is HomeDestination.CollectionSongs -> d.collection.title
                                is HomeDestination.GroupBrowser -> d.groupType.title
                                is HomeDestination.GroupSongs -> d.title
                                HomeDestination.Root -> "Aura Music"
                            }
                            TopAppBar(
                                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) },
                                navigationIcon = {
                                    IconButton(onClick = { vm.navigateHomeBack() }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                    }
                                }
                            )
                        }
                        currentTab == AppTab.PLAYLISTS && activePlaylist != null -> {
                            TopAppBar(
                                title = { Text(activePlaylist.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) },
                                navigationIcon = {
                                    IconButton(onClick = { vm.openPlaylist(null) }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                    }
                                },
                                actions = {
                                    IconButton(onClick = { vm.deletePlaylist(activePlaylist.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist")
                                    }
                                }
                            )
                        }
                        currentTab == AppTab.HOME -> Unit
                        else -> {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = when (currentTab) {
                                            AppTab.SONGS -> "All Songs"
                                            AppTab.PLAYLISTS -> "Playlists"
                                            AppTab.SEARCH -> "Search"
                                            AppTab.HOME -> "Aura Music"
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (currentTab == AppTab.PLAYLISTS && openPlaylistId == null) {
                        FloatingActionButton(onClick = { showCreatePlaylistDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "New playlist")
                        }
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer)) {
                        currentSong?.let { song ->
                            MiniPlayerBar(
                                song = song,
                                isPlaying = isPlaying,
                                onExpand = {
                                    vm.expandPlayer()
                                },
                                onDragUpDelta = { dragAmountPx ->
                                    if (currentSong != null) {
                                        val delta = (-dragAmountPx / containerHeightPx)
                                        val next = (playerProgress.value + delta).coerceIn(0f, 1f)
                                        scope.launch { playerProgress.snapTo(next) }
                                    }
                                },
                                onDragUpEnd = { velocityY ->
                                    val shouldExpand = playerProgress.value > 0.18f || velocityY < -900f
                                    if (shouldExpand) {
                                        vm.expandPlayer()
                                    } else {
                                        scope.launch {
                                            playerProgress.animateTo(
                                                0f,
                                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                    }
                                },
                                onPlayPause = { vm.togglePlayPause() },
                                onNext = { vm.skipNext() }
                            )
                        }
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = {
                                        if (tab == AppTab.HOME && currentTab == AppTab.HOME) {
                                            vm.setHomeDestination(HomeDestination.Root)
                                        }
                                        vm.selectTab(tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = when (tab) {
                                                AppTab.HOME -> Icons.Rounded.Home
                                                AppTab.SONGS -> Icons.Rounded.MusicNote
                                                AppTab.PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
                                                AppTab.SEARCH -> Icons.Rounded.Search
                                            },
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }
            ) { paddingValues ->
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                    when (currentTab) {
                        AppTab.HOME -> {
                            when (val dest = homeDestination) {
                                HomeDestination.Root -> {
                                    HomeDashboardScreen(
                                        allSongsCount = allSongs.size,
                                        recentlyAddedCount = recentlyAddedSongs.size,
                                        ratedCount = ratedSongs.size,
                                        mostPlayedCount = mostPlayedSongs.size,
                                        historyCount = historySongs.size,
                                        recentlyPlayed = recentlyPlayedSongs,
                                        playlistsCount = playlists.size,
                                        counts = libraryCounts,
                                        onShuffleAll = {
                                            if (allSongs.isNotEmpty()) {
                                                vm.playFromList(allSongs, 0, PlaybackOrigin.AllSongs, shuffle = true)
                                            }
                                        },
                                        onPlayRecentSong = { idx ->
                                            vm.playFromList(recentlyPlayedSongs, idx, PlaybackOrigin.HomeCollectionOrigin(HomeCollection.RECENTLY_PLAYED))
                                        },
                                        onOpenCollection = { vm.setHomeDestination(HomeDestination.CollectionSongs(it)) },
                                        onOpenGroup = { vm.setHomeDestination(HomeDestination.GroupBrowser(it)) },
                                        onOpenPlaylists = {
                                            vm.openPlaylist(null)
                                            vm.selectTab(AppTab.PLAYLISTS)
                                        }
                                    )
                                }
                                is HomeDestination.CollectionSongs -> {
                                    val list = when (dest.collection) {
                                        HomeCollection.RECENTLY_ADDED -> recentlyAddedSongs
                                        HomeCollection.RATINGS -> ratedSongs
                                        HomeCollection.MOST_PLAYED -> mostPlayedSongs
                                        HomeCollection.HISTORY -> historySongs
                                        HomeCollection.RECENTLY_PLAYED -> recentlyPlayedSongs
                                    }
                                    val origin = PlaybackOrigin.HomeCollectionOrigin(dest.collection)
                                    val emptyMsg = when (dest.collection) {
                                        HomeCollection.RATINGS -> "No rated songs yet. Tap stars on the player screen to rate tracks."
                                        HomeCollection.MOST_PLAYED -> "Play some songs to build your Most Played list."
                                        HomeCollection.HISTORY -> "Your listening history will appear here."
                                        HomeCollection.RECENTLY_PLAYED -> "Recently played songs will appear here."
                                        HomeCollection.RECENTLY_ADDED -> "No offline songs found."
                                    }
                                    SongListScreen(
                                        songs = list,
                                        currentSongId = currentSongId,
                                        scrollSignal = scrollSignal,
                                        showQuickActions = list.isNotEmpty(),
                                        ratings = if (dest.collection == HomeCollection.RATINGS) ratings else emptyMap(),
                                        playCounts = if (dest.collection == HomeCollection.MOST_PLAYED) playCounts else emptyMap(),
                                        emptyText = emptyMsg,
                                        onSongClick = { idx -> vm.playFromList(list, idx, origin) },
                                        onPlayAll = { vm.playFromList(list, 0, origin, shuffle = false) },
                                        onShuffleAll = { vm.playFromList(list, 0, origin, shuffle = true) },
                                        onAddToPlaylist = { songForPlaylistDialog = it }
                                    )
                                }
                                is HomeDestination.GroupBrowser -> {
                                    val groups = remember(dest.groupType, allSongs) { vm.groupsFor(dest.groupType, allSongs) }
                                    GroupBrowserScreen(
                                        groups = groups,
                                        groupType = dest.groupType,
                                        onGroupClick = { group ->
                                            vm.setHomeDestination(HomeDestination.GroupSongs(dest.groupType, group.key, group.title))
                                        }
                                    )
                                }
                                is HomeDestination.GroupSongs -> {
                                    val list = remember(dest.groupType, dest.groupKey, allSongs) {
                                        vm.songsInGroup(dest.groupType, dest.groupKey, allSongs)
                                    }
                                    val origin = PlaybackOrigin.HomeGroupOrigin(dest.groupType, dest.groupKey, dest.title)
                                    SongListScreen(
                                        songs = list,
                                        currentSongId = currentSongId,
                                        scrollSignal = scrollSignal,
                                        showQuickActions = list.isNotEmpty(),
                                        ratings = emptyMap(),
                                        playCounts = emptyMap(),
                                        emptyText = "No songs found here.",
                                        onSongClick = { idx -> vm.playFromList(list, idx, origin) },
                                        onPlayAll = { vm.playFromList(list, 0, origin, shuffle = false) },
                                        onShuffleAll = { vm.playFromList(list, 0, origin, shuffle = true) },
                                        onAddToPlaylist = { songForPlaylistDialog = it }
                                    )
                                }
                            }
                        }

                        AppTab.SONGS -> {
                            if (isLoading && allSongs.isEmpty()) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            } else {
                                SongListScreen(
                                    songs = allSongs,
                                    currentSongId = currentSongId,
                                    scrollSignal = scrollSignal,
                                    showQuickActions = true,
                                    ratings = emptyMap(),
                                    playCounts = emptyMap(),
                                    emptyText = "No offline songs found on this device.",
                                    onSongClick = { idx -> vm.playFromList(allSongs, idx, PlaybackOrigin.AllSongs) },
                                    onPlayAll = { vm.playFromList(allSongs, 0, PlaybackOrigin.AllSongs, shuffle = false) },
                                    onShuffleAll = { vm.playFromList(allSongs, 0, PlaybackOrigin.AllSongs, shuffle = true) },
                                    onAddToPlaylist = { songForPlaylistDialog = it }
                                )
                            }
                        }

                        AppTab.PLAYLISTS -> {
                            val activePlaylist = playlists.firstOrNull { it.id == openPlaylistId }
                            if (activePlaylist == null) {
                                PlaylistsHomeScreen(
                                    playlists = playlists,
                                    onOpenPlaylist = { vm.openPlaylist(it.id) },
                                    onDeletePlaylist = { vm.deletePlaylist(it.id) }
                                )
                            } else {
                                val songMap = remember(allSongs) { allSongs.associateBy { it.id } }
                                val playlistSongs = remember(activePlaylist, songMap) {
                                    activePlaylist.songIds.mapNotNull { songMap[it] }
                                }
                                SongListScreen(
                                    songs = playlistSongs,
                                    currentSongId = currentSongId,
                                    scrollSignal = scrollSignal,
                                    showQuickActions = playlistSongs.isNotEmpty(),
                                    ratings = emptyMap(),
                                    playCounts = emptyMap(),
                                    emptyText = "This playlist is empty. Tap the + icon on any song to add it here.",
                                    onSongClick = { idx -> vm.playFromList(playlistSongs, idx, PlaybackOrigin.PlaylistOrigin(activePlaylist.id)) },
                                    onPlayAll = { vm.playFromList(playlistSongs, 0, PlaybackOrigin.PlaylistOrigin(activePlaylist.id), shuffle = false) },
                                    onShuffleAll = { vm.playFromList(playlistSongs, 0, PlaybackOrigin.PlaylistOrigin(activePlaylist.id), shuffle = true) },
                                    onAddToPlaylist = { vm.removeSongFromPlaylist(activePlaylist.id, it.id) },
                                    trailingIconIsRemove = true
                                )
                            }
                        }

                        AppTab.SEARCH -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { vm.updateSearchQuery(it) },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    placeholder = { Text("Search title, artist, album, or genre") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { vm.updateSearchQuery("") }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(28.dp)
                                )
                                SongListScreen(
                                    songs = filteredSearchSongs,
                                    currentSongId = currentSongId,
                                    scrollSignal = scrollSignal,
                                    showQuickActions = false,
                                    ratings = emptyMap(),
                                    playCounts = emptyMap(),
                                    emptyText = "No matching songs.",
                                    onSongClick = { idx -> vm.playFromList(filteredSearchSongs, idx, PlaybackOrigin.Search(searchQuery)) },
                                    onPlayAll = {},
                                    onShuffleAll = {},
                                    onAddToPlaylist = { songForPlaylistDialog = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (currentSong != null && (isPlayerExpanded || playerProgress.value > 0.001f)) {
            currentSong?.let { song ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = containerHeightPx * (1f - playerProgress.value)
                        }
                        .pointerInput(containerHeightPx) {
                            var velocityTracker = 0f
                            detectVerticalDragGestures(
                                onDragStart = {
                                    velocityTracker = 0f
                                    if (!originRevealedForDrag) {
                                        originRevealedForDrag = true
                                        vm.revealOriginListWithoutClosing()
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (dragAmount != 0f) {
                                        velocityTracker = dragAmount
                                        val delta = -dragAmount / containerHeightPx
                                        val next = (playerProgress.value + delta).coerceIn(0f, 1f)
                                        if (next < 1f || dragAmount > 0f) {
                                            change.consume()
                                            scope.launch { playerProgress.snapTo(next) }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val shouldCollapse = playerProgress.value < 0.78f || velocityTracker > 14f
                                    if (shouldCollapse) {
                                        originRevealedForDrag = false
                                        vm.minimizePlayerToOrigin()
                                        scope.launch {
                                            playerProgress.animateTo(
                                                0f,
                                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                    } else {
                                        scope.launch {
                                            playerProgress.animateTo(
                                                1f,
                                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        playerProgress.animateTo(
                                            if (isPlayerExpanded) 1f else 0f,
                                            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                }
                            )
                        }
                ) {
                    PlayerScreen(
                        song = song,
                        rating = ratings[song.id] ?: 0,
                        queuePosition = queuePosition,
                        queueSize = queueSize,
                        techInfo = currentTechInfo,
                        isPlaying = isPlaying,
                        positionFlow = vm.positionMs,
                        durationFlow = vm.durationMs,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        stopAfterCurrentTrack = stopAfterCurrentTrack,
                        visualizerEnabled = visualizerEnabled,
                        onMinimize = {
                            originRevealedForDrag = false
                            vm.minimizePlayerToOrigin()
                        },
                        onRate = { vm.toggleRating(song.id, it) },
                        onPlayPause = { vm.togglePlayPause() },
                        onPrevious = { vm.skipPrevious() },
                        onNext = { vm.skipNext() },
                        onSeek = { vm.seekTo(it) },
                        onToggleShuffle = { vm.toggleShuffle() },
                        onCycleRepeat = { vm.cycleRepeatMode() },
                        onAddToPlaylist = { songForPlaylistDialog = song },
                        onOpenSleepTimer = { showSleepTimerSheet = true },
                        onOpenLyrics = { showLyricsSheet = true },
                        onOpenAlbum = { vm.openAlbumForCurrentSong() },
                        onToggleVisualizer = { vm.toggleVisualizer() }
                    )
                }
            }
        }
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            remainingSec = sleepTimerRemainingSec,
            stopAfterCurrent = stopAfterCurrentTrack,
            onDismiss = { showSleepTimerSheet = false },
            onSelectMinutes = { mins ->
                vm.setSleepTimerMinutes(mins)
                showSleepTimerSheet = false
            },
            onStopAfterCurrent = {
                vm.setStopAfterCurrentTrack(true)
                showSleepTimerSheet = false
            }
        )
    }

    if (showLyricsSheet && currentSong != null) {
        LyricsSheet(
            song = currentSong!!,
            loadLyrics = { vm.loadLyrics(it) },
            onDismiss = { showLyricsSheet = false }
        )
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = { name ->
                vm.createPlaylist(name)
                showCreatePlaylistDialog = false
            }
        )
    }

    songForPlaylistDialog?.let { song ->
        AddToPlaylistDialog(
            song = song,
            playlists = playlists,
            onDismiss = { songForPlaylistDialog = null },
            onSelectPlaylist = { playlistId ->
                vm.addSongToPlaylist(playlistId, song.id)
                songForPlaylistDialog = null
            },
            onCreateNew = {
                songForPlaylistDialog = null
                showCreatePlaylistDialog = true
            }
        )
    }
}

@Composable
private fun PermissionScreen(onGrant: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text("Aura Music", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Allow audio access to scan and play your offline music library.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onGrant) { Text("Allow Music Access") }
    }
}

@Composable
private fun HomeDashboardScreen(
    allSongsCount: Int,
    recentlyAddedCount: Int,
    ratedCount: Int,
    mostPlayedCount: Int,
    historyCount: Int,
    recentlyPlayed: List<Song>,
    playlistsCount: Int,
    counts: LibraryCounts,
    onShuffleAll: () -> Unit,
    onPlayRecentSong: (Int) -> Unit,
    onOpenCollection: (HomeCollection) -> Unit,
    onOpenGroup: (GroupType) -> Unit,
    onOpenPlaylists: () -> Unit,
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night vibes"
        }
    }
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 24.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = cs.onBackground)
                Text("$allSongsCount offline songs ready", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
            FilledTonalButton(onClick = onShuffleAll, shape = RoundedCornerShape(24.dp)) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Shuffle")
            }
        }

        Spacer(Modifier.height(18.dp))

        Card(
            onClick = { onOpenCollection(HomeCollection.RECENTLY_ADDED) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cs.primaryContainer)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(cs.primaryContainer, cs.tertiaryContainer.copy(alpha = 0.85f))))
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Surface(modifier = Modifier.size(52.dp), shape = CircleShape, color = cs.primary.copy(alpha = 0.16f)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.LibraryAdd, contentDescription = null, tint = cs.primary, modifier = Modifier.size(26.dp))
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Recently Added", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer)
                        Text("$recentlyAddedCount tracks • Newest first", style = MaterialTheme.typography.bodySmall, color = cs.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onPrimaryContainer.copy(alpha = 0.7f))
                }
            }
        }

        if (recentlyPlayed.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("Jump back in", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(recentlyPlayed.take(10), key = { _, s -> s.id }, contentType = { _, _ -> "recent" }) { idx, song ->
                    Column(modifier = Modifier.width(104.dp).clickable { onPlayRecentSong(idx) }) {
                        AlbumArtThumbnail(uri = song.albumArtUri, sizePx = 256, modifier = Modifier.size(104.dp).clip(RoundedCornerShape(16.dp)))
                        Spacer(Modifier.height(6.dp))
                        Text(song.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = cs.onBackground)
                        Text(song.artist, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = cs.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Your Library", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))

        val rows = listOf(
            HomeTileData("Ratings", "$ratedCount rated", Icons.Rounded.Star, cs.tertiaryContainer, cs.onTertiaryContainer, cs.tertiary) { onOpenCollection(HomeCollection.RATINGS) } to
                HomeTileData("Most Played", "$mostPlayedCount tracks", Icons.Rounded.TrendingUp, cs.secondaryContainer, cs.onSecondaryContainer, cs.secondary) { onOpenCollection(HomeCollection.MOST_PLAYED) },
            HomeTileData("History", "$historyCount played", Icons.Rounded.History, cs.surfaceContainerHigh, cs.onSurface, cs.primary) { onOpenCollection(HomeCollection.HISTORY) } to
                HomeTileData("Recently Played", "${recentlyPlayed.size} songs", Icons.Rounded.Schedule, cs.primaryContainer.copy(alpha = 0.78f), cs.onPrimaryContainer, cs.primary) { onOpenCollection(HomeCollection.RECENTLY_PLAYED) },
            HomeTileData("Playlists", "$playlistsCount lists", Icons.AutoMirrored.Rounded.QueueMusic, cs.secondaryContainer.copy(alpha = 0.85f), cs.onSecondaryContainer, cs.secondary) { onOpenPlaylists() } to
                HomeTileData("Folders", "${counts.folders} folders", Icons.Rounded.Folder, cs.tertiaryContainer.copy(alpha = 0.8f), cs.onTertiaryContainer, cs.tertiary) { onOpenGroup(GroupType.FOLDERS) },
            HomeTileData("Albums", "${counts.albums} albums", Icons.Rounded.Album, cs.primaryContainer.copy(alpha = 0.65f), cs.onPrimaryContainer, cs.primary) { onOpenGroup(GroupType.ALBUMS) } to
                HomeTileData("Artists", "${counts.artists} artists", Icons.Rounded.Person, cs.surfaceContainerHigh, cs.onSurface, cs.secondary) { onOpenGroup(GroupType.ARTISTS) },
            HomeTileData("Genres", "${counts.genres} genres", Icons.Rounded.Category, cs.tertiaryContainer.copy(alpha = 0.7f), cs.onTertiaryContainer, cs.tertiary) { onOpenGroup(GroupType.GENRES) } to
                HomeTileData("Years", "${counts.years} years", Icons.Rounded.CalendarMonth, cs.secondaryContainer.copy(alpha = 0.75f), cs.onSecondaryContainer, cs.secondary) { onOpenGroup(GroupType.YEARS) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { (left, right) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeTileCard(left, Modifier.weight(1f))
                    HomeTileCard(right, Modifier.weight(1f))
                }
            }
        }
    }
}

private data class HomeTileData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val iconTint: Color,
    val onClick: () -> Unit,
)

@Composable
private fun HomeTileCard(data: HomeTileData, modifier: Modifier = Modifier) {
    Card(
        onClick = data.onClick,
        modifier = modifier.height(98.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = data.containerColor)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Surface(modifier = Modifier.size(36.dp), shape = CircleShape, color = data.iconTint.copy(alpha = 0.14f)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(data.icon, contentDescription = null, tint = data.iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Column {
                Text(data.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = data.contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(data.subtitle, style = MaterialTheme.typography.labelSmall, color = data.contentColor.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun GroupBrowserScreen(groups: List<MediaGroup>, groupType: GroupType, onGroupClick: (MediaGroup) -> Unit) {
    if (groups.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No ${groupType.title.lowercase()} found.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        itemsIndexed(groups, key = { _, g -> g.key }, contentType = { _, _ -> "group" }) { _, group ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onGroupClick(group) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (groupType == GroupType.FOLDERS || groupType == GroupType.GENRES || groupType == GroupType.YEARS) {
                    Surface(modifier = Modifier.size(48.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                when (groupType) {
                                    GroupType.FOLDERS -> Icons.Rounded.Folder
                                    GroupType.GENRES -> Icons.Rounded.Category
                                    else -> Icons.Rounded.CalendarMonth
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                } else {
                    AlbumArtThumbnail(uri = group.artUri ?: Uri.EMPTY, sizePx = 128, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(group.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(group.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SongListScreen(
    songs: List<Song>,
    currentSongId: Long?,
    scrollSignal: Int,
    showQuickActions: Boolean,
    ratings: Map<Long, Int>,
    playCounts: Map<Long, Int>,
    emptyText: String,
    onSongClick: (Int) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    trailingIconIsRemove: Boolean = false,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(scrollSignal, songs.size) {
        if (scrollSignal > 0 && currentSongId != null) {
            val idx = songs.indexOfFirst { it.id == currentSongId }
            if (idx >= 0) {
                val targetIndex = if (showQuickActions) idx + 1 else idx
                val visibleItems = listState.layoutInfo.visibleItemsInfo
                val alreadyVisible = visibleItems.any { it.index == targetIndex } && visibleItems.lastOrNull()?.index != targetIndex
                if (!alreadyVisible) {
                    val viewportHeight = listState.layoutInfo.viewportSize.height
                    listState.scrollToItem(targetIndex, -(viewportHeight / 3).coerceAtLeast(0))
                }
            }
        }
    }

    if (songs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(emptyText, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        if (showQuickActions) {
            item(key = "quick_actions", contentType = "header") {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onPlayAll, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Play")
                    }
                    FilledTonalButton(onClick = onShuffleAll, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
            }
        }
        itemsIndexed(items = songs, key = { index, song -> "${song.id}_$index" }, contentType = { _, _ -> "song" }) { index, song ->
            SongRow(
                song = song,
                isCurrent = song.id == currentSongId,
                starRating = ratings[song.id] ?: 0,
                playCount = playCounts[song.id] ?: 0,
                trailingIconIsRemove = trailingIconIsRemove,
                onClick = { onSongClick(index) },
                onAction = { onAddToPlaylist(song) }
            )
        }
    }
}

@Composable
private fun SongRow(
    song: Song,
    isCurrent: Boolean,
    starRating: Int,
    playCount: Int,
    trailingIconIsRemove: Boolean,
    onClick: () -> Unit,
    onAction: () -> Unit,
) {
    val bgColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else Color.Transparent
    val titleColor = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth().background(bgColor).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtThumbnail(uri = song.albumArtUri, sizePx = 128, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(song.title, style = MaterialTheme.typography.bodyLarge, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val subtitle = buildString {
                if (starRating > 0) { append("★".repeat(starRating)); append("☆".repeat(5 - starRating)); append("  •  ") }
                if (playCount > 0) append("$playCount plays  •  ")
                append(song.artist)
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onAction) {
            Icon(if (trailingIconIsRemove) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = if (trailingIconIsRemove) "Remove" else "Add to playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlaylistsHomeScreen(playlists: List<Playlist>, onOpenPlaylist: (Playlist) -> Unit, onDeletePlaylist: (Playlist) -> Unit) {
    if (playlists.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No playlists yet. Tap + to create your first playlist.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        itemsIndexed(playlists, key = { _, p -> p.id }) { _, playlist ->
            Row(modifier = Modifier.fillMaxWidth().clickable { onOpenPlaylist(playlist) }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(48.dp), shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(playlist.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text("${playlist.songIds.size} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onDeletePlaylist(playlist) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    song: Song,
    isPlaying: Boolean,
    onExpand: () -> Unit,
    onDragUpDelta: (Float) -> Unit,
    onDragUpEnd: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var lastDelta = 0f
                detectVerticalDragGestures(
                    onDragStart = { lastDelta = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        if (dragAmount < 0f || lastDelta < 0f) {
                            change.consume()
                            lastDelta = dragAmount
                            onDragUpDelta(dragAmount)
                        }
                    },
                    onDragEnd = { onDragUpEnd(lastDelta * 60f) },
                    onDragCancel = { onDragUpEnd(0f) }
                )
            }
            .clickable(onClick = onExpand),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            AlbumArtThumbnail(uri = song.albumArtUri, sizePx = 112, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(song.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onPlayPause) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play")
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next")
            }
        }
    }
}

@Composable
private fun PlayerScreen(
    song: Song,
    rating: Int,
    queuePosition: Int,
    queueSize: Int,
    techInfo: AudioTechInfo?,
    isPlaying: Boolean,
    positionFlow: StateFlow<Long>,
    durationFlow: StateFlow<Long>,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    sleepTimerRemainingSec: Int,
    stopAfterCurrentTrack: Boolean,
    visualizerEnabled: Boolean,
    onMinimize: () -> Unit,
    onRate: (Int) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenAlbum: () -> Unit,
    onToggleVisualizer: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    Surface(modifier = Modifier.fillMaxSize(), color = cs.background) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 2.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(cs.onSurfaceVariant.copy(alpha = 0.35f))
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMinimize) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize", modifier = Modifier.size(30.dp))
                }
                Text(
                    text = if (queueSize > 0) "$queuePosition / $queueSize" else "Now Playing",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant
                )
                IconButton(onClick = onAddToPlaylist) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add to playlist")
                }
            }

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier.fillMaxWidth(0.84f).aspectRatio(1f).clip(RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.BottomCenter
            ) {
                AlbumArtThumbnail(uri = song.albumArtUri, sizePx = 720, modifier = Modifier.fillMaxSize())
                if (visualizerEnabled) {
                    AudioVisualizerBars(
                        isPlaying = isPlaying,
                        barColor = cs.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Text(song.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text("${song.artist}  •  ${song.album}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)

            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = cs.surfaceContainerHigh) {
                Text(
                    text = techInfo?.toDisplayString() ?: "Reading audio info...",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = cs.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                for (star in 1..5) {
                    val filled = star <= rating
                    IconButton(onClick = { onRate(star) }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Rate $star stars",
                            modifier = Modifier.size(28.dp),
                            tint = if (filled) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }

            SeekBarSection(
                positionFlow = positionFlow,
                durationFlow = durationFlow,
                fallbackDurationMs = song.durationMs,
                onSeek = onSeek
            )

            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) cs.primary else cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(34.dp))
                }
                FilledIconButton(onClick = onPlayPause, modifier = Modifier.size(66.dp), shape = CircleShape) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play", modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = onToggleShuffle) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (shuffleEnabled) cs.primary else cs.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(shape = RoundedCornerShape(22.dp), color = cs.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val timerActive = sleepTimerRemainingSec > 0 || stopAfterCurrentTrack
                    val timerLabel = when {
                        stopAfterCurrentTrack -> "Track"
                        sleepTimerRemainingSec > 0 -> formatDuration(sleepTimerRemainingSec * 1000L)
                        else -> "Timer"
                    }
                    PlayerOptionButton(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", false, onAddToPlaylist)
                    PlayerOptionButton(Icons.Rounded.Timer, timerLabel, timerActive, onOpenSleepTimer)
                    PlayerOptionButton(Icons.Rounded.Lyrics, "Lyrics", false, onOpenLyrics)
                    PlayerOptionButton(Icons.Rounded.Album, "Album", false, onOpenAlbum)
                    PlayerOptionButton(Icons.Rounded.GraphicEq, "Visual", visualizerEnabled, onToggleVisualizer)
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SeekBarSection(
    positionFlow: StateFlow<Long>,
    durationFlow: StateFlow<Long>,
    fallbackDurationMs: Long,
    onSeek: (Long) -> Unit,
) {
    val positionMs by positionFlow.collectAsState()
    val durationMs by durationFlow.collectAsState()
    val safeDuration = durationMs.coerceAtLeast(fallbackDurationMs).coerceAtLeast(1L)

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = positionMs.coerceIn(0L, safeDuration).toFloat(),
            onValueChange = { onSeek(it.toLong()) },
            valueRange = 0f..safeDuration.toFloat(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatDuration(safeDuration), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlayerOptionButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}

@Composable
private fun AudioVisualizerBars(isPlaying: Boolean, barColor: Color, modifier: Modifier = Modifier) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        var lastNanos = 0L
        while (isPlaying) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    phase += dt * 5.2f
                }
                lastNanos = frameNanos
            }
        }
    }
    Canvas(modifier = modifier) {
        val barCount = 24
        val gap = 6f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val amp = if (isPlaying) {
                val wave = (sin(phase + i * 0.55f) + 1f) * 0.5f
                val wave2 = (sin(phase * 1.7f - i * 0.35f) + 1f) * 0.5f
                (0.16f + 0.84f * (wave * 0.6f + wave2 * 0.4f))
            } else {
                0.08f
            }
            val barHeight = size.height * amp
            drawRoundRect(
                color = barColor.copy(alpha = 0.88f),
                topLeft = Offset(i * (barWidth + gap), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimerSheet(
    remainingSec: Int,
    stopAfterCurrent: Boolean,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onStopAfterCurrent: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (remainingSec > 0) {
                Text("Stops in ${formatDuration(remainingSec * 1000L)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            } else if (stopAfterCurrent) {
                Text("Stops after current track", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
            listOf(10, 15, 30, 45, 60).forEach { mins ->
                Row(modifier = Modifier.fillMaxWidth().clickable { onSelectMinutes(mins) }.padding(vertical = 12.dp)) {
                    Text("$mins minutes", style = MaterialTheme.typography.bodyLarge)
                }
            }
            Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onStopAfterCurrent).padding(vertical = 12.dp)) {
                Text("End of current track", style = MaterialTheme.typography.bodyLarge)
            }
            if (remainingSec > 0 || stopAfterCurrent) {
                Row(modifier = Modifier.fillMaxWidth().clickable { onSelectMinutes(0) }.padding(vertical = 12.dp)) {
                    Text("Turn off timer", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsSheet(song: Song, loadLyrics: suspend (Song) -> String?, onDismiss: () -> Unit) {
    var lyrics by remember(song.id) { mutableStateOf<String?>(null) }
    var loaded by remember(song.id) { mutableStateOf(false) }

    LaunchedEffect(song.id) {
        lyrics = loadLyrics(song)
        loaded = true
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Text(song.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            if (!loaded) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else if (lyrics.isNullOrBlank()) {
                Text(
                    "No lyrics file found.\n\nPlace a matching .lrc or .txt file next to this song in the same folder to show offline lyrics automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(lyrics!!, style = MaterialTheme.typography.bodyLarge, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.35f)
                }
            }
        }
    }
}

@Composable
private fun AlbumArtThumbnail(uri: Uri, sizePx: Int = 128, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val request = remember(uri, sizePx) {
        ImageRequest.Builder(context)
            .data(uri)
            .size(sizePx)
            .crossfade(false)
            .build()
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
        AsyncImage(
            model = request,
            contentDescription = "Album art",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun CreatePlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Playlist") },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Playlist name") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onCreate(name) }, enabled = name.isNotBlank()) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddToPlaylistDialog(song: Song, playlists: List<Playlist>, onDismiss: () -> Unit, onSelectPlaylist: (String) -> Unit, onCreateNew: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist") },
        text = {
            Column {
                Text(song.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(12.dp))
                if (playlists.isEmpty()) {
                    Text("No playlists yet. Create one first.")
                } else {
                    playlists.forEach { pl ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { onSelectPlaylist(pl.id) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(pl.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCreateNew) { Text("New Playlist") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}
