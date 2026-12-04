package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioTrack
import com.example.model.PlayerUiState
import com.example.model.PlaylistUiModel
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatDuration
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FavoritesScreen(
    favoriteTracks: List<AudioTrack>,
    playerState: PlayerUiState,
    onPlayTrack: (List<AudioTrack>, AudioTrack) -> Unit,
    onPlayAll: (List<AudioTrack>) -> Unit,
    onShuffleAll: (List<AudioTrack>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onOpenMetadata: (AudioTrack) -> Unit,
    onBrowseSongs: () -> Unit,
    loadEmbeddedArt: suspend (String) -> ByteArray?,
    bottomContentPadding: Dp
) {
    val totalDuration = remember(favoriteTracks) { favoriteTracks.sumOf { it.durationMs } }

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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(CrimsonDeep.copy(alpha = 0.7f), ObsidianCard)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CrimsonPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = TextPrimary
                                )
                            }
                            Column {
                                Text(
                                    text = "Favorites",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${favoriteTracks.size} saved tracks • ${formatDuration(totalDuration)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        if (favoriteTracks.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onPlayAll(favoriteTracks) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonPrimary,
                                        contentColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Play All", fontWeight = FontWeight.SemiBold)
                                }

                                OutlinedButton(
                                    onClick = { onShuffleAll(favoriteTracks) },
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = ObsidianElevated.copy(alpha = 0.6f),
                                        contentColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Shuffle, contentDescription = null, tint = CrimsonBright)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Shuffle")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (favoriteTracks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Favorite,
                    title = stringResource(R.string.empty_favorites_title),
                    subtitle = stringResource(R.string.empty_favorites_body),
                    actionLabel = "Browse My Songs",
                    onAction = onBrowseSongs
                )
            }
        } else {
            items(favoriteTracks, key = { "fav_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrentTrack = playerState.currentTrack?.id == track.id,
                    isPlaying = playerState.isPlaying,
                    isFavorite = true,
                    onClick = { onPlayTrack(favoriteTracks, track) },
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
fun PlaylistsScreen(
    playlists: List<PlaylistUiModel>,
    recentTracks: List<AudioTrack>,
    mostPlayedTracks: List<AudioTrack>,
    selectedPlaylistId: Long?,
    favoriteIds: Set<Long>,
    playerState: PlayerUiState,
    onOpenPlaylist: (Long?) -> Unit,
    onCreatePlaylist: () -> Unit,
    onRenamePlaylist: (PlaylistUiModel) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    onPlayTrack: (List<AudioTrack>, AudioTrack) -> Unit,
    onPlayAll: (List<AudioTrack>) -> Unit,
    onShuffleAll: (List<AudioTrack>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onOpenMetadata: (AudioTrack) -> Unit,
    loadEmbeddedArt: suspend (String) -> ByteArray?,
    bottomContentPadding: Dp
) {
    var smartCollectionKey by remember { mutableStateOf<String?>(null) }

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        playlists.find { it.id == selectedPlaylistId }
    }

    if (smartCollectionKey != null) {
        BackHandler { smartCollectionKey = null }
        val isRecent = smartCollectionKey == "recent"
        val title = if (isRecent) "Recently Played" else "Most Played"
        val items = if (isRecent) recentTracks else mostPlayedTracks
        SmartPlaylistDetail(
            title = title,
            subtitle = "${items.size} tracks • Auto-updated",
            tracks = items,
            favoriteIds = favoriteIds,
            playerState = playerState,
            onBack = { smartCollectionKey = null },
            onPlayAll = { onPlayAll(items) },
            onShuffleAll = { onShuffleAll(items) },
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

    if (selectedPlaylist != null) {
        BackHandler { onOpenPlaylist(null) }
        PlaylistDetailView(
            playlist = selectedPlaylist,
            favoriteIds = favoriteIds,
            playerState = playerState,
            onBack = { onOpenPlaylist(null) },
            onRename = { onRenamePlaylist(selectedPlaylist) },
            onDelete = { onDeletePlaylist(selectedPlaylist.id) },
            onPlayAll = { onPlayAll(selectedPlaylist.tracks) },
            onShuffleAll = { onShuffleAll(selectedPlaylist.tracks) },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddToPlaylist,
            onOpenMetadata = onOpenMetadata,
            onRemoveFromPlaylist = { track -> onRemoveTrackFromPlaylist(selectedPlaylist.id, track.id) },
            loadEmbeddedArt = loadEmbeddedArt,
            bottomContentPadding = bottomContentPadding
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Playlists",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${playlists.size} custom mixes saved locally",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = onCreatePlaylist,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("create_playlist_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Playlist", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            Text(
                text = "SMART MIXES",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmartPlaylistCard(
                    title = "Recently Played",
                    count = recentTracks.size,
                    icon = Icons.Filled.History,
                    onClick = { smartCollectionKey = "recent" },
                    modifier = Modifier.weight(1f)
                )
                SmartPlaylistCard(
                    title = "Most Played",
                    count = mostPlayedTracks.size,
                    icon = Icons.Filled.LocalFireDepartment,
                    onClick = { smartCollectionKey = "most" },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "YOUR PLAYLISTS",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        if (playlists.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    title = stringResource(R.string.empty_playlists_title),
                    subtitle = stringResource(R.string.empty_playlists_body),
                    actionLabel = "Create Playlist",
                    onAction = onCreatePlaylist
                )
            }
        } else {
            items(playlists, key = { "pl_${it.id}" }) { playlist ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenPlaylist(playlist.id) }
                        .testTag("playlist_card_${playlist.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AlbumArtwork(
                            track = playlist.tracks.firstOrNull(),
                            loadEmbeddedArt = loadEmbeddedArt,
                            modifier = Modifier.size(58.dp),
                            cornerRadius = 13.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (playlist.description.isNotBlank()) {
                                Text(
                                    text = playlist.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${playlist.tracks.size} songs • ${formatDuration(playlist.totalDurationMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextDim
                            )
                        }

                        if (playlist.tracks.isNotEmpty()) {
                            IconButton(
                                onClick = { onPlayAll(playlist.tracks) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(CrimsonPrimary)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Play ${playlist.name}",
                                    tint = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartPlaylistCard(
    title: String,
    count: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CrimsonDeep),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = CrimsonBright)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$count songs",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: PlaylistUiModel,
    favoriteIds: Set<Long>,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayTrack: (List<AudioTrack>, AudioTrack) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onOpenMetadata: (AudioTrack) -> Unit,
    onRemoveFromPlaylist: (AudioTrack) -> Unit,
    loadEmbeddedArt: suspend (String) -> ByteArray?,
    bottomContentPadding: Dp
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${playlist.tracks.size} songs • ${formatDuration(playlist.totalDurationMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onRename,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit playlist", tint = TextSecondary)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist", tint = CrimsonBright)
                }
            }
        }

        if (playlist.description.isNotBlank()) {
            item {
                Text(
                    text = playlist.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        if (playlist.tracks.isNotEmpty()) {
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
        }

        if (playlist.tracks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    title = "Playlist is empty",
                    subtitle = "Open the 3-dot menu on any track in My Songs and choose \"Add to Playlist\"."
                )
            }
        } else {
            items(playlist.tracks, key = { "pl_track_${playlist.id}_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrentTrack = playerState.currentTrack?.id == track.id,
                    isPlaying = playerState.isPlaying,
                    isFavorite = favoriteIds.contains(track.id),
                    onClick = { onPlayTrack(playlist.tracks, track) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenMetadata = { onOpenMetadata(track) },
                    onRemoveFromPlaylist = { onRemoveFromPlaylist(track) },
                    loadEmbeddedArt = loadEmbeddedArt
                )
            }
        }
    }
}

@Composable
private fun SmartPlaylistDetail(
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
    bottomContentPadding: Dp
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
                Column {
                    Text(text = title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
            }
        }

        if (tracks.isNotEmpty()) {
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
            items(tracks, key = { "smart_${it.id}" }) { track ->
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
        } else {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.History,
                    title = "No listening history yet",
                    subtitle = "Play songs in ZOBIFY and this mix updates automatically."
                )
            }
        }
    }
}
