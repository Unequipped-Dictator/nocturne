package com.example.data.model

import android.net.Uri

data class Track(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val albumId: Long,
    val album: String,
    val durationMs: Long,
    val trackNumber: Int,
    val year: Int,
    val mimeType: String,
    val formatLabel: String,
    val isLossless: Boolean,
    val folderPath: String,
    val folderName: String,
    val filePath: String,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val albumArtUri: Uri,
)

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val year: Int,
    val artUri: Uri,
    val tracks: List<Track>,
) {
    val trackCount: Int get() = tracks.size
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
    val hasLossless: Boolean get() = tracks.any { it.isLossless }
}

data class Artist(
    val name: String,
    val tracks: List<Track>,
    val albums: List<Album>,
    val artUri: Uri?,
) {
    val trackCount: Int get() = tracks.size
    val albumCount: Int get() = albums.size
}

data class MusicFolder(
    val path: String,
    val name: String,
    val tracks: List<Track>,
) {
    val trackCount: Int get() = tracks.size
}

data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val tracks: List<Track>,
) {
    val trackCount: Int get() = tracks.size
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
    val artUris: List<Uri> get() = tracks.map { it.albumArtUri }.distinct().take(4)
}

enum class SortOrder(val label: String) {
    TITLE_ASC("Title (A-Z)"),
    DATE_ADDED_DESC("Recently Added"),
    ARTIST_ASC("Artist"),
    DURATION_DESC("Duration"),
}

enum class LibraryCategory(val label: String) {
    PLAYLISTS("Playlists"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    FAVORITES("Favorites"),
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
}
