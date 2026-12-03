package com.example.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.RepeatModePreference
import com.example.data.model.Track
import com.example.data.repository.MusicRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val queueSourceLabel: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModePreference = RepeatModePreference.OFF,
    val errorMessage: String? = null,
)

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionPollJob: Job? = null

    private val trackLookup = MutableStateFlow<Map<Long, Track>>(emptyMap())
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var pendingRestoreDone = false
    private var pendingControllerAction: ((MediaController) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startPositionPolling() else stopPositionPolling()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
            val trackId = mediaItem?.mediaId?.toLongOrNull()
            if (trackId != null) {
                scope.launch {
                    repository.recordPlay(trackId)
                    repository.saveLastPlayback(trackId, mediaController?.currentPosition ?: 0L)
                }
            }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncFromController()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = fromPlayerRepeatMode(repeatMode)) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val failedTitle = _state.value.currentTrack?.title ?: "audio file"
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = "Unable to decode \"$failedTitle\" on this device.",
                )
            }
            // Skip cleanly if there are more items in queue
            val controller = mediaController
            if (controller != null && controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                controller.prepare()
                controller.play()
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, NocturnePlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    scope.launch {
                        applySavedPreferences(controller)
                        pendingControllerAction?.let { action ->
                            pendingControllerAction = null
                            action(controller)
                        }
                        syncFromController()
                        if (controller.isPlaying) startPositionPolling()
                    }
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun disconnect() {
        stopPositionPolling()
        val track = _state.value.currentTrack
        val pos = mediaController?.currentPosition ?: _state.value.positionMs
        if (track != null) {
            scope.launch { repository.saveLastPlayback(track.id, pos) }
        }
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    fun updateTrackCatalog(tracks: List<Track>) {
        trackLookup.value = tracks.associateBy { it.id }
        syncFromController()
        if (!pendingRestoreDone && tracks.isNotEmpty()) {
            pendingRestoreDone = true
            restoreLastQueueIfIdle(tracks)
        }
    }

    private fun restoreLastQueueIfIdle(tracks: List<Track>) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount > 0) return
        scope.launch {
            val prefs = repository.userPrefs.first()
            if (prefs.lastTrackId > 0) {
                val idx = tracks.indexOfFirst { it.id == prefs.lastTrackId }
                if (idx >= 0) {
                    val items = tracks.map { it.toMediaItem() }
                    controller.setMediaItems(items, idx, prefs.lastPositionMs)
                    controller.prepare()
                    _state.update { it.copy(queueSourceLabel = "Library") }
                    syncFromController()
                }
            }
        }
    }

    private suspend fun applySavedPreferences(controller: MediaController) {
        val prefs = repository.userPrefs.first()
        controller.shuffleModeEnabled = prefs.shuffleEnabled
        controller.repeatMode = toPlayerRepeatMode(prefs.repeatMode)
    }

    fun playTracks(
        tracks: List<Track>,
        startIndex: Int = 0,
        sourceLabel: String = "Library",
        startPositionMs: Long = 0L,
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val controller = mediaController
        if (controller == null) {
            pendingControllerAction = { readyController ->
                executePlayTracks(readyController, tracks, safeIndex, sourceLabel, startPositionMs)
            }
            connect()
            return
        }
        executePlayTracks(controller, tracks, safeIndex, sourceLabel, startPositionMs)
    }

    private fun executePlayTracks(
        controller: MediaController,
        tracks: List<Track>,
        safeIndex: Int,
        sourceLabel: String,
        startPositionMs: Long,
    ) {
        val items = tracks.map { it.toMediaItem() }
        _state.update { it.copy(queueSourceLabel = sourceLabel, errorMessage = null) }
        controller.setMediaItems(items, safeIndex, startPositionMs)
        controller.prepare()
        controller.play()
        syncFromController()
        scope.launch {
            repository.recordPlay(tracks[safeIndex].id)
        }
    }

    fun shuffleAndPlay(tracks: List<Track>, sourceLabel: String = "Shuffle") {
        if (tracks.isEmpty()) return
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = true
        scope.launch { repository.setShuffle(true) }
        val randomStart = tracks.indices.random()
        playTracks(tracks, randomStart, sourceLabel)
    }

    fun playNext(track: Track) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            playTracks(listOf(track), 0, "Up Next")
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
        controller.addMediaItem(insertIndex, track.toMediaItem())
        syncFromController()
    }

    fun addToQueue(track: Track) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            playTracks(listOf(track), 0, "Queue")
            return
        }
        controller.addMediaItem(track.toMediaItem())
        syncFromController()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        if (fromIndex !in 0 until controller.mediaItemCount || toIndex !in 0 until controller.mediaItemCount) return
        controller.moveMediaItem(fromIndex, toIndex)
        syncFromController()
    }

    fun removeQueueItem(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        if (index == controller.currentMediaItemIndex && controller.mediaItemCount == 1) {
            controller.stop()
            controller.clearMediaItems()
        } else {
            controller.removeMediaItem(index)
        }
        syncFromController()
    }

    fun clearUpcoming() {
        val controller = mediaController ?: return
        val currentIdx = controller.currentMediaItemIndex
        if (currentIdx < 0 || controller.mediaItemCount <= currentIdx + 1) return
        controller.removeMediaItems(currentIdx + 1, controller.mediaItemCount)
        syncFromController()
    }

    fun skipToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.seekToDefaultPosition(index)
        controller.prepare()
        controller.play()
        syncFromController()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        controller.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            controller.play()
        } else if (controller.mediaItemCount > 0 && controller.repeatMode == Player.REPEAT_MODE_ALL) {
            controller.seekToDefaultPosition(0)
            controller.play()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3500L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            controller.play()
        } else {
            controller.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val next = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
        scope.launch { repository.setShuffle(next) }
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val nextPref = when (fromPlayerRepeatMode(controller.repeatMode)) {
            RepeatModePreference.OFF -> RepeatModePreference.ALL
            RepeatModePreference.ALL -> RepeatModePreference.ONE
            RepeatModePreference.ONE -> RepeatModePreference.OFF
        }
        controller.repeatMode = toPlayerRepeatMode(nextPref)
        _state.update { it.copy(repeatMode = nextPref) }
        scope.launch { repository.setRepeatMode(nextPref) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun syncFromController() {
        val controller = mediaController ?: return
        val catalog = trackLookup.value
        val items = (0 until controller.mediaItemCount).mapNotNull { idx ->
            val id = controller.getMediaItemAt(idx).mediaId.toLongOrNull()
            id?.let { catalog[it] }
        }
        val currentIdx = controller.currentMediaItemIndex.takeIf { it in items.indices } ?: -1
        val currentTrack = items.getOrNull(currentIdx)
        val duration = controller.duration.takeIf { it > 0 } ?: currentTrack?.durationMs ?: 0L
        val pos = controller.currentPosition.coerceIn(0L, duration.coerceAtLeast(0L))

        _state.update {
            it.copy(
                currentTrack = currentTrack,
                queue = items,
                currentIndex = currentIdx,
                isPlaying = controller.isPlaying,
                positionMs = pos,
                durationMs = duration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = fromPlayerRepeatMode(controller.repeatMode),
            )
        }
    }

    private fun startPositionPolling() {
        if (positionPollJob?.isActive == true) return
        positionPollJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val dur = controller.duration.takeIf { it > 0 } ?: _state.value.durationMs
                    val pos = controller.currentPosition.coerceIn(0L, dur.coerceAtLeast(0L))
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionPollJob?.cancel()
        positionPollJob = null
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun toPlayerRepeatMode(pref: RepeatModePreference): Int = when (pref) {
        RepeatModePreference.OFF -> Player.REPEAT_MODE_OFF
        RepeatModePreference.ALL -> Player.REPEAT_MODE_ALL
        RepeatModePreference.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun fromPlayerRepeatMode(mode: Int): RepeatModePreference = when (mode) {
        Player.REPEAT_MODE_ALL -> RepeatModePreference.ALL
        Player.REPEAT_MODE_ONE -> RepeatModePreference.ONE
        else -> RepeatModePreference.OFF
    }
}
