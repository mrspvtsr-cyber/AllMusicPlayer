
package com.allmusic.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api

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

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    val tabs = listOf(
        "Home",
        "Library",
        "YouTube",
        "Settings"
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
                                    onClick = {}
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
                        Text("Your local music collection")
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
