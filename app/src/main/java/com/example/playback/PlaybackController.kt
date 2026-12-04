package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.SettingsDataStore
import com.example.data.ZobifyRepository
import com.example.model.AudioTrack
import com.example.model.PlayerUiState
import com.example.model.ZobifyRepeatMode
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlaybackController(
    private val context: Context,
    private val repository: ZobifyRepository,
    private val settingsDataStore: SettingsDataStore,
    private val soundLabManager: SoundLabManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastRecordedTrackId: Long? = null

    private var knownTracks: List<AudioTrack> = emptyList()

    init {
        scope.launch {
            val saved = settingsDataStore.settingsFlow.first()
            _uiState.update {
                it.copy(
                    shuffleEnabled = saved.shuffleEnabled,
                    repeatMode = saved.repeatMode,
                    playbackSpeed = saved.playbackSpeed
                )
            }
        }
    }

    fun updateLibrarySnapshot(tracks: List<AudioTrack>) {
        knownTracks = tracks
        val current = _uiState.value.currentTrack
        if (current != null) {
            val updatedCurrent = tracks.find { it.id == current.id }
            val updatedQueue = _uiState.value.queue.map { q -> tracks.find { it.id == q.id } ?: q }
            if (updatedCurrent != null) {
                _uiState.update { it.copy(currentTrack = updatedCurrent, queue = updatedQueue) }
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, ZobifyPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                attachPlayerListener(controller)
                applyStoredPlaybackModes(controller)
                syncFromController(controller)
                startProgressTicker()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        progressJob?.cancel()
        progressJob = null
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    private fun applyStoredPlaybackModes(controller: MediaController) {
        val state = _uiState.value
        controller.shuffleModeEnabled = state.shuffleEnabled
        controller.repeatMode = state.repeatMode.toMedia3RepeatMode()
        controller.playbackParameters = PlaybackParameters(state.playbackSpeed)
    }

    private fun attachPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncFromController(controller)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncFromController(controller)
                val trackId = mediaItem?.mediaId?.toLongOrNull()
                if (trackId != null && trackId != lastRecordedTrackId) {
                    lastRecordedTrackId = trackId
                    scope.launch { repository.recordTrackPlay(trackId) }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromController(controller)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _uiState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _uiState.update { it.copy(repeatMode = repeatMode.toZobifyRepeatMode()) }
            }
        })
    }

    private fun syncFromController(controller: MediaController) {
        val index = controller.currentMediaItemIndex
        val currentMediaId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val queue = _uiState.value.queue
        val resolvedTrack = queue.getOrNull(index)
            ?: knownTracks.find { it.id == currentMediaId }
            ?: controller.currentMediaItem?.let { item ->
                val meta = item.mediaMetadata
                AudioTrack(
                    id = item.mediaId.toLongOrNull() ?: -1L,
                    title = meta.title?.toString() ?: "Unknown Title",
                    artist = meta.artist?.toString() ?: "Unknown Artist",
                    album = meta.albumTitle?.toString() ?: "Single",
                    albumId = -1L,
                    durationMs = controller.duration.coerceAtLeast(0L),
                    uriString = item.localConfiguration?.uri?.toString() ?: "",
                    albumArtUriString = meta.artworkUri?.toString(),
                    dateAddedSec = 0L,
                    sizeBytes = 0L,
                    mimeType = "audio/*",
                    folderName = "Device Music"
                )
            }

        val duration = controller.duration.takeIf { it > 0L } ?: resolvedTrack?.durationMs ?: 0L
        _uiState.update {
            it.copy(
                currentTrack = resolvedTrack,
                currentIndex = index,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                isConnected = true
            )
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _uiState.value.currentTrack?.durationMs
                        ?: 0L
                    _uiState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            isPlaying = controller.isPlaying
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    fun playTrackList(tracks: List<AudioTrack>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val controller = mediaController ?: run {
            connect()
            return
        }
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val mediaItems = tracks.map { it.toMediaItem() }

        _uiState.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIndex,
                currentTrack = tracks[safeIndex],
                shuffleEnabled = shuffle
            )
        }

        controller.shuffleModeEnabled = shuffle
        scope.launch { settingsDataStore.saveShuffle(shuffle) }
        controller.setMediaItems(mediaItems, safeIndex, 0L)
        controller.prepare()
        controller.play()

        val targetId = tracks[safeIndex].id
        lastRecordedTrackId = targetId
        scope.launch { repository.recordTrackPlay(targetId) }
    }

    fun playNextInQueue(track: AudioTrack) {
        val controller = mediaController ?: return
        val currentQueue = _uiState.value.queue.toMutableList()
        if (currentQueue.isEmpty() || controller.mediaItemCount == 0) {
            playTrackList(listOf(track), 0)
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(currentQueue.size)
        currentQueue.add(insertIndex, track)
        _uiState.update { it.copy(queue = currentQueue) }
        controller.addMediaItem(insertIndex, track.toMediaItem())
    }

    fun addToQueue(track: AudioTrack) {
        val controller = mediaController ?: return
        val currentQueue = _uiState.value.queue.toMutableList()
        if (currentQueue.isEmpty() || controller.mediaItemCount == 0) {
            playTrackList(listOf(track), 0)
            return
        }
        currentQueue.add(track)
        _uiState.update { it.copy(queue = currentQueue) }
        controller.addMediaItem(track.toMediaItem())
    }

    fun skipToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        val currentQueue = _uiState.value.queue.toMutableList()
        if (index in currentQueue.indices && index != controller.currentMediaItemIndex) {
            currentQueue.removeAt(index)
            controller.removeMediaItem(index)
            _uiState.update {
                it.copy(
                    queue = currentQueue,
                    currentIndex = controller.currentMediaItemIndex
                )
            }
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0 && knownTracks.isNotEmpty()) {
            playTrackList(knownTracks, 0)
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(0)
        }
        controller.play()
    }

    fun skipToPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(controller.mediaItemCount - 1)
        }
        controller.play()
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        mediaController?.shuffleModeEnabled = next
        _uiState.update { it.copy(shuffleEnabled = next) }
        scope.launch { settingsDataStore.saveShuffle(next) }
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            ZobifyRepeatMode.OFF -> ZobifyRepeatMode.ALL
            ZobifyRepeatMode.ALL -> ZobifyRepeatMode.ONE
            ZobifyRepeatMode.ONE -> ZobifyRepeatMode.OFF
        }
        mediaController?.repeatMode = next.toMedia3RepeatMode()
        _uiState.update { it.copy(repeatMode = next) }
        scope.launch { settingsDataStore.saveRepeatMode(next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        mediaController?.playbackParameters = PlaybackParameters(clamped)
        soundLabManager.updatePlaybackSpeed(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        var remaining = minutes * 60
        _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
        sleepTimerJob = scope.launch {
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1
                _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            mediaController?.pause()
            _uiState.update { it.copy(sleepTimerRemainingSec = null) }
        }
    }

    private fun AudioTrack.toMediaItem(): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
        if (!albumArtUriString.isNullOrBlank()) {
            metadataBuilder.setArtworkUri(Uri.parse(albumArtUriString))
        }
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(Uri.parse(uriString))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun ZobifyRepeatMode.toMedia3RepeatMode(): Int = when (this) {
        ZobifyRepeatMode.OFF -> Player.REPEAT_MODE_OFF
        ZobifyRepeatMode.ALL -> Player.REPEAT_MODE_ALL
        ZobifyRepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toZobifyRepeatMode(): ZobifyRepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> ZobifyRepeatMode.ALL
        Player.REPEAT_MODE_ONE -> ZobifyRepeatMode.ONE
        else -> ZobifyRepeatMode.OFF
    }
}
