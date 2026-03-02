package com.example.music.ui

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.music.R
import com.example.music.PlayerActivity

class PlaylistActivity : AppCompatActivity() {

    private lateinit var playlistName: TextView
    private lateinit var listView: ListView
    private lateinit var manager: PlaylistManager

    private var playlistId: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playlist)

        playlistName = findViewById(R.id.playlistName)
        listView = findViewById(R.id.listView)

        manager = PlaylistManager(this)

        playlistId = intent.getLongExtra("playlist_id", 0)
        val name = intent.getStringExtra("playlist_name") ?: "Плейлист"

        playlistName.text = name
        loadPlaylist()
    }

    private fun loadPlaylist() {
        val playlist = manager.getPlaylist(playlistId)

        if (playlist == null) {
            Toast.makeText(this, "Плейлист не найден", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val songs = playlist.songs

        if (songs.isEmpty()) {
            Toast.makeText(this, "Плейлист пуст", Toast.LENGTH_SHORT).show()
        }

        val displayList = songs.map { "${it.artist} - ${it.title}" }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            displayList
        )
        listView.adapter = adapter

        listView.setOnItemClickListener { _, _, position, _ ->
            val song = songs[position]

            val intent = Intent(this, PlayerActivity::class.java).apply {
                putExtra("song_list", ArrayList(songs))
                putExtra("current_index", position)
                putExtra("song_path", song.path)
                putExtra("song_title", song.title)
                putExtra("song_artist", song.artist)
            }
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadPlaylist()
    }
}