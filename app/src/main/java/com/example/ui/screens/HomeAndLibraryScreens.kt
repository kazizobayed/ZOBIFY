package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioTrack
import com.example.model.LibraryGroupMode
import com.example.model.PlayerUiState
import com.example.model.SongSortOption
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.AnimatedWaveformBars
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatDuration
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AlbumGroup
import com.example.viewmodel.ArtistGroup
import com.example.viewmodel.LibraryUiState

@Composable
fun HomeScreen(
    uiState: LibraryUiState,
    allTracks: List<AudioTrack>,
    recentTracks: List<AudioTrack>,
    favoriteIds: Set<Long>,
    playlistCount: Int,
    playerState: PlayerUiState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onRescan: () -> Unit,
    onPickAudio: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayTrack: (List<AudioTrack>, AudioTrack) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSoundLab: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onOpenMetadata: (AudioTrack) -> Unit,
    loadEmbeddedArt: suspend (String) -> ByteArray?,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    val recentlyAdded = remember(allTracks) {
        allTracks.sortedByDescending { it.dateAddedSec }.take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HeroStudioCard(
                trackCount = allTracks.size,
                favoriteCount = favoriteIds.size,
                playlistCount = playlistCount,
                isScanning = uiState.isScanning,
                onShuffleAll = onShuffleAll,
                onPickAudio = onPickAudio,
                onRescan = onRescan
            )
        }

        if (!uiState.hasAudioPermission && allTracks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.FolderOpen,
                    title = stringResource(R.string.permission_needed_title),
                    subtitle = stringResource(R.string.permission_needed_body),
                    actionLabel = stringResource(R.string.action_grant_permission),
                    onAction = onRequestPermission,
                    secondaryActionLabel = stringResource(R.string.action_pick_audio),
                    onSecondaryAction = onPickAudio
                )
            }
        }

        if (playerState.currentTrack != null) {
            item {
                NowPlayingSpotlightCard(
                    playerState = playerState,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    onSkipPrev = onSkipPrev,
                    onOpenNowPlaying = onOpenNowPlaying,
                    onOpenSoundLab = onOpenSoundLab,
                    loadEmbeddedArt = loadEmbeddedArt
                )
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                Text(
                    text = "RECENTLY PLAYED",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentTracks, key = { "recent_${it.id}" }) { track ->
                        RecentTrackCard(
                            track = track,
                            isCurrent = playerState.currentTrack?.id == track.id,
                            onClick = { onPlayTrack(recentTracks, track) },
                            loadEmbeddedArt = loadEmbeddedArt
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FRESH ON THIS DEVICE",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                if (!uiState.hasAudioPermission) {
                    Text(
                        text = stringResource(R.string.action_open_settings),
                        style = MaterialTheme.typography.labelLarge,
                        color = CrimsonBright,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (recentlyAdded.isEmpty()) {
            if (uiState.hasAudioPermission) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.LibraryMusic,
                        title = stringResource(R.string.empty_library_title),
                        subtitle = stringResource(R.string.empty_library_body),
                        actionLabel = stringResource(R.string.action_rescan),
                        onAction = onRescan,
                        secondaryActionLabel = stringResource(R.string.action_pick_audio),
                        onSecondaryAction = onPickAudio
                    )
                }
            }
        } else {
            items(recentlyAdded, key = { "home_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrentTrack = playerState.currentTrack?.id == track.id,
                    isPlaying = playerState.isPlaying,
                    isFavorite = favoriteIds.contains(track.id),
                    onClick = { onPlayTrack(recentlyAdded, track) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenMetadata = { onOpenMetadata(track) },
                    loadEmbeddedArt = loadEmbeddedArt
                )
            }
        }
    }
}

@Composable
private fun HeroStudioCard(
    trackCount: Int,
    favoriteCount: Int,
    playlistCount: Int,
    isScanning: Boolean,
    onShuffleAll: () -> Unit,
    onPickAudio: () -> Unit,
    onRescan: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        color = ObsidianCard
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_zobify_hero),
                contentDescription = "ZOBIFY audio studio banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(24.dp))
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.45f),
                                ObsidianBg.copy(alpha = 0.90f),
                                ObsidianBg.copy(alpha = 0.96f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "YOUR PERSONAL SOUNDSTAGE",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonBright
                        )
                        Text(
                            text = "Your Music",
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary
                        )
                    }

                    IconButton(
                        onClick = onRescan,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(ObsidianElevated.copy(alpha = 0.85f))
                            .testTag("hero_rescan_button")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = CrimsonBright
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Rescan device library",
                                tint = TextPrimary
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.brand_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBadge(label = "SONGS", value = "$trackCount", modifier = Modifier.weight(1f))
                    StatBadge(label = "FAVORITES", value = "$favoriteCount", modifier = Modifier.weight(1f))
                    StatBadge(label = "PLAYLISTS", value = "$playlistCount", modifier = Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onShuffleAll,
                        enabled = trackCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonPrimary,
                            contentColor = TextPrimary,
                            disabledContainerColor = CrimsonDeep.copy(alpha = 0.5f),
                            disabledContentColor = TextDim
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("hero_shuffle_all_button")
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle All", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onPickAudio,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianElevated.copy(alpha = 0.75f),
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("hero_pick_audio_button")
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Audio")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianElevated.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextDim
            )
        }
    }
}

@Composable
private fun NowPlayingSpotlightCard(
    playerState: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSoundLab: () -> Unit,
    loadEmbeddedArt: suspend (String) -> ByteArray?
) {
    val track = playerState.currentTrack ?: return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenNowPlaying),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedWaveformBars(
                        isPlaying = playerState.isPlaying,
                        modifier = Modifier.size(width = 16.dp, height = 14.dp)
                    )
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonBright
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianElevated,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenSoundLab)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "Open Sound Lab",
                            tint = CrimsonBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "EQ",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtwork(
                    track = track,
                    loadEmbeddedArt = loadEmbeddedArt,
                    modifier = Modifier.size(64.dp),
                    cornerRadius = 14.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} • ${track.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${formatDuration(playerState.positionMs)} / ${formatDuration(playerState.durationMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextDim
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSkipPrev,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(16.dp))
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(CrimsonPrimary)
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                        tint = TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun RecentTrackCard(
    track: AudioTrack,
    isCurrent: Boolean,
    onClick: () -> Unit,
    loadEmbeddedArt: suspend (String) -> ByteArray?
) {
    Surface(
        modifier = Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrent) CrimsonPrimary else ObsidianBorder.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            AlbumArtwork(
                track = track,
                loadEmbeddedArt = loadEmbeddedArt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp),
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.labelLarge,
                color = if (isCurrent) CrimsonBright else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MySongsScreen(
    uiState: LibraryUiState,
    filteredTracks: List<AudioTrack>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    favoriteIds: Set<Long>,
    playerState: PlayerUiState,
    onSearchChange: (String) -> Unit,
    onSortChange: (SongSortOption) -> Unit,
    onGroupModeChange: (LibraryGroupMode) -> Unit,
    onOpenAlbum: (String?) -> Unit,
    onOpenArtist: (String?) -> Unit,
    onPlayTrack: (List<AudioTrack>, AudioTrack) -> Unit,
    onShuffleList: (List<AudioTrack>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onOpenMetadata: (AudioTrack) -> Unit,
    onRescan: () -> Unit,
    onPickAudio: () -> Unit,
    loadEmbeddedArt: suspend (String) -> ByteArray?,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    val activeAlbum = remember(albums, uiState.selectedAlbumName) {
        albums.find { it.name == uiState.selectedAlbumName }
    }
    val activeArtist = remember(artists, uiState.selectedArtistName) {
        artists.find { it.name == uiState.selectedArtistName }
    }

    if (activeAlbum != null) {
        BackHandler { onOpenAlbum(null) }
        GroupDetailList(
            title = activeAlbum.name,
            subtitle = "${activeAlbum.artist} • ${activeAlbum.tracks.size} songs",
            tracks = activeAlbum.tracks,
            favoriteIds = favoriteIds,
            playerState = playerState,
            onBack = { onOpenAlbum(null) },
            onPlayAll = { onPlayTrack(activeAlbum.tracks, activeAlbum.tracks.first()) },
            onShuffleAll = { onShuffleList(activeAlbum.tracks) },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddToPlaylist,
            onOpenMetadata = onOpenMetadata,
            loadEmbeddedArt = loadEmbeddedArt,
            bottomContentPadding = bottomContentPadding
        )
        return
    }

    if (activeArtist != null) {
        BackHandler { onOpenArtist(null) }
        GroupDetailList(
            title = activeArtist.name,
            subtitle = "${activeArtist.tracks.size} songs on device",
            tracks = activeArtist.tracks,
            favoriteIds = favoriteIds,
            playerState = playerState,
            onBack = { onOpenArtist(null) },
            onPlayAll = { onPlayTrack(activeArtist.tracks, activeArtist.tracks.first()) },
            onShuffleAll = { onShuffleList(activeArtist.tracks) },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddToPlaylist,
            onOpenMetadata = onOpenMetadata,
            loadEmbeddedArt = loadEmbeddedArt,
            bottomContentPadding = bottomContentPadding
        )
        return
    }

    var sortMenuOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "My Songs",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${filteredTracks.size} tracks available",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }

                Box {
                    OutlinedButton(
                        onClick = { sortMenuOpen = true },
                        border = BorderStroke(1.dp, ObsidianBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort tracks",
                            tint = CrimsonBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(uiState.sortOption.label, color = TextPrimary)
                    }

                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                        containerColor = ObsidianElevated
                    ) {
                        SongSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        color = if (option == uiState.sortOption) CrimsonBright else TextPrimary
                                    )
                                },
                                onClick = {
                                    sortMenuOpen = false
                                    onSortChange(option)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search songs, artists, or albums…", color = TextDim) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard,
                    focusedBorderColor = CrimsonPrimary,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = CrimsonBright
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("songs_search_input")
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryGroupMode.entries.forEach { mode ->
                    val selected = uiState.groupMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onGroupModeChange(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = TextPrimary,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = CrimsonPrimary
                        )
                    )
                }
            }
        }

        when (uiState.groupMode) {
            LibraryGroupMode.TRACKS -> {
                if (filteredTracks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.LibraryMusic,
                            title = if (uiState.searchQuery.isNotEmpty()) {
                                stringResource(R.string.empty_search_title)
                            } else {
                                stringResource(R.string.empty_library_title)
                            },
                            subtitle = if (uiState.searchQuery.isNotEmpty()) {
                                stringResource(R.string.empty_search_body)
                            } else {
                                stringResource(R.string.empty_library_body)
                            },
                            actionLabel = if (uiState.searchQuery.isEmpty()) stringResource(R.string.action_rescan) else "Clear Search",
                            onAction = if (uiState.searchQuery.isEmpty()) onRescan else { { onSearchChange("") } },
                            secondaryActionLabel = if (uiState.searchQuery.isEmpty()) stringResource(R.string.action_pick_audio) else null,
                            onSecondaryAction = if (uiState.searchQuery.isEmpty()) onPickAudio else null
                        )
                    }
                } else {
                    items(filteredTracks, key = { "song_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrentTrack = playerState.currentTrack?.id == track.id,
                            isPlaying = playerState.isPlaying,
                            isFavorite = favoriteIds.contains(track.id),
                            onClick = { onPlayTrack(filteredTracks, track) },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onOpenMetadata = { onOpenMetadata(track) },
                            loadEmbeddedArt = loadEmbeddedArt
                        )
                    }
                }
            }

            LibraryGroupMode.ALBUMS -> {
                if (albums.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Album,
                            title = "No albums found",
                            subtitle = "Scan your audio library to group songs by album."
                        )
                    }
                } else {
                    items(albums, key = { "album_${it.name}" }) { album ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenAlbum(album.name) },
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArtwork(
                                    track = album.tracks.firstOrNull(),
                                    loadEmbeddedArt = loadEmbeddedArt,
                                    modifier = Modifier.size(56.dp),
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = album.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${album.artist} • ${album.tracks.size} tracks",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryGroupMode.ARTISTS -> {
                if (artists.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Person,
                            title = "No artists found",
                            subtitle = "Scan your audio library to browse songs by artist."
                        )
                    }
                } else {
                    items(artists, key = { "artist_${it.name}" }) { artist ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenArtist(artist.name) },
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(CrimsonDeep),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = CrimsonBright
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${artist.tracks.size} songs • ${formatDuration(artist.tracks.sumOf { it.durationMs })}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupDetailList(
    title: String,
    subtitle: String,
    tracks: List<AudioTrack>,
    favoriteIds: Set<Long>,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayTrack: (List<AudioTrack>, AudioTrack) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onOpenMetadata: (AudioTrack) -> Unit,
    loadEmbeddedArt: suspend (String) -> ByteArray?,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlayAll,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = TextPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All")
                }
                OutlinedButton(
                    onClick = onShuffleAll,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null, tint = CrimsonBright)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle", color = TextPrimary)
                }
            }
        }

        items(tracks, key = { "group_${it.id}" }) { track ->
            TrackRowItem(
                track = track,
                isCurrentTrack = playerState.currentTrack?.id == track.id,
                isPlaying = playerState.isPlaying,
                isFavorite = favoriteIds.contains(track.id),
                onClick = { onPlayTrack(tracks, track) },
                onToggleFavorite = { onToggleFavorite(track.id) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
                onAddToPlaylist = { onAddToPlaylist(track) },
                onOpenMetadata = { onOpenMetadata(track) },
                loadEmbeddedArt = loadEmbeddedArt
            )
        }
    }
}
