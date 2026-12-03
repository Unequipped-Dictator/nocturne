package com.example.ui.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.LibraryCategory
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.ui.components.CreateRenamePlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NowPlayingSheet
import com.example.ui.components.PlaylistPickerDialog
import com.example.ui.components.TrackInfoDialog
import com.example.ui.components.TrackOptionsBottomSheet
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PermissionGateScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.LocalDynamicTrackColors
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneSurface
import com.example.ui.theme.NocturneTextMuted
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.theme.NocturneTheme
import com.example.ui.viewmodel.NocturneViewModel

object NavRoutes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val DETAIL = "detail/{type}/{key}"

    fun detailRoute(type: String, key: String): String =
        "detail/${Uri.encode(type)}/${Uri.encode(key)}"
}

@Composable
fun NocturneApp(viewModel: NocturneViewModel) {
    val context = LocalContext.current
    val dynamicColors by viewModel.dynamicColors.collectAsStateWithLifecycle()

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by rememberSaveable { mutableStateOf(false) }

    val permissionsToRequest = remember(audioPermission) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(audioPermission, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            arrayOf(audioPermission)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = granted
        if (!granted) {
            permissionDeniedOnce = true
        } else {
            viewModel.scanLibrary()
        }
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) {
            viewModel.scanLibrary()
        }
    }

    NocturneTheme(dynamicColors = dynamicColors) {
        if (!hasAudioPermission) {
            PermissionGateScreen(
                wasDenied = permissionDeniedOnce,
                onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                },
            )
        } else {
            NocturneMainShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun NocturneMainShell(viewModel: NocturneViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayedTracks.collectAsStateWithLifecycle()
    val losslessTracks by viewModel.losslessTracks.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedLibraryCategory.collectAsStateWithLifecycle()
    val trackTechInfo by viewModel.trackTechInfo.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var isPlayerExpanded by rememberSaveable { mutableStateOf(false) }

    // Modal state
    var optionsTargetTrack by remember { mutableStateOf<Track?>(null) }
    var optionsPlaylistIdContext by remember { mutableStateOf<Long?>(null) }
    var playlistPickerTrack by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamePlaylistTarget by remember { mutableStateOf<Playlist?>(null) }

    LaunchedEffect(snackbarMsg, playbackState.errorMessage) {
        val msg = snackbarMsg ?: playbackState.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
            viewModel.playbackController.clearError()
        }
    }

    val dynamicColors = LocalDynamicTrackColors.current
    val hasMiniPlayer = playbackState.currentTrack != null
    val miniPlayerHeightPadding = if (hasMiniPlayer) 80.dp else 0.dp

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(NocturneBackground)) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = NocturneSurface,
                    modifier = Modifier.fillMaxHeight().statusBarsPadding(),
                ) {
                    Spacer(modifier = Modifier.weight(0.2f))
                    NavTabItem(
                        selected = currentRoute == NavRoutes.HOME,
                        onClick = { navigateToTab(NavRoutes.HOME) },
                        iconSelected = Icons.Rounded.Home,
                        iconUnselected = Icons.Outlined.Home,
                        label = stringResource(R.string.nav_home),
                        accent = dynamicColors.accent,
                        asRail = true,
                        testTag = "nav_home",
                    )
                    NavTabItem(
                        selected = currentRoute == NavRoutes.SEARCH,
                        onClick = { navigateToTab(NavRoutes.SEARCH) },
                        iconSelected = Icons.Rounded.Search,
                        iconUnselected = Icons.Outlined.Search,
                        label = stringResource(R.string.nav_search),
                        accent = dynamicColors.accent,
                        asRail = true,
                        testTag = "nav_search",
                    )
                    NavTabItem(
                        selected = currentRoute == NavRoutes.LIBRARY,
                        onClick = { navigateToTab(NavRoutes.LIBRARY) },
                        iconSelected = Icons.Rounded.LibraryMusic,
                        iconUnselected = Icons.Outlined.LibraryMusic,
                        label = stringResource(R.string.nav_library),
                        accent = dynamicColors.accent,
                        asRail = true,
                        testTag = "nav_library",
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                containerColor = NocturneBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (hasMiniPlayer) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                isFavorite = playbackState.currentTrack?.id in favoriteIds,
                                onExpand = { isPlayerExpanded = true },
                                onPlayPause = { viewModel.playbackController.togglePlayPause() },
                                onNext = { viewModel.playbackController.skipNext() },
                                onPrevious = { viewModel.playbackController.skipPrevious() },
                                onToggleFavorite = {
                                    playbackState.currentTrack?.let { viewModel.toggleFavorite(it) }
                                },
                            )
                        }
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = NocturneSurface.copy(alpha = 0.96f),
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                NavigationBarItem(
                                    selected = currentRoute == NavRoutes.HOME,
                                    onClick = { navigateToTab(NavRoutes.HOME) },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentRoute == NavRoutes.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_home)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = dynamicColors.accent,
                                        selectedTextColor = NocturneTextPrimary,
                                        indicatorColor = dynamicColors.accent.copy(alpha = 0.16f),
                                        unselectedIconColor = NocturneTextMuted,
                                        unselectedTextColor = NocturneTextMuted,
                                    ),
                                    modifier = Modifier.testTag("nav_home"),
                                )
                                NavigationBarItem(
                                    selected = currentRoute == NavRoutes.SEARCH,
                                    onClick = { navigateToTab(NavRoutes.SEARCH) },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentRoute == NavRoutes.SEARCH) Icons.Rounded.Search else Icons.Outlined.Search,
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_search)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = dynamicColors.accent,
                                        selectedTextColor = NocturneTextPrimary,
                                        indicatorColor = dynamicColors.accent.copy(alpha = 0.16f),
                                        unselectedIconColor = NocturneTextMuted,
                                        unselectedTextColor = NocturneTextMuted,
                                    ),
                                    modifier = Modifier.testTag("nav_search"),
                                )
                                NavigationBarItem(
                                    selected = currentRoute == NavRoutes.LIBRARY,
                                    onClick = { navigateToTab(NavRoutes.LIBRARY) },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentRoute == NavRoutes.LIBRARY) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic,
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_library)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = dynamicColors.accent,
                                        selectedTextColor = NocturneTextPrimary,
                                        indicatorColor = dynamicColors.accent.copy(alpha = 0.16f),
                                        unselectedIconColor = NocturneTextMuted,
                                        unselectedTextColor = NocturneTextMuted,
                                    ),
                                    modifier = Modifier.testTag("nav_library"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                val combinedBottomPadding = PaddingValues(
                    bottom = innerPadding.calculateBottomPadding() + 8.dp,
                )

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    composable(NavRoutes.HOME) {
                        HomeScreen(
                            tracks = tracks,
                            albums = albums,
                            favoriteTracks = favoriteTracks,
                            recentlyPlayed = recentlyPlayed,
                            losslessTracks = losslessTracks,
                            favoriteIds = favoriteIds,
                            currentTrackId = playbackState.currentTrack?.id,
                            isPlaying = playbackState.isPlaying,
                            isScanning = isScanning,
                            bottomContentPadding = combinedBottomPadding,
                            onRescan = { viewModel.scanLibrary() },
                            onOpenFavorites = {
                                navController.navigate(NavRoutes.detailRoute("favorites", "all"))
                            },
                            onOpenRecentlyPlayed = {
                                navController.navigate(NavRoutes.detailRoute("recent", "all"))
                            },
                            onOpenLossless = {
                                navController.navigate(NavRoutes.detailRoute("lossless", "all"))
                            },
                            onShuffleAll = {
                                viewModel.shuffleAndPlay(tracks, "All Songs")
                            },
                            onAlbumClick = { album ->
                                navController.navigate(NavRoutes.detailRoute("album", album.id.toString()))
                            },
                            onPlayTracks = { list, idx, src -> viewModel.playTracks(list, idx, src) },
                            onTrackMoreClick = { track ->
                                optionsPlaylistIdContext = null
                                optionsTargetTrack = track
                            },
                        )
                    }

                    composable(NavRoutes.SEARCH) {
                        SearchScreen(
                            query = searchQuery,
                            filter = searchFilter,
                            results = searchResults,
                            favoriteIds = favoriteIds,
                            currentTrackId = playbackState.currentTrack?.id,
                            isPlaying = playbackState.isPlaying,
                            bottomContentPadding = combinedBottomPadding,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onFilterChange = { viewModel.updateSearchFilter(it) },
                            onPlayTracks = { list, idx, src -> viewModel.playTracks(list, idx, src) },
                            onTrackMoreClick = { track ->
                                optionsPlaylistIdContext = null
                                optionsTargetTrack = track
                            },
                            onAlbumClick = { album ->
                                navController.navigate(NavRoutes.detailRoute("album", album.id.toString()))
                            },
                            onArtistClick = { artist ->
                                navController.navigate(NavRoutes.detailRoute("artist", artist.name))
                            },
                            onPlaylistClick = { playlist ->
                                navController.navigate(NavRoutes.detailRoute("playlist", playlist.id.toString()))
                            },
                            onFolderClick = { folder ->
                                navController.navigate(NavRoutes.detailRoute("folder", folder.path))
                            },
                        )
                    }

                    composable(NavRoutes.LIBRARY) {
                        LibraryScreen(
                            selectedCategory = selectedCategory,
                            sortOrder = userPrefs.sortOrder,
                            playlists = playlists,
                            tracks = tracks,
                            albums = albums,
                            artists = artists,
                            folders = folders,
                            favoriteTracks = favoriteTracks,
                            favoriteIds = favoriteIds,
                            currentTrackId = playbackState.currentTrack?.id,
                            isPlaying = playbackState.isPlaying,
                            bottomContentPadding = combinedBottomPadding,
                            onSelectCategory = { viewModel.selectLibraryCategory(it) },
                            onChangeSortOrder = { viewModel.setSortOrder(it) },
                            onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                            onPlaylistClick = { playlist ->
                                navController.navigate(NavRoutes.detailRoute("playlist", playlist.id.toString()))
                            },
                            onAlbumClick = { album ->
                                navController.navigate(NavRoutes.detailRoute("album", album.id.toString()))
                            },
                            onArtistClick = { artist ->
                                navController.navigate(NavRoutes.detailRoute("artist", artist.name))
                            },
                            onFolderClick = { folder ->
                                navController.navigate(NavRoutes.detailRoute("folder", folder.path))
                            },
                            onPlayTracks = { list, idx, src -> viewModel.playTracks(list, idx, src) },
                            onShuffleTracks = { list, src -> viewModel.shuffleAndPlay(list, src) },
                            onTrackMoreClick = { track ->
                                optionsPlaylistIdContext = null
                                optionsTargetTrack = track
                            },
                        )
                    }

                    composable(
                        route = NavRoutes.DETAIL,
                        arguments = listOf(
                            navArgument("type") { type = NavType.StringType },
                            navArgument("key") { type = NavType.StringType },
                        ),
                    ) { entry ->
                        val type = Uri.decode(entry.arguments?.getString("type").orEmpty())
                        val key = Uri.decode(entry.arguments?.getString("key").orEmpty())

                        val resolved = when (type) {
                            "album" -> {
                                val album = albums.find { it.id.toString() == key }
                                DetailConfig(
                                    title = album?.name ?: "Album",
                                    subtitle = album?.artist ?: "Unknown Artist",
                                    artUris = listOfNotNull(album?.artUri),
                                    tracks = album?.tracks.orEmpty(),
                                    playlist = null,
                                )
                            }
                            "artist" -> {
                                val artist = artists.find { it.name == key }
                                DetailConfig(
                                    title = artist?.name ?: key,
                                    subtitle = "${artist?.albumCount ?: 0} Albums",
                                    artUris = listOfNotNull(artist?.artUri),
                                    tracks = artist?.tracks.orEmpty(),
                                    playlist = null,
                                )
                            }
                            "folder" -> {
                                val folder = folders.find { it.path == key }
                                DetailConfig(
                                    title = folder?.name ?: "Folder",
                                    subtitle = folder?.path ?: key,
                                    artUris = folder?.tracks?.map { it.albumArtUri }?.distinct()?.take(4).orEmpty(),
                                    tracks = folder?.tracks.orEmpty(),
                                    playlist = null,
                                )
                            }
                            "playlist" -> {
                                val pl = playlists.find { it.id.toString() == key }
                                DetailConfig(
                                    title = pl?.name ?: "Playlist",
                                    subtitle = "Custom Playlist",
                                    artUris = pl?.artUris.orEmpty(),
                                    tracks = pl?.tracks.orEmpty(),
                                    playlist = pl,
                                )
                            }
                            "favorites" -> DetailConfig(
                                title = "Favorites",
                                subtitle = "Liked Offline Tracks",
                                artUris = favoriteTracks.map { it.albumArtUri }.distinct().take(4),
                                tracks = favoriteTracks,
                                playlist = null,
                            )
                            "recent" -> DetailConfig(
                                title = "Recently Played",
                                subtitle = "Local History",
                                artUris = recentlyPlayed.map { it.albumArtUri }.distinct().take(4),
                                tracks = recentlyPlayed,
                                playlist = null,
                            )
                            "lossless" -> DetailConfig(
                                title = "Lossless Audio",
                                subtitle = "FLAC · ALAC · WAV",
                                artUris = losslessTracks.map { it.albumArtUri }.distinct().take(4),
                                tracks = losslessTracks,
                                playlist = null,
                            )
                            else -> DetailConfig("Collection", "", emptyList(), emptyList(), null)
                        }

                        CollectionDetailScreen(
                            title = resolved.title,
                            subtitle = resolved.subtitle,
                            artUris = resolved.artUris,
                            tracks = resolved.tracks,
                            isCustomPlaylist = resolved.playlist != null,
                            favoriteIds = favoriteIds,
                            currentTrackId = playbackState.currentTrack?.id,
                            isPlaying = playbackState.isPlaying,
                            bottomContentPadding = combinedBottomPadding,
                            onBack = { navController.popBackStack() },
                            onPlayAll = { viewModel.playTracks(resolved.tracks, 0, resolved.title) },
                            onShuffle = { viewModel.shuffleAndPlay(resolved.tracks, resolved.title) },
                            onPlayTrackAt = { idx -> viewModel.playTracks(resolved.tracks, idx, resolved.title) },
                            onTrackMoreClick = { track ->
                                optionsPlaylistIdContext = resolved.playlist?.id
                                optionsTargetTrack = track
                            },
                            onMovePlaylistTrack = resolved.playlist?.let { pl ->
                                { from, to -> viewModel.movePlaylistTrack(pl.id, from, to) }
                            },
                            onRenamePlaylist = resolved.playlist?.let { pl ->
                                { renamePlaylistTarget = pl }
                            },
                            onDeletePlaylist = resolved.playlist?.let { pl ->
                                {
                                    viewModel.deletePlaylist(pl.id)
                                    navController.popBackStack()
                                }
                            },
                        )
                    }
                }
            }
        }

        // Full-Screen Now Playing Sheet
        AnimatedVisibility(
            visible = isPlayerExpanded && playbackState.currentTrack != null,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(durationMillis = 280),
            ),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(durationMillis = 240),
            ),
        ) {
            NowPlayingSheet(
                playbackState = playbackState,
                lyricsState = lyricsState,
                isFavorite = playbackState.currentTrack?.id in favoriteIds,
                onCollapse = { isPlayerExpanded = false },
                onPlayPause = { viewModel.playbackController.togglePlayPause() },
                onSeek = { viewModel.playbackController.seekTo(it) },
                onNext = { viewModel.playbackController.skipNext() },
                onPrevious = { viewModel.playbackController.skipPrevious() },
                onToggleShuffle = { viewModel.playbackController.toggleShuffle() },
                onCycleRepeat = { viewModel.playbackController.cycleRepeatMode() },
                onToggleFavorite = {
                    playbackState.currentTrack?.let { viewModel.toggleFavorite(it) }
                },
                onMoreClick = { track ->
                    optionsPlaylistIdContext = null
                    optionsTargetTrack = track
                },
                onSkipToQueueIndex = { idx -> viewModel.playbackController.skipToQueueIndex(idx) },
                onMoveQueueItem = { from, to -> viewModel.playbackController.moveQueueItem(from, to) },
                onRemoveQueueItem = { idx -> viewModel.playbackController.removeQueueItem(idx) },
                onClearUpcoming = { viewModel.playbackController.clearUpcoming() },
            )
        }
    }

    // Track Context Bottom Sheet
    optionsTargetTrack?.let { track ->
        val plId = optionsPlaylistIdContext
        TrackOptionsBottomSheet(
            track = track,
            isFavorite = track.id in favoriteIds,
            showRemoveFromPlaylist = plId != null,
            onDismiss = { optionsTargetTrack = null },
            onPlayNext = { viewModel.playNext(track) },
            onAddToQueue = { viewModel.addToQueue(track) },
            onAddToPlaylist = { playlistPickerTrack = track },
            onToggleFavorite = { viewModel.toggleFavorite(track) },
            onGoToAlbum = {
                isPlayerExpanded = false
                navController.navigate(NavRoutes.detailRoute("album", track.albumId.toString()))
            },
            onGoToArtist = {
                isPlayerExpanded = false
                navController.navigate(NavRoutes.detailRoute("artist", track.artist))
            },
            onRemoveFromPlaylist = plId?.let { id ->
                { viewModel.removeTrackFromPlaylist(id, track) }
            },
            onShowTrackInfo = { viewModel.inspectTrackInfo(track) },
        )
    }

    // Add to Playlist Picker
    playlistPickerTrack?.let { track ->
        PlaylistPickerDialog(
            playlists = playlists,
            onDismiss = { playlistPickerTrack = null },
            onSelectPlaylist = { pl ->
                viewModel.addTrackToPlaylist(pl, track)
                playlistPickerTrack = null
            },
            onCreateNewWithTrack = { name ->
                viewModel.createPlaylist(name, initialTrack = track)
                playlistPickerTrack = null
            },
        )
    }

    // Create New Playlist Dialog
    if (showCreatePlaylistDialog) {
        CreateRenamePlaylistDialog(
            title = stringResource(R.string.playlist_create_title),
            confirmLabel = stringResource(R.string.action_create),
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreatePlaylistDialog = false
                viewModel.selectLibraryCategory(LibraryCategory.PLAYLISTS)
            },
        )
    }

    // Rename Playlist Dialog
    renamePlaylistTarget?.let { playlist ->
        CreateRenamePlaylistDialog(
            title = stringResource(R.string.playlist_rename_title),
            initialName = playlist.name,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { renamePlaylistTarget = null },
            onConfirm = { newName ->
                viewModel.renamePlaylist(playlist.id, newName)
                renamePlaylistTarget = null
            },
        )
    }

    // Track Audio Technical Info Dialog
    trackTechInfo?.let { info ->
        TrackInfoDialog(
            info = info,
            onDismiss = { viewModel.dismissTrackInfo() },
        )
    }
}

@Composable
private fun NavTabItem(
    selected: Boolean,
    onClick: () -> Unit,
    iconSelected: androidx.compose.ui.graphics.vector.ImageVector,
    iconUnselected: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    asRail: Boolean,
    testTag: String,
) {
    if (asRail) {
        NavigationRailItem(
            selected = selected,
            onClick = onClick,
            icon = {
                Icon(
                    imageVector = if (selected) iconSelected else iconUnselected,
                    contentDescription = null,
                )
            },
            label = { Text(label) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = accent,
                selectedTextColor = NocturneTextPrimary,
                indicatorColor = accent.copy(alpha = 0.16f),
                unselectedIconColor = NocturneTextMuted,
                unselectedTextColor = NocturneTextMuted,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

private data class DetailConfig(
    val title: String,
    val subtitle: String,
    val artUris: List<Uri>,
    val tracks: List<Track>,
    val playlist: Playlist?,
)
