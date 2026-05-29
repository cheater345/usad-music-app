package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.TrackRepository
import com.example.data.entity.TrackEntity
import com.example.media.GeminiHelper
import com.example.media.MediaManager
import com.example.media.PresetCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = TrackRepository(database.trackDao())

    // Expose database flows
    val allTracks: StateFlow<List<TrackEntity>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedTracks: StateFlow<List<TrackEntity>> = repository.downloadedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<TrackEntity>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<TrackEntity>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Navigation and player integrations
    val currentPlayingTrack = MediaManager.currentTrack
    val playbackState = MediaManager.playbackState
    val currentPosition = MediaManager.currentPosition
    val duration = MediaManager.duration
    val currentPlaylist = MediaManager.playlist
    val downloadingProgress = MediaManager.downloadingIds

    // Search and dynamic discovery states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<TrackEntity>>(emptyList())
    val searchResults = _searchResults.asStateFlow()

    private val _isSearchingAI = MutableStateFlow(false)
    val isSearchingAI = _isSearchingAI.asStateFlow()

    init {
        // Initialize global MediaManager with context and repository
        MediaManager.initialize(application.applicationContext, repository)
        preseedCatalogIfNeeded()
    }

    private fun preseedCatalogIfNeeded() {
        viewModelScope.launch(Dispatchers.IO) {
            // Check if db is empty
            val matches = repository.getTrackById(PresetCatalog.presets.first().id)
            if (matches == null) {
                // Preseed
                PresetCatalog.presets.forEach {
                    repository.insertTrack(it)
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }

        // Live filter local items matching title/artist
        viewModelScope.launch(Dispatchers.IO) {
            val queryLower = query.lowercase().trim()
            val filtered = allTracks.value.filter {
                it.title.lowercase().contains(queryLower) ||
                        it.artist.lowercase().contains(queryLower) ||
                        it.album.lowercase().contains(queryLower)
            }
            withContext(Dispatchers.Main) {
                _searchResults.value = filtered
            }
        }
    }

    fun askAIDJ(prompt: String) {
        if (prompt.isBlank()) return
        _isSearchingAI.value = true
        onSearchQueryChanged(prompt)

        viewModelScope.launch {
            try {
                val results = GeminiHelper.getRecommendations(prompt)
                // Insert discovered AI recommendations into room so they can be favorited/downloaded too
                withContext(Dispatchers.IO) {
                    results.forEach {
                        repository.insertTrack(it)
                    }
                }
                _searchResults.value = results
            } catch (e: Exception) {
                _searchResults.value = emptyList()
            } finally {
                _isSearchingAI.value = false
            }
        }
    }

    fun addCustomTrack(title: String, artist: String, album: String, url: String) {
        if (title.isBlank() || url.isBlank()) return
        val newTrack = TrackEntity(
            id = "custom_${System.currentTimeMillis()}",
            title = title,
            artist = if (artist.isBlank()) "Unknown Artist" else artist,
            album = if (album.isBlank()) "Custom Stream" else album,
            audioUrl = url,
            imageUrl = "https://picsum.photos/400/400?sig=${System.currentTimeMillis() % 100}",
            isDownloaded = false,
            localFilePath = null,
            isFavorite = false
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertTrack(newTrack)
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            // If downloaded, delete file first
            MediaManager.deleteDownload(getApplication(), track)
            repository.deleteTrack(track)
        }
    }

    // Media Control Interface pass-throughs
    fun playTrack(track: TrackEntity, customList: List<TrackEntity> = emptyList()) {
        MediaManager.playTrack(track, getApplication(), customList)
    }

    fun togglePlayPause() {
        MediaManager.togglePlayPause()
    }

    fun playNext() {
        MediaManager.playNext(getApplication())
    }

    fun playPrevious() {
        MediaManager.playPrevious(getApplication())
    }

    fun seekTo(positionMs: Long) {
        MediaManager.seekTo(positionMs)
    }

    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleFavorite(track.id, track.isFavorite)
            // Update currently playing identity if it matches the toggled song
            withContext(Dispatchers.Main) {
                MediaManager.updateCurrentTrackFavoriteStatus(track.id, !track.isFavorite)
            }
        }
    }

    fun downloadTrack(track: TrackEntity) {
        MediaManager.downloadTrackAsync(getApplication(), track)
    }

    fun deleteDownload(track: TrackEntity) {
        MediaManager.deleteDownload(getApplication(), track)
    }
}
