package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreAudioScanner(private val context: Context) {

    private val albumArtBaseUri: Uri = Uri.parse("content://media/external/audio/albumart")

    suspend fun scanAudioLibrary(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        // Include music or lossless audio files longer than 5s
        val selection = "${MediaStore.Audio.Media.DURATION} >= 5000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val trackNumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val displayCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val durationMs = cursor.getLong(durationCol)
                    val mimeType = cursor.getString(mimeCol).orEmpty().lowercase()
                    val displayName = cursor.getString(displayCol).orEmpty()
                    val ext = displayName.substringAfterLast('.', "").lowercase()

                    if (!isSupportedMusicExtension(ext, mimeType)) continue

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    val filePath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val folderPath = deriveFolderPath(filePath, relPath)
                    val folderName = folderPath.trimEnd('/').substringAfterLast('/').ifBlank { "Internal Storage" }

                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val rawBitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0
                    val computedBitrateKbps = when {
                        rawBitrate > 0 -> rawBitrate / 1000
                        durationMs > 0 && sizeBytes > 0 -> ((sizeBytes * 8L) / durationMs).toInt()
                        else -> 0
                    }

                    val (formatLabel, isLossless) = classifyAudioFormat(
                        ext = ext,
                        mimeType = mimeType,
                        bitrateKbps = computedBitrateKbps,
                        contentUri = contentUri,
                    )

                    val rawTitle = cursor.getString(titleCol).orEmpty().trim()
                    val title = rawTitle.ifBlank {
                        displayName.substringBeforeLast('.').ifBlank { "Unknown Track" }
                    }
                    val artist = cursor.getString(artistCol).orEmpty().trim().let {
                        if (it.isBlank() || it.equals("<unknown>", ignoreCase = true)) "Unknown Artist" else it
                    }
                    val album = cursor.getString(albumCol).orEmpty().trim().let {
                        if (it.isBlank() || it.equals("<unknown>", ignoreCase = true)) "Unknown Album" else it
                    }
                    val albumId = cursor.getLong(albumIdCol)
                    val trackNum = (cursor.getInt(trackNumCol) % 1000).coerceAtLeast(0)
                    val year = cursor.getInt(yearCol).coerceAtLeast(0)
                    val dateAdded = cursor.getLong(dateCol).coerceAtLeast(0L)

                    tracks.add(
                        Track(
                            id = id,
                            uri = contentUri,
                            title = title,
                            artist = artist,
                            albumId = albumId,
                            album = album,
                            durationMs = durationMs,
                            trackNumber = trackNum,
                            year = year,
                            mimeType = mimeType,
                            formatLabel = formatLabel,
                            isLossless = isLossless,
                            folderPath = folderPath,
                            folderName = folderName,
                            filePath = filePath,
                            dateAddedSec = dateAdded,
                            sizeBytes = sizeBytes,
                            bitrateKbps = computedBitrateKbps,
                            sampleRateHz = 0,
                            albumArtUri = ContentUris.withAppendedId(albumArtBaseUri, albumId),
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        } catch (_: Exception) {
            return@withContext tracks
        }

        tracks
    }

    suspend fun inspectTechnicalDetails(track: Track): Pair<Int, String> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, track.uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty().lowercase()
                if (mime.startsWith("audio/")) {
                    val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    } else 0
                    val refinedLabel = when {
                        mime.contains("alac") -> "ALAC"
                        mime.contains("flac") -> "FLAC"
                        mime.contains("opus") -> "OPUS"
                        mime.contains("vorbis") -> "OGG"
                        mime.contains("mpeg") -> "MP3"
                        mime.contains("mp4a") || mime.contains("aac") -> track.formatLabel
                        mime.contains("raw") -> "WAV"
                        else -> track.formatLabel
                    }
                    return@withContext sampleRate to refinedLabel
                }
            }
        } catch (_: Exception) {
            // Fall back to scanned values
        } finally {
            runCatching { extractor.release() }
        }
        track.sampleRateHz to track.formatLabel
    }

    private fun isSupportedMusicExtension(ext: String, mimeType: String): Boolean {
        val supportedExts = setOf("mp3", "flac", "alac", "m4a", "aac", "ogg", "opus", "wav", "aiff", "aif", "wma", "mka")
        if (ext in supportedExts) return true
        return mimeType.startsWith("audio/") &&
            !mimeType.contains("amr") &&
            !mimeType.contains("3gpp")
    }

    private fun deriveFolderPath(filePath: String, relPath: String): String {
        if (filePath.isNotBlank()) {
            val parent = File(filePath).parent
            if (!parent.isNullOrBlank()) return parent
        }
        return relPath.trimEnd('/').ifBlank { "Music" }
    }

    private fun classifyAudioFormat(
        ext: String,
        mimeType: String,
        bitrateKbps: Int,
        contentUri: Uri,
    ): Pair<String, Boolean> {
        return when {
            ext == "flac" || mimeType.contains("flac") -> "FLAC" to true
            ext == "alac" || mimeType.contains("alac") -> "ALAC" to true
            ext == "wav" || mimeType.contains("wav") || mimeType.contains("x-wav") -> "WAV" to true
            ext == "aiff" || ext == "aif" || mimeType.contains("aiff") -> "AIFF" to true
            ext == "m4a" || mimeType.contains("mp4") || mimeType.contains("aac") -> {
                // High-bitrate (>450 kbps) M4A is typically Apple Lossless (ALAC); verify quickly if needed
                if (bitrateKbps > 450 && isAlacContainer(contentUri)) {
                    "ALAC" to true
                } else {
                    "M4A" to false
                }
            }
            ext == "opus" || mimeType.contains("opus") -> "OPUS" to false
            ext == "ogg" || mimeType.contains("ogg") || mimeType.contains("vorbis") -> "OGG" to false
            ext == "mp3" || mimeType.contains("mpeg") -> "MP3" to false
            else -> ext.uppercase().ifBlank { "AUDIO" } to false
        }
    }

    private fun isAlacContainer(uri: Uri): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty().lowercase()
                if (mime.contains("alac")) return true
            }
            false
        } catch (_: Exception) {
            false
        } finally {
            runCatching { extractor.release() }
        }
    }
}
