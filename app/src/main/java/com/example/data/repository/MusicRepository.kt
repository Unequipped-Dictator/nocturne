package com.example.data.repository

import com.example.data.local.FavoriteEntity
import com.example.data.local.NocturneDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.RepeatModePreference
import com.example.data.local.UserPlaybackPrefs
import com.example.data.model.Album
import com.example.data.model.Artist
import com.example.data.model.MusicFolder
import com.example.data.model.Playlist
import com.example.data.model.SortOrder
import com.example.data.model.Track
import com.example.data.scanner.MediaStoreAudioScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class MusicRepository(
    private val scanner: MediaStoreAudioScanner,
    private val dao: NocturneDao,
    private val preferencesManager: PreferencesManager,
) {
    private val _rawTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val userPrefs: Flow<UserPlaybackPrefs> = preferencesManager.prefsFlow

    val tracks: Flow<List<Track>> = combine(_rawTracks, userPrefs) { list, prefs ->
        when (prefs.sortOrder) {
            SortOrder.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
            SortOrder.DATE_ADDED_DESC -> list.sortedByDescending { it.dateAddedSec }
            SortOrder.ARTIST_ASC -> list.sortedWith(compareBy({ it.artist.lowercase() }, { it.album.lowercase() }, { it.trackNumber }))
            SortOrder.DURATION_DESC -> list.sortedByDescending { it.durationMs }
        }
    }

    val allTracksUnsorted: StateFlow<List<Track>> = _rawTracks.asStateFlow()

    val albums: Flow<List<Album>> = _rawTracks.map { list ->
        list.groupBy { it.albumId }
            .map { (albumId, albumTracks) ->
                val sortedTracks = albumTracks.sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
                val first = sortedTracks.first()
                Album(
                    id = albumId,
                    name = first.album,
                    artist = first.artist,
                    year = sortedTracks.maxOfOrNull { it.year } ?: 0,
                    artUri = first.albumArtUri,
                    tracks = sortedTracks,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val artists: Flow<List<Artist>> = combine(_rawTracks, albums) { trackList, albumList ->
        trackList.groupBy { it.artist }
            .map { (artistName, artistTracks) ->
                val artistAlbums = albumList.filter { it.artist.equals(artistName, ignoreCase = true) }
                Artist(
                    name = artistName,
                    tracks = artistTracks.sortedBy { it.title.lowercase() },
                    albums = artistAlbums,
                    artUri = artistAlbums.firstOrNull()?.artUri ?: artistTracks.firstOrNull()?.albumArtUri,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val folders: Flow<List<MusicFolder>> = _rawTracks.map { list ->
        list.groupBy { it.folderPath }
            .map { (path, folderTracks) ->
                MusicFolder(
                    path = path,
                    name = folderTracks.first().folderName,
                    tracks = folderTracks.sortedBy { it.title.lowercase() },
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val favoriteIds: Flow<Set<Long>> = dao.observeFavoriteIds().map { it.toSet() }

    val favoriteTracks: Flow<List<Track>> = combine(_rawTracks, dao.observeFavoriteIds()) { list, favIds ->
        val byId = list.associateBy { it.id }
        favIds.mapNotNull { byId[it] }
    }

    val recentlyAddedTracks: Flow<List<Track>> = _rawTracks.map { list ->
        list.sortedByDescending { it.dateAddedSec }.take(24)
    }

    val recentlyPlayedTracks: Flow<List<Track>> = combine(_rawTracks, dao.observeRecentHistory()) { list, history ->
        val byId = list.associateBy { it.id }
        history.mapNotNull { byId[it.trackId] }
    }

    val losslessTracks: Flow<List<Track>> = _rawTracks.map { list ->
        list.filter { it.isLossless }.sortedBy { it.title.lowercase() }
    }

    val playlists: Flow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks(),
        _rawTracks,
    ) { playlistEntities, crossRefs, trackList ->
        val trackById = trackList.associateBy { it.id }
        val refsByPlaylist = crossRefs.groupBy { it.playlistId }
        playlistEntities.map { entity ->
            val resolvedTracks = refsByPlaylist[entity.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { trackById[it.trackId] }
            Playlist(
                id = entity.id,
                name = entity.name,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                tracks = resolvedTracks,
            )
        }
    }

    suspend fun refreshLibrary() {
        _isScanning.value = true
        try {
            _rawTracks.value = scanner.scanAudioLibrary()
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun inspectTrackTech(track: Track): Pair<Int, String> = scanner.inspectTechnicalDetails(track)

    suspend fun createPlaylist(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return dao.insertPlaylist(PlaylistEntity(name = trimmed))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.renamePlaylist(playlistId, trimmed)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) = dao.deletePlaylist(playlistId)

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) =
        dao.addTrackToPlaylist(playlistId, trackId)

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) =
        dao.removeTrackFromPlaylist(playlistId, trackId)

    suspend fun reorderPlaylistTrack(playlistId: Long, fromIndex: Int, toIndex: Int) =
        dao.reorderPlaylistTrack(playlistId, fromIndex, toIndex)

    suspend fun toggleFavorite(trackId: Long): Boolean {
        val currentlyFav = dao.isFavorite(trackId)
        if (currentlyFav) {
            dao.removeFavorite(trackId)
        } else {
            dao.addFavorite(FavoriteEntity(trackId = trackId))
        }
        return !currentlyFav
    }

    suspend fun recordPlay(trackId: Long) = dao.recordPlay(trackId)

    suspend fun setSortOrder(order: SortOrder) = preferencesManager.setSortOrder(order)

    suspend fun setShuffle(enabled: Boolean) = preferencesManager.setShuffle(enabled)

    suspend fun setRepeatMode(mode: RepeatModePreference) = preferencesManager.setRepeatMode(mode)

    suspend fun saveLastPlayback(trackId: Long, positionMs: Long) =
        preferencesManager.saveLastPlayback(trackId, positionMs)
}
