package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Album
import com.example.data.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.FormatBadge
import com.example.ui.components.TrackRow
import com.example.ui.theme.LocalDynamicTrackColors
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneLosslessGold
import com.example.ui.theme.NocturneRose
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneSurfaceGlass
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import java.util.Calendar

@Composable
fun HomeScreen(
    tracks: List<Track>,
    albums: List<Album>,
    favoriteTracks: List<Track>,
    recentlyPlayed: List<Track>,
    losslessTracks: List<Track>,
    favoriteIds: Set<Long>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    isScanning: Boolean,
    bottomContentPadding: PaddingValues,
    onRescan: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenRecentlyPlayed: () -> Unit,
    onOpenLossless: () -> Unit,
    onShuffleAll: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onPlayTracks: (List<Track>, Int, String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..16 -> R.string.home_greeting_afternoon
            in 17..21 -> R.string.home_greeting_evening
            else -> R.string.home_greeting_night
        }
    }

    val recentAlbums = remember(albums, tracks) {
        val latestByAlbum = tracks.groupBy { it.albumId }.mapValues { entry ->
            entry.value.maxOf { it.dateAddedSec }
        }
        albums.sortedByDescending { latestByAlbum[it.id] ?: 0L }.take(12)
    }

    val jumpBackIn = remember(recentlyPlayed, tracks) {
        if (recentlyPlayed.isNotEmpty()) recentlyPlayed.take(15) else tracks.take(15)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        dynamicColors.gradientTop.copy(alpha = 0.45f),
                        NocturneBackground,
                        NocturneBackground,
                    )
                )
            ),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
            ),
        ) {
            // Top Greeting & Offline Rescan Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(greetingRes),
                            style = MaterialTheme.typography.headlineMedium,
                            color = NocturneTextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (tracks.isEmpty()) {
                                stringResource(R.string.home_privacy_badge)
                            } else {
                                "${tracks.size} local tracks · ${losslessTracks.size} lossless"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = dynamicColors.accent.copy(alpha = 0.9f),
                        )
                    }

                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                            color = dynamicColors.accent,
                        )
                    } else {
                        IconButton(
                            onClick = onRescan,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_rescan_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.home_rescan),
                                tint = NocturneTextPrimary,
                            )
                        }
                    }
                }
            }

            if (tracks.isEmpty() && !isScanning) {
                item {
                    EmptyLibraryCard(onRescan = onRescan)
                }
            } else {
                // 2x2 Quick Access Tiles (Spotify-inspired)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            QuickTile(
                                title = stringResource(R.string.home_quick_favorites),
                                subtitle = "${favoriteTracks.size} tracks",
                                icon = Icons.Rounded.Favorite,
                                iconTint = NocturneRose,
                                onClick = onOpenFavorites,
                                modifier = Modifier.weight(1f).testTag("home_tile_favorites"),
                            )
                            QuickTile(
                                title = stringResource(R.string.home_quick_recent),
                                subtitle = "${recentlyPlayed.size} played",
                                icon = Icons.Rounded.History,
                                iconTint = dynamicColors.accent,
                                onClick = onOpenRecentlyPlayed,
                                modifier = Modifier.weight(1f).testTag("home_tile_recent"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            QuickTile(
                                title = stringResource(R.string.home_quick_lossless),
                                subtitle = "${losslessTracks.size} FLAC/ALAC",
                                icon = Icons.Rounded.GraphicEq,
                                iconTint = NocturneLosslessGold,
                                onClick = onOpenLossless,
                                modifier = Modifier.weight(1f).testTag("home_tile_lossless"),
                            )
                            QuickTile(
                                title = stringResource(R.string.home_quick_shuffle_all),
                                subtitle = "${tracks.size} songs",
                                icon = Icons.Rounded.Shuffle,
                                iconTint = NocturneTextPrimary,
                                onClick = onShuffleAll,
                                modifier = Modifier.weight(1f).testTag("home_tile_shuffle"),
                            )
                        }
                    }
                }

                // Recently Added Albums Carousel
                if (recentAlbums.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.home_recently_added),
                            style = MaterialTheme.typography.titleLarge,
                            color = NocturneTextPrimary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(recentAlbums, key = { it.id }) { album ->
                                AlbumCarouselCard(
                                    album = album,
                                    onClick = { onAlbumClick(album) },
                                )
                            }
                        }
                    }
                }

                // Jump Back In Track List
                if (jumpBackIn.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.home_jump_back_in),
                            style = MaterialTheme.typography.titleLarge,
                            color = NocturneTextPrimary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 6.dp),
                        )
                    }

                    val sourceLabel = if (recentlyPlayed.isNotEmpty()) "Recently Played" else "All Songs"
                    itemsIndexed(jumpBackIn, key = { _, track -> track.id }) { index, track ->
                        TrackRow(
                            track = track,
                            isCurrentTrack = track.id == currentTrackId,
                            isPlaying = isPlaying,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onPlayTracks(jumpBackIn, index, sourceLabel) },
                            onMoreClick = { onTrackMoreClick(track) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = NocturneSurfaceElevated.copy(alpha = 0.92f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(62.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(NocturneSurfaceGlass),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = NocturneTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NocturneTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AlbumCarouselCard(
    album: Album,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(148.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp),
    ) {
        Box {
            AlbumArtImage(
                artUri = album.artUri,
                contentDescription = album.name,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )
            if (album.hasLossless) {
                FormatBadge(
                    formatLabel = "LOSSLESS",
                    isLossless = true,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.name,
            style = MaterialTheme.typography.titleSmall,
            color = NocturneTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = album.artist,
            style = MaterialTheme.typography.bodySmall,
            color = NocturneTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyLibraryCard(onRescan: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_library_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(18.dp)),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = NocturneTextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = NocturneTextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(14.dp))
        TextButton(onClick = onRescan) {
            Text(stringResource(R.string.home_rescan))
        }
    }
}
