package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import android.widget.Toast
import com.example.data.entity.TrackEntity
import com.example.data.TrackRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URL
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.random.Random

enum class PlaybackState {
    IDLE, BUFFERING, PLAYING, PAUSED, COMPLETED, ERROR
}

object MediaManager {
    private const val TAG = "MediaManager"

    private var mediaPlayer: MediaPlayer? = null
    private val coroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    // Playlist state
    private val _playlist = MutableStateFlow<List<TrackEntity>>(emptyList())
    val playlist: StateFlow<List<TrackEntity>> = _playlist.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _currentTrack = MutableStateFlow<TrackEntity?>(null)
    val currentTrack: StateFlow<TrackEntity?> = _currentTrack.asStateFlow()

    fun updateCurrentTrackFavoriteStatus(trackId: String, isFavorite: Boolean) {
        if (_currentTrack.value?.id == trackId) {
            _currentTrack.value = _currentTrack.value?.copy(isFavorite = isFavorite)
        }
    }

    private val _playbackState = MutableStateFlow(PlaybackState.IDLE)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    // Control options
    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _isRepeat = MutableStateFlow(false)
    val isRepeat: StateFlow<Boolean> = _isRepeat.asStateFlow()

    // Download tracks progress tracking
    private val _downloadingIds = MutableStateFlow<Map<String, Int>>(emptyMap()) // trackId -> progress %
    val downloadingIds: StateFlow<Map<String, Int>> = _downloadingIds.asStateFlow()

    private var repository: TrackRepository? = null

    fun initialize(context: Context, trackRepository: TrackRepository) {
        this.repository = trackRepository
        setupMediaPlayer(context)
    }

    private fun setupMediaPlayer(context: Context) {
        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setOnPreparedListener { mp ->
                    _playbackState.value = PlaybackState.PLAYING
                    _duration.value = mp.duration.toLong()
                    mp.start()
                    startProgressUpdate()
                    updateRepositoryLastPlayed()
                }
                setOnCompletionListener {
                    _playbackState.value = PlaybackState.COMPLETED
                    stopProgressUpdate()
                    if (_isRepeat.value) {
                        playTrackAtIndex(_currentIndex.value, context)
                    } else {
                        playNext(context)
                    }
                }
                setOnErrorListener { mp, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    _playbackState.value = PlaybackState.ERROR
                    stopProgressUpdate()
                    Toast.makeText(context, "Playback error: High-Fidelity stream lost. Retrying...", Toast.LENGTH_SHORT).show()
                    true
                }
            }
        }
    }

    private fun updateRepositoryLastPlayed() {
        val track = _currentTrack.value ?: return
        coroutineScope.launch(Dispatchers.IO) {
            repository?.updateLastPlayed(track.id)
        }
    }

    fun playTrack(track: TrackEntity, context: Context, incomingPlaylist: List<TrackEntity> = emptyList()) {
        val fullList = if (incomingPlaylist.isNotEmpty()) incomingPlaylist else listOf(track)
        setupPlaylistAndPlay(fullList, track, context)
    }

    fun setupPlaylistAndPlay(newList: List<TrackEntity>, activeTrack: TrackEntity, context: Context) {
        _playlist.value = newList
        val index = newList.indexOfFirst { it.id == activeTrack.id }
        _currentIndex.value = if (index >= 0) index else 0
        _currentTrack.value = activeTrack
        playTrackAtIndex(_currentIndex.value, context)
    }

    fun playTrackAtIndex(index: Int, context: Context) {
        val list = _playlist.value
        if (list.isEmpty() || index < 0 || index >= list.size) return

        _currentIndex.value = index
        val track = list[index]
        _currentTrack.value = track

        try {
            stopProgressUpdate()
            mediaPlayer?.reset()
            _playbackState.value = PlaybackState.BUFFERING
            _currentPosition.value = 0

            // Check offline storage first
            val localPath = track.localFilePath
            val file = if (localPath != null) File(localPath) else null

            if (track.isDownloaded && file != null && file.exists()) {
                Log.d(TAG, "Playing downloaded offline file: ${file.absolutePath}")
                mediaPlayer?.setDataSource(context, Uri.fromFile(file))
                mediaPlayer?.prepare() // fast preparation for local files
            } else {
                Log.d(TAG, "Streaming online file from url: ${track.audioUrl}")
                mediaPlayer?.setDataSource(track.audioUrl)
                mediaPlayer?.prepareAsync() // non-blocking preparation for network
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking track: ${e.message}", e)
            _playbackState.value = PlaybackState.ERROR
            Toast.makeText(context, "Streaming failed: check network/URL source", Toast.LENGTH_SHORT).show()
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (player.isPlaying) {
            player.pause()
            _playbackState.value = PlaybackState.PAUSED
            stopProgressUpdate()
        } else {
            if (_playbackState.value != PlaybackState.IDLE && _playbackState.value != PlaybackState.ERROR) {
                player.start()
                _playbackState.value = PlaybackState.PLAYING
                startProgressUpdate()
            }
        }
    }

    fun playNext(context: Context) {
        val list = _playlist.value
        if (list.isEmpty()) return

        if (_isShuffle.value) {
            val nextIndex = Random.nextInt(list.size)
            playTrackAtIndex(nextIndex, context)
        } else {
            val nextIndex = (_currentIndex.value + 1) % list.size
            playTrackAtIndex(nextIndex, context)
        }
    }

    fun playPrevious(context: Context) {
        val list = _playlist.value
        if (list.isEmpty()) return

        val prevIndex = if (_currentIndex.value - 1 < 0) {
            list.size - 1
        } else {
            _currentIndex.value - 1
        }
        playTrackAtIndex(prevIndex, context)
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.seekTo(positionMs.toInt())
        _currentPosition.value = positionMs
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
    }

    fun toggleRepeat() {
        _isRepeat.value = !_isRepeat.value
    }

    private fun startProgressUpdate() {
        progressJob?.cancel()
        progressJob = coroutineScope.launch {
            while (isActive) {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        _currentPosition.value = mp.currentPosition.toLong()
                    }
                }
                delay(1000)
            }
        }
    }

    private fun stopProgressUpdate() {
        progressJob?.cancel()
        progressJob = null
    }

    // Modern download engine
    fun downloadTrackAsync(context: Context, track: TrackEntity) {
        if (_downloadingIds.value.containsKey(track.id)) {
            Toast.makeText(context, "Already downloading ${track.title}", Toast.LENGTH_SHORT).show()
            return
        }

        // Update UI map
        _downloadingIds.value = _downloadingIds.value + (track.id to 0)

        coroutineScope.launch(Dispatchers.IO) {
            try {
                val client = OkHttpClient.Builder().build()
                val request = Request.Builder().url(track.audioUrl).build()
                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    throw Exception("Server connection failed with code ${response.code}")
                }

                val body = response.body ?: throw Exception("Null response stream")
                val totalBytes = body.contentLength()
                val inputStream = body.byteStream()

                // Ensure downloads directory exists
                val downloadsDir = File(context.filesDir, "downloads")
                if (!downloadsDir.exists()) downloadsDir.mkdirs()

                // Generate a safe local file name matching the hash of ID
                val destFile = File(downloadsDir, "track_${track.id}.mp3")
                val outputStream = FileOutputStream(destFile)

                val buffer = ByteArray(8192)
                var bytesRead: Int
                var totalBytesRead = 0L

                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                    totalBytesRead += bytesRead
                    if (totalBytes > 0) {
                        val progressPercent = ((totalBytesRead * 100) / totalBytes).toInt()
                        // Throttle state update
                        withContext(Dispatchers.Main) {
                            _downloadingIds.value = _downloadingIds.value + (track.id to progressPercent)
                        }
                    }
                }

                outputStream.flush()
                outputStream.close()
                inputStream.close()

                // Perfect! Save to DB
                repository?.markAsDownloaded(track.id, destFile.absolutePath)

                // Update current playing identity if it matches
                withContext(Dispatchers.Main) {
                    _downloadingIds.value = _downloadingIds.value - track.id
                    if (_currentTrack.value?.id == track.id) {
                        _currentTrack.value = _currentTrack.value?.copy(
                            isDownloaded = true,
                            localFilePath = destFile.absolutePath
                        )
                    }

                    // Update playlist list so it has the downloaded offline attributes loaded
                    val updatedPlaylist = _playlist.value.map {
                        if (it.id == track.id) {
                            it.copy(isDownloaded = true, localFilePath = destFile.absolutePath)
                        } else it
                    }
                    _playlist.value = updatedPlaylist

                    Toast.makeText(context, "${track.title} downloaded and saved offline!", Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                Log.e(TAG, "Audio download failed", e)
                withContext(Dispatchers.Main) {
                    _downloadingIds.value = _downloadingIds.value - track.id
                    Toast.makeText(context, "Download failed: ${e.localizedMessage ?: "No connection"}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Delete matching downloaded files and clear status
    fun deleteDownload(context: Context, track: TrackEntity) {
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val localPath = track.localFilePath
                if (localPath != null) {
                    val file = File(localPath)
                    if (file.exists()) {
                        file.delete()
                    }
                }
                repository?.deleteDownload(track.id)

                withContext(Dispatchers.Main) {
                    if (_currentTrack.value?.id == track.id) {
                        _currentTrack.value = _currentTrack.value?.copy(
                            isDownloaded = false,
                            localFilePath = null
                        )
                    }
                    val updatedPlaylist = _playlist.value.map {
                        if (it.id == track.id) {
                            it.copy(isDownloaded = false, localFilePath = null)
                        } else it
                    }
                    _playlist.value = updatedPlaylist
                    Toast.makeText(context, "Deleted downloaded file offline", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Deletion error", e)
            }
        }
    }

    fun release() {
        stopProgressUpdate()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
