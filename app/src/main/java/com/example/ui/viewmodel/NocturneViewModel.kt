package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.NocturneDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPlaybackPrefs
import com.example.data.model.Album
import com.example.data.model.Artist
import com.example.data.model.LibraryCategory
import com.example.data.model.MusicFolder
import com.example.data.model.Playlist
import com.example.data.model.SearchFilter
import com.example.data.model.SortOrder
import com.example.data.model.Track
import com.example.data.repository.MusicRepository
import com.example.data.scanner.MediaStoreAudioScanner
import com.example.lyrics.LyricsEngine
import com.example.lyrics.LyricsState
import com.example.playback.PlaybackController
import com.example.playback.PlaybackState
import com.example.ui.theme.DynamicPaletteExtractor
import com.example.ui.theme.DynamicTrackColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchResults(
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val folders: List<MusicFolder> = emptyList(),
) {
    val isEmpty: Boolean
        get() = tracks.isEmpty() && albums.isEmpty() && artists.isEmpty() && playlists.isEmpty() && folders.isEmpty()
}

data class TrackTechnicalInfo(
    val track: Track,
    val sampleRateHz: Int,
    val refinedFormat: String,
)

class NocturneViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NocturneDatabase.getInstance(application)
    private val prefsManager = PreferencesManager(application)
    private val scanner = MediaStoreAudioScanner(application)
    private val repository = MusicRepository(scanner, database.nocturneDao(), prefsManager)
    val playbackController = PlaybackController(application, repository)

    val tracks: StateFlow<List<Track>> = repository.tracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = repository.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = repository.artists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<MusicFolder>> = repository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val favoriteTracks: StateFlow<List<Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAddedTracks: StateFlow<List<Track>> = repository.recentlyAddedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedTracks: StateFlow<List<Track>> = repository.recentlyPlayedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val losslessTracks: StateFlow<List<Track>> = repository.losslessTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isScanning: StateFlow<Boolean> = repository.isScanning

    val userPrefs: StateFlow<UserPlaybackPrefs> = repository.userPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPlaybackPrefs())

    val playbackState: StateFlow<PlaybackState> = playbackController.state

    private val _dynamicColors = MutableStateFlow(DynamicTrackColors())
    val dynamicColors: StateFlow<DynamicTrackColors> = _dynamicColors.asStateFlow()

    private val _lyricsState = MutableStateFlow<LyricsState>(LyricsState.Empty)
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _selectedLibraryCategory = MutableStateFlow(LibraryCategory.PLAYLISTS)
    val selectedLibraryCategory: StateFlow<LibraryCategory> = _selectedLibraryCategory.asStateFlow()

    private val _trackTechInfo = MutableStateFlow<TrackTechnicalInfo?>(null)
    val trackTechInfo: StateFlow<TrackTechnicalInfo?> = _trackTechInfo.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val searchResults: StateFlow<SearchResults> = combine(
        _searchQuery,
        _searchFilter,
        tracks,
        albums,
        artists,
        playlists,
        folders,
    ) { values ->
        val query = (values[0] as String).trim()
        val filter = values[1] as SearchFilter
        @Suppress("UNCHECKED_CAST")
        val allTracks = values[2] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val allAlbums = values[3] as List<Album>
        @Suppress("UNCHECKED_CAST")
        val allArtists = values[4] as List<Artist>
        @Suppress("UNCHECKED_CAST")
        val allPlaylists = values[5] as List<Playlist>
        @Suppress("UNCHECKED_CAST")
        val allFolders = values[6] as List<MusicFolder>

        if (query.isBlank()) {
            return@combine SearchResults()
        }
        val q = query.lowercase()
        val matchedTracks = if (filter == SearchFilter.ALL || filter == SearchFilter.TRACKS) {
            allTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.formatLabel.lowercase().contains(q)
            }
        } else emptyList()

        val matchedAlbums = if (filter == SearchFilter.ALL || filter == SearchFilter.ALBUMS) {
            allAlbums.filter { it.name.lowercase().contains(q) || it.artist.lowercase().contains(q) }
        } else emptyList()

        val matchedArtists = if (filter == SearchFilter.ALL || filter == SearchFilter.ARTISTS) {
            allArtists.filter { it.name.lowercase().contains(q) }
        } else emptyList()

        val matchedPlaylists = if (filter == SearchFilter.ALL || filter == SearchFilter.PLAYLISTS) {
            allPlaylists.filter { it.name.lowercase().contains(q) }
        } else emptyList()

        val matchedFolders = if (filter == SearchFilter.ALL) {
            allFolders.filter { it.name.lowercase().contains(q) || it.path.lowercase().contains(q) }
        } else emptyList()

        SearchResults(
            tracks = matchedTracks,
            albums = matchedAlbums,
            artists = matchedArtists,
            playlists = matchedPlaylists,
            folders = matchedFolders,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResults())

    init {
        viewModelScope.launch {
            repository.allTracksUnsorted.collect { list ->
                playbackController.updateTrackCatalog(list)
            }
        }

        // Extract dynamic album-art palette whenever active track changes
        viewModelScope.launch {
            playbackState
                .map { it.currentTrack }
                .distinctUntilChanged { a, b -> a?.albumId == b?.albumId }
                .collect { track ->
                    _dynamicColors.value = if (track != null) {
                        DynamicPaletteExtractor.extractForTrack(
                            context = getApplication(),
                            albumId = track.albumId,
                            artUri = track.albumArtUri,
                            trackUri = track.uri,
                        )
                    } else {
                        DynamicTrackColors()
                    }
                }
        }

        // Load companion .lrc or embedded lyrics whenever active track changes
        viewModelScope.launch {
            playbackState
                .map { it.currentTrack }
                .distinctUntilChanged { a, b -> a?.id == b?.id }
                .collect { track ->
                    if (track == null) {
                        _lyricsState.value = LyricsState.Empty
                    } else {
                        _lyricsState.value = LyricsState.Loading
                        _lyricsState.value = LyricsEngine.loadLyricsForTrack(getApplication(), track)
                    }
                }
        }
    }

    fun scanLibrary() {
        viewModelScope.launch {
            repository.refreshLibrary()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun selectLibraryCategory(category: LibraryCategory) {
        _selectedLibraryCategory.value = category
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch {
            repository.setSortOrder(order)
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int, sourceLabel: String) {
        playbackController.playTracks(tracks, startIndex, sourceLabel)
    }

    fun shuffleAndPlay(tracks: List<Track>, sourceLabel: String) {
        playbackController.shuffleAndPlay(tracks, sourceLabel)
    }

    fun playNext(track: Track) {
        playbackController.playNext(track)
        _snackbarMessage.value = "Playing \"${track.title}\" next"
    }

    fun addToQueue(track: Track) {
        playbackController.addToQueue(track)
        _snackbarMessage.value = "Added \"${track.title}\" to queue"
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val added = repository.toggleFavorite(track.id)
            _snackbarMessage.value = if (added) {
                "Added \"${track.title}\" to Favorites"
            } else {
                "Removed \"${track.title}\" from Favorites"
            }
        }
    }

    fun createPlaylist(name: String, initialTrack: Track? = null) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (id > 0 && initialTrack != null) {
                repository.addTrackToPlaylist(id, initialTrack.id)
                _snackbarMessage.value = "Added to \"$name\""
            } else if (id > 0) {
                _snackbarMessage.value = "Created playlist \"$name\""
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _snackbarMessage.value = "Playlist deleted"
        }
    }

    fun addTrackToPlaylist(playlist: Playlist, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlist.id, track.id)
            _snackbarMessage.value = "Added to \"${playlist.name}\""
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, track.id)
            _snackbarMessage.value = "Removed \"${track.title}\" from playlist"
        }
    }

    fun movePlaylistTrack(playlistId: Long, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.reorderPlaylistTrack(playlistId, fromIndex, toIndex)
        }
    }

    fun inspectTrackInfo(track: Track) {
        viewModelScope.launch {
            val (sampleRate, refined) = repository.inspectTrackTech(track)
            _trackTechInfo.value = TrackTechnicalInfo(
                track = track,
                sampleRateHz = sampleRate,
                refinedFormat = refined,
            )
        }
    }

    fun dismissTrackInfo() {
        _trackTechInfo.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        playbackController.disconnect()
        super.onCleared()
    }
}
