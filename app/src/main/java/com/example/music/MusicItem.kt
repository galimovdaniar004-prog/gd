package com.example.music.ui

import java.io.Serializable

data class MusicItem(
    val title: String,
    val artist: String,
    val path: String
) : Serializable