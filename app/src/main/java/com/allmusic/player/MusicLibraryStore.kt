
package com.allmusic.player

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object MusicLibraryStore {

    private const val PREFS = "all_music_library"

    private const val KEY_TRACKS = "tracks"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_RECENT = "recent"

    private fun prefs(context: Context) =
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

    // SAVE MUSIC LIBRARY
    fun saveTracks(
        context: Context,
        tracks: List<MusicTrack>
    ) {
        val array = JSONArray()

        tracks.forEach { track ->
            val item = JSONObject().apply {
                put("uri", track.uri)
                put("title", track.title)
                put("online", track.online)
            }

            array.put(item)
        }

        prefs(context).edit()
            .putString(KEY_TRACKS, array.toString())
            .apply()
    }

    // LOAD MUSIC LIBRARY
    fun loadTracks(context: Context): List<MusicTrack> {
        return try {
            val json = prefs(context)
                .getString(KEY_TRACKS, null)
                ?: return emptyList()

            val array = JSONArray(json)
            val result = mutableListOf<MusicTrack>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)

                val uri = item.optString("uri")
                val title = item.optString("title")

                if (uri.isNotBlank()) {
                    result.add(
                        MusicTrack(
                            uri = uri,
                            title = title,
                            online = item.optBoolean("online", false)
                        )
                    )
                }
            }

            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    // SAVE FAVORITES
    fun saveFavorites(
        context: Context,
        favorites: List<String>
    ) {
        val array = JSONArray()

        favorites.forEach {
            array.put(it)
        }

        prefs(context).edit()
            .putString(KEY_FAVORITES, array.toString())
            .apply()
    }

    // LOAD FAVORITES
    fun loadFavorites(context: Context): List<String> {
        return loadStringList(context, KEY_FAVORITES)
    }

    // SAVE RECENTLY PLAYED
    fun saveRecent(
        context: Context,
        recent: List<String>
    ) {
        val array = JSONArray()

        recent.forEach {
            array.put(it)
        }

        prefs(context).edit()
            .putString(KEY_RECENT, array.toString())
            .apply()
    }

    // LOAD RECENTLY PLAYED
    fun loadRecent(context: Context): List<String> {
        return loadStringList(context, KEY_RECENT)
    }

    private fun loadStringList(
        context: Context,
        key: String
    ): List<String> {
        return try {
            val json = prefs(context)
                .getString(key, null)
                ?: return emptyList()

            val array = JSONArray(json)

            (0 until array.length()).mapNotNull { index ->
                array.optString(index)
                    .takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
