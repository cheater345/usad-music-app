package com.example.data

import com.example.data.dao.TrackDao
import com.example.data.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

class TrackRepository(private val trackDao: TrackDao) {

    val allTracks: Flow<List<TrackEntity>> = trackDao.getAllTracksFlow()
    val downloadedTracks: Flow<List<TrackEntity>> = trackDao.getDownloadedTracksFlow()
    val favoriteTracks: Flow<List<TrackEntity>> = trackDao.getFavoriteTracksFlow()
    val recentlyPlayed: Flow<List<TrackEntity>> = trackDao.getRecentlyPlayedFlow()

    suspend fun getTrackById(id: String): TrackEntity? = trackDao.getTrackById(id)

    suspend fun insertTrack(track: TrackEntity) {
        trackDao.insertTrack(track)
    }

    suspend fun updateTrack(track: TrackEntity) {
        trackDao.updateTrack(track)
    }

    suspend fun deleteTrack(track: TrackEntity) {
        trackDao.deleteTrack(track)
    }

    suspend fun toggleFavorite(id: String, isFavoriteOnBeforeToggle: Boolean) {
        trackDao.updateFavoriteStatus(id, !isFavoriteOnBeforeToggle)
    }

    suspend fun markAsDownloaded(id: String, localPath: String) {
        trackDao.updateDownloadStatus(id, true, localPath)
    }

    suspend fun deleteDownload(id: String) {
        trackDao.updateDownloadStatus(id, false, null)
    }

    suspend fun updateLastPlayed(id: String) {
        val currentTrack = trackDao.getTrackById(id)
        if (currentTrack != null) {
            trackDao.updateTrack(currentTrack.copy(lastPlayedTime = System.currentTimeMillis()))
        }
    }
}
