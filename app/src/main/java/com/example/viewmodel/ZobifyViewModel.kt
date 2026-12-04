package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ZobifyApplication
import com.example.model.AudioTrack
import com.example.model.LibraryGroupMode
import com.example.model.PlayerUiState
import com.example.model.PlaylistUiModel
import com.example.model.SongSortOption
import com.example.model.SoundLabState
import com.example.model.ZobifyTab
import com.example.playback.SoundLabPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlbumGroup(
    val name: String,
    val artist: String,
    val artUri: String?,
    val tracks: List<AudioTrack>
)

data class ArtistGroup(
    val name: String,
    val tracks: List<AudioTrack>
)

data class LibraryUiState(
    val currentTab: ZobifyTab = ZobifyTab.HOME,
    val hasAudioPermission: Boolean = false,
    val isScanning: Boolean = false,
    val searchQuery: String = "",
    val sortOption: SongSortOption = SongSortOption.TITLE,
    val groupMode: LibraryGroupMode = LibraryGroupMode.TRACKS,
    val selectedAlbumName: String? = null,
    val selectedArtistName: String? = null,
    val selectedPlaylistId: Long? = null,
    val showNowPlaying: Boolean = false,
    val showQueueSheet: Boolean = false,
    val trackForPlaylistPicker: AudioTrack? = null,
    val trackForMetadataDialog: AudioTrack? = null,
    val showCreatePlaylistDialog: Boolean = false,
    val playlistToRename: PlaylistUiModel? = null,
    val statusBanner: String? = null
)

class ZobifyViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ZobifyApplication
    private val repository = app.repository
    private val playbackController = app.playbackController
    private val soundLabManager = app.soundLabManager

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    val allTracks: StateFlow<List<AudioTrack>> = repository.allTracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val playlists: StateFlow<List<PlaylistUiModel>> = repository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTracks: StateFlow<List<AudioTrack>> = repository.recentHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mostPlayedTracks: StateFlow<List<AudioTrack>> = repository.mostPlayedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playerState: StateFlow<PlayerUiState> = playbackController.uiState
    val soundLabState: StateFlow<SoundLabState> = soundLabManager.state

    val filteredTracks: StateFlow<List<AudioTrack>> = combine(
        allTracks,
        _uiState
    ) { tracks, state ->
        val query = state.searchQuery.trim()
        val matching = if (query.isEmpty()) {
            tracks
        } else {
            tracks.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true)
            }
        }
        when (state.sortOption) {
            SongSortOption.TITLE -> matching.sortedBy { it.title.lowercase() }
            SongSortOption.ARTIST -> matching.sortedBy { it.artist.lowercase() }
            SongSortOption.RECENT -> matching.sortedByDescending { it.dateAddedSec }
            SongSortOption.DURATION -> matching.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<AudioTrack>> = combine(
        allTracks,
        favoriteIds
    ) { tracks, favIds ->
        tracks.filter { favIds.contains(it.id) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumGroup>> = allTracks.combine(_uiState) { tracks, state ->
        val q = state.searchQuery.trim()
        tracks.groupBy { it.album }
            .map { (albumName, items) ->
                AlbumGroup(
                    name = albumName,
                    artist = items.firstOrNull()?.artist ?: "Unknown Artist",
                    artUri = items.firstOrNull { it.albumArtUriString != null }?.albumArtUriString,
                    tracks = items.sortedBy { it.title.lowercase() }
                )
            }
            .filter { q.isEmpty() || it.name.contains(q, true) || it.artist.contains(q, true) }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistGroup>> = allTracks.combine(_uiState) { tracks, state ->
        val q = state.searchQuery.trim()
        tracks.groupBy { it.artist }
            .map { (artistName, items) ->
                ArtistGroup(
                    name = artistName,
                    tracks = items.sortedBy { it.title.lowercase() }
                )
            }
            .filter { q.isEmpty() || it.name.contains(q, true) }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        playbackController.connect()
        viewModelScope.launch {
            allTracks.collect { tracks ->
                playbackController.updateLibrarySnapshot(tracks)
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = granted) }
        if (granted) {
            scanLibrary()
        }
    }

    fun scanLibrary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val found = repository.rescanDeviceLibrary()
            _uiState.update {
                it.copy(
                    isScanning = false,
                    statusBanner = "${found.size} songs indexed on this device"
                )
            }
        }
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            val track = repository.importAudioUri(uri)
            playbackController.playTrackList(listOf(track), 0)
            _uiState.update {
                it.copy(statusBanner = "Imported & playing \"${track.title}\"")
            }
        }
    }

    fun selectTab(tab: ZobifyTab) {
        _uiState.update {
            it.copy(
                currentTab = tab,
                selectedAlbumName = null,
                selectedArtistName = null,
                selectedPlaylistId = null
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateSortOption(option: SongSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun updateGroupMode(mode: LibraryGroupMode) {
        _uiState.update {
            it.copy(
                groupMode = mode,
                selectedAlbumName = null,
                selectedArtistName = null
            )
        }
    }

    fun openAlbum(albumName: String?) {
        _uiState.update { it.copy(selectedAlbumName = albumName) }
    }

    fun openArtist(artistName: String?) {
        _uiState.update { it.copy(selectedArtistName = artistName) }
    }

    fun openPlaylist(playlistId: Long?) {
        _uiState.update { it.copy(selectedPlaylistId = playlistId) }
    }

    fun setNowPlayingVisible(visible: Boolean) {
        _uiState.update { it.copy(showNowPlaying = visible) }
    }

    fun setQueueSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showQueueSheet = visible) }
    }

    fun openPlaylistPickerForTrack(track: AudioTrack?) {
        _uiState.update { it.copy(trackForPlaylistPicker = track) }
    }

    fun openMetadataDialogForTrack(track: AudioTrack?) {
        _uiState.update { it.copy(trackForMetadataDialog = track) }
    }

    fun setCreatePlaylistDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showCreatePlaylistDialog = visible) }
    }

    fun setPlaylistToRename(playlist: PlaylistUiModel?) {
        _uiState.update { it.copy(playlistToRename = playlist) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun playTrackFromList(list: List<AudioTrack>, track: AudioTrack) {
        val index = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playbackController.playTrackList(list, index, shuffle = playerState.value.shuffleEnabled)
    }

    fun shuffleAll(list: List<AudioTrack>) {
        if (list.isEmpty()) return
        val startIndex = list.indices.random()
        playbackController.playTrackList(list, startIndex, shuffle = true)
    }

    fun playAll(list: List<AudioTrack>) {
        if (list.isEmpty()) return
        playbackController.playTrackList(list, 0, shuffle = false)
    }

    fun playNextInQueue(track: AudioTrack) {
        playbackController.playNextInQueue(track)
        _uiState.update { it.copy(statusBanner = "Queued \"${track.title}\" to play next") }
    }

    fun addToQueue(track: AudioTrack) {
        playbackController.addToQueue(track)
        _uiState.update { it.copy(statusBanner = "Added \"${track.title}\" to queue") }
    }

    fun skipToQueueIndex(index: Int) = playbackController.skipToQueueIndex(index)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun togglePlayPause() = playbackController.togglePlayPause()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun skipToNext() = playbackController.skipToNext()
    fun skipToPrevious() = playbackController.skipToPrevious()
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun setPlaybackSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)
    fun setSleepTimerMinutes(minutes: Int?) = playbackController.setSleepTimerMinutes(minutes)

    fun toggleFavorite(trackId: Long) {
        val currentlyFav = favoriteIds.value.contains(trackId)
        viewModelScope.launch {
            repository.toggleFavorite(trackId, currentlyFav)
        }
    }

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(name, description)
            _uiState.update {
                it.copy(
                    showCreatePlaylistDialog = false,
                    statusBanner = "Created playlist \"$name\"",
                    selectedPlaylistId = if (it.currentTab == ZobifyTab.PLAYLISTS) id else it.selectedPlaylistId
                )
            }
        }
    }

    fun renamePlaylist(playlistId: Long, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, name, description)
            _uiState.update {
                it.copy(
                    playlistToRename = null,
                    statusBanner = "Updated playlist \"$name\""
                )
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _uiState.update {
                it.copy(
                    selectedPlaylistId = null,
                    statusBanner = "Playlist deleted"
                )
            }
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
            _uiState.update {
                it.copy(
                    trackForPlaylistPicker = null,
                    statusBanner = "Added song to playlist"
                )
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun saveTrackMetadata(trackId: Long, title: String, artist: String, album: String) {
        viewModelScope.launch {
            repository.saveTrackMetadataOverride(trackId, title, artist, album)
            _uiState.update {
                it.copy(
                    trackForMetadataDialog = null,
                    statusBanner = "Updated song tags"
                )
            }
        }
    }

    fun resetTrackMetadata(trackId: Long) {
        viewModelScope.launch {
            repository.clearTrackMetadataOverride(trackId)
            _uiState.update {
                it.copy(
                    trackForMetadataDialog = null,
                    statusBanner = "Restored original tags"
                )
            }
        }
    }

    fun setEqEnabled(enabled: Boolean) = soundLabManager.setEnabled(enabled)
    fun applyEqPreset(preset: SoundLabPreset) = soundLabManager.applyPreset(preset)
    fun updateEqBand(bandIndex: Int, levelMb: Int) = soundLabManager.updateBandLevel(bandIndex, levelMb)
    fun updateBassBoost(strength: Int) = soundLabManager.updateBassBoost(strength)
    fun updateVirtualizer(strength: Int) = soundLabManager.updateVirtualizer(strength)

    suspend fun loadEmbeddedArt(uriString: String): ByteArray? = repository.getEmbeddedArtwork(uriString)
}
