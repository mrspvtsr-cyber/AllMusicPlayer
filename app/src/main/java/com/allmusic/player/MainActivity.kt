
package com.allmusic.player

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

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

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var musicFiles by remember {
        mutableStateOf<List<Uri>>(emptyList())
    }

    val musicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->

        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Continue using the granted temporary permission
            }
        }

        musicFiles = (musicFiles + uris).distinct()
        selectedTab = 1
    }

    val tabs = listOf(
        "Home", "Library", "YouTube", "Settings"
    )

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
                    tabs.forEachIndexed { index, title ->

                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                            },
                            icon = {
                                Text(
                                    when (index) {
                                        0 -> "⌂"
                                        1 -> "♫"
                                        2 -> "▶"
                                        else -> "⚙"
                                    }
                                )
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
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                when (selectedTab) {

                    0 -> {

                        Text(
                            "Your Music",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Spacer(Modifier.height(12.dp))

                        Text("Welcome to ALL MUSIC PLAYER")

                        Spacer(Modifier.height(24.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp)
                            ) {

                                Text("LOCAL MUSIC")

                                Text("Play music from your device")

                                Spacer(Modifier.height(12.dp))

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

                        Spacer(Modifier.height(16.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp)
                            ) {

                                Text("YOUTUBE MUSIC")

                                Text("Discover music with YouTube")

                                Spacer(Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        selectedTab = 2
                                    }
                                ) {
                                    Text("Explore YouTube")
                                }
                            }
                        }
                    }

                    1 -> {

                        Text(
                            "Music Library",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = {
                                musicPicker.launch(arrayOf("audio/*"))
                            }
                        ) {
                            Text("Add Music")
                        }

                        Spacer(Modifier.height(16.dp))

                        Text("Selected songs: ${musicFiles.size}")

                        LazyColumn(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(musicFiles) { uri ->

                                val name = getAudioName(context, uri)

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "♫  $name",
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    2 -> {

                        Text(
                            "YouTube Music",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text("Official embedded player coming soon")
                    }

                    3 -> {

                        Text(
                            "Settings",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text("ALL MUSIC PLAYER v1.0.0")

                        Text("Adaptive interface")
                    }
                }
            }
        }
    }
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
