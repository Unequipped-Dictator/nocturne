package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DynamicTrackColors(
    val accent: Color = NocturneMint,
    val gradientTop: Color = Color(0xFF1A2232),
    val gradientMid: Color = Color(0xFF11131B),
    val miniPlayerTint: Color = Color(0xFF191D26),
)

object DynamicPaletteExtractor {

    private val cache = LruCache<Long, DynamicTrackColors>(48)

    suspend fun extractForTrack(
        context: Context,
        albumId: Long,
        artUri: Uri?,
        trackUri: Uri? = null,
    ): DynamicTrackColors {
        cache.get(albumId)?.let { return it }
        if (artUri == null && trackUri == null) return DynamicTrackColors()

        return withContext(Dispatchers.IO) {
            val bitmap = decodeSampledBitmap(context, artUri, trackUri)
                ?: return@withContext DynamicTrackColors()
            try {
                val palette = Palette.from(bitmap)
                    .maximumColorCount(12)
                    .generate()

                val rawAccent = palette.vibrantSwatch?.rgb
                    ?: palette.lightVibrantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb

                val rawBg = palette.darkVibrantSwatch?.rgb
                    ?: palette.darkMutedSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb

                val accent = if (rawAccent != null) clampAccentForDarkSurface(rawAccent) else NocturneMint
                val topBg = if (rawBg != null) clampDarkAtmospheric(rawBg, 0.22f) else Color(0xFF1A2232)
                val midBg = if (rawBg != null) clampDarkAtmospheric(rawBg, 0.11f) else Color(0xFF11131B)
                val miniTint = if (rawBg != null) clampDarkAtmospheric(rawBg, 0.17f) else Color(0xFF191D26)

                DynamicTrackColors(
                    accent = accent,
                    gradientTop = topBg,
                    gradientMid = midBg,
                    miniPlayerTint = miniTint,
                ).also { cache.put(albumId, it) }
            } catch (_: Exception) {
                DynamicTrackColors()
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun decodeSampledBitmap(context: Context, artUri: Uri?, trackUri: Uri?): Bitmap? {
        if (artUri != null) {
            val fromArtUri = runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(artUri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                val sample = calculateInSampleSize(opts, 96, 96)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(artUri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            }.getOrNull()
            if (fromArtUri != null) return fromArtUri
        }
        if (trackUri != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            return runCatching {
                context.contentResolver.loadThumbnail(trackUri, android.util.Size(128, 128), null)
            }.getOrNull()
        }
        return null
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun clampAccentForDarkSurface(argb: Int): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        hsl[1] = hsl[1].coerceIn(0.45f, 0.85f)
        hsl[2] = hsl[2].coerceIn(0.58f, 0.76f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    private fun clampDarkAtmospheric(argb: Int, targetLightness: Float): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        hsl[1] = hsl[1].coerceIn(0.20f, 0.55f)
        hsl[2] = targetLightness
        return Color(ColorUtils.HSLToColor(hsl))
    }
}
