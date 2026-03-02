package com.example.music.ui

import java.io.Serializable
import com.example.music.ui.MusicItem

data class Playlist(
    val id: Long = System.currentTimeMillis(),  // уникальный ID
    val name: String,                           // название плейлиста
    val songs: MutableList<MusicItem> = mutableListOf(),  // список треков
    val createdAt: Long = System.currentTimeMillis()      // дата создания
) : Serializable