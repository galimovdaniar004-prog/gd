package com.example.music.ui

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.music.ui.MusicItem

class PlaylistManager(private val context: Context) {

    private val sharedPrefs: SharedPreferences = context.getSharedPreferences("music_app_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    // Сохранить все плейлисты
    fun savePlaylists(playlists: List<Playlist>) {
        val json = gson.toJson(playlists)
        sharedPrefs.edit().putString("playlists", json).apply()
    }

    // Загрузить все плейлисты
    fun loadPlaylists(): MutableList<Playlist> {
        val json = sharedPrefs.getString("playlists", "[]")
        val type = object : TypeToken<MutableList<Playlist>>() {}.type
        return gson.fromJson(json, type)
    }

    // Создать новый плейлист
    fun createPlaylist(name: String): Playlist {
        val playlists = loadPlaylists().toMutableList()
        val newPlaylist = Playlist(name = name)
        playlists.add(newPlaylist)
        savePlaylists(playlists)
        return newPlaylist
    }

    // Добавить трек в плейлист
    fun addSongToPlaylist(playlistId: Long, song: MusicItem) {
        val playlists = loadPlaylists().toMutableList()
        val index = playlists.indexOfFirst { it.id == playlistId }

        if (index != -1) {
            val playlist = playlists[index]
            if (!playlist.songs.any { it.path == song.path }) {
                playlist.songs.add(song)
                playlists[index] = playlist
                savePlaylists(playlists)
            }
        }
    }

    // Удалить трек из плейлиста
    fun removeSongFromPlaylist(playlistId: Long, song: MusicItem) {
        val playlists = loadPlaylists().toMutableList()
        val index = playlists.indexOfFirst { it.id == playlistId }

        if (index != -1) {
            val playlist = playlists[index]
            playlist.songs.removeAll { it.path == song.path }
            playlists[index] = playlist
            savePlaylists(playlists)
        }
    }

    // Проверить, есть ли трек в плейлисте
    fun isSongInPlaylist(playlistId: Long, song: MusicItem): Boolean {
        val playlist = getPlaylist(playlistId)
        return playlist?.songs?.any { it.path == song.path } ?: false
    }

    // Получить все плейлисты
    fun getAllPlaylists(): MutableList<Playlist> {
        return loadPlaylists()
    }

    // Получить плейлист по ID
    fun getPlaylist(id: Long): Playlist? {
        return loadPlaylists().find { it.id == id }
    }

    // Удалить плейлист
    fun deletePlaylist(id: Long) {
        val playlists = loadPlaylists().toMutableList()
        playlists.removeAll { it.id == id }
        savePlaylists(playlists)
    }
}