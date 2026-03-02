package com.example.music.ui

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.music.ui.MusicItem

class FavoritesManager(private val context: Context) {

    private val sharedPrefs: SharedPreferences = context.getSharedPreferences("music_app_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    // Сохраняем избранные треки
    fun saveFavorites(favorites: List<MusicItem>) {
        val json = gson.toJson(favorites)
        sharedPrefs.edit().putString("favorites", json).apply()
    }

    // Загружаем избранные треки
    fun loadFavorites(): MutableList<MusicItem> {
        val json = sharedPrefs.getString("favorites", "[]")
        val type = object : TypeToken<MutableList<MusicItem>>() {}.type
        return gson.fromJson(json, type)
    }

    // Добавляем трек в избранное
    fun addToFavorites(song: MusicItem) {
        val favorites = loadFavorites().toMutableList()
        if (!favorites.any { it.path == song.path }) {
            favorites.add(song)
            saveFavorites(favorites)
        }
    }

    // Удаляем трек из избранного
    fun removeFromFavorites(song: MusicItem) {
        val favorites = loadFavorites().toMutableList()
        favorites.removeAll { it.path == song.path }
        saveFavorites(favorites)
    }

    // Проверяем, есть ли трек в избранном
    fun isFavorite(song: MusicItem): Boolean {
        return loadFavorites().any { it.path == song.path }
    }

    // Получаем все избранные треки
    fun getFavorites(): MutableList<MusicItem> {
        return loadFavorites()
    }
}