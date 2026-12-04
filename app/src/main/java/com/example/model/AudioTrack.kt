package com.example.model

enum class ZobifyTab(val label: String) {
    HOME("Home"),
    SONGS("My Songs"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists"),
    SOUND_LAB("Sound Lab")
}

enum class SongSortOption(val label: String) {
    TITLE("Title A–Z"),
    ARTIST("Artist"),
    RECENT("Recently Added"),
    DURATION("Duration")
}

enum class LibraryGroupMode(val label: String) {
    TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists")
}

enum class ZobifyRepeatMode {
    OFF,
    ALL,
    ONE
}

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val uriString: String,
    val albumArtUriString: String?,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val folderName: String,
    val isImported: Boolean = false,
    val hasCustomOverride: Boolean = false
)

data class PlaylistUiModel(
    val id: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val tracks: List<AudioTrack>
) {
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
    val coverArtUri: String? get() = tracks.firstOrNull { it.albumArtUriString != null }?.albumArtUriString
}

data class EqBandUi(
    val index: Int,
    val centerFreqHz: Int,
    val label: String,
    val levelMb: Int,
    val minLevelMb: Int,
    val maxLevelMb: Int
)

data class SoundLabState(
    val isEnabled: Boolean = true,
    val hardwareAttached: Boolean = false,
    val activePresetName: String = "ZOBIFY Bass",
    val bands: List<EqBandUi> = defaultEqBands(),
    val bassBoostStrength: Int = 320,
    val virtualizerStrength: Int = 180,
    val playbackSpeed: Float = 1.0f
)

data class PlayerUiState(
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: ZobifyRepeatMode = ZobifyRepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int? = null,
    val isConnected: Boolean = false
)

fun defaultEqBands(): List<EqBandUi> = listOf(
    EqBandUi(0, 60, "60Hz", 350, -1500, 1500),
    EqBandUi(1, 230, "230Hz", 200, -1500, 1500),
    EqBandUi(2, 910, "910Hz", 0, -1500, 1500),
    EqBandUi(3, 3600, "3.6kHz", 200, -1500, 1500),
    EqBandUi(4, 14000, "14kHz", 300, -1500, 1500)
)
