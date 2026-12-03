package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.ui.theme.LocalDynamicTrackColors
import com.example.ui.theme.NocturneDivider
import com.example.ui.theme.NocturneLosslessGold
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneSurfaceGlass
import com.example.ui.theme.NocturneTextMuted
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.viewmodel.TrackTechnicalInfo
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Unknown"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

@Composable
fun AlbumArtImage(
    artUri: Uri?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
) {
    val context = LocalContext.current
    val fallback = painterResource(id = R.drawable.img_default_album_art)
    AsyncImage(
        model = remember(artUri) {
            ImageRequest.Builder(context)
                .data(artUri)
                .crossfade(true)
                .build()
        },
        contentDescription = contentDescription,
        placeholder = fallback,
        error = fallback,
        fallback = fallback,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(shape),
    )
}

@Composable
fun PlaylistCollageArt(
    artUris: List<Uri>,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    when {
        artUris.size >= 4 -> {
            Column(modifier = modifier.clip(shape)) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AlbumArtImage(
                        artUri = artUris[0],
                        contentDescription = null,
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                    )
                    AlbumArtImage(
                        artUri = artUris[1],
                        contentDescription = null,
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                    )
                }
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AlbumArtImage(
                        artUri = artUris[2],
                        contentDescription = null,
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                    )
                    AlbumArtImage(
                        artUri = artUris[3],
                        contentDescription = null,
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                    )
                }
            }
        }
        artUris.isNotEmpty() -> {
            AlbumArtImage(
                artUri = artUris.first(),
                contentDescription = contentDescription,
                modifier = modifier,
                shape = shape,
            )
        }
        else -> {
            AlbumArtImage(
                artUri = null,
                contentDescription = contentDescription,
                modifier = modifier,
                shape = shape,
            )
        }
    }
}

@Composable
fun FormatBadge(
    formatLabel: String,
    isLossless: Boolean,
    modifier: Modifier = Modifier,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    val badgeColor = if (isLossless) NocturneLosslessGold else dynamicColors.accent.copy(alpha = 0.78f)
    val bgColor = if (isLossless) NocturneLosslessGold.copy(alpha = 0.14f) else NocturneSurfaceGlass

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(0.6.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = formatLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (isLossless) NocturneLosslessGold else NocturneTextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
fun PlayingEqualizerIndicator(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val p1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar1",
    )
    val p2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar2",
    )
    val p3 by transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar3",
    )

    Canvas(modifier = modifier.size(size)) {
        val barWidth = this.size.width / 5f
        val heights = if (isPlaying) listOf(p1, p2, p3) else listOf(0.45f, 0.75f, 0.35f)
        heights.forEachIndexed { idx, frac ->
            val x = idx * barWidth * 1.7f + barWidth * 0.3f
            val h = this.size.height * frac
            val y = this.size.height - h
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingPrefix: (@Composable () -> Unit)? = null,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    val titleColor = if (isCurrentTrack) dynamicColors.accent else NocturneTextPrimary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AlbumArtImage(
                artUri = track.albumArtUri,
                contentDescription = "${track.album} artwork",
                modifier = Modifier.size(50.dp),
                shape = RoundedCornerShape(8.dp),
            )
            if (isCurrentTrack) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayingEqualizerIndicator(isPlaying = isPlaying, color = dynamicColors.accent)
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FormatBadge(formatLabel = track.formatLabel, isLossless = track.isLossless)
                Text(
                    text = "${track.artist} · ${formatDuration(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NocturneTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailingPrefix != null) {
            trailingPrefix()
        }

        if (isFavorite) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = dynamicColors.accent,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(16.dp),
            )
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("track_more_${track.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.cd_more_options),
                tint = NocturneTextSecondary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: Track,
    isFavorite: Boolean,
    showRemoveFromPlaylist: Boolean = false,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onShowTrackInfo: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NocturneSurfaceElevated,
        contentColor = NocturneTextPrimary,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtImage(
                    artUri = track.albumArtUri,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = NocturneTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.artist} · ${track.album}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NocturneTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FormatBadge(formatLabel = track.formatLabel, isLossless = track.isLossless)
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = NocturneDivider,
            )

            SheetActionItem(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                label = stringResource(R.string.action_play_next),
                onClick = { onPlayNext(); onDismiss() },
                testTag = "action_play_next",
            )
            SheetActionItem(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = stringResource(R.string.action_add_to_queue),
                onClick = { onAddToQueue(); onDismiss() },
                testTag = "action_add_to_queue",
            )
            SheetActionItem(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = stringResource(R.string.action_add_to_playlist),
                onClick = { onDismiss(); onAddToPlaylist() },
                testTag = "action_add_to_playlist",
            )
            SheetActionItem(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                label = stringResource(
                    if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add
                ),
                onClick = { onToggleFavorite(); onDismiss() },
                testTag = "action_toggle_favorite",
            )
            SheetActionItem(
                icon = Icons.Rounded.Album,
                label = stringResource(R.string.action_go_to_album),
                onClick = { onDismiss(); onGoToAlbum() },
                testTag = "action_go_to_album",
            )
            SheetActionItem(
                icon = Icons.Rounded.Person,
                label = stringResource(R.string.action_go_to_artist),
                onClick = { onDismiss(); onGoToArtist() },
                testTag = "action_go_to_artist",
            )
            if (showRemoveFromPlaylist && onRemoveFromPlaylist != null) {
                SheetActionItem(
                    icon = Icons.Rounded.DeleteOutline,
                    label = stringResource(R.string.action_remove_from_playlist),
                    onClick = { onRemoveFromPlaylist(); onDismiss() },
                    testTag = "action_remove_from_playlist",
                )
            }
            SheetActionItem(
                icon = Icons.Outlined.Info,
                label = stringResource(R.string.action_track_info),
                onClick = { onDismiss(); onShowTrackInfo() },
                testTag = "action_track_info",
            )
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NocturneTextSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = NocturneTextPrimary,
        )
    }
}

@Composable
fun CreateRenamePlaylistDialog(
    title: String,
    initialName: String = "",
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NocturneSurfaceElevated,
        title = { Text(title, color = NocturneTextPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.playlist_name_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playlist_name_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("playlist_dialog_confirm"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = NocturneTextSecondary)
            }
        },
    )
}

@Composable
fun PlaylistPickerDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewWithTrack: (String) -> Unit,
) {
    var showCreateField by remember { mutableStateOf(playlists.isEmpty()) }
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NocturneSurfaceElevated,
        title = {
            Text(
                text = stringResource(R.string.action_add_to_playlist),
                color = NocturneTextPrimary,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = NocturneSurfaceGlass,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCreateField = !showCreateField }
                        .testTag("picker_new_playlist_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = LocalDynamicTrackColors.current.accent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.library_create_playlist),
                            style = MaterialTheme.typography.titleSmall,
                            color = NocturneTextPrimary,
                        )
                    }
                }

                if (showCreateField) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            singleLine = true,
                            label = { Text(stringResource(R.string.playlist_name_hint)) },
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    onCreateNewWithTrack(newName.trim())
                                }
                            },
                            enabled = newName.isNotBlank(),
                        ) {
                            Text(stringResource(R.string.action_create))
                        }
                    }
                }

                if (playlists.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(playlists, key = { it.id }) { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectPlaylist(playlist) }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlaylistCollageArt(
                                    artUris = playlist.artUris,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    shape = RoundedCornerShape(8.dp),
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
                                        color = NocturneTextMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = NocturneTextSecondary)
            }
        },
    )
}

@Composable
fun TrackInfoDialog(
    info: TrackTechnicalInfo,
    onDismiss: () -> Unit,
) {
    val t = info.track
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NocturneSurfaceElevated,
        title = {
            Text(
                text = stringResource(R.string.action_track_info),
                color = NocturneTextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("Title", t.title)
                InfoRow("Artist", t.artist)
                InfoRow("Album", t.album)
                InfoRow("Codec", "${info.refinedFormat} (${if (t.isLossless) "Lossless" else "Compressed"})")
                if (t.bitrateKbps > 0) InfoRow("Bitrate", "${t.bitrateKbps} kbps")
                if (info.sampleRateHz > 0) InfoRow("Sample Rate", "${info.sampleRateHz} Hz")
                InfoRow("Duration", formatDuration(t.durationMs))
                InfoRow("File Size", formatFileSize(t.sizeBytes))
                if (t.filePath.isNotBlank()) InfoRow("Path", t.filePath)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = NocturneTextMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = NocturneTextPrimary,
        )
    }
}
