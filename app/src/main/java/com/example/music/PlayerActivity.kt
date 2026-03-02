package com.example.music

import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.music.ui.FavoritesManager
import com.example.music.ui.MusicItem
import com.example.music.ui.PlaylistManager
import java.io.IOException

class PlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SONG_PATH = "song_path"
        const val EXTRA_SONG_TITLE = "song_title"
        const val EXTRA_ARTIST = "song_artist"
        const val EXTRA_SONG_LIST = "song_list"
        const val EXTRA_CURRENT_INDEX = "current_index"
    }

    // UI элементы
    private lateinit var albumArt: ImageView
    private lateinit var songTitle: TextView
    private lateinit var artistName: TextView
    private lateinit var currentTime: TextView
    private lateinit var totalTime: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnPrevious: ImageButton
    private lateinit var btnNext: ImageButton
    private lateinit var btnShuffle: ImageButton
    private lateinit var btnRepeat: ImageButton
    private lateinit var btnFavorite: ImageButton
    private lateinit var btnAddToPlaylist: ImageButton

    // MediaPlayer
    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying = false
    private var isShuffle = false
    private var isRepeat = false
    private var isFavorite = false

    // Список треков
    private var songList = mutableListOf<MusicItem>()
    private var currentIndex = 0

    // Менеджеры
    private lateinit var playlistManager: PlaylistManager
    private lateinit var favoritesManager: FavoritesManager

    // Handler для обновления UI
    private val handler = Handler(Looper.getMainLooper())
    private val updateSeekBar = object : Runnable {
        override fun run() {
            try {
                mediaPlayer?.let { player ->
                    if (player.isPlaying) {
                        val currentPos = player.currentPosition
                        seekBar.progress = currentPos
                        currentTime.text = formatTime(currentPos)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        // Инициализация менеджеров
        playlistManager = PlaylistManager(this)
        favoritesManager = FavoritesManager(this)

        initViews()
        setupListeners()

        // полуаем данные из INTENT
        getDataFromIntent()

        // Загружаем текущий трек
        if (songList.isNotEmpty()) {
            loadSong(currentIndex)
        } else {
            Toast.makeText(this, "Список треков пуст", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun initViews() {
        albumArt = findViewById(R.id.albumArt)
        songTitle = findViewById(R.id.songTitle)
        artistName = findViewById(R.id.artistName)
        currentTime = findViewById(R.id.currentTime)
        totalTime = findViewById(R.id.totalTime)
        seekBar = findViewById(R.id.seekBar)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnPrevious = findViewById(R.id.btnPrevious)
        btnNext = findViewById(R.id.btnNext)
        btnShuffle = findViewById(R.id.btnShuffle)
        btnRepeat = findViewById(R.id.btnRepeat)
        btnFavorite = findViewById(R.id.btnFavorite)
        btnAddToPlaylist = findViewById(R.id.btnAddToPlaylist)

        // Устанавливаем заглушку для обложки
        albumArt.setImageResource(R.drawable.album_placeholder)
    }

    private fun setupListeners() {
        btnPlayPause.setOnClickListener {
            if (isPlaying) {
                pauseMusic()
            } else {
                playMusic()
            }
        }

        btnPrevious.setOnClickListener {
            playPreviousSong()
        }

        btnNext.setOnClickListener {
            playNextSong()
        }

        btnShuffle.setOnClickListener {
            isShuffle = !isShuffle
            updateShuffleButton()
        }

        btnRepeat.setOnClickListener {
            isRepeat = !isRepeat
            updateRepeatButton()
        }

        btnFavorite.setOnClickListener {
            toggleFavorite()
        }

        btnAddToPlaylist.setOnClickListener {
            showPlaylistDialog()
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    mediaPlayer?.seekTo(progress)
                    currentTime.text = formatTime(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                handler.removeCallbacks(updateSeekBar)
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                handler.post(updateSeekBar)
            }
        })
    }

    private fun getDataFromIntent() {
        // Проверяем есть ли список треков
        if (intent.hasExtra(EXTRA_SONG_LIST)) {
            songList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                @Suppress("UNCHECKED_CAST")
                (intent.getSerializableExtra(EXTRA_SONG_LIST, ArrayList::class.java) as? ArrayList<MusicItem>)?.toMutableList()
            } else {
                @Suppress("DEPRECATION", "UNCHECKED_CAST")
                (intent.getSerializableExtra(EXTRA_SONG_LIST) as? ArrayList<MusicItem>)?.toMutableList()
            } ?: mutableListOf()

            currentIndex = intent.getIntExtra(EXTRA_CURRENT_INDEX, 0)

            Log.d("PlayerActivity", "Получен список из ${songList.size} треков")
            if (songList.isNotEmpty()) {
                Log.d("PlayerActivity", "Первый трек: ${songList[0].title}, путь: ${songList[0].path}")
            }
        } else {
            // Получаем одиночный трек
            val path = intent.getStringExtra(EXTRA_SONG_PATH) ?: ""
            val title = intent.getStringExtra(EXTRA_SONG_TITLE) ?: "Неизвестный трек"
            val artist = intent.getStringExtra(EXTRA_ARTIST) ?: "Неизвестный исполнитель"

            Log.d("PlayerActivity", "Получен одиночный трек: $title, путь: $path")

            if (path.isNotEmpty()) {
                songList.add(MusicItem(title, artist, path))
                currentIndex = 0
            } else {
                Toast.makeText(this, "Путь к файлу не указан", Toast.LENGTH_LONG).show()
            }
        }

        // Обновляем UI с информацией о треке
        if (songList.isNotEmpty()) {
            val currentSong = songList[currentIndex]
            songTitle.text = currentSong.title
            artistName.text = currentSong.artist
        }
    }

    private fun loadSong(index: Int) {
        if (songList.isEmpty() || index !in songList.indices) {
            Toast.makeText(this, "Ошибка загрузки трека", Toast.LENGTH_SHORT).show()
            return
        }

        val song = songList[index]
        currentIndex = index

        // Обновляем UI
        songTitle.text = song.title
        artistName.text = song.artist

        // Проверяем избранное
        isFavorite = favoritesManager.isFavorite(song)
        updateFavoriteButton()

        // Воспроизводим
        playSongFromPath(song.path)
    }

    private fun playSongFromPath(path: String) {
        try {
            mediaPlayer?.release()
            mediaPlayer = null

            // Проверяем путь
            if (path.isEmpty()) {
                Toast.makeText(this, "Путь к файлу пуст", Toast.LENGTH_LONG).show()
                return
            }

            Log.d("PlayerActivity", "Пытаемся воспроизвести: $path")

            // Создаем новый MediaPlayer
            mediaPlayer = MediaPlayer().apply {
                try {
                    setDataSource(path)
                    prepareAsync()

                    setOnPreparedListener { mp ->
                        seekBar.max = mp.duration
                        totalTime.text = formatTime(mp.duration)
                        playMusic()
                    }

                    setOnCompletionListener {
                        if (isRepeat) {
                            seekTo(0)
                            start()
                        } else {
                            playNextSong()
                        }
                    }

                    setOnErrorListener { mp, what, extra ->
                        val errorMsg = "Ошибка воспроизведения (код: $what)"
                        Log.e("PlayerActivity", errorMsg)
                        Toast.makeText(this@PlayerActivity, errorMsg, Toast.LENGTH_SHORT).show()
                        true
                    }

                } catch (e: IOException) {
                    Log.e("PlayerActivity", "IOException: ${e.message}")
                    Toast.makeText(this@PlayerActivity, "Файл не найден или поврежден", Toast.LENGTH_LONG).show()
                }
            }

        } catch (e: Exception) {
            Log.e("PlayerActivity", "Ошибка: ${e.message}")
            Toast.makeText(this, "Ошибка загрузки файла: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun playMusic() {
        try {
            mediaPlayer?.let { player ->
                if (!player.isPlaying) {
                    player.start()
                    isPlaying = true
                    btnPlayPause.setImageResource(R.drawable.ic_pause)
                    handler.post(updateSeekBar)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun pauseMusic() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.pause()
                    isPlaying = false
                    btnPlayPause.setImageResource(R.drawable.ic_play)
                    handler.removeCallbacks(updateSeekBar)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun playNextSong() {
        if (songList.isEmpty()) return

        val nextIndex = if (isShuffle) {
            (songList.indices).random()
        } else {
            (currentIndex + 1) % songList.size
        }

        loadSong(nextIndex)
    }

    private fun playPreviousSong() {
        if (songList.isEmpty()) return

        val prevIndex = if (isShuffle) {
            (songList.indices).random()
        } else {
            if (currentIndex - 1 < 0) songList.size - 1 else currentIndex - 1
        }

        loadSong(prevIndex)
    }

    private fun toggleFavorite() {
        val currentSong = songList[currentIndex]

        isFavorite = if (isFavorite) {
            favoritesManager.removeFromFavorites(currentSong)
            false
        } else {
            favoritesManager.addToFavorites(currentSong)
            true
        }

        updateFavoriteButton()
        Toast.makeText(this, if (isFavorite) "Добавлено в избранное" else "Удалено из избранного", Toast.LENGTH_SHORT).show()
    }

    private fun showPlaylistDialog() {
        val playlists = playlistManager.getAllPlaylists()

        if (playlists.isEmpty()) {
            Toast.makeText(this, "Сначала создайте плейлист", Toast.LENGTH_SHORT).show()
            return
        }

        val playlistNames = playlists.map { it.name }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Добавить в плейлист")
            .setItems(playlistNames) { _, which ->
                val selectedPlaylist = playlists[which]
                val currentSong = songList[currentIndex]

                if (playlistManager.isSongInPlaylist(selectedPlaylist.id, currentSong)) {
                    Toast.makeText(this, "Трек уже в плейлисте", Toast.LENGTH_SHORT).show()
                } else {
                    playlistManager.addSongToPlaylist(selectedPlaylist.id, currentSong)
                    Toast.makeText(this, "Добавлено в '${selectedPlaylist.name}'", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun updateShuffleButton() {
        btnShuffle.setColorFilter(if (isShuffle) android.graphics.Color.GREEN else android.graphics.Color.GRAY)
    }

    private fun updateRepeatButton() {
        btnRepeat.setColorFilter(if (isRepeat) android.graphics.Color.GREEN else android.graphics.Color.GRAY)
    }

    private fun updateFavoriteButton() {
        if (isFavorite) {
            btnFavorite.setImageResource(R.drawable.ic_favorite)
            btnFavorite.setColorFilter(android.graphics.Color.GREEN)
        } else {
            btnFavorite.setImageResource(R.drawable.ic_favorite_border)
            btnFavorite.setColorFilter(android.graphics.Color.GRAY)
        }
    }

    private fun formatTime(millis: Int): String {
        if (millis < 0) return "0:00"
        val totalSeconds = millis / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%d:%02d", minutes, seconds)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateSeekBar)
        mediaPlayer?.release()
        mediaPlayer = null
    }

    override fun onPause() {
        super.onPause()
        if (isPlaying) {
            mediaPlayer?.pause()
            btnPlayPause.setImageResource(R.drawable.ic_play)
        }
    }

    override fun onResume() {
        super.onResume()
        if (isPlaying && mediaPlayer != null) {
            btnPlayPause.setImageResource(R.drawable.ic_pause)
            handler.post(updateSeekBar)
        }

        if (songList.isNotEmpty()) {
            val currentSong = songList[currentIndex]
            isFavorite = favoritesManager.isFavorite(currentSong)
            updateFavoriteButton()
        }
    }
}