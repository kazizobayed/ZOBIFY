package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ZobifyTab
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.CreateOrRenamePlaylistDialog
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MySongsScreen
import com.example.ui.screens.NowPlayingFullScreen
import com.example.ui.screens.PlaylistPickerDialog
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.QueueBottomSheet
import com.example.ui.screens.SoundLabScreen
import com.example.ui.screens.TrackMetadataDialog
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZobifyTheme
import com.example.viewmodel.ZobifyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZobifyTheme {
                ZobifyAppRoot()
            }
        }
    }
}

private data class TabItem(
    val tab: ZobifyTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun ZobifyAppRoot(
    viewModel: ZobifyViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
    val mostPlayedTracks by viewModel.mostPlayedTracks.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val soundLabState by viewModel.soundLabState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.importAudioFile(uri)
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(granted)
        if (!granted) {
            audioPermissionLauncher.launch(audioPermission)
        }
    }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val requestAudioAccess: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.onPermissionResult(true)
        } else {
            audioPermissionLauncher.launch(audioPermission)
        }
    }

    val openAppSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    val launchAudioPicker: () -> Unit = {
        pickAudioLauncher.launch(arrayOf("audio/*"))
    }

    val tabItems = remember {
        listOf(
            TabItem(ZobifyTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
            TabItem(ZobifyTab.SONGS, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
            TabItem(ZobifyTab.FAVORITES, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            TabItem(ZobifyTab.PLAYLISTS, Icons.AutoMirrored.Filled.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic),
            TabItem(ZobifyTab.SOUND_LAB, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq)
        )
    }

    // Back press on secondary tabs returns to Home tab
    if (uiState.currentTab != ZobifyTab.HOME && !uiState.showNowPlaying) {
        BackHandler { viewModel.selectTab(ZobifyTab.HOME) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavigationRail = maxWidth >= 600.dp
        val bottomPadding = if (playerState.currentTrack != null) 96.dp else 18.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = TextPrimary,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    Image(
                        painter = painterResource(id = R.drawable.zobify_launcher_icon),
                        contentDescription = "ZOBIFY logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.padding(top = 16.dp))
                    tabItems.forEach { item ->
                        val selected = uiState.currentTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.tab.label
                                )
                            },
                            label = { Text(item.tab.label, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = CrimsonBright,
                                selectedTextColor = TextPrimary,
                                indicatorColor = CrimsonDeep,
                                unselectedIconColor = TextDim,
                                unselectedTextColor = TextDim
                            ),
                            modifier = Modifier.testTag("nav_rail_${item.tab.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    ZobifyTopHeader(
                        onPickAudio = launchAudioPicker,
                        onRescan = requestAudioAccess
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianSurface)
                        ) {
                            NavigationBar(
                                containerColor = ObsidianSurface,
                                contentColor = TextPrimary,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 0.dp
                            ) {
                                tabItems.forEach { item ->
                                    val selected = uiState.currentTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.tab.label,
                                                maxLines = 1,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = CrimsonBright,
                                            selectedTextColor = TextPrimary,
                                            indicatorColor = CrimsonDeep,
                                            unselectedIconColor = TextDim,
                                            unselectedTextColor = TextDim
                                        ),
                                        modifier = Modifier.testTag("nav_bar_${item.tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        when (uiState.currentTab) {
                            ZobifyTab.HOME -> HomeScreen(
                                uiState = uiState,
                                allTracks = allTracks,
                                recentTracks = recentTracks,
                                favoriteIds = favoriteIds,
                                playlistCount = playlists.size,
                                playerState = playerState,
                                onRequestPermission = requestAudioAccess,
                                onOpenSettings = openAppSettings,
                                onRescan = requestAudioAccess,
                                onPickAudio = launchAudioPicker,
                                onShuffleAll = { viewModel.shuffleAll(allTracks) },
                                onPlayTrack = { list, track -> viewModel.playTrackFromList(list, track) },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onSkipNext = { viewModel.skipToNext() },
                                onSkipPrev = { viewModel.skipToPrevious() },
                                onOpenNowPlaying = { viewModel.setNowPlayingVisible(true) },
                                onOpenSoundLab = { viewModel.selectTab(ZobifyTab.SOUND_LAB) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onPlayNext = { viewModel.playNextInQueue(it) },
                                onAddToQueue = { viewModel.addToQueue(it) },
                                onAddToPlaylist = { viewModel.openPlaylistPickerForTrack(it) },
                                onOpenMetadata = { viewModel.openMetadataDialogForTrack(it) },
                                loadEmbeddedArt = { viewModel.loadEmbeddedArt(it) },
                                bottomContentPadding = bottomPadding
                            )

                            ZobifyTab.SONGS -> MySongsScreen(
                                uiState = uiState,
                                filteredTracks = filteredTracks,
                                albums = albums,
                                artists = artists,
                                favoriteIds = favoriteIds,
                                playerState = playerState,
                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                onSortChange = { viewModel.updateSortOption(it) },
                                onGroupModeChange = { viewModel.updateGroupMode(it) },
                                onOpenAlbum = { viewModel.openAlbum(it) },
                                onOpenArtist = { viewModel.openArtist(it) },
                                onPlayTrack = { list, track -> viewModel.playTrackFromList(list, track) },
                                onShuffleList = { viewModel.shuffleAll(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onPlayNext = { viewModel.playNextInQueue(it) },
                                onAddToQueue = { viewModel.addToQueue(it) },
                                onAddToPlaylist = { viewModel.openPlaylistPickerForTrack(it) },
                                onOpenMetadata = { viewModel.openMetadataDialogForTrack(it) },
                                onRescan = requestAudioAccess,
                                onPickAudio = launchAudioPicker,
                                loadEmbeddedArt = { viewModel.loadEmbeddedArt(it) },
                                bottomContentPadding = bottomPadding
                            )

                            ZobifyTab.FAVORITES -> FavoritesScreen(
                                favoriteTracks = favoriteTracks,
                                playerState = playerState,
                                onPlayTrack = { list, track -> viewModel.playTrackFromList(list, track) },
                                onPlayAll = { viewModel.playAll(it) },
                                onShuffleAll = { viewModel.shuffleAll(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onPlayNext = { viewModel.playNextInQueue(it) },
                                onAddToQueue = { viewModel.addToQueue(it) },
                                onAddToPlaylist = { viewModel.openPlaylistPickerForTrack(it) },
                                onOpenMetadata = { viewModel.openMetadataDialogForTrack(it) },
                                onBrowseSongs = { viewModel.selectTab(ZobifyTab.SONGS) },
                                loadEmbeddedArt = { viewModel.loadEmbeddedArt(it) },
                                bottomContentPadding = bottomPadding
                            )

                            ZobifyTab.PLAYLISTS -> PlaylistsScreen(
                                playlists = playlists,
                                recentTracks = recentTracks,
                                mostPlayedTracks = mostPlayedTracks,
                                selectedPlaylistId = uiState.selectedPlaylistId,
                                favoriteIds = favoriteIds,
                                playerState = playerState,
                                onOpenPlaylist = { viewModel.openPlaylist(it) },
                                onCreatePlaylist = { viewModel.setCreatePlaylistDialogVisible(true) },
                                onRenamePlaylist = { viewModel.setPlaylistToRename(it) },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                onRemoveTrackFromPlaylist = { plId, trackId ->
                                    viewModel.removeTrackFromPlaylist(plId, trackId)
                                },
                                onPlayTrack = { list, track -> viewModel.playTrackFromList(list, track) },
                                onPlayAll = { viewModel.playAll(it) },
                                onShuffleAll = { viewModel.shuffleAll(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onPlayNext = { viewModel.playNextInQueue(it) },
                                onAddToQueue = { viewModel.addToQueue(it) },
                                onAddToPlaylist = { viewModel.openPlaylistPickerForTrack(it) },
                                onOpenMetadata = { viewModel.openMetadataDialogForTrack(it) },
                                loadEmbeddedArt = { viewModel.loadEmbeddedArt(it) },
                                bottomContentPadding = bottomPadding
                            )

                            ZobifyTab.SOUND_LAB -> SoundLabScreen(
                                soundLabState = soundLabState,
                                playbackSpeed = playerState.playbackSpeed,
                                onToggleEnabled = { viewModel.setEqEnabled(it) },
                                onApplyPreset = { viewModel.applyEqPreset(it) },
                                onBandLevelChange = { idx, level -> viewModel.updateEqBand(idx, level) },
                                onBassBoostChange = { viewModel.updateBassBoost(it) },
                                onVirtualizerChange = { viewModel.updateVirtualizer(it) },
                                onPlaybackSpeedChange = { viewModel.setPlaybackSpeed(it) },
                                bottomContentPadding = bottomPadding
                            )
                        }
                    }

                    if (playerState.currentTrack != null) {
                        MiniPlayerBar(
                            playerState = playerState,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onSkipNext = { viewModel.skipToNext() },
                            onOpenNowPlaying = { viewModel.setNowPlayingVisible(true) },
                            loadEmbeddedArt = { viewModel.loadEmbeddedArt(it) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .let { mod ->
                                    if (useNavigationRail) mod.navigationBarsPadding() else mod
                                }
                        )
                    }
                }
            }
        }

        // Full-Screen Now Playing Overlay
        AnimatedVisibility(
            visible = uiState.showNowPlaying && playerState.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            val activeTrack = playerState.currentTrack
            NowPlayingFullScreen(
                playerState = playerState,
                isFavorite = activeTrack != null && favoriteIds.contains(activeTrack.id),
                onClose = { viewModel.setNowPlayingVisible(false) },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onSeekTo = { viewModel.seekTo(it) },
                onSkipNext = { viewModel.skipToNext() },
                onSkipPrev = { viewModel.skipToPrevious() },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onToggleFavorite = { activeTrack?.let { viewModel.toggleFavorite(it.id) } },
                onOpenQueue = { viewModel.setQueueSheetVisible(true) },
                onOpenAddToPlaylist = {
                    activeTrack?.let { viewModel.openPlaylistPickerForTrack(it) }
                },
                onOpenMetadata = {
                    activeTrack?.let { viewModel.openMetadataDialogForTrack(it) }
                },
                onOpenSoundLab = { viewModel.selectTab(ZobifyTab.SOUND_LAB) },
                onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                onSetSleepTimer = { viewModel.setSleepTimerMinutes(it) },
                loadEmbeddedArt = { viewModel.loadEmbeddedArt(it) }
            )
        }

        if (uiState.showQueueSheet) {
            QueueBottomSheet(
                playerState = playerState,
                onDismiss = { viewModel.setQueueSheetVisible(false) },
                onSkipToIndex = { viewModel.skipToQueueIndex(it) },
                onRemoveIndex = { viewModel.removeFromQueue(it) },
                loadEmbeddedArt = { viewModel.loadEmbeddedArt(it) }
            )
        }

        if (uiState.showCreatePlaylistDialog || uiState.playlistToRename != null) {
            CreateOrRenamePlaylistDialog(
                existingPlaylist = uiState.playlistToRename,
                onDismiss = {
                    viewModel.setCreatePlaylistDialogVisible(false)
                    viewModel.setPlaylistToRename(null)
                },
                onConfirm = { name, desc ->
                    val editing = uiState.playlistToRename
                    if (editing == null) {
                        viewModel.createPlaylist(name, desc)
                    } else {
                        viewModel.renamePlaylist(editing.id, name, desc)
                    }
                }
            )
        }

        uiState.trackForPlaylistPicker?.let { track ->
            PlaylistPickerDialog(
                track = track,
                playlists = playlists,
                onDismiss = { viewModel.openPlaylistPickerForTrack(null) },
                onSelectPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, track.id) },
                onCreateNewPlaylist = {
                    viewModel.openPlaylistPickerForTrack(null)
                    viewModel.setCreatePlaylistDialogVisible(true)
                }
            )
        }

        uiState.trackForMetadataDialog?.let { track ->
            TrackMetadataDialog(
                track = track,
                onDismiss = { viewModel.openMetadataDialogForTrack(null) },
                onSave = { title, artist, album ->
                    viewModel.saveTrackMetadata(track.id, title, artist, album)
                },
                onReset = { viewModel.resetTrackMetadata(track.id) }
            )
        }
    }
}

@Composable
private fun ZobifyTopHeader(
    onPickAudio: () -> Unit,
    onRescan: () -> Unit
) {
    Surface(
        color = ObsidianBg,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.zobify_launcher_icon),
                    contentDescription = "ZOBIFY mark",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.brand_tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonBright
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onPickAudio,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(ObsidianCard)
                        .testTag("top_pick_audio_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AudioFile,
                        contentDescription = "Pick audio file",
                        tint = TextSecondary
                    )
                }
                IconButton(
                    onClick = onRescan,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(CrimsonPrimary)
                        .testTag("top_rescan_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Scan music library",
                        tint = TextPrimary
                    )
                }
            }
        }
    }
}
