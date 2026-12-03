package com.example.lyrics

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

sealed interface LyricsState {
    data object Loading : LyricsState
    data class Synced(val lines: List<LyricLine>, val sourceLabel: String) : LyricsState
    data class Plain(val text: String, val sourceLabel: String) : LyricsState
    data object Empty : LyricsState
}

object LyricsEngine {

    private val lrcLineRegex = Regex("""((?:\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?])+)(.*)""")
    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    suspend fun loadLyricsForTrack(context: Context, track: Track): LyricsState = withContext(Dispatchers.IO) {
        // 1. Try companion .lrc file on disk or via MediaStore
        val lrcText = readCompanionLrc(context, track)
        if (!lrcText.isNullOrBlank()) {
            val parsed = parseLrc(lrcText)
            if (parsed.isNotEmpty()) {
                return@withContext LyricsState.Synced(parsed, "Synced .LRC")
            }
            return@withContext LyricsState.Plain(lrcText.trim(), ".LRC Text")
        }

        // 2. Try embedded lyrics tags inside audio file (ID3v2 USLT, Vorbis LYRICS, MP4 ©lyr)
        val embedded = extractEmbeddedLyrics(context, track)
        if (!embedded.isNullOrBlank()) {
            val synced = parseLrc(embedded)
            return@withContext if (synced.isNotEmpty()) {
                LyricsState.Synced(synced, "Embedded Synced")
            } else {
                LyricsState.Plain(embedded.trim(), "Embedded Tag")
            }
        }

        LyricsState.Empty
    }

    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timestampMs <= positionMs + 120L) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    fun parseLrc(raw: String): List<LyricLine> {
        val result = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { line ->
            val match = lrcLineRegex.matchEntire(line.trim()) ?: return@forEach
            val timestampsGroup = match.groupValues[1]
            val lyricText = match.groupValues[2].trim()
            timestampRegex.findAll(timestampsGroup).forEach { ts ->
                val min = ts.groupValues[1].toLongOrNull() ?: 0L
                val sec = ts.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = ts.groupValues[3]
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = min * 60_000L + sec * 1_000L + millis
                if (lyricText.isNotBlank()) {
                    result.add(LyricLine(timestampMs = totalMs, text = lyricText))
                }
            }
        }
        return result.sortedBy { it.timestampMs }
    }

    private fun readCompanionLrc(context: Context, track: Track): String? {
        if (track.filePath.isNotBlank()) {
            val audioFile = File(track.filePath)
            val baseName = audioFile.nameWithoutExtension
            val parent = audioFile.parentFile
            if (parent != null && baseName.isNotBlank()) {
                val candidates = listOf(
                    File(parent, "$baseName.lrc"),
                    File(parent, "$baseName.LRC"),
                )
                for (candidate in candidates) {
                    if (candidate.exists() && candidate.canRead()) {
                        return runCatching { candidate.readText(StandardCharsets.UTF_8) }.getOrNull()
                    }
                }
            }
        }

        // Fallback via MediaStore.Files for Scoped Storage
        val baseTitle = track.filePath.substringAfterLast('/').substringBeforeLast('.').ifBlank { track.title }
        if (baseTitle.isBlank()) return null
        return runCatching {
            val uri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.DISPLAY_NAME)
            val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} = ? OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} = ?"
            val args = arrayOf("$baseTitle.lrc", "$baseTitle.LRC")
            context.contentResolver.query(uri, projection, selection, args, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    val lrcUri = Uri.withAppendedPath(uri, id.toString())
                    context.contentResolver.openInputStream(lrcUri)?.bufferedReader()?.use { it.readText() }
                } else null
            }
        }.getOrNull()
    }

    private fun extractEmbeddedLyrics(context: Context, track: Track): String? {
        return runCatching {
            context.contentResolver.openInputStream(track.uri)?.use { stream ->
                val header = ByteArray(16)
                val read = stream.read(header)
                if (read < 4) return@use null
                val magic = String(header, 0, 4, StandardCharsets.ISO_8859_1)
                context.contentResolver.openInputStream(track.uri)?.use { freshStream ->
                    when {
                        magic.startsWith("ID3") -> parseId3v2Uslt(freshStream)
                        magic == "fLaC" -> parseFlacVorbisLyrics(freshStream)
                        magic == "OggS" -> parseOggLyrics(freshStream)
                        header.size >= 8 && String(header, 4, 4, StandardCharsets.ISO_8859_1) == "ftyp" ->
                            parseMp4Lyrics(freshStream)
                        else -> null
                    }
                }
            }
        }.getOrNull()
    }

    private fun parseId3v2Uslt(stream: InputStream): String? {
        val header = ByteArray(10)
        if (stream.read(header) != 10) return null
        if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) return null
        val versionMajor = header[3].toInt() and 0xFF
        val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
            ((header[7].toInt() and 0x7F) shl 14) or
            ((header[8].toInt() and 0x7F) shl 7) or
            (header[9].toInt() and 0x7F)
        val boundedSize = tagSize.coerceAtMost(512 * 1024)
        val tagBytes = stream.readNBytesCompat(boundedSize)
        var offset = 0
        while (offset + 10 <= tagBytes.size) {
            val frameId = String(tagBytes, offset, 4, StandardCharsets.ISO_8859_1)
            if (frameId.all { it == '\u0000' }) break
            val frameSize = if (versionMajor == 4) {
                ((tagBytes[offset + 4].toInt() and 0x7F) shl 21) or
                    ((tagBytes[offset + 5].toInt() and 0x7F) shl 14) or
                    ((tagBytes[offset + 6].toInt() and 0x7F) shl 7) or
                    (tagBytes[offset + 7].toInt() and 0x7F)
            } else {
                ((tagBytes[offset + 4].toInt() and 0xFF) shl 24) or
                    ((tagBytes[offset + 5].toInt() and 0xFF) shl 16) or
                    ((tagBytes[offset + 6].toInt() and 0xFF) shl 8) or
                    (tagBytes[offset + 7].toInt() and 0xFF)
            }
            val dataStart = offset + 10
            if (frameSize <= 0 || dataStart + frameSize > tagBytes.size) break
            if (frameId == "USLT" && frameSize > 4) {
                val encodingByte = tagBytes[dataStart].toInt() and 0xFF
                val charset = when (encodingByte) {
                    1 -> StandardCharsets.UTF_16
                    2 -> StandardCharsets.UTF_16BE
                    3 -> StandardCharsets.UTF_8
                    else -> StandardCharsets.ISO_8859_1
                }
                // Skip 1 byte encoding + 3 bytes language + null-terminated content descriptor
                var textPos = dataStart + 4
                if (encodingByte == 1 || encodingByte == 2) {
                    while (textPos + 1 < dataStart + frameSize) {
                        if (tagBytes[textPos] == 0.toByte() && tagBytes[textPos + 1] == 0.toByte()) {
                            textPos += 2
                            break
                        }
                        textPos += 2
                    }
                } else {
                    while (textPos < dataStart + frameSize) {
                        if (tagBytes[textPos] == 0.toByte()) {
                            textPos += 1
                            break
                        }
                        textPos++
                    }
                }
                if (textPos < dataStart + frameSize) {
                    return String(tagBytes, textPos, (dataStart + frameSize) - textPos, charset)
                        .trimEnd('\u0000')
                        .takeIf { it.isNotBlank() }
                }
            }
            offset = dataStart + frameSize
        }
        return null
    }

    private fun parseFlacVorbisLyrics(stream: InputStream): String? {
        val bytes = stream.readNBytesCompat(512 * 1024)
        if (bytes.size < 8) return null
        var pos = 4 // skip fLaC
        while (pos + 4 <= bytes.size) {
            val blockHeader = bytes[pos].toInt() and 0xFF
            val isLast = (blockHeader and 0x80) != 0
            val blockType = blockHeader and 0x7F
            val length = ((bytes[pos + 1].toInt() and 0xFF) shl 16) or
                ((bytes[pos + 2].toInt() and 0xFF) shl 8) or
                (bytes[pos + 3].toInt() and 0xFF)
            pos += 4
            if (pos + length > bytes.size) break
            if (blockType == 4) {
                return extractVorbisCommentsLyrics(bytes, pos, length)
            }
            pos += length
            if (isLast) break
        }
        return null
    }

    private fun parseOggLyrics(stream: InputStream): String? {
        val bytes = stream.readNBytesCompat(256 * 1024)
        val text = String(bytes, StandardCharsets.UTF_8)
        return findVorbisFieldInText(text)
    }

    private fun parseMp4Lyrics(stream: InputStream): String? {
        val bytes = stream.readNBytesCompat(512 * 1024)
        // Search for ©lyr atom marker (0xA9, 'l', 'y', 'r')
        for (i in 0 until bytes.size - 16) {
            if (bytes[i] == 0xA9.toByte() &&
                bytes[i + 1] == 'l'.code.toByte() &&
                bytes[i + 2] == 'y'.code.toByte() &&
                bytes[i + 3] == 'r'.code.toByte()
            ) {
                val dataAtomStart = i + 4
                if (dataAtomStart + 16 <= bytes.size &&
                    bytes[dataAtomStart + 4] == 'd'.code.toByte() &&
                    bytes[dataAtomStart + 5] == 'a'.code.toByte() &&
                    bytes[dataAtomStart + 6] == 't'.code.toByte() &&
                    bytes[dataAtomStart + 7] == 'a'.code.toByte()
                ) {
                    val dataSize = ((bytes[dataAtomStart].toInt() and 0xFF) shl 24) or
                        ((bytes[dataAtomStart + 1].toInt() and 0xFF) shl 16) or
                        ((bytes[dataAtomStart + 2].toInt() and 0xFF) shl 8) or
                        (bytes[dataAtomStart + 3].toInt() and 0xFF)
                    val payloadStart = dataAtomStart + 16
                    val payloadLen = (dataSize - 16).coerceAtLeast(0)
                    if (payloadLen > 0 && payloadStart + payloadLen <= bytes.size) {
                        return String(bytes, payloadStart, payloadLen, StandardCharsets.UTF_8)
                            .takeIf { it.isNotBlank() }
                    }
                }
            }
        }
        return null
    }

    private fun extractVorbisCommentsLyrics(bytes: ByteArray, start: Int, length: Int): String? {
        var pos = start
        val end = start + length
        if (pos + 4 > end) return null
        val vendorLen = readLittleEndianInt(bytes, pos)
        pos += 4 + vendorLen
        if (pos + 4 > end) return null
        val commentCount = readLittleEndianInt(bytes, pos)
        pos += 4
        repeat(commentCount.coerceAtMost(200)) {
            if (pos + 4 > end) return null
            val len = readLittleEndianInt(bytes, pos)
            pos += 4
            if (len < 0 || pos + len > end) return null
            val comment = String(bytes, pos, len, StandardCharsets.UTF_8)
            pos += len
            val eqIdx = comment.indexOf('=')
            if (eqIdx > 0) {
                val key = comment.substring(0, eqIdx).uppercase()
                if (key == "LYRICS" || key == "UNSYNCEDLYRICS" || key == "SYNCEDLYRICS") {
                    return comment.substring(eqIdx + 1).takeIf { it.isNotBlank() }
                }
            }
        }
        return null
    }

    private fun findVorbisFieldInText(text: String): String? {
        val marker = listOf("LYRICS=", "lyrics=", "UNSYNCEDLYRICS=").firstNotNullOfOrNull { key ->
            val idx = text.indexOf(key)
            if (idx >= 0) idx + key.length else null
        } ?: return null
        return text.substring(marker).takeWhile { it != '\u0000' }.take(8192).takeIf { it.isNotBlank() }
    }

    private fun readLittleEndianInt(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun InputStream.readNBytesCompat(maxBytes: Int): ByteArray {
        val buffer = ByteArray(maxBytes)
        var total = 0
        while (total < maxBytes) {
            val count = read(buffer, total, maxBytes - total)
            if (count <= 0) break
            total += count
        }
        return if (total == maxBytes) buffer else buffer.copyOf(total)
    }
}
