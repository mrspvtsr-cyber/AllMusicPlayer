
package com.allmusic.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.delay
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi

data class MusicTrack(
    val uri: String,
    val title: String,
    val online: Boolean = false
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AllMusicApp()
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    UnstableApi::class
)
@Composable
fun AllMusicApp() {

    val context = LocalContext.current

    var controller by remember {
        mutableStateOf<MediaController?>(null)
    }

    var connectionError by remember {
        mutableStateOf(false)
    }

    // Connect UI to MusicPlaybackService
    DisposableEffect(context) {

        val token = SessionToken(
            context,
            ComponentName(
                context,
                MusicPlaybackService::class.java
            )
        )

        val future = MediaController.Builder(
            context,
            token
        ).buildAsync()

        val listener = Runnable {
            try {
                controller = future.get()
                connectionError = false
            } catch (e: Exception) {
                connectionError = true
            }
        }

        future.addListener(
            listener,
            context.mainExecutor
        )

        onDispose {
            controller = null
            MediaController.releaseFuture(future)
        }
    }

    
val tracks = remember {
    mutableStateListOf<MusicTrack>().apply {
        addAll(MusicLibraryStore.loadTracks(context))
    }
}

val favorites = remember {
    mutableStateListOf<String>().apply {
        addAll(MusicLibraryStore.loadFavorites(context))
    }
}

val recentTracks = remember {
    mutableStateListOf<String>().apply {
        addAll(MusicLibraryStore.loadRecent(context))
    }
}

val playlists = remember {
    mutableStateListOf<MusicPlaylist>().apply {
        addAll(PlaylistStore.load(context))
    }
}

var selectedPlaylistId by remember {
    mutableStateOf<String?>(null)
}

var showCreatePlaylist by remember {
    mutableStateOf(false)
}

var showRenamePlaylist by remember {
    mutableStateOf(false)
}

var showAddSongs by remember {
    mutableStateOf(false)
}

var playlistName by remember {
    mutableStateOf("")
}

var selectedSongUris = remember {
    mutableStateListOf<String>()
}

var searchQuery by remember {
    mutableStateOf("")
}

var libraryFilter by remember {
    mutableStateOf("All")
}

    var selectedTab by remember {
    mutableIntStateOf(0)
}

var currentIndex by remember {
    mutableIntStateOf(-1)
}

var isPlaying by remember {
    mutableStateOf(false)
}
    
fun syncTracks(player: MediaController) {
    val restoredTracks = mutableListOf<MusicTrack>()

    for (i in 0 until player.mediaItemCount) {
        val item = player.getMediaItemAt(i)

        val uri = item.localConfiguration
            ?.uri
            ?.toString() ?: continue

        val title = item.mediaMetadata.title
            ?.toString()
            ?: "Audio file"

        restoredTracks.add(
            MusicTrack(
                uri = uri,
                title = title,
                online = uri.startsWith("https://") ||
                         uri.startsWith("http://")
            )
        )
    }

    tracks.clear()
    tracks.addAll(restoredTracks)

    currentIndex = player.currentMediaItemIndex
}


    var positionMs by remember {
        mutableLongStateOf(0L)
    }

    var durationMs by remember {
        mutableLongStateOf(0L)
    }

    var shuffle by remember {
        mutableStateOf(false)
    }

    var repeat by remember {
        mutableStateOf(false)
    }

    var streamUrl by remember {
        mutableStateOf("")
    }

    var isSeeking by remember {
        mutableStateOf(false)
    }
    
fun recordRecent(uri: String) {
    if (uri.isBlank()) return

    recentTracks.remove(uri)
    recentTracks.add(0, uri)

    // Simpan maksimal 50 lagu
    while (recentTracks.size > 50) {
        recentTracks.removeAt(recentTracks.lastIndex)
    }

    MusicLibraryStore.saveRecent(
        context,
        recentTracks
    )
}


// Observe MediaController
DisposableEffect(controller) {

    val player = controller

    if (player == null) {
        onDispose { }
    } else {

        val playerListener = object : Player.Listener {

            override fun onTimelineChanged(
                timeline: Timeline,
                reason: Int
            ) {
                syncTracks(player)
            }

            override fun onIsPlayingChanged(
                playing: Boolean
            ) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int
            ) {
                currentIndex = player.currentMediaItemIndex

                durationMs = player.duration.coerceAtLeast(0L)

                mediaItem?.localConfiguration?.uri
                    ?.toString()
                    ?.let { recordRecent(it) }
            }

            override fun onPlaybackStateChanged(
                playbackState: Int
            ) {
                durationMs = player.duration.coerceAtLeast(0L)
            }

            override fun onShuffleModeEnabledChanged(
                shuffleModeEnabled: Boolean
            ) {
                shuffle = shuffleModeEnabled
            }

            override fun onRepeatModeChanged(
                repeatMode: Int
            ) {
                repeat = repeatMode == Player.REPEAT_MODE_ONE
            }
        }

        player.addListener(playerListener)

        syncTracks(player)

        currentIndex = player.currentMediaItemIndex
        isPlaying = player.isPlaying
        shuffle = player.shuffleModeEnabled
        repeat = player.repeatMode == Player.REPEAT_MODE_ONE

        onDispose {
            player.removeListener(playerListener)
        }
    }
}


    // Playback progress
    LaunchedEffect(controller) {

        while (true) {

            controller?.let { player ->

                if (!isSeeking) {
                    positionMs =
                        player.currentPosition.coerceAtLeast(0L)
                }

                durationMs =
                    player.duration.coerceAtLeast(0L)

                isPlaying = player.isPlaying

                if (player.mediaItemCount > 0) {
                    currentIndex =
                        player.currentMediaItemIndex
                }
            }

            delay(500)
        }
    }

    // Select local music
    
val musicPicker =
    rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->

        val newTracks = uris
            .filter { uri ->
                tracks.none {
                    it.uri == uri.toString()
                }
            }
            .map { uri ->

                try {
                    context.contentResolver
                        .takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                } catch (_: Exception) {
                }

                MusicTrack(
                    uri = uri.toString(),
                    title = getAudioName(context, uri)
                )
            }

        if (newTracks.isNotEmpty()) {

            val player = controller

            if (player == null) {
                Toast.makeText(
                    context,
                    "Audio service belum terhubung",
                    Toast.LENGTH_SHORT
                ).show()

                return@rememberLauncherForActivityResult
            }

            val wasEmpty = player.mediaItemCount == 0

            // Tambahkan lagu satu kali
            tracks.addAll(newTracks)

            // Simpan library
            MusicLibraryStore.saveTracks(
                context,
                tracks
            )

            val mediaItems = newTracks.map {
                createMediaItem(it)
            }

            if (wasEmpty) {
                player.setMediaItems(mediaItems)
                player.prepare()
            } else {
                player.addMediaItems(mediaItems)
            }

            Toast.makeText(
                context,
                "${newTracks.size} lagu ditambahkan",
                Toast.LENGTH_SHORT
            ).show()
        }
    }


    fun playTrack(index: Int) {

        val player = controller ?: return

        if (index in 0 until player.mediaItemCount) {
            player.seekTo(index, 0L)
            player.play()
        }
    }

    fun addOnlineStream() {

        val player = controller ?: return

        val url = streamUrl.trim()
        val uri = Uri.parse(url)

        if (
            uri.scheme != "https" ||
            uri.host.isNullOrBlank()
        ) {
            Toast.makeText(
                context,
                "Masukkan URL HTTPS audio langsung yang valid",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val track = MusicTrack(
            uri = url,
            title = "Online Stream ${tracks.size + 1}",
            online = true
        )

        val wasEmpty = player.mediaItemCount == 0

        tracks.add(track)
        MusicLibraryStore.saveTracks(
    context,
    tracks
)

        if (wasEmpty) {
            player.setMediaItem(createMediaItem(track))
            player.prepare()
        } else {
            player.addMediaItem(createMediaItem(track))
        }

        playTrack(player.mediaItemCount - 1)

        streamUrl = ""
        selectedTab = 1
    }
    
fun savePlaylists() {
    PlaylistStore.save(context, playlists)
}

fun createNewPlaylist(name: String) {
    val cleanName = name.trim()

    if (cleanName.isBlank()) return

    if (playlists.any {
        it.name.equals(cleanName, ignoreCase = true)
    }) {
        Toast.makeText(
            context,
            "Nama playlist sudah digunakan",
            Toast.LENGTH_SHORT
        ).show()
        return
    }

    val playlist = PlaylistStore.create(cleanName)

    playlists.add(playlist)
    savePlaylists()
}

fun updatePlaylist(
    updated: MusicPlaylist
) {
    val index = playlists.indexOfFirst {
        it.id == updated.id
    }

    if (index >= 0) {
        playlists[index] = updated
        savePlaylists()
    }
}

fun deletePlaylist(id: String) {
    playlists.removeAll {
        it.id == id
    }

    if (selectedPlaylistId == id) {
        selectedPlaylistId = null
    }

    savePlaylists()
}

fun playPlaylist(playlist: MusicPlaylist) {

    val player = controller ?: return

    val items = playlist.trackUris.mapNotNull { uri ->
        tracks.find { it.uri == uri }
    }.map { track ->
        createMediaItem(track)
    }

    if (items.isEmpty()) {
        Toast.makeText(
            context,
            "Playlist belum memiliki lagu",
            Toast.LENGTH_SHORT
        ).show()
        return
    }

    player.setMediaItems(items)
    player.prepare()
    player.play()
}


    MaterialTheme {

        Scaffold(

            topBar = {
                TopAppBar(
                    title = {
                        Text("ALL MUSIC PLAYER V3")
                    }
                )
            },

            bottomBar = {

                NavigationBar {

                    
val tabs = listOf(
    "Home",
    "Library",
    "Playlist",
    "Online",
    "Settings"
)

val icons = listOf(
    "⌂",
    "♫",
    "☷",
    "▶",
    "⚙"
)


                    tabs.forEachIndexed { index, title ->

                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                            },
                            icon = {
                                Text(icons[index])
                            },
                            label = {
                                Text(title)
                            }
                        )
                    }
                }
            }

        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {

                    when (selectedTab) {

                        // HOME
                        0 -> {

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment =
                                    Alignment.CenterHorizontally
                            ) {

                                Spacer(
                                    Modifier.height(24.dp)
                                )

                                Text(
                                    "Your Music",
                                    style = MaterialTheme
                                        .typography.headlineMedium
                                )

                                Text(
                                    "Welcome to ALL MUSIC PLAYER"
                                )

                                Spacer(
                                    Modifier.height(30.dp)
                                )

                                Card(
                                    modifier =
                                        Modifier.fillMaxWidth()
                                ) {

                                    Column(
                                        modifier =
                                            Modifier.padding(20.dp)
                                    ) {

                                        Text("LOCAL MUSIC")

                                        Text(
                                            "Play music from your device"
                                        )

                                        Spacer(
                                            Modifier.height(12.dp)
                                        )

                                        Button(
                                            onClick = {
                                                musicPicker.launch(
                                                    arrayOf("audio/*")
                                                )
                                            }
                                        ) {
                                            Text("Open Music Library")
                                        }
                                    }
                                }

                                Spacer(
                                    Modifier.height(16.dp)
                                )

                                Card(
                                    modifier =
                                        Modifier.fillMaxWidth()
                                ) {

                                    Column(
                                        modifier =
                                            Modifier.padding(20.dp)
                                    ) {

                                        Text("ONLINE MUSIC")

                                        Text(
                                            "Stream audio from internet"
                                        )

                                        Spacer(
                                            Modifier.height(12.dp)
                                        )

                                        Button(
                                            onClick = {
                                                selectedTab = 2
                                            }
                                        ) {
                                            Text("Explore Online")
                                        }
                                    }
                                }
                            }
                        }

                        // LIBRARY
                        
1 -> {

    val baseTracks = when (libraryFilter) {

        "Favorites" -> {
            tracks.filter {
                it.uri in favorites
            }
        }

        "Recent" -> {
            recentTracks.mapNotNull { uri ->
                tracks.find {
                    it.uri == uri
                }
            }
        }

        else -> tracks.toList()
    }

    val visibleTracks = baseTracks.filter {
        it.title.contains(
            searchQuery,
            ignoreCase = true
        )
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        Text(
            "Music Library",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Search music")
            },
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            listOf(
                "All",
                "Favorites",
                "Recent"
            ).forEach { filter ->

                FilterChip(
                    selected = libraryFilter == filter,
                    onClick = {
                        libraryFilter = filter
                    },
                    label = {
                        Text(filter)
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "Songs: ${visibleTracks.size}"
        )

        Spacer(Modifier.height(8.dp))

        if (visibleTracks.isEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    when (libraryFilter) {
                        "Favorites" -> "No favorite songs yet"
                        "Recent" -> "No recently played songs"
                        else -> "No music found"
                    }
                )
            }

        } else {

            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {

                itemsIndexed(visibleTracks) {
                    _, track ->

                    val originalIndex =
                        tracks.indexOfFirst {
                            it.uri == track.uri
                        }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                if (originalIndex >= 0) {
                                    playTrack(originalIndex)
                                }
                            }
                    ) {

                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            Text(
                                if (track.online) "🌐" else "♫"
                            )

                            Spacer(
                                Modifier.width(12.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Text(
                                    track.title,
                                    maxLines = 2
                                )

                                Text(
                                    if (originalIndex == currentIndex) {
                                        if (isPlaying) "Now Playing"
                                        else "Paused"
                                    } else {
                                        if (track.online) "Online"
                                        else "Local Music"
                                    },
                                    style = MaterialTheme
                                        .typography.bodySmall
                                )
                            }

                            TextButton(
                                onClick = {

                                    if (
                                        track.uri in favorites
                                    ) {
                                        favorites.remove(track.uri)
                                    } else {
                                        favorites.add(track.uri)
                                    }

                                    MusicLibraryStore.saveFavorites(
                                        context,
                                        favorites
                                    )
                                }
                            ) {
                                Text(
                                    if (
                                        track.uri in favorites
                                    ) "♥" else "♡"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


2 -> {

    val selectedPlaylist = playlists.find {
        it.id == selectedPlaylistId
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        if (selectedPlaylist == null) {

            Text(
                "My Playlists",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    playlistName = ""
                    showCreatePlaylist = true
                }
            ) {
                Text("+ Create Playlist")
            }

            Spacer(Modifier.height(12.dp))

            if (playlists.isEmpty()) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No playlists yet")
                }

            } else {

                LazyColumn(
                    modifier = Modifier.weight(1f)
                ) {

                    itemsIndexed(playlists) { _, playlist ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clickable {
                                    selectedPlaylistId = playlist.id
                                }
                        ) {

                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Text("♫")

                                Spacer(Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        playlist.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    Text(
                                        "${playlist.trackUris.size} songs"
                                    )
                                }

                                Text("›")
                            }
                        }
                    }
                }
            }

        } else {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                TextButton(
                    onClick = {
                        selectedPlaylistId = null
                    }
                ) {
                    Text("← Back")
                }

                Spacer(Modifier.weight(1f))

                TextButton(
                    onClick = {
                        playlistName = selectedPlaylist.name
                        showRenamePlaylist = true
                    }
                ) {
                    Text("Rename")
                }

                TextButton(
                    onClick = {
                        deletePlaylist(selectedPlaylist.id)
                    }
                ) {
                    Text("Delete")
                }
            }

            Text(
                selectedPlaylist.name,
                style = MaterialTheme.typography.headlineMedium
            )

            Text("${selectedPlaylist.trackUris.size} songs")

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Button(
                    onClick = {
                        playPlaylist(selectedPlaylist)
                    }
                ) {
                    Text("▶ Play All")
                }

                OutlinedButton(
                    onClick = {
                        selectedSongUris.clear()
                        showAddSongs = true
                    }
                ) {
                    Text("+ Add Songs")
                }
            }

            Spacer(Modifier.height(12.dp))

            val playlistTracks =
                selectedPlaylist.trackUris.mapNotNull { uri ->
                    tracks.find { it.uri == uri }
                }

            LazyColumn {

                itemsIndexed(playlistTracks) { _, track ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {

                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        val items = playlistTracks.map {
                                            createMediaItem(it)
                                        }

                                        val index =
                                            playlistTracks.indexOf(track)

                                        controller?.setMediaItems(items)
                                        controller?.prepare()
                                        controller?.seekTo(index, 0L)
                                        controller?.play()
                                    }
                            ) {
                                Text(track.title)
                                Text(
                                    if (track.online) "Online"
                                    else "Local Music",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            TextButton(
                                onClick = {
                                    updatePlaylist(
                                        selectedPlaylist.copy(
                                            trackUris =
                                                selectedPlaylist.trackUris.filterNot {
                                                    it == track.uri
                                                }
                                        )
                                    )
                                }
                           ) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }
        }
    }
}


                        // ONLINE
                        3 -> {

                            Column {

                                Text(
                                    "Online Streaming",
                                    style = MaterialTheme
                                        .typography.headlineMedium
                                )

                                Spacer(
                                    Modifier.height(12.dp)
                                )

                                Text(
                                    "Enter a direct HTTPS audio stream URL."
                                )

                                Spacer(
                                    Modifier.height(16.dp)
                                )

                                OutlinedTextField(
                                    value = streamUrl,
                                    onValueChange = {
                                        streamUrl = it
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth(),
                                    label = {
                                        Text("Audio stream URL")
                                    },
                                    placeholder = {
                                        Text(
                                            "https://example.com/audio.mp3"
                                        )
                                    },
                                    singleLine = true
                                )

                                Spacer(
                                    Modifier.height(12.dp)
                                )

                                Button(
                                    onClick = {
                                        addOnlineStream()
                                    },
                                    enabled = streamUrl.isNotBlank(),
                                    modifier =
                                        Modifier.fillMaxWidth()
                                ) {
                                    Text("Play Online Stream")
                                }

                                Spacer(
                                    Modifier.height(16.dp)
                                )

                                Text(
                                    "Supports compatible direct MP3, AAC and HLS streams."
                                )

                                Spacer(
                                    Modifier.height(8.dp)
                                )

                                Text(
                                    "YouTube page URLs are not direct audio streams."
                                )
                            }
                        }

                        // SETTINGS
                        4 -> {

                            Column {

                                Text(
                                    "Settings",
                                    style = MaterialTheme
                                        .typography.headlineMedium
                                )

                                Spacer(
                                    Modifier.height(16.dp)
                                )

                                Text("Playback Settings")

                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {

                                    Text(
                                        "Shuffle",
                                        modifier =
                                            Modifier.weight(1f)
                                    )

                                    Switch(
                                        checked = shuffle,
                                        onCheckedChange = {
                                            shuffle = it
                                            controller?.shuffleModeEnabled = it
                                        }
                                    )
                                }

                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {

                                    Text(
                                        "Repeat current song",
                                        modifier =
                                            Modifier.weight(1f)
                                    )

                                    Switch(
                                        checked = repeat,
                                        onCheckedChange = {
                                            repeat = it

                                            controller?.repeatMode =
                                                if (it)
                                                    Player.REPEAT_MODE_ONE
                                                else
                                                    Player.REPEAT_MODE_OFF
                                        }
                                    )
                                }

                                HorizontalDivider()

                                Spacer(
                                    Modifier.height(12.dp)
                                )

                                Text("ALL MUSIC PLAYER V3.0")

                                Text("Engine: Media3 ExoPlayer")

                                Text("Controller: MediaController")

                                Text("Mode: Hybrid Background")
                            }
                        }
                    }
                }

                // PLAYER PANEL
                HorizontalDivider()

                Spacer(
                    Modifier.height(8.dp)
                )

                val currentTitle =
                    controller?.currentMediaItem
                        ?.mediaMetadata
                        ?.title
                        ?.toString()
                        ?: tracks.getOrNull(currentIndex)?.title
                        ?: "No music selected"

                Text(
                    currentTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )

                Slider(
                    value = positionMs
                        .toFloat()
                        .coerceIn(
                            0f,
                            durationMs.coerceAtLeast(1L).toFloat()
                        ),
                    onValueChange = {
                        isSeeking = true
                        positionMs = it.toLong()
                    },
                    onValueChangeFinished = {
                        controller?.seekTo(positionMs)
                        isSeeking = false
                    },
                    valueRange = 0f..durationMs
                        .coerceAtLeast(1L)
                        .toFloat(),
                    enabled = durationMs > 0L
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceBetween
                ) {

                    Text(formatTime(positionMs))

                    Text(formatTime(durationMs))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.Center,
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    TextButton(
                        onClick = {
                            controller?.let {
                                it.shuffleModeEnabled =
                                    !it.shuffleModeEnabled
                            }
                        }
                    ) {
                        Text("🔀")
                    }

                    TextButton(
                        onClick = {
                            controller?.seekToPreviousMediaItem()
                        }
                    ) {
                        Text("⏮")
                    }

                    Button(
                        onClick = {

                            val player = controller

                            if (player == null) {

                                Toast.makeText(
                                    context,
                                    "Audio service belum terhubung",
                                    Toast.LENGTH_SHORT
                                ).show()

                            } else if (player.isPlaying) {

                                player.pause()

                            } else if (
                                player.mediaItemCount > 0
                            ) {

                                player.play()

                            } else {

                                Toast.makeText(
                                    context,
                                    "Tambahkan lagu terlebih dahulu",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            if (isPlaying) "Ⅱ"
                            else "▶"
                        )
                    }

                    TextButton(
                        onClick = {
                            controller?.seekToNextMediaItem()
                        }
                    ) {
                        Text("⏭")
                    }

                    TextButton(
                        onClick = {
                            controller?.let {
                                it.repeatMode =
                                    if (
                                        it.repeatMode ==
                                        Player.REPEAT_MODE_ONE
                                    ) {
                                        Player.REPEAT_MODE_OFF
                                    } else {
                                        Player.REPEAT_MODE_ONE
                                    }
                            }
                        }
                    ) {
                        Text("🔁")
                    }
                }

                if (connectionError) {
                    Text(
                        "Audio service connection failed. Restart the app and try again.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
// CREATE PLAYLIST DIALOG
if (showCreatePlaylist) {

    AlertDialog(
        onDismissRequest = {
            showCreatePlaylist = false
        },

        title = {
            Text("Create Playlist")
        },

        text = {
            OutlinedTextField(
                value = playlistName,
                onValueChange = {
                    playlistName = it
                },
                label = {
                    Text("Playlist Name")
                },
                placeholder = {
                    Text("Enter playlist name")
                },
                singleLine = true
            )
        },

        confirmButton = {
            TextButton(
                onClick = {
                    if (playlistName.isNotBlank()) {
                        createNewPlaylist(playlistName)
                        showCreatePlaylist = false
                        playlistName = ""
                    }
                }
            ) {
                Text("Create")
            }
        },

        dismissButton = {
            TextButton(
                onClick = {
                    showCreatePlaylist = false
                }
            ) {
                Text("Cancel")
            }
        }
    )
}    }
}

private fun createMediaItem(
    track: MusicTrack
): MediaItem {

    return MediaItem.Builder()
        .setUri(track.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(track.title)
                .build()
        )
        .build()
}

private fun getAudioName(
    context: Context,
    uri: Uri
): String {

    var name = "Audio file"

    context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->

        if (cursor.moveToFirst()) {
            name = cursor.getString(0) ?: name
        }
    }

    return name
}

private fun formatTime(
    milliseconds: Long
): String {

    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%d:%02d".format(minutes, seconds)
}
