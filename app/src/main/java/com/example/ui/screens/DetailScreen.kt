package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.PlaylistCollageArt
import com.example.ui.components.TrackRow
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalDynamicTrackColors
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneError
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary

@Composable
fun CollectionDetailScreen(
    title: String,
    subtitle: String,
    artUris: List<Uri>,
    tracks: List<Track>,
    isCustomPlaylist: Boolean,
    favoriteIds: Set<Long>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlayTrackAt: (Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onMovePlaylistTrack: ((Int, Int) -> Unit)? = null,
    onRenamePlaylist: (() -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        dynamicColors.gradientTop.copy(alpha = 0.50f),
                        NocturneBackground,
                        NocturneBackground,
                    )
                )
            ),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 16.dp),
        ) {
            item {
                // Top navigation row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = NocturneTextPrimary,
                        )
                    }

                    if (isCustomPlaylist) {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Playlist options",
                                    tint = NocturneTextPrimary,
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = NocturneSurfaceElevated,
                            ) {
                                if (onRenamePlaylist != null) {
                                    DropdownMenuItem(
                                        text = { Text("Rename Playlist", color = NocturneTextPrimary) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = NocturneTextSecondary)
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onRenamePlaylist()
                                        },
                                    )
                                }
                                if (onDeletePlaylist != null) {
                                    DropdownMenuItem(
                                        text = { Text("Delete Playlist", color = NocturneError) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = NocturneError)
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onDeletePlaylist()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hero Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (artUris.size > 1) {
                        PlaylistCollageArt(
                            artUris = artUris,
                            contentDescription = title,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.size(180.dp),
                        )
                    } else {
                        AlbumArtImage(
                            artUri = artUris.firstOrNull(),
                            contentDescription = title,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.size(180.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = NocturneTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val totalDuration = tracks.sumOf { it.durationMs }
                    Text(
                        text = "$subtitle · ${tracks.size} tracks · ${formatDuration(totalDuration)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NocturneTextSecondary,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = onPlayAll,
                            enabled = tracks.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = dynamicColors.accent,
                                contentColor = NocturneBackground,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_play_all"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_play_all))
                        }

                        OutlinedButton(
                            onClick = onShuffle,
                            enabled = tracks.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_shuffle"),
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = NocturneTextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_shuffle), color = NocturneTextPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            itemsIndexed(tracks, key = { idx, t -> "${idx}_${t.id}" }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = track.id == currentTrackId,
                    isPlaying = isPlaying,
                    isFavorite = track.id in favoriteIds,
                    onClick = { onPlayTrackAt(index) },
                    onMoreClick = { onTrackMoreClick(track) },
                    trailingPrefix = if (isCustomPlaylist && onMovePlaylistTrack != null && tracks.size > 1) {
                        {
                            Row {
                                if (index > 0) {
                                    IconButton(
                                        onClick = { onMovePlaylistTrack(index, index - 1) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = "Move up",
                                            tint = NocturneTextSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                if (index < tracks.lastIndex) {
                                    IconButton(
                                        onClick = { onMovePlaylistTrack(index, index + 1) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = "Move down",
                                            tint = NocturneTextSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else null,
                )
            }
        }
    }
}
