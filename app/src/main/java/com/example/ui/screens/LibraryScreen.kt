package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Album
import com.example.data.model.Artist
import com.example.data.model.LibraryCategory
import com.example.data.model.MusicFolder
import com.example.data.model.Playlist
import com.example.data.model.SortOrder
import com.example.data.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.PlaylistCollageArt
import com.example.ui.components.TrackRow
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalDynamicTrackColors
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneDivider
import com.example.ui.theme.NocturneRose
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneSurfaceGlass
import com.example.ui.theme.NocturneTextMuted
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary

@Composable
fun LibraryScreen(
    selectedCategory: LibraryCategory,
    sortOrder: SortOrder,
    playlists: List<Playlist>,
    tracks: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    folders: List<MusicFolder>,
    favoriteTracks: List<Track>,
    favoriteIds: Set<Long>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    bottomContentPadding: PaddingValues,
    onSelectCategory: (LibraryCategory) -> Unit,
    onChangeSortOrder: (SortOrder) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onFolderClick: (MusicFolder) -> Unit,
    onPlayTracks: (List<Track>, Int, String) -> Unit,
    onShuffleTracks: (List<Track>, String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NocturneBackground),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.headlineMedium,
                color = NocturneTextPrimary,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectedCategory == LibraryCategory.SONGS) {
                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_sort_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = stringResource(R.string.library_sort),
                                tint = NocturneTextPrimary,
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            containerColor = NocturneSurfaceElevated,
                        ) {
                            SortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(order.label, color = NocturneTextPrimary) },
                                    trailingIcon = {
                                        if (order == sortOrder) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = dynamicColors.accent)
                                        }
                                    },
                                    onClick = {
                                        onChangeSortOrder(order)
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onCreatePlaylistClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("library_create_playlist_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.library_create_playlist),
                        tint = NocturneTextPrimary,
                    )
                }
            }
        }

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LibraryCategory.entries) { cat ->
                val selected = cat == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = dynamicColors.accent.copy(alpha = 0.20f),
                        selectedLabelColor = dynamicColors.accent,
                        containerColor = NocturneSurfaceElevated,
                        labelColor = NocturneTextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = NocturneDivider,
                        selectedBorderColor = dynamicColors.accent.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.testTag("library_chip_${cat.name.lowercase()}"),
                )
            }
        }

        val bottomPad = bottomContentPadding.calculateBottomPadding() + 16.dp

        when (selectedCategory) {
            LibraryCategory.PLAYLISTS -> {
                if (playlists.isEmpty()) {
                    CenteredEmptyNote(
                        title = stringResource(R.string.library_no_playlists),
                        subtitle = stringResource(R.string.library_no_playlists_hint),
                        actionLabel = stringResource(R.string.library_create_playlist),
                        onAction = onCreatePlaylistClick,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPad),
                    ) {
                        items(playlists, key = { it.id }) { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlaylistClick(playlist) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlaylistCollageArt(
                                    artUris = playlist.artUris,
                                    contentDescription = playlist.name,
                                    modifier = Modifier.size(58.dp),
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NocturneTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${playlist.trackCount} tracks · ${formatDuration(playlist.totalDurationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NocturneTextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryCategory.SONGS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPad),
                ) {
                    if (tracks.isNotEmpty()) {
                        item {
                            ShuffleHeaderRow(
                                countLabel = "${tracks.size} songs",
                                onShuffle = { onShuffleTracks(tracks, "All Songs") },
                            )
                        }
                    }
                    itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                        TrackRow(
                            track = track,
                            isCurrentTrack = track.id == currentTrackId,
                            isPlaying = isPlaying,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onPlayTracks(tracks, index, "All Songs") },
                            onMoreClick = { onTrackMoreClick(track) },
                        )
                    }
                }
            }

            LibraryCategory.ALBUMS -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(albums, key = { it.id }) { album ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAlbumClick(album) },
                        ) {
                            AlbumArtImage(
                                artUri = album.artUri,
                                contentDescription = album.name,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = NocturneTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${album.artist} · ${album.trackCount} tracks",
                                style = MaterialTheme.typography.bodySmall,
                                color = NocturneTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            LibraryCategory.ARTISTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPad),
                ) {
                    items(artists, key = { it.name }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onArtistClick(artist) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artUri = artist.artUri,
                                contentDescription = artist.name,
                                shape = CircleShape,
                                modifier = Modifier.size(54.dp),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NocturneTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NocturneTextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            LibraryCategory.FOLDERS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPad),
                ) {
                    items(folders, key = { it.path }) { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFolderClick(folder) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NocturneSurfaceGlass),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = dynamicColors.accent,
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NocturneTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${folder.trackCount} files · ${folder.path}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NocturneTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            LibraryCategory.FAVORITES -> {
                if (favoriteTracks.isEmpty()) {
                    CenteredEmptyNote(
                        title = stringResource(R.string.library_no_favorites),
                        subtitle = stringResource(R.string.library_no_favorites_hint),
                        icon = Icons.Rounded.Favorite,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPad),
                    ) {
                        item {
                            ShuffleHeaderRow(
                                countLabel = "${favoriteTracks.size} favorites",
                                onShuffle = { onShuffleTracks(favoriteTracks, "Favorites") },
                            )
                        }
                        itemsIndexed(favoriteTracks, key = { _, t -> t.id }) { index, track ->
                            TrackRow(
                                track = track,
                                isCurrentTrack = track.id == currentTrackId,
                                isPlaying = isPlaying,
                                isFavorite = true,
                                onClick = { onPlayTracks(favoriteTracks, index, "Favorites") },
                                onMoreClick = { onTrackMoreClick(track) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShuffleHeaderRow(
    countLabel: String,
    onShuffle: () -> Unit,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = countLabel,
            style = MaterialTheme.typography.bodySmall,
            color = NocturneTextSecondary,
        )
        Surface(
            onClick = onShuffle,
            color = NocturneSurfaceGlass,
            shape = RoundedCornerShape(50),
            modifier = Modifier.testTag("library_shuffle_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = dynamicColors.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_shuffle),
                    style = MaterialTheme.typography.labelLarge,
                    color = NocturneTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun CenteredEmptyNote(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NocturneRose.copy(alpha = 0.7f),
                modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = NocturneTextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = NocturneTextSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                onClick = onAction,
                color = dynamicColors.accent,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = NocturneBackground,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}
