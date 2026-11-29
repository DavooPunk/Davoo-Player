package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Immutable
data class ArtworkDynamicColors(
    val accentColor: Color,
    val backdropBaseColor: Color
)

/**
 * Artwork color extractor using Android Palette + perimeter-weighted sampling to pick the
 * visually dominant cover color while keeping dark backdrops (luminance 0.10..0.18) and
 * accent controls (saturation >= 0.45) contrast-safe.
 */
object ArtworkColorExtractor {

    private val colorCache = LruCache<String, ArtworkDynamicColors>(32)
    private val extractionSemaphore = Semaphore(permits = 2)

    fun trimMemory(level: Int) {
        when {
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> colorCache.evictAll()
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> colorCache.trimToSize(16)
        }
    }

    suspend fun extractAccentColor(
        context: Context,
        audioUri: String,
        albumArtUri: String?,
        fallbackColor: Color
    ): Color {
        return extractDynamicColors(
            context = context,
            audioUri = audioUri,
            albumArtUri = albumArtUri,
            fallbackColor = fallbackColor
        ).accentColor
    }

    suspend fun extractDynamicColors(
        context: Context,
        audioUri: String,
        albumArtUri: String?,
        fallbackColor: Color
    ): ArtworkDynamicColors {
        val cacheKey = "$audioUri|$albumArtUri"
        colorCache.get(cacheKey)?.let { return it }

        val fallbackBundle = deriveColorsFromSeed(
            rgb = colorToArgbInt(fallbackColor),
            fallbackAccent = fallbackColor
        )

        return withContext(Dispatchers.IO) {
            colorCache.get(cacheKey)?.let { return@withContext it }
            extractionSemaphore.withPermit {
                ensureActive()
                colorCache.get(cacheKey)?.let { return@withPermit it }
                val bitmap = decodeSmallArtwork(context, audioUri, albumArtUri)
                    ?: return@withPermit fallbackBundle
                val extracted = try {
                    ensureActive()
                    computeDominantColorsFromBitmap(bitmap, fallbackColor)
                } finally {
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                }
                colorCache.put(cacheKey, extracted)
                extracted
            }
        }
    }

    private const val MAX_IMAGE_STREAM_BYTES = 6 * 1024 * 1024
    private const val TARGET_COLOR_SAMPLE_PX = 96

    private fun decodeSmallArtwork(context: Context, audioUri: String, albumArtUri: String?): Bitmap? {
        if (audioUri.isNotBlank() && !audioUri.startsWith("http", ignoreCase = true)) {
            val retriever = MediaMetadataRetriever()
            val bytes = try {
                retriever.setDataSource(context, Uri.parse(audioUri))
                retriever.embeddedPicture
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
            if (bytes != null) {
                decodeSampledBitmap(bytes)?.let { return it }
            }
        }

        if (!albumArtUri.isNullOrBlank() && !albumArtUri.startsWith("http", ignoreCase = true)) {
            val uri = runCatching { Uri.parse(albumArtUri) }.getOrNull()
            if (uri != null && !isLikelyAudioUri(context, uri)) {
                val streamBytes = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        readUpToBytes(stream, MAX_IMAGE_STREAM_BYTES)
                    }
                }.getOrNull()
                if (streamBytes != null) {
                    decodeSampledBitmap(streamBytes)?.let { return it }
                }
            }
        }
        return null
    }

    private fun isLikelyAudioUri(context: Context, uri: Uri): Boolean {
        val str = uri.toString().lowercase()
        if (str.contains("/audio/media/")) return true
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()?.lowercase()
        return mime?.startsWith("audio/") == true
    }

    private fun readUpToBytes(input: java.io.InputStream, maxBytes: Int): ByteArray? {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n <= 0) break
            total += n
            if (total > maxBytes) return null
            out.write(buffer, 0, n)
        }
        return if (out.size() > 0) out.toByteArray() else null
    }

    private fun decodeSampledBitmap(bytes: ByteArray): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > TARGET_COLOR_SAMPLE_PX * 2 ||
                (bounds.outHeight / sampleSize) > TARGET_COLOR_SAMPLE_PX * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    internal fun computeDominantColorsFromBitmap(
        bitmap: Bitmap,
        fallbackAccent: Color
    ): ArtworkDynamicColors {
        val palette = Palette.from(bitmap)
            .maximumColorCount(24)
            .clearFilters()
            .generate()

        val validSwatches = palette.swatches.filter { swatch ->
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(swatch.rgb, hsl)
            val lightness = hsl[2]
            lightness in 0.08f..0.90f
        }

        if (validSwatches.isEmpty()) {
            val fallbackSwatch = palette.vibrantSwatch ?: palette.dominantSwatch
            return if (fallbackSwatch != null) {
                deriveColorsFromSeed(fallbackSwatch.rgb, fallbackAccent)
            } else {
                deriveColorsFromSeed(colorToArgbInt(fallbackAccent), fallbackAccent)
            }
        }

        // Weighted outer-perimeter / border sampling (~18% edge ring) so large background colors
        // win cleanly over small contrasting focal details inside the cover art.
        val perimeterHits = IntArray(validSwatches.size)
        val width = bitmap.width
        val height = bitmap.height
        val stepX = (width / 24).coerceAtLeast(1)
        val stepY = (height / 24).coerceAtLeast(1)
        val borderX = (width * 0.18f).toInt().coerceAtLeast(1)
        val borderY = (height * 0.18f).toInt().coerceAtLeast(1)
        val sampleHsl = FloatArray(3)
        var totalPerimeterSamples = 0

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val isBorder = x < borderX || x >= (width - borderX) ||
                    y < borderY || y >= (height - borderY)
                if (isBorder) {
                    val pixel = bitmap.getPixel(x, y)
                    ColorUtils.colorToHSL(pixel, sampleHsl)
                    if (sampleHsl[2] in 0.08f..0.90f) {
                        totalPerimeterSamples++
                        val pr = (pixel shr 16) and 0xFF
                        val pg = (pixel shr 8) and 0xFF
                        val pb = pixel and 0xFF
                        var bestIdx = -1
                        var bestDist = Int.MAX_VALUE
                        for (i in validSwatches.indices) {
                            val rgb = validSwatches[i].rgb
                            val dr = pr - ((rgb shr 16) and 0xFF)
                            val dg = pg - ((rgb shr 8) and 0xFF)
                            val db = pb - (rgb and 0xFF)
                            val dist = dr * dr + dg * dg + db * db
                            if (dist < bestDist) {
                                bestDist = dist
                                bestIdx = i
                            }
                        }
                        if (bestIdx >= 0) {
                            perimeterHits[bestIdx]++
                        }
                    }
                }
                x += stepX
            }
            y += stepY
        }

        val vibrantRgb = palette.vibrantSwatch?.rgb
        var chosenSwatch = validSwatches.first()
        var bestScore = -1.0

        for (i in validSwatches.indices) {
            val swatch = validSwatches[i]
            val perimeterFraction = if (totalPerimeterSamples > 0) {
                perimeterHits[i].toDouble() / totalPerimeterSamples.toDouble()
            } else {
                0.0
            }
            val weightedPopulation = swatch.population.toDouble() * (1.0 + perimeterFraction * 1.5)
            val isTieWithCurrent = bestScore > 0.0 &&
                abs(weightedPopulation - bestScore) <= (bestScore * 0.02)

            if (weightedPopulation > bestScore && !isTieWithCurrent) {
                bestScore = weightedPopulation
                chosenSwatch = swatch
            } else if (isTieWithCurrent && vibrantRgb != null && swatch.rgb == vibrantRgb) {
                bestScore = weightedPopulation
                chosenSwatch = swatch
            }
        }

        return deriveColorsFromSeed(chosenSwatch.rgb, fallbackAccent)
    }

    private fun deriveColorsFromSeed(rgb: Int, fallbackAccent: Color): ArtworkDynamicColors {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)

        // If dominant cover color is near-achromatic grayscale, retain its luminance for backdrop
        // while borrowing the theme's accent hue so controls stay lively and visible.
        val accentHsl = hsl.copyOf()
        if (accentHsl[1] < 0.14f) {
            val fbHsl = FloatArray(3)
            ColorUtils.colorToHSL(colorToArgbInt(fallbackAccent), fbHsl)
            accentHsl[0] = fbHsl[0]
        }
        accentHsl[1] = accentHsl[1].coerceIn(0.45f, 0.90f)
        accentHsl[2] = accentHsl[2].coerceIn(0.50f, 0.72f)
        val accentColor = Color(ColorUtils.HSLToColor(accentHsl))

        val backdropHsl = hsl.copyOf()
        backdropHsl[1] = backdropHsl[1].coerceIn(0.18f, 0.72f)
        backdropHsl[2] = backdropHsl[2].coerceIn(0.10f, 0.18f)
        val backdropColor = Color(ColorUtils.HSLToColor(backdropHsl))

        return ArtworkDynamicColors(
            accentColor = accentColor,
            backdropBaseColor = backdropColor
        )
    }

    private fun colorToArgbInt(color: Color): Int {
        val a = (color.alpha * 255f).toInt().coerceIn(0, 255)
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
