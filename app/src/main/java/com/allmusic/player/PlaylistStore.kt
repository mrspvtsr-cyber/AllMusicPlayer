
package com.allmusic.player

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class MusicPlaylist(
    val id: String,
    val name: String,
    val trackUris: List<String>
)

object PlaylistStore {

    private const val PREFS = "all_music_playlists"
    private const val KEY = "playlists"

    fun load(context: Context): List<MusicPlaylist> {

        val prefs = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

        val result = mutableListOf<MusicPlaylist>()

        try {
            val array = JSONArray(
                prefs.getString(KEY, "[]")
            )

            for (i in 0 until array.length()) {

                val obj = array.getJSONObject(i)
                val songs = obj.getJSONArray("tracks")

                val uris = mutableListOf<String>()

                for (j in 0 until songs.length()) {
                    uris.add(songs.getString(j))
                }

                result.add(
                    MusicPlaylist(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        trackUris = uris
                    )
                )
            }
        } catch (_: Exception) {
        }

        return result
    }

    fun save(
        context: Context,
        playlists: List<MusicPlaylist>
    ) {

        val array = JSONArray()

        playlists.forEach { playlist ->

            val songs = JSONArray()

            playlist.trackUris.forEach {
                songs.put(it)
            }

            val obj = JSONObject().apply {
                put("id", playlist.id)
                put("name", playlist.name)
                put("tracks", songs)
            }

            array.put(obj)
        }

        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putString(KEY, array.toString())
            .apply()
    }

    fun create(
        name: String
    ): MusicPlaylist {

        return MusicPlaylist(
            id = UUID.randomUUID().toString(),
            name = name,
            trackUris = emptyList()
        )
    }
}
