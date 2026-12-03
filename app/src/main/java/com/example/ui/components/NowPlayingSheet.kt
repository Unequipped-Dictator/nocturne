package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.RepeatModePreference
import com.example.data.model.Track
import com.example.lyrics.LyricsEngine
import com.example.lyrics.LyricsState
import com.example.playback.PlaybackState
import com.example.ui.theme.LocalDynamicTrackColors
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneSurfaceGlass
import com.example.ui.theme.NocturneTextMuted
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary

enum class PlayerSheetTab {
    PLAYER, QUEUE, LYRICS
}

@Composable
fun NowPlayingSheet(
    playbackState: PlaybackState,
    lyricsState: LyricsState,
    isFavorite: Boolean,
    onCollapse: () -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: (Track) -> Unit,
    onSkipToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
) {
    val track = playbackState.currentTrack ?: return
    val dynamicColors = LocalDynamicTrackColors.current
    var activeTab by remember { mutableStateOf(PlayerSheetTab.PLAYER) }

    BackHandler {
        if (activeTab != PlayerSheetTab.PLAYER) {
            activeTab = PlayerSheetTab.PLAYER
        } else {
            onCollapse()
        }
    }

    val atmosphericBrush = Brush.verticalGradient(
        colors = listOf(
            dynamicColors.gradientTop,
            dynamicColors.gradientMid,
            NocturneBackground,
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(atmosphericBrush)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_collapse"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_collapse),
                        tint = NocturneTextPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.player_playing_from),
                        style = MaterialTheme.typography.labelSmall,
                        color = NocturneTextSecondary,
                    )
                    Text(
                        text = playbackState.queueSourceLabel.ifBlank { track.album },
                        style = MaterialTheme.typography.titleSmall,
                        color = NocturneTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = { onMoreClick(track) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_more"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = NocturneTextPrimary,
                    )
                }
            }

            // Tab Switcher Pill (Player / Lyrics / Queue)
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SheetModePill(
                    label = "Player",
                    selected = activeTab == PlayerSheetTab.PLAYER,
                    accent = dynamicColors.accent,
                    onClick = { activeTab = PlayerSheetTab.PLAYER },
                    testTag = "tab_player_view",
                )
                SheetModePill(
                    label = stringResource(R.string.player_lyrics_tab),
                    selected = activeTab == PlayerSheetTab.LYRICS,
                    accent = dynamicColors.accent,
                    onClick = { activeTab = PlayerSheetTab.LYRICS },
                    testTag = "tab_lyrics_view",
                )
                SheetModePill(
                    label = stringResource(R.string.player_queue_tab),
                    selected = activeTab == PlayerSheetTab.QUEUE,
                    accent = dynamicColors.accent,
                    onClick = { activeTab = PlayerSheetTab.QUEUE },
                    testTag = "tab_queue_view",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "nowPlayingMode",
            ) { tab ->
                when (tab) {
                    PlayerSheetTab.PLAYER -> MainPlayerControls(
                        track = track,
                        playbackState = playbackState,
                        isFavorite = isFavorite,
                        onPlayPause = onPlayPause,
                        onSeek = onSeek,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        onToggleFavorite = onToggleFavorite,
                        onOpenLyrics = { activeTab = PlayerSheetTab.LYRICS },
                        onOpenQueue = { activeTab = PlayerSheetTab.QUEUE },
                    )
                    PlayerSheetTab.QUEUE -> QueuePane(
                        playbackState = playbackState,
                        onSkipToIndex = onSkipToQueueIndex,
                        onMoveItem = onMoveQueueItem,
                        onRemoveItem = onRemoveQueueItem,
                        onClearUpcoming = onClearUpcoming,
                    )
                    PlayerSheetTab.LYRICS -> LyricsPane(
                        track = track,
                        lyricsState = lyricsState,
                        positionMs = playbackState.positionMs,
                        onSeekToLine = onSeek,
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetModePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) NocturneTextPrimary else NocturneTextSecondary,
        )
    }
}

@Composable
private fun MainPlayerControls(
    track: Track,
    playbackState: PlaybackState,
    isFavorite: Boolean,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    var isScrubbing by remember(track.id) { mutableStateOf(false) }
    var scrubFraction by remember(track.id) { mutableFloatStateOf(0f) }

    val sliderValue = if (isScrubbing) {
        scrubFraction
    } else {
        (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Large Hero Album Art
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            AlbumArtImage(
                artUri = track.albumArtUri,
                contentDescription = stringResource(R.string.cd_album_art),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(1f)
                    .shadow(28.dp, RoundedCornerShape(20.dp)),
            )
        }

        // Title, Artist, Format Badge, Favorite
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = NocturneTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${track.artist} · ${track.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NocturneTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_favorite"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (isFavorite) dynamicColors.accent else NocturneTextSecondary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FormatBadge(formatLabel = track.formatLabel, isLossless = track.isLossless)
                if (track.bitrateKbps > 0) {
                    Text(
                        text = "${track.bitrateKbps} kbps",
                        style = MaterialTheme.typography.labelSmall,
                        color = NocturneTextMuted,
                    )
                }
                Text(
                    text = "· ${stringResource(R.string.player_gapless_badge)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = dynamicColors.accent.copy(alpha = 0.85f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Seek slider
            Slider(
                value = sliderValue,
                onValueChange = {
                    isScrubbing = true
                    scrubFraction = it
                },
                onValueChangeFinished = {
                    val targetMs = (scrubFraction * durationMs).toLong()
                    onSeek(targetMs)
                    isScrubbing = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = NocturneTextPrimary,
                    activeTrackColor = dynamicColors.accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_slider"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val displayedMs = if (isScrubbing) (scrubFraction * durationMs).toLong() else playbackState.positionMs
                Text(
                    text = formatDuration(displayedMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = NocturneTextSecondary,
                )
                Text(
                    text = formatDuration(durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = NocturneTextSecondary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_shuffle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.cd_shuffle),
                        tint = if (playbackState.shuffleEnabled) dynamicColors.accent else NocturneTextSecondary,
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("now_playing_previous"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        tint = NocturneTextPrimary,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Surface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    color = NocturneTextPrimary,
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("now_playing_play_pause"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = NocturneBackground,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("now_playing_next"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = NocturneTextPrimary,
                        modifier = Modifier.size(36.dp),
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_repeat"),
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatModePreference.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = stringResource(R.string.cd_repeat),
                        tint = if (playbackState.repeatMode != RepeatModePreference.OFF) {
                            dynamicColors.accent
                        } else {
                            NocturneTextSecondary
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Bottom Pills for Lyrics & Queue
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    onClick = onOpenLyrics,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("now_playing_lyrics_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = NocturneTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.player_lyrics_tab),
                            style = MaterialTheme.typography.labelLarge,
                            color = NocturneTextPrimary,
                        )
                    }
                }

                Surface(
                    onClick = onOpenQueue,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("now_playing_queue_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = NocturneTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.player_queue_tab)} (${playbackState.queue.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = NocturneTextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePane(
    playbackState: PlaybackState,
    onSkipToIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
) {
    val dynamicColors = LocalDynamicTrackColors.current
    val queue = playbackState.queue
    val currentIdx = playbackState.currentIndex

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${stringResource(R.string.player_up_next)} · ${queue.size} tracks",
                style = MaterialTheme.typography.titleMedium,
                color = NocturneTextPrimary,
            )
            if (currentIdx >= 0 && queue.size > currentIdx + 1) {
                TextButton(
                    onClick = onClearUpcoming,
                    modifier = Modifier.testTag("queue_clear_upcoming"),
                ) {
                    Text(stringResource(R.string.player_clear_queue), color = dynamicColors.accent)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            itemsIndexed(queue, key = { idx, item -> "${idx}_${item.id}" }) { index, item ->
                val isCurrent = index == currentIdx
                Surface(
                    color = if (isCurrent) dynamicColors.accent.copy(alpha = 0.14f) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clickable { onSkipToIndex(index) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumArtImage(
                            artUri = item.albumArtUri,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) dynamicColors.accent else NocturneTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.artist} · ${formatDuration(item.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NocturneTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (!isCurrent) {
                            if (index > 0 && index - 1 != currentIdx) {
                                IconButton(
                                    onClick = { onMoveItem(index, index - 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        tint = NocturneTextSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (index < queue.lastIndex) {
                                IconButton(
                                    onClick = { onMoveItem(index, index + 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        tint = NocturneTextSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onRemoveItem(index) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    tint = NocturneTextMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            PlayingEqualizerIndicator(
                                isPlaying = playbackState.isPlaying,
                                color = dynamicColors.accent,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsPane(
    track: Track,
    lyricsState: LyricsState,
    positionMs: Long,
    onSeekToLine: (Long) -> Unit,
) {
    val dynamicColors = LocalDynamicTrackColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NocturneTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = NocturneTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when (lyricsState) {
                is LyricsState.Synced -> FormatBadge(lyricsState.sourceLabel, isLossless = false)
                is LyricsState.Plain -> FormatBadge(lyricsState.sourceLabel, isLossless = false)
                else -> Unit
            }
        }

        when (lyricsState) {
            LyricsState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Reading lyrics…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NocturneTextSecondary,
                    )
                }
            }
            is LyricsState.Synced -> {
                val listState = rememberLazyListState()
                val activeIndex = remember(lyricsState.lines, positionMs) {
                    LyricsEngine.findActiveLineIndex(lyricsState.lines, positionMs)
                }

                LaunchedEffect(activeIndex) {
                    if (activeIndex >= 0) {
                        val target = (activeIndex - 2).coerceAtLeast(0)
                        listState.animateScrollToItem(target)
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    itemsIndexed(lyricsState.lines) { index, line ->
                        val isActive = index == activeIndex
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = if (isActive) 22.sp else 19.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = when {
                                isActive -> dynamicColors.accent
                                index < activeIndex -> NocturneTextMuted
                                else -> NocturneTextSecondary.copy(alpha = 0.78f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSeekToLine(line.timestampMs) }
                                .padding(vertical = 4.dp, horizontal = 6.dp),
                        )
                    }
                }
            }
            is LyricsState.Plain -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp),
                ) {
                    Text(
                        text = lyricsState.text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 28.sp),
                        color = NocturneTextPrimary.copy(alpha = 0.92f),
                    )
                }
            }
            LyricsState.Empty -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = NocturneTextMuted,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.player_no_lyrics),
                            style = MaterialTheme.typography.titleMedium,
                            color = NocturneTextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.player_no_lyrics_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = NocturneTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
