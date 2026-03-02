package com.example.music

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.music.ui.FavoritesManager
import com.example.music.ui.MusicItem
import com.example.music.ui.Playlist
import com.example.music.ui.PlaylistActivity
import com.example.music.ui.PlaylistManager
import java.io.Serializable

class MainActivity : AppCompatActivity() {

    private val REQUEST_PERMISSION = 100

    // Списки
    private var allSongsList = mutableListOf<MusicItem>()
    private var favoriteSongsList = mutableListOf<MusicItem>()
    private var playlistsList = mutableListOf<Playlist>()

    // UI элементы
    private lateinit var statusText: TextView
    private lateinit var listView: ListView
    private lateinit var btnAllSongs: Button
    private lateinit var btnFavorites: Button
    private lateinit var btnPlaylists: Button
    private lateinit var btnCreatePlaylist: Button

    // Менеджеры
    private lateinit var playlistManager: PlaylistManager
    private lateinit var favoritesManager: FavoritesManager

    // Состояние текущей вкладки (0 - все треки, 1 - избранное, 2 - плейлисты)
    private var currentTab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Инициализация UI
        statusText = findViewById(R.id.statusText)
        listView = findViewById(R.id.listView)
        btnAllSongs = findViewById(R.id.btnAllSongs)
        btnFavorites = findViewById(R.id.btnFavorites)
        btnPlaylists = findViewById(R.id.btnPlaylists)
        btnCreatePlaylist = findViewById(R.id.btnCreatePlaylist)

        // Инициализация менеджеров
        playlistManager = PlaylistManager(this)
        favoritesManager = FavoritesManager(this)

        // Загрузка плейлистов
        playlistsList = playlistManager.getAllPlaylists()

        // Настройка кнопок навигации
        setupNavigationButtons()

        // Настройка кнопки создания плейлиста
        setupCreatePlaylistButton()

        // Проверка разрешений
        checkPermissions()
    }

    private fun setupNavigationButtons() {
        btnAllSongs.setOnClickListener {
            currentTab = 0
            updateButtonStyles()
            updateCreateButtonVisibility()
            displayMusicList(allSongsList)
            statusText.text = "Все треки: ${allSongsList.size}"
        }

        btnFavorites.setOnClickListener {
            currentTab = 1
            updateButtonStyles()
            updateCreateButtonVisibility()
            loadFavorites()
        }

        btnPlaylists.setOnClickListener {
            currentTab = 2
            updateButtonStyles()
            updateCreateButtonVisibility()
            displayPlaylistsList(playlistsList)
            statusText.text = "Плейлисты: ${playlistsList.size}"
        }
    }

    private fun setupCreatePlaylistButton() {
        btnCreatePlaylist.setOnClickListener {
            showCreatePlaylistDialog()
        }
    }

    private fun updateCreateButtonVisibility() {
        btnCreatePlaylist.visibility = if (currentTab == 2) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun updateButtonStyles() {
        btnAllSongs.setBackgroundColor(getColor(android.R.color.darker_gray))
        btnFavorites.setBackgroundColor(getColor(android.R.color.darker_gray))
        btnPlaylists.setBackgroundColor(getColor(android.R.color.darker_gray))

        // Подсветка активной вкладки
        when (currentTab) {
            0 -> btnAllSongs.setBackgroundColor(getColor(android.R.color.holo_green_dark))
            1 -> btnFavorites.setBackgroundColor(getColor(android.R.color.holo_green_dark))
            2 -> btnPlaylists.setBackgroundColor(getColor(android.R.color.holo_green_dark))
        }
    }


    private fun displayMusicList(list: List<MusicItem>) {
        val displayList = list.map { "${it.artist} - ${it.title}" }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            displayList
        )
        listView.adapter = adapter

        listView.setOnItemClickListener { _, _, position, _ ->
            val musicItem = list[position]

            val intent = Intent(this, PlayerActivity::class.java).apply {
                putExtra("song_list", ArrayList(list))
                putExtra("current_index", position)
                putExtra("song_path", musicItem.path)
                putExtra("song_title", musicItem.title)
                putExtra("song_artist", musicItem.artist)
            }
            startActivity(intent)
        }
    }

    private fun displayPlaylistsList(playlists: List<Playlist>) {
        val displayList = playlists.map { it.name }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            displayList
        )
        listView.adapter = adapter

        // Обработка нажатия на плейлист
        listView.setOnItemClickListener { _, _, position, _ ->
            val playlist = playlists[position]

            val intent = Intent(this, PlaylistActivity::class.java).apply {
                putExtra("playlist_id", playlist.id)
                putExtra("playlist_name", playlist.name)
            }
            startActivity(intent)
        }

        // Долгое нажатие для удаления плейлиста
        listView.setOnItemLongClickListener { _, _, position, _ ->
            showDeletePlaylistDialog(playlists[position])
            true
        }
    }


    private fun showCreatePlaylistDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Создать новый плейлист")

        val input = android.widget.EditText(this)
        input.hint = "Введите название плейлиста"
        builder.setView(input)

        builder.setPositiveButton("Создать") { _, _ ->
            val playlistName = input.text.toString().trim()
            if (playlistName.isNotEmpty()) {
                createPlaylist(playlistName)
            } else {
                Toast.makeText(this, "Введите название плейлиста", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Отмена", null)
        builder.show()
    }

    private fun showDeletePlaylistDialog(playlist: Playlist) {
        AlertDialog.Builder(this)
            .setTitle("Удалить плейлист")
            .setMessage("Вы уверены, что хотите удалить плейлист '${playlist.name}'?")
            .setPositiveButton("Удалить") { _, _ ->
                deletePlaylist(playlist)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun createPlaylist(name: String) {
        val newPlaylist = playlistManager.createPlaylist(name)
        playlistsList.add(newPlaylist)

        Toast.makeText(this, "Плейлист '$name' создан", Toast.LENGTH_SHORT).show()

        if (currentTab == 2) {
            displayPlaylistsList(playlistsList)
            statusText.text = "Плейлисты: ${playlistsList.size}"
        }
    }

    private fun deletePlaylist(playlist: Playlist) {
        playlistManager.deletePlaylist(playlist.id)
        playlistsList.remove(playlist)

        Toast.makeText(this, "Плейлист '${playlist.name}' удален", Toast.LENGTH_SHORT).show()

        displayPlaylistsList(playlistsList)
        statusText.text = "Плейлисты: ${playlistsList.size}"
    }


    private fun loadFavorites() {
        favoriteSongsList = favoritesManager.getFavorites()

        if (favoriteSongsList.isEmpty()) {
            statusText.text = "Избранное: 0 треков"
            listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, emptyList<String>())
            Toast.makeText(this, "Нет избранных треков", Toast.LENGTH_SHORT).show()
        } else {
            displayMusicList(favoriteSongsList)
            statusText.text = "Избранное: ${favoriteSongsList.size} треков"
        }
    }


    private fun checkPermissions() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        when {
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED -> {
                statusText.text = "Загрузка музыки..."
                loadMusicFiles()
            }
            ActivityCompat.shouldShowRequestPermissionRationale(this, permission) -> {
                statusText.text = "Разрешение необходимо для доступа к музыке"
                showPermissionDialog()
            }
            else -> {
                ActivityCompat.requestPermissions(this, arrayOf(permission), REQUEST_PERMISSION)
            }
        }
    }

    private fun showPermissionDialog() {
        Toast.makeText(this, "Для работы приложения требуется доступ к музыкальным файлам", Toast.LENGTH_LONG).show()
        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    Manifest.permission.READ_MEDIA_AUDIO
                else
                    Manifest.permission.READ_EXTERNAL_STORAGE
            ),
            REQUEST_PERMISSION
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            REQUEST_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    statusText.text = "Загрузка музыки..."
                    loadMusicFiles()
                } else {
                    statusText.text = "Нет разрешения на чтение музыки"
                    Toast.makeText(this, "Нет разрешения на чтение музыки", Toast.LENGTH_LONG).show()
                    loadTestData()
                }
            }
        }
    }

    private fun loadMusicFiles() {
        allSongsList.clear()

        val projection = arrayOf(
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DATA
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            null
        )?.use { cursor ->
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val pathColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

            while (cursor.moveToNext()) {
                val title = cursor.getString(titleColumn)
                val artist = cursor.getString(artistColumn) ?: "Неизвестный исполнитель"
                val path = cursor.getString(pathColumn)

                allSongsList.add(MusicItem(title, artist, path))
            }
        }

        if (allSongsList.isEmpty()) {
            statusText.text = "Музыкальные файлы не найдены"
            Toast.makeText(this, "Музыкальные файлы не найдены", Toast.LENGTH_SHORT).show()
            loadTestData()
        } else {
            statusText.text = "Найдено ${allSongsList.size} треков"
            displayMusicList(allSongsList)
        }
    }

    private fun loadTestData() {
        allSongsList = mutableListOf(
            MusicItem("Bohemian Rhapsody", "Queen", "/storage/emulated/0/Music/song1.mp3"),
            MusicItem("Imagine", "John Lennon", "/storage/emulated/0/Music/song2.mp3"),
            MusicItem("Billie Jean", "Michael Jackson", "/storage/emulated/0/Music/song3.mp3"),
            MusicItem("Shape of You", "Ed Sheeran", "/storage/emulated/0/Music/song4.mp3"),
            MusicItem("Blinding Lights", "The Weeknd", "/storage/emulated/0/Music/song5.mp3")
        )
        statusText.text = "Тестовые данные (${allSongsList.size} треков)"
        displayMusicList(allSongsList)
    }

    override fun onResume() {
        super.onResume()
        // Обновляем список плейлистов при возвращении в MainActivity
        playlistsList = playlistManager.getAllPlaylists()

        // Обновляем отображение в зависимости от текущей вкладки
        when (currentTab) {
            1 -> loadFavorites()
            2 -> {
                displayPlaylistsList(playlistsList)
                statusText.text = "Плейлисты: ${playlistsList.size}"
                updateCreateButtonVisibility()  // Показываем кнопку создания
            }
        }
    }
}