package com.pranav.auramusic.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LocalStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("aura_music_store", Context.MODE_PRIVATE)

    fun getAllRatings(): Map<Long, Int> {
        val raw = prefs.getString(KEY_RATINGS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val id = key.toLongOrNull() ?: return@forEach
                    val value = obj.optInt(key, 0)
                    if (value in 1..5) put(id, value)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveRatings(ratings: Map<Long, Int>) {
        val obj = JSONObject()
        ratings.forEach { (id, rating) ->
            if (rating in 1..5) obj.put(id.toString(), rating)
        }
        prefs.edit().putString(KEY_RATINGS, obj.toString()).apply()
    }

    fun getPlayCounts(): Map<Long, Int> {
        val raw = prefs.getString(KEY_PLAY_COUNTS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val id = key.toLongOrNull() ?: return@forEach
                    val count = obj.optInt(key, 0)
                    if (count > 0) put(id, count)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun savePlayCounts(counts: Map<Long, Int>) {
        val obj = JSONObject()
        counts.forEach { (id, count) ->
            if (count > 0) obj.put(id.toString(), count)
        }
        prefs.edit().putString(KEY_PLAY_COUNTS, obj.toString()).apply()
    }

    fun getHistory(): List<Long> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getLong(i))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(history: List<Long>) {
        val arr = JSONArray()
        history.take(MAX_HISTORY).forEach { arr.put(it) }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun getPlaylists(): List<Playlist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id", UUID.randomUUID().toString())
                    val name = obj.optString("name", "Playlist")
                    val idsArr = obj.optJSONArray("songIds") ?: JSONArray()
                    val songIds = buildList {
                        for (j in 0 until idsArr.length()) {
                            add(idsArr.getLong(j))
                        }
                    }
                    add(Playlist(id = id, name = name, songIds = songIds))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePlaylists(playlists: List<Playlist>) {
        val arr = JSONArray()
        playlists.forEach { playlist ->
            val obj = JSONObject().apply {
                put("id", playlist.id)
                put("name", playlist.name)
                val idsArr = JSONArray()
                playlist.songIds.forEach { idsArr.put(it) }
                put("songIds", idsArr)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    companion object {
        private const val KEY_RATINGS = "ratings_json"
        private const val KEY_PLAY_COUNTS = "play_counts_json"
        private const val KEY_HISTORY = "history_json"
        private const val KEY_PLAYLISTS = "playlists_json"
        private const val MAX_HISTORY = 200
    }
}
