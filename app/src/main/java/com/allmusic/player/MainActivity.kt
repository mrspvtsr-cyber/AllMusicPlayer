
package com.allmusic.player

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
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllMusicApp() {

    val context = LocalContext.current

    val player = remember {
        ExoPlayer.Builder(context.applicationContext)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(
                            C.AUDIO_CONTENT_TYPE_MUSIC
                        )
                        .build(),
                    true
                )

                setHandleAudioBecomingNoisy(true)
            }
    }

    val tracks = remember {
        mutableStateListOf<MusicTrack>()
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

    // Release player when screen is destroyed.
    DisposableEffect(player) {

        val listener = object : Player.Listener {

            override fun onIsPlayingChanged(
                playing: Boolean
            ) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int
            ) {
                currentIndex =
                    player.currentMediaItemIndex
            }

            override fun onPlaybackStateChanged(
                playbackState: Int
            ) {
                durationMs =
                    player.duration.coerceAtLeast(0L)
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Update playback progress.
    LaunchedEffect(player) {

        while (true) {

            positionMs =
                player.currentPosition.coerceAtLeast(0L)

            durationMs =
                player.duration.coerceAtLeast(0L)

            isPlaying = player.isPlaying

            if (player.mediaItemCount > 0) {
                currentIndex =
                    player.currentMediaItemIndex
            }

            delay(500)
        }
    }

    // Local audio file picker.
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
                        // Temporary permission remains available.
                    }

                    MusicTrack(
                        uri = uri.toString(),
                        title = getAudioName(context, uri)
                    )
                }

            if (newTracks.isNotEmpty()) {

                val wasEmpty =
                    player.mediaItemCount == 0

                tracks.addAll(newTracks)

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

        if (index in tracks.indices) {
            player.seekTo(index, 0L)
            player.play()
        }
    }

    fun addOnlineStream() {

        val url = streamUrl.trim()

        if (!url.startsWith("https://")) {

            Toast.makeText(
                context,
                "Gunakan URL HTTPS audio langsung",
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

        player.addMediaItem(createMediaItem(track))

        if (wasEmpty) {
            player.prepare()
        }

        playTrack(tracks.lastIndex)

        streamUrl = ""
        selectedTab = 1
    }

    MaterialTheme {

        Scaffold(

            topBar = {
                TopAppBar(
                    title = {
                        Text("ALL MUSIC PLAYER")
                    }
                )
            },

            bottomBar = {

                NavigationBar {

                    val tabs = listOf(
                        "Home",
                        "Library",
                        "Online",
                        "Settings"
                    )

                    val icons = listOf(
                        "⌂", "♫", "▶", "⚙"
                    )

                    tabs.forEachIndexed { index, title ->

                        NavigationBarItem(

                            selected =
                                selectedTab == index,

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

                // Main screen.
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
                                            "Stream audio from the internet"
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

                            Column {

                                Text(
                                    "Music Library",
                                    style = MaterialTheme
                                        .typography.headlineMedium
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
                                    Text("Add Music")
                                }

                                Spacer(
                                    Modifier.height(12.dp)
                                )

                                Text(
                                    "Songs: ${tracks.size}"
                                )

                                Spacer(
                                    Modifier.height(8.dp)
                                )

                                LazyColumn {

                                    itemsIndexed(tracks) {
                                            index, track ->

                                        Card(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        vertical = 4.dp
                                                    )
                                                    .clickable {
                                                        playTrack(index)
                                                    }
                                        ) {

                                            Row(
                                                modifier =
                                                    Modifier.padding(16.dp),
                                                verticalAlignment =
                                                    Alignment.CenterVertically
                                            ) {

                                                Text(
                                                    if (track.online)
                                                        "🌐"
                                                    else
                                                        "♫"
                                                )

                                                Spacer(
                                                    Modifier.width(12.dp)
                                                )

                                                Column(
                                                    modifier =
                                                        Modifier.weight(1f)
                                                ) {

                                                    Text(track.title)

                                                    Text(
                                                        if (index ==
                                                            currentIndex
                                                        ) {
                                                            if (isPlaying)
                                                                "Now Playing"
                                                            else
                                                                "Paused"
                                                        } else {
                                                            if (track.online)
                                                                "Online"
                                                            else
                                                                "Local Music"
                                                        },
                                                        style =
                                                            MaterialTheme
                                                                .typography
                                                                .bodySmall
                                                    )
                                                }

                                                Text(
                                                    if (index ==
                                                        currentIndex &&
                                                        isPlaying
                                                    ) "▶"
                                                    else "▷"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ONLINE
                        2 -> {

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
                                        Text("https://example.com/audio.mp3")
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
                                    enabled =
                                        streamUrl.isNotBlank(),
                                    modifier =
                                        Modifier.fillMaxWidth()
                                ) {
                                    Text("Play Online Stream")
                                }

                                Spacer(
                                    Modifier.height(16.dp)
                                )

                                Text(
                                    "Supported sources depend on the stream format and server. " +
                                        "Direct MP3, AAC and compatible HLS streams are supported."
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
                        3 -> {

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
                                            player.shuffleModeEnabled = it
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

                                            player.repeatMode =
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

                                Text("ALL MUSIC PLAYER V2.0")

                                Text("Engine: Media3 ExoPlayer")

                                Text("Mode: Hybrid")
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
                    tracks.getOrNull(currentIndex)?.title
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
                        positionMs = it.toLong()
                    },

                    onValueChangeFinished = {
                        player.seekTo(positionMs)
                    },

                    valueRange =
                        0f..durationMs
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
                            player.shuffleModeEnabled = !player.shuffleModeEnabled
                            shuffle = player.shuffleModeEnabled
                        }
                    ) {
                        Text("🔀")
                    }

                    TextButton(
                        onClick = {
                            if (player.mediaItemCount > 0) {
                                player.seekToPreviousMediaItem()
                            }
                        }
                    ) {
                        Text("⏮")
                    }

                    Button(
                        onClick = {

                            if (player.isPlaying) {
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
                            if (player.mediaItemCount > 0) {
                                player.seekToNextMediaItem()
                            }
                        }
                    ) {
                        Text("⏭")
                    }

                    TextButton(
                        onClick = {
                            repeat = !repeat

                            player.repeatMode =
                                if (repeat)
                                    Player.REPEAT_MODE_ONE
                                else
                                    Player.REPEAT_MODE_OFF
                        }
                    ) {
                        Text("🔁")
                    }
                }
            }
        }
    }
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
