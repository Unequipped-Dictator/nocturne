package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Album
import com.example.data.model.Artist
import com.example.data.model.MusicFolder
import com.example.data.model.Playlist
import com.example.data.model.SearchFilter
import com.example.data.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.PlaylistCollageArt
import com.example.ui.components.TrackRow
import com.example.ui.theme.LocalDynamicTrackColors
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneDivider
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneSurfaceGlass
import com.example.ui.theme.NocturneTextMuted
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.viewmodel.SearchResults

@Composable
fun SearchScreen(
    query: String,
    filter: SearchFilter,
    results: SearchResults,
    favoriteIds: Set<Long>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    bottomContentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onPlayTracks: (List<Track>, Int, String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onFolderClick: (MusicFolder) -> Unit,
) {
    val dynamicColors = LocalDynamicTrackColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NocturneBackground),
    ) {
        Text(
            text = stringResource(R.string.nav_search),
            style = MaterialTheme.typography.headlineMedium,
            color = NocturneTextPrimary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = NocturneTextSecondary)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("search_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.search_clear),
                            tint = NocturneTextSecondary,
                        )
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NocturneSurfaceElevated,
                unfocusedContainerColor = NocturneSurfaceElevated,
                focusedBorderColor = dynamicColors.accent,
                unfocusedBorderColor = NocturneDivider,
                focusedTextColor = NocturneTextPrimary,
                unfocusedTextColor = NocturneTextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search_input"),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SearchFilter.entries) { item ->
                val selected = item == filter
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(item) },
                    label = { Text(item.label) },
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
                )
            }
        }

        if (query.isBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = NocturneTextMuted,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.search_empty_prompt),
                    style = MaterialTheme.typography.titleMedium,
                    color = NocturneTextSecondary,
                )
            }
        } else if (results.isEmpty) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.search_no_results, query),
                    style = MaterialTheme.typography.titleMedium,
                    color = NocturneTextSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 16.dp),
            ) {
                if (results.tracks.isNotEmpty()) {
                    item {
                        SectionHeader("Tracks (${results.tracks.size})")
                    }
                    itemsIndexed(results.tracks, key = { _, t -> "tr_${t.id}" }) { index, track ->
                        TrackRow(
                            track = track,
                            isCurrentTrack = track.id == currentTrackId,
                            isPlaying = isPlaying,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onPlayTracks(results.tracks, index, "Search: $query") },
                            onMoreClick = { onTrackMoreClick(track) },
                        )
                    }
                }

                if (results.albums.isNotEmpty()) {
                    item {
                        SectionHeader("Albums (${results.albums.size})")
                    }
                    items(results.albums, key = { "al_${it.id}" }) { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAlbumClick(album) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artUri = album.artUri,
                                contentDescription = album.name,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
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
                                )
                            }
                        }
                    }
                }

                if (results.artists.isNotEmpty()) {
                    item {
                        SectionHeader("Artists (${results.artists.size})")
                    }
                    items(results.artists, key = { "ar_${it.name}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onArtistClick(artist) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artUri = artist.artUri,
                                contentDescription = artist.name,
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NocturneTextPrimary,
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

                if (results.playlists.isNotEmpty()) {
                    item {
                        SectionHeader("Playlists (${results.playlists.size})")
                    }
                    items(results.playlists, key = { "pl_${it.id}" }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlaylistClick(playlist) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlaylistCollageArt(
                                artUris = playlist.artUris,
                                contentDescription = playlist.name,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NocturneTextPrimary,
                                )
                                Text(
                                    text = "${playlist.trackCount} tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NocturneTextSecondary,
                                )
                            }
                        }
                    }
                }

                if (results.folders.isNotEmpty()) {
                    item {
                        SectionHeader("Folders (${results.folders.size})")
                    }
                    items(results.folders, key = { "fd_${it.path}" }) { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFolderClick(folder) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = dynamicColors.accent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NocturneSurfaceGlass)
                                    .padding(10.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NocturneTextPrimary,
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
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = NocturneTextPrimary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
    )
}
