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
import java.util.concurrent.ConcurrentHashMap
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
 *
 * Caches are unified by album (`albumId` or normalized `album` + `albumArtist`/`artist`) so
 * every track in the same album shares identical adaptive accent & backdrop colors unless a
 * track has no valid album or genuinely carries distinct per-track embedded artwork.
 */
object ArtworkColorExtractor {

    private data class CachedPalette(
        val dominantRgb: Int,
        val accentColor: Color,
        val backdropBaseColor: Color,
        val usesFallbackHue: Boolean
    ) {
        fun resolveForFallback(fallbackColor: Color): ArtworkDynamicColors {
            return if (!usesFallbackHue) {
                ArtworkDynamicColors(accentColor = accentColor, backdropBaseColor = backdropBaseColor)
            } else {
                val hsl = FloatArray(3)
                ColorUtils.colorToHSL(dominantRgb, hsl)
                val fbHsl = FloatArray(3)
                ColorUtils.colorToHSL(colorToArgbInt(fallbackColor), fbHsl)
                val accentHsl = hsl.copyOf()
                accentHsl[0] = fbHsl[0]
                accentHsl[1] = accentHsl[1].coerceIn(0.45f, 0.90f)
                accentHsl[2] = accentHsl[2].coerceIn(0.50f, 0.72f)
                ArtworkDynamicColors(
                    accentColor = Color(ColorUtils.HSLToColor(accentHsl)),
                    backdropBaseColor = backdropBaseColor
                )
            }
        }
    }

    private val albumColorCache = LruCache<String, CachedPalette>(64)
    private val albumByteFingerprintMap = ConcurrentHashMap<String, Long>()
    private val trackOverrideCache = LruCache<String, CachedPalette>(128)
    private val bytesHashCache = LruCache<Long, CachedPalette>(128)
    private val verifiedTrackAlbumMap = ConcurrentHashMap<String, String>()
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
                albumByteFingerprintMap.clear()
                verifiedTrackAlbumMap.clear()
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
        albumByteFingerprintMap.clear()
        verifiedTrackAlbumMap.clear()
    }

    fun invalidateTrack(
        audioUri: String,
        albumArtUri: String? = null,
        albumId: Long = -1L,
        album: String = "",
        albumArtist: String = "",
        artist: String = ""
    ) {
        val prefix = "$audioUri|"
        verifiedTrackAlbumMap.keys.removeIf { it.startsWith(prefix) }
        val trackKey = buildTrackKey(audioUri, albumArtUri)
        trackOverrideCache.remove(trackKey)
        if (!albumArtUri.isNullOrBlank()) {
            verifiedTrackAlbumMap.remove(trackKey)
        }
        buildAlbumKey(albumId, album, albumArtist, artist)?.let { albumKey ->
            albumColorCache.remove(albumKey)
            albumByteFingerprintMap.remove(albumKey)
        }
    }

    @VisibleForTesting
    internal fun buildAlbumKey(
        albumId: Long,
        album: String,
        albumArtist: String,
        artist: String
    ): String? {
        val cleanAlbum = normalizeLabel(album)
        if (cleanAlbum in UNKNOWN_ALBUM_LABELS) return null

        val rawOwner = albumArtist.takeIf { it.isNotBlank() }
            ?: MusicApiService.extractPrimaryArtist(artist)
        val cleanOwner = normalizeLabel(rawOwner).let {
            if (it in UNKNOWN_ARTIST_LABELS) "" else it
        }

        return if (albumId > 0L) {
            "id:$albumId|$cleanAlbum"
        } else {
            "meta:$cleanAlbum|$cleanOwner"
        }
    }

    private fun buildTrackKey(audioUri: String, albumArtUri: String?): String =
        "$audioUri|${albumArtUri.orEmpty()}"

    private fun normalizeLabel(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace(Regex("\\s+"), " ")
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
        trackOverrideCache.get(trackKey)?.let {
            return it.resolveForFallback(fallbackColor)
        }
        val albumKey = buildAlbumKey(albumId, album, albumArtist, artist) ?: return null
        return albumColorCache.get(albumKey)?.resolveForFallback(fallbackColor)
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
        trackOverrideCache.get(trackKey)?.let {
            return it.resolveForFallback(fallbackColor)
        }

        val albumKey = buildAlbumKey(albumId, album, albumArtist, artist)
        if (albumKey != null && verifiedTrackAlbumMap[trackKey] == albumKey) {
            albumColorCache.get(albumKey)?.let {
                return it.resolveForFallback(fallbackColor)
            }
        }

        val fallbackBundle = deriveColorsFromSeed(
            rgb = colorToArgbInt(fallbackColor),
            fallbackAccent = fallbackColor
        ).resolveForFallback(fallbackColor)

        return withContext(Dispatchers.IO) {
            trackOverrideCache.get(trackKey)?.let {
                return@withContext it.resolveForFallback(fallbackColor)
            }
            if (albumKey != null && verifiedTrackAlbumMap[trackKey] == albumKey) {
                albumColorCache.get(albumKey)?.let {
                    return@withContext it.resolveForFallback(fallbackColor)
                }
            }

            extractionSemaphore.withPermit {
                ensureActive()
                trackOverrideCache.get(trackKey)?.let {
                    return@withPermit it.resolveForFallback(fallbackColor)
                }

                if (albumKey != null) {
                    val existingAlbum = albumColorCache.get(albumKey)
                    if (existingAlbum != null) {
                        val embeddedBytes = extractEmbeddedBytes(context, audioUri)
                        if (embeddedBytes == null) {
                            verifiedTrackAlbumMap[trackKey] = albumKey
                            return@withPermit existingAlbum.resolveForFallback(fallbackColor)
                        }
                        val fp = fingerprintBytes(embeddedBytes)
                        if (fp != 0L && albumByteFingerprintMap[albumKey] == fp) {
                            verifiedTrackAlbumMap[trackKey] = albumKey
                            return@withPermit existingAlbum.resolveForFallback(fallbackColor)
                        }
                        val candidate = extractPaletteFromBytes(embeddedBytes, fp, fallbackColor)
                        if (candidate == null) {
                            verifiedTrackAlbumMap[trackKey] = albumKey
                            return@withPermit existingAlbum.resolveForFallback(fallbackColor)
                        }
                        return@withPermit if (isVisuallySameCover(existingAlbum, candidate)) {
                            verifiedTrackAlbumMap[trackKey] = albumKey
                            existingAlbum.resolveForFallback(fallbackColor)
                        } else {
                            trackOverrideCache.put(trackKey, candidate)
                            candidate.resolveForFallback(fallbackColor)
                        }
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
                        return@withPermit if (isVisuallySameCover(concurrentAlbum, extracted)) {
                            verifiedTrackAlbumMap[trackKey] = albumKey
                            concurrentAlbum.resolveForFallback(fallbackColor)
                        } else {
                            trackOverrideCache.put(trackKey, extracted)
                            extracted.resolveForFallback(fallbackColor)
                        }
                    }
                    albumColorCache.put(albumKey, extracted)
                    if (fp != 0L) {
                        albumByteFingerprintMap[albumKey] = fp
                    }
                    verifiedTrackAlbumMap[trackKey] = albumKey
                } else {
                    trackOverrideCache.put(trackKey, extracted)
                }
                extracted.resolveForFallback(fallbackColor)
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

    private fun isVisuallySameCover(a: CachedPalette, b: CachedPalette): Boolean {
        if (a.dominantRgb == b.dominantRgb) return true
        val hslA = FloatArray(3)
        val hslB = FloatArray(3)
        ColorUtils.colorToHSL(a.dominantRgb, hslA)
        ColorUtils.colorToHSL(b.dominantRgb, hslB)

        val aAchromatic = hslA[1] < 0.14f
        val bAchromatic = hslB[1] < 0.14f
        if (aAchromatic && bAchromatic) {
            return abs(hslA[2] - hslB[2]) <= 0.22f
        }
        if (aAchromatic != bAchromatic) return false

        val rawHueDiff = abs(hslA[0] - hslB[0])
        val hueDiff = minOf(rawHueDiff, 360f - rawHueDiff)
        val satDiff = abs(hslA[1] - hslB[1])
        val lightDiff = abs(hslA[2] - hslB[2])
        return hueDiff <= 18f && satDiff <= 0.22f && lightDiff <= 0.20f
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

    private fun deriveColorsFromSeed(rgb: Int, fallbackAccent: Color): CachedPalette {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)

        // If dominant cover color is near-achromatic grayscale, retain its luminance for backdrop
        // while borrowing the theme's accent hue so controls stay lively and visible.
        val accentHsl = hsl.copyOf()
        val usesFallbackHue = accentHsl[1] < 0.14f
        if (usesFallbackHue) {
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

        return CachedPalette(
            dominantRgb = rgb,
            accentColor = accentColor,
            backdropBaseColor = backdropColor,
            usesFallbackHue = usesFallbackHue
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
