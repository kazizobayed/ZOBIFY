package com.example.data

import android.net.Uri
import com.example.data.db.FavoriteTrackEntity
import com.example.data.db.PlayHistoryEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackEntity
import com.example.data.db.TrackMetadataOverrideEntity
import com.example.data.db.ZobifyDao
import com.example.model.AudioTrack
import com.example.model.PlaylistUiModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class ZobifyRepository(
    private val dao: ZobifyDao,
    private val scanner: MediaLibraryScanner
) {
    private val scannedTracksFlow = MutableStateFlow<List<AudioTrack>>(emptyList())

    val allTracksFlow: Flow<List<AudioTrack>> = combine(
        scannedTracksFlow,
        dao.observeImportedTracks(),
        dao.observeTrackOverrides()
    ) { scanned, imported, overrides ->
        val overrideMap = overrides.associateBy { it.trackId }
        val importedTracks = imported.map { item ->
            AudioTrack(
                id = item.trackId,
                title = item.title,
                artist = item.artist,
                album = item.album,
                albumId = -1L,
                durationMs = item.durationMs,
                uriString = item.uriString,
                albumArtUriString = null,
                dateAddedSec = item.addedAt / 1000L,
                sizeBytes = 0L,
                mimeType = item.mimeType,
                folderName = "Imported",
                isImported = true
            )
        }
        val merged = (scanned + importedTracks).distinctBy { it.uriString }
        merged.map { track ->
            val ov = overrideMap[track.id]
            if (ov != null) {
                track.copy(
                    title = ov.customTitle?.takeIf { it.isNotBlank() } ?: track.title,
                    artist = ov.customArtist?.takeIf { it.isNotBlank() } ?: track.artist,
                    album = ov.customAlbum?.takeIf { it.isNotBlank() } ?: track.album,
                    hasCustomOverride = true
                )
            } else {
                track
            }
        }
    }

    val favoriteIdsFlow: Flow<Set<Long>> = dao.observeFavoriteIds().map { it.toSet() }

    val playlistsFlow: Flow<List<PlaylistUiModel>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks(),
        allTracksFlow
    ) { playlists, crossRefs, tracks ->
        val trackMap = tracks.associateBy { it.id }
        val refsByPlaylist = crossRefs.groupBy { it.playlistId }
        playlists.map { pl ->
            val plTracks = refsByPlaylist[pl.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { trackMap[it.trackId] }
            PlaylistUiModel(
                id = pl.id,
                name = pl.name,
                description = pl.description,
                createdAt = pl.createdAt,
                tracks = plTracks
            )
        }
    }

    val recentHistoryFlow: Flow<List<AudioTrack>> = combine(
        dao.observePlayHistory(),
        allTracksFlow
    ) { history, tracks ->
        val trackMap = tracks.associateBy { it.id }
        history.sortedByDescending { it.lastPlayedAt }
            .mapNotNull { trackMap[it.trackId] }
            .take(12)
    }

    val mostPlayedFlow: Flow<List<AudioTrack>> = combine(
        dao.observePlayHistory(),
        allTracksFlow
    ) { history, tracks ->
        val trackMap = tracks.associateBy { it.id }
        history.filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .mapNotNull { trackMap[it.trackId] }
            .take(12)
    }

    suspend fun rescanDeviceLibrary(): List<AudioTrack> {
        val found = scanner.scanDeviceAudio()
        scannedTracksFlow.value = found
        return found
    }

    suspend fun importAudioUri(uri: Uri): AudioTrack {
        val entity = scanner.extractImportedTrack(uri)
        dao.insertImportedTrack(entity)
        return AudioTrack(
            id = entity.trackId,
            title = entity.title,
            artist = entity.artist,
            album = entity.album,
            albumId = -1L,
            durationMs = entity.durationMs,
            uriString = entity.uriString,
            albumArtUriString = null,
            dateAddedSec = entity.addedAt / 1000L,
            sizeBytes = 0L,
            mimeType = entity.mimeType,
            folderName = "Imported",
            isImported = true
        )
    }

    suspend fun toggleFavorite(trackId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavorite(trackId)
        } else {
            dao.insertFavorite(FavoriteTrackEntity(trackId = trackId))
        }
    }

    suspend fun createPlaylist(name: String, description: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, name: String, description: String) {
        dao.updatePlaylist(playlistId, name.trim(), description.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylistTracksByPlaylist(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        val pos = dao.getNextPlaylistPosition(playlistId)
        dao.insertPlaylistTrack(
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = trackId,
                position = pos
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        dao.deletePlaylistTrack(playlistId, trackId)
    }

    suspend fun recordTrackPlay(trackId: Long) {
        val existing = dao.getPlayHistory(trackId)
        val count = (existing?.playCount ?: 0) + 1
        dao.upsertPlayHistory(
            PlayHistoryEntity(
                trackId = trackId,
                playCount = count,
                lastPlayedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveTrackMetadataOverride(
        trackId: Long,
        title: String,
        artist: String,
        album: String
    ) {
        dao.upsertTrackOverride(
            TrackMetadataOverrideEntity(
                trackId = trackId,
                customTitle = title.trim(),
                customArtist = artist.trim(),
                customAlbum = album.trim()
            )
        )
    }

    suspend fun clearTrackMetadataOverride(trackId: Long) {
        dao.deleteTrackOverride(trackId)
    }

    suspend fun getEmbeddedArtwork(uriString: String): ByteArray? {
        return scanner.extractEmbeddedArtwork(uriString)
    }
}
