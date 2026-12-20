package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.example.data.remote.MusicApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Immutable
data class ArtworkDynamicColors(
    val accentColor: Color,
    val backdropBaseColor: Color,
    val vibrantCardColor: Color = backdropBaseColor,
    val gradientTopColor: Color = backdropBaseColor,
    val gradientMidColor: Color = backdropBaseColor,
    val gradientBottomColor: Color = Color(0xFF0A0B10)
)

/**
 * Artwork color extractor using Android Palette + perimeter-weighted sampling to pick the
 * visually dominant cover color while keeping dark backdrops (luminance 0.10..0.18),
 * vibrant lyrics cards, multi-stop cached gradients, and accent controls contrast-safe.
 *
 * Caches are unified by album (`albumId` or normalized `album` + `albumArtist`/`artist`) so
 * every track in the same album shares identical adaptive accent & backdrop colors unless a
 * track has no valid album or genuinely carries distinct per-track embedded artwork.
 */
object ArtworkColorExtractor {

    private val WHITESPACE_REGEX = Regex("\\s+")

    private data class CachedPalette(
        val dominantRgb: Int,
        val accentColor: Color,
        val backdropBaseColor: Color,
        val vibrantCardColor: Color,
        val gradientTopColor: Color,
        val gradientMidColor: Color,
        val gradientBottomColor: Color,
        val usesFallbackHue: Boolean,
        val monochromeTone: MonochromeTone = MonochromeTone.BALANCED
    ) {
        fun resolveForFallback(fallbackColor: Color): ArtworkDynamicColors {
            return if (!usesFallbackHue) {
                asDynamicColors()
            } else {
                // Monochrome/B&W artwork always produces neutral tone-matched charcoal/slate
                // backdrop and gradient stops — never tinted with a previous preset's accent.
                val fbHsl = FloatArray(3)
                ColorUtils.colorToHSL(colorToArgbInt(fallbackColor), fbHsl)
                val accentColor = Color(
                    ColorUtils.HSLToColor(
                        floatArrayOf(
                            fbHsl[0],
                            fbHsl[1].coerceIn(0.45f, 0.90f),
                            fbHsl[2].coerceIn(0.50f, 0.72f)
                        )
                    )
                )
                monochromeDynamicColors(monochromeTone, accentColor)
            }
        }

        fun asDynamicColors(): ArtworkDynamicColors = ArtworkDynamicColors(
            accentColor = accentColor,
            backdropBaseColor = backdropBaseColor,
            vibrantCardColor = vibrantCardColor,
            gradientTopColor = gradientTopColor,
            gradientMidColor = gradientMidColor,
            gradientBottomColor = gradientBottomColor
        )

        fun withFallback(fallbackColor: Color): CachedPalette {
            val colors = resolveForFallback(fallbackColor)
            return copy(
                accentColor = colors.accentColor,
                vibrantCardColor = colors.vibrantCardColor,
                gradientTopColor = colors.gradientTopColor,
                gradientMidColor = colors.gradientMidColor,
                gradientBottomColor = colors.gradientBottomColor
            )
        }
    }

    private enum class MonochromeTone {
        DARK,
        LIGHT,
        BALANCED
    }

    private fun monochromeDynamicColors(tone: MonochromeTone, accentColor: Color): ArtworkDynamicColors =
        when (tone) {
            MonochromeTone.DARK -> ArtworkDynamicColors(
                accentColor = accentColor,
                backdropBaseColor = Color(0xFF0B0B0E),
                vibrantCardColor = Color(0xFF222226),
                gradientTopColor = Color(0xFF16161A),
                gradientMidColor = Color(0xFF0B0B0E),
                gradientBottomColor = Color(0xFF050507)
            )
            MonochromeTone.LIGHT -> ArtworkDynamicColors(
                accentColor = accentColor,
                backdropBaseColor = Color(0xFF2E3137),
                vibrantCardColor = Color(0xFF3A3E45),
                gradientTopColor = Color(0xFF4C5057),
                gradientMidColor = Color(0xFF2E3137),
                gradientBottomColor = Color(0xFF1B1D21)
            )
            MonochromeTone.BALANCED -> ArtworkDynamicColors(
                accentColor = accentColor,
                backdropBaseColor = Color(0xFF18181C),
                vibrantCardColor = Color(0xFF2C2C31),
                gradientTopColor = Color(0xFF2A2A30),
                gradientMidColor = Color(0xFF18181C),
                gradientBottomColor = Color(0xFF0D0D10)
            )
        }

    private val albumColorCache = LruCache<String, CachedPalette>(64)
    private val trackOverrideCache = LruCache<String, CachedPalette>(128)
    private val bytesHashCache = LruCache<Long, CachedPalette>(128)
    private val extractionSemaphore = Semaphore(permits = 2)

    private val UNKNOWN_ALBUM_LABELS = setOf(
        "",
        "álbum desconocido",
        "album desconocido",
        "unknown album",
        "<unknown>"
    )

    private val UNKNOWN_ARTIST_LABELS = setOf(
        "",
        "artista desconocido",
        "unknown artist",
        "<unknown>"
    )

    fun trimMemory(level: Int) {
        when {
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                albumColorCache.evictAll()
                trackOverrideCache.evictAll()
                bytesHashCache.evictAll()
            }
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                albumColorCache.trimToSize(24)
                trackOverrideCache.trimToSize(32)
                bytesHashCache.trimToSize(32)
            }
        }
    }

    @VisibleForTesting
    fun clearCache() {
        albumColorCache.evictAll()
        trackOverrideCache.evictAll()
        bytesHashCache.evictAll()
    }

    fun invalidateTrack(
        audioUri: String,
        albumArtUri: String? = null,
        albumId: Long = -1L,
        album: String = "",
        albumArtist: String = "",
        artist: String = ""
    ) {
        val trackKey = buildTrackKey(audioUri, albumArtUri)
        trackOverrideCache.remove(trackKey)
        buildAlbumKey(albumId, album, albumArtist, artist)?.let { albumKey ->
            albumColorCache.remove(albumKey)
        }
    }

    @VisibleForTesting
    internal fun buildAlbumKey(
        albumId: Long,
        album: String,
        albumArtist: String,
        artist: String
    ): String? {
        if (albumId > 0L) return "id:$albumId"

        val cleanAlbum = normalizeLabel(album)
        if (cleanAlbum in UNKNOWN_ALBUM_LABELS) return null

        val rawOwner = albumArtist.takeIf { it.isNotBlank() }
            ?: MusicApiService.extractPrimaryArtist(artist)
        val cleanOwner = normalizeLabel(rawOwner).let {
            if (it in UNKNOWN_ARTIST_LABELS) "" else it
        }

        return "meta:$cleanAlbum|$cleanOwner"
    }

    private fun buildTrackKey(audioUri: String, albumArtUri: String?): String =
        "$audioUri|${albumArtUri.orEmpty()}"

    private fun normalizeLabel(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace(WHITESPACE_REGEX, " ")
    }

    /**
     * Synchronous O(1) lookup for UI compositions to prevent frame-0 flicker or extra
     * recompositions when switching tracks within the same album.
     */
    fun peekCachedDynamicColors(
        audioUri: String,
        albumArtUri: String?,
        fallbackColor: Color,
        albumId: Long = -1L,
        album: String = "",
        albumArtist: String = "",
        artist: String = ""
    ): ArtworkDynamicColors? {
        val trackKey = buildTrackKey(audioUri, albumArtUri)
        val albumKey = buildAlbumKey(albumId, album, albumArtist, artist)
        if (albumKey != null) {
            albumColorCache.get(albumKey)?.let { return it.resolveForFallback(fallbackColor) }
        }
        if (albumKey == null) {
            trackOverrideCache.get(trackKey)?.let {
                return it.resolveForFallback(fallbackColor)
            }
        }
        return null
    }

    suspend fun extractAccentColor(
        context: Context,
        audioUri: String,
        albumArtUri: String?,
        fallbackColor: Color,
        albumId: Long = -1L,
        album: String = "",
        albumArtist: String = "",
        artist: String = ""
    ): Color {
        return extractDynamicColors(
            context = context,
            audioUri = audioUri,
            albumArtUri = albumArtUri,
            fallbackColor = fallbackColor,
            albumId = albumId,
            album = album,
            albumArtist = albumArtist,
            artist = artist
        ).accentColor
    }

    suspend fun extractDynamicColors(
        context: Context,
        audioUri: String,
        albumArtUri: String?,
        fallbackColor: Color,
        albumId: Long = -1L,
        album: String = "",
        albumArtist: String = "",
        artist: String = ""
    ): ArtworkDynamicColors {
        val trackKey = buildTrackKey(audioUri, albumArtUri)
        val albumKey = buildAlbumKey(albumId, album, albumArtist, artist)
        if (albumKey != null) {
            albumColorCache.get(albumKey)?.let { return it.resolveForFallback(fallbackColor) }
        }
        if (albumKey == null) {
            trackOverrideCache.get(trackKey)?.let {
                return it.resolveForFallback(fallbackColor)
            }
        }

        val fallbackBundle = deriveColorsFromSeed(
            rgb = colorToArgbInt(fallbackColor),
            fallbackAccent = fallbackColor
        ).resolveForFallback(fallbackColor)

        return withContext(Dispatchers.IO) {
            if (albumKey != null) {
                albumColorCache.get(albumKey)?.let { return@withContext it.resolveForFallback(fallbackColor) }
            }
            if (albumKey == null) {
                trackOverrideCache.get(trackKey)?.let {
                    return@withContext it.resolveForFallback(fallbackColor)
                }
            }

            extractionSemaphore.withPermit {
                ensureActive()
                if (albumKey != null) {
                    albumColorCache.get(albumKey)?.let { return@withPermit it.resolveForFallback(fallbackColor) }
                }
                if (albumKey == null) {
                    trackOverrideCache.get(trackKey)?.let {
                        return@withPermit it.resolveForFallback(fallbackColor)
                    }
                }

                val bytes = readArtworkBytes(context, audioUri, albumArtUri)
                    ?: return@withPermit fallbackBundle
                ensureActive()
                val fp = fingerprintBytes(bytes)
                val extracted = extractPaletteFromBytes(bytes, fp, fallbackColor)
                    ?: return@withPermit fallbackBundle

                if (albumKey != null) {
                    val concurrentAlbum = albumColorCache.get(albumKey)
                    if (concurrentAlbum != null) {
                        return@withPermit concurrentAlbum.resolveForFallback(fallbackColor)
                    }
                    // Store the raw un-tinted palette so switching presets never inherits a stale accent.
                    albumColorCache.put(albumKey, extracted)
                    extracted.resolveForFallback(fallbackColor)
                } else {
                    trackOverrideCache.put(trackKey, extracted)
                    extracted.resolveForFallback(fallbackColor)
                }
            }
        }
    }

    private fun extractPaletteFromBytes(
        bytes: ByteArray,
        fingerprint: Long,
        fallbackColor: Color
    ): CachedPalette? {
        if (fingerprint != 0L) {
            bytesHashCache.get(fingerprint)?.let { return it }
        }
        val bitmap = decodeSampledBitmap(bytes) ?: return null
        val palette = try {
            computeCachedPaletteFromBitmap(bitmap, fallbackColor)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
        if (fingerprint != 0L) {
            bytesHashCache.put(fingerprint, palette)
        }
        return palette
    }

    private fun fingerprintBytes(bytes: ByteArray): Long {
        if (bytes.isEmpty()) return 0L
        var hash = -3750763034362895579L // FNV-1a 64-bit offset
        val step = (bytes.size / 1024).coerceAtLeast(1)
        var i = 0
        while (i < bytes.size) {
            hash = hash xor (bytes[i].toLong() and 0xffL)
            hash *= 1099511628211L
            i += step
        }
        hash = hash xor bytes.size.toLong()
        hash *= 1099511628211L
        return if (hash == 0L) 1L else hash
    }

    private const val MAX_IMAGE_STREAM_BYTES = 6 * 1024 * 1024
    private const val TARGET_COLOR_SAMPLE_PX = 96

    private fun extractEmbeddedBytes(context: Context, audioUri: String): ByteArray? {
        if (audioUri.isBlank() || audioUri.startsWith("http", ignoreCase = true)) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(audioUri))
            retriever.embeddedPicture
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun readArtworkBytes(context: Context, audioUri: String, albumArtUri: String?): ByteArray? {
        extractEmbeddedBytes(context, audioUri)?.let { return it }

        if (!albumArtUri.isNullOrBlank() && !albumArtUri.startsWith("http", ignoreCase = true)) {
            val uri = runCatching { Uri.parse(albumArtUri) }.getOrNull()
            if (uri != null && !isLikelyAudioUri(context, uri)) {
                val streamBytes = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        readUpToBytes(stream, MAX_IMAGE_STREAM_BYTES)
                    }
                }.getOrNull()
                if (streamBytes != null) {
                    return streamBytes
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

    private fun hasSupportedImageSignature(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        // JPEG (FF D8 FF)
        if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) return true
        // PNG (89 50 4E 47)
        if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return true
        // GIF (47 49 46)
        if (b0 == 'G'.code && b1 == 'I'.code && b2 == 'F'.code) return true
        // BMP (42 4D)
        if (b0 == 'B'.code && b1 == 'M'.code) return true
        // WEBP (RIFF....WEBP) or HEIF/AVIF (....ftyp)
        if (bytes.size >= 12) {
            if (b0 == 'R'.code && b1 == 'I'.code && b2 == 'F'.code && b3 == 'F'.code &&
                bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
            ) {
                return true
            }
            if (bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte()
            ) {
                return true
            }
        }
        return false
    }

    private fun decodeSampledBitmap(bytes: ByteArray): Bitmap? {
        if (!hasSupportedImageSignature(bytes)) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null
            }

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
        return computeCachedPaletteFromBitmap(bitmap, fallbackAccent)
            .resolveForFallback(fallbackAccent)
    }

    private fun computeCachedPaletteFromBitmap(
        bitmap: Bitmap,
        fallbackAccent: Color
    ): CachedPalette {
        val width = bitmap.width
        val height = bitmap.height
        val stepX = (width / 24).coerceAtLeast(1)
        val stepY = (height / 24).coerceAtLeast(1)
        val borderX = (width * 0.18f).toInt().coerceAtLeast(1)
        val borderY = (height * 0.18f).toInt().coerceAtLeast(1)

        // Single pass over sampled pixels reusing FloatArray(3) — zero extra bitmap reads.
        val sampleHsl = FloatArray(3)
        var totalSampled = 0
        var nonBlackPixels = 0
        var chromaticPixels = 0
        var luminanceSum = 0.0

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
                ColorUtils.colorToHSL(pixel, sampleHsl)
                val sat = sampleHsl[1]
                val lum = sampleHsl[2]
                totalSampled++
                luminanceSum += lum
                if (lum >= 0.08f) {
                    nonBlackPixels++
                    if (sat >= 0.16f && lum <= 0.92f) {
                        chromaticPixels++
                    }
                }
                x += stepX
            }
            y += stepY
        }

        val avgLuminance = if (totalSampled > 0) (luminanceSum / totalSampled).toFloat() else 0f
        val chromaticRatio = chromaticPixels.toFloat() / nonBlackPixels.coerceAtLeast(1)
        val isMonochrome = totalSampled == 0 ||
            nonBlackPixels < (totalSampled * 0.05f) ||
            chromaticRatio < 0.12f

        if (isMonochrome) {
            val tone = when {
                avgLuminance < 0.28f -> MonochromeTone.DARK
                avgLuminance > 0.72f -> MonochromeTone.LIGHT
                else -> MonochromeTone.BALANCED
            }
            return monochromeCachedPalette(tone, fallbackAccent)
        }

        val palette = Palette.from(bitmap)
            .maximumColorCount(24)
            .clearFilters()
            .generate()

        val swatchHsl = FloatArray(3)
        val validSwatches = palette.swatches.filter { swatch ->
            ColorUtils.colorToHSL(swatch.rgb, swatchHsl)
            swatchHsl[2] in 0.08f..0.90f
        }
        // Prefer chromatic swatches so colorful subjects on black backgrounds (e.g. Paramore)
        // never lose their vivid color to a huge neutral/black background swatch.
        val chromaticSwatches = validSwatches.filter { swatch ->
            ColorUtils.colorToHSL(swatch.rgb, swatchHsl)
            swatchHsl[1] >= 0.16f && swatchHsl[2] in 0.08f..0.92f
        }
        val candidateSwatches = if (chromaticSwatches.isNotEmpty()) chromaticSwatches else validSwatches

        if (candidateSwatches.isEmpty()) {
            val fallbackSwatch = palette.vibrantSwatch ?: palette.dominantSwatch
            return if (fallbackSwatch != null) {
                deriveColorsFromSeed(fallbackSwatch.rgb, fallbackAccent)
            } else {
                val tone = when {
                    avgLuminance < 0.28f -> MonochromeTone.DARK
                    avgLuminance > 0.72f -> MonochromeTone.LIGHT
                    else -> MonochromeTone.BALANCED
                }
                monochromeCachedPalette(tone, fallbackAccent)
            }
        }

        // Weighted outer-perimeter / border sampling (~18% edge ring) so large colorful
        // backgrounds win cleanly over small contrasting center details.
        val perimeterHits = IntArray(candidateSwatches.size)
        var totalPerimeterSamples = 0
        y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val isBorder = x < borderX || x >= (width - borderX) ||
                    y < borderY || y >= (height - borderY)
                if (isBorder) {
                    val pixel = bitmap.getPixel(x, y)
                    ColorUtils.colorToHSL(pixel, sampleHsl)
                    val matchesChromaticPool = if (chromaticSwatches.isNotEmpty()) {
                        sampleHsl[1] >= 0.16f && sampleHsl[2] in 0.08f..0.92f
                    } else {
                        sampleHsl[2] in 0.08f..0.90f
                    }
                    if (matchesChromaticPool) {
                        totalPerimeterSamples++
                        val pr = (pixel shr 16) and 0xFF
                        val pg = (pixel shr 8) and 0xFF
                        val pb = pixel and 0xFF
                        var bestIdx = -1
                        var bestDist = Int.MAX_VALUE
                        for (i in candidateSwatches.indices) {
                            val rgb = candidateSwatches[i].rgb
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
        var chosenSwatch = candidateSwatches.first()
        var bestScore = -1.0

        for (i in candidateSwatches.indices) {
            val swatch = candidateSwatches[i]
            ColorUtils.colorToHSL(swatch.rgb, swatchHsl)
            val perimeterFraction = if (totalPerimeterSamples > 0) {
                perimeterHits[i].toDouble() / totalPerimeterSamples.toDouble()
            } else {
                0.0
            }
            val saturationBoost = if (chromaticSwatches.isNotEmpty()) {
                1.0 + (swatchHsl[1].toDouble() * 0.45)
            } else {
                1.0
            }
            val weightedPopulation = swatch.population.toDouble() *
                (1.0 + perimeterFraction * 1.5) * saturationBoost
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

    private fun monochromeCachedPalette(tone: MonochromeTone, fallbackAccent: Color): CachedPalette {
        val fbHsl = FloatArray(3)
        ColorUtils.colorToHSL(colorToArgbInt(fallbackAccent), fbHsl)
        val accentColor = Color(
            ColorUtils.HSLToColor(
                floatArrayOf(
                    fbHsl[0],
                    fbHsl[1].coerceIn(0.45f, 0.90f),
                    fbHsl[2].coerceIn(0.50f, 0.72f)
                )
            )
        )
        val colors = monochromeDynamicColors(tone, accentColor)
        return CachedPalette(
            dominantRgb = colorToArgbInt(colors.backdropBaseColor),
            accentColor = colors.accentColor,
            backdropBaseColor = colors.backdropBaseColor,
            vibrantCardColor = colors.vibrantCardColor,
            gradientTopColor = colors.gradientTopColor,
            gradientMidColor = colors.gradientMidColor,
            gradientBottomColor = colors.gradientBottomColor,
            usesFallbackHue = true,
            monochromeTone = tone
        )
    }

    private fun deriveColorsFromSeed(rgb: Int, fallbackAccent: Color): CachedPalette {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)

        val usesFallbackHue = hsl[1] < 0.16f
        if (usesFallbackHue) {
            val tone = when {
                hsl[2] < 0.28f -> MonochromeTone.DARK
                hsl[2] > 0.72f -> MonochromeTone.LIGHT
                else -> MonochromeTone.BALANCED
            }
            return monochromeCachedPalette(tone, fallbackAccent)
        }

        val accentHsl = hsl.copyOf()
        val baseHue = accentHsl[0]
        accentHsl[1] = accentHsl[1].coerceIn(0.45f, 0.90f)
        accentHsl[2] = accentHsl[2].coerceIn(0.50f, 0.72f)
        val accentColor = Color(ColorUtils.HSLToColor(accentHsl))

        val backdropHsl = floatArrayOf(
            baseHue,
            hsl[1].coerceIn(0.22f, 0.75f),
            hsl[2].coerceIn(0.10f, 0.18f)
        )
        val backdropColor = Color(ColorUtils.HSLToColor(backdropHsl))

        // Vibrant solid card color for Stream Green lyrics view / pill (keeps white bold text legible).
        val vibrantHsl = floatArrayOf(
            baseHue,
            hsl[1].coerceIn(0.52f, 0.84f),
            hsl[2].coerceIn(0.30f, 0.40f)
        )
        val vibrantCardColor = Color(ColorUtils.HSLToColor(vibrantHsl))

        // Rich 3-stop cached ambient gradient stops for Liquid Glass (vivid top -> deep mid -> harmonized dark).
        val topHsl = floatArrayOf(
            baseHue,
            hsl[1].coerceIn(0.48f, 0.84f),
            hsl[2].coerceIn(0.34f, 0.46f)
        )
        val midHsl = floatArrayOf(
            (baseHue + 22f) % 360f,
            hsl[1].coerceIn(0.36f, 0.72f),
            hsl[2].coerceIn(0.20f, 0.30f)
        )
        val bottomHsl = floatArrayOf(
            (baseHue + 36f) % 360f,
            hsl[1].coerceIn(0.24f, 0.48f),
            0.11f
        )

        return CachedPalette(
            dominantRgb = rgb,
            accentColor = accentColor,
            backdropBaseColor = backdropColor,
            vibrantCardColor = vibrantCardColor,
            gradientTopColor = Color(ColorUtils.HSLToColor(topHsl)),
            gradientMidColor = Color(ColorUtils.HSLToColor(midHsl)),
            gradientBottomColor = Color(ColorUtils.HSLToColor(bottomHsl)),
            usesFallbackHue = false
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
