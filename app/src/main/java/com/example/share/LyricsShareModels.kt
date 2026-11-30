package com.example.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Size
import androidx.compose.runtime.Immutable
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.LyricsData
import okhttp3.OkHttpClient
import okhttp3.Request
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ShareOutputFormat(
    val label: String,
    val shortLabel: String,
    val mimeType: String,
    val extension: String
) {
    VIDEO_MP4(
        label = "Video con audio (.mp4)",
        shortLabel = "Video .mp4",
        mimeType = "video/mp4",
        extension = "mp4"
    ),
    IMAGE_PNG(
        label = "Imagen estática (.png)",
        shortLabel = "Imagen .png",
        mimeType = "image/png",
        extension = "png"
    )
}

enum class ShareCardStyle(
    val label: String,
    val description: String
) {
    DYNAMIC_ARTWORK(
        label = "Color dinámico",
        description = "Degradado extraído de la carátula"
    ),
    COPPER_AMBER_DARK(
        label = "Oscuro ámbar",
        description = "Fondo elegante con acento CopperAmber"
    ),
    BLURRED_ARTWORK(
        label = "Carátula difuminada",
        description = "Arte del álbum suavizado al fondo"
    )
}

enum class ShareLyricsTextSize(
    val label: String,
    val shortLabel: String,
    val multiplier: Float
) {
    COMPACT("Estándar", "Estándar", 1.0f),
    MEDIUM("Mediano", "Mediano", 1.25f),
    LARGE("Grande", "Grande", 1.48f),
    EXTRA_LARGE("Muy grande", "Extra", 1.72f)
}

enum class ShareLyricsContentMode(
    val label: String,
    val shortLabel: String
) {
    ORIGINAL("Original", "Original"),
    BILINGUAL("Bilingüe", "Bilingüe"),
    TRANSLATION_ONLY("Solo traducción", "Traducción")
}

enum class ShareLyricsFont(
    val label: String
) {
    SANS("Sans"),
    SERIF("Serif"),
    PLUS_JAKARTA("Jakarta"),
    OUTFIT("Outfit"),
    JETBRAINS_MONO("Mono"),
    CURSIVE("Cursiva")
}

enum class ShareLyricsAlignment(
    val label: String
) {
    LEFT("Izquierda"),
    CENTER("Centrado")
}

enum class ShareVideoResolution(
    val label: String,
    val shortLabel: String,
    val width: Int,
    val height: Int,
    val bitrateBps: Int
) {
    HD_720P("720p HD (Ligero)", "720p", 720, 1280, 3_500_000),
    FHD_1080P("1080p Full HD", "1080p", 1080, 1920, 6_500_000)
}

@Immutable
data class ShareLyricVerse(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val secondaryText: String? = null
)

@Immutable
data class LyricsShareClipSpec(
    val track: AudioTrack,
    val startMs: Long,
    val endMs: Long,
    val isSyncedLyrics: Boolean,
    val verses: List<ShareLyricVerse>,
    val plainExcerpt: String? = null,
    val includeTranslation: Boolean = false,
    val style: ShareCardStyle = ShareCardStyle.DYNAMIC_ARTWORK,
    val format: ShareOutputFormat = ShareOutputFormat.VIDEO_MP4,
    val dynamicAccentColorInt: Int = 0xFFD98A3A.toInt(),
    val textSize: ShareLyricsTextSize = ShareLyricsTextSize.LARGE,
    val videoResolution: ShareVideoResolution = ShareVideoResolution.FHD_1080P,
    val contentMode: ShareLyricsContentMode = if (includeTranslation) {
        ShareLyricsContentMode.BILINGUAL
    } else {
        ShareLyricsContentMode.ORIGINAL
    },
    val fontChoice: ShareLyricsFont = ShareLyricsFont.SANS,
    val alignment: ShareLyricsAlignment = ShareLyricsAlignment.LEFT,
    val lyricsOnlyMode: Boolean = false,
    val customPhotoUri: String? = null,
    val backgroundBrightness: Float = 0.65f,
    val showWatermark: Boolean = true
) {
    val clipDurationMs: Long get() = (endMs - startMs).coerceAtLeast(1_000L)
}

@Immutable
sealed interface ShareExportUiState {
    data object Idle : ShareExportUiState
    data object Preparing : ShareExportUiState
    data class Exporting(
        val progress: Float,
        val stageLabel: String
    ) : ShareExportUiState

    data class Ready(
        val uri: Uri,
        val mimeType: String,
        val format: ShareOutputFormat,
        val fileName: String
    ) : ShareExportUiState

    data class Error(
        val message: String
    ) : ShareExportUiState
}

/**
 * Pure Kotlin clip calculation logic for both synced (.lrc) unlimited verse selection (up to 1:30)
 * and unsynced 15s-90s (1:30) time window selection.
 */
object LyricsShareClipCalculator {
    const val MAX_CLIP_DURATION_MS = 90_000L
    const val MIN_UNSYNCED_DURATION_MS = 15_000L
    const val DEFAULT_UNSYNCED_DURATION_MS = 20_000L
    const val EOF_FALLBACK_LINE_MS = 5_000L

    fun effectiveTimestampMs(rawTimestampMs: Long, offsetMs: Long): Long {
        return (rawTimestampMs - offsetMs).coerceAtLeast(0L)
    }

    fun initialSyncedSelectionRange(
        lyrics: LyricsData,
        currentPositionMs: Long
    ): IntRange {
        val lines = lyrics.lines
        if (lines.isEmpty()) return 0..0
        val offset = lyrics.offsetMs
        var anchorIdx = -1
        for (i in lines.indices) {
            val ts = lines[i].timestampMs ?: continue
            val audioPos = effectiveTimestampMs(ts, offset)
            if (audioPos <= currentPositionMs) {
                anchorIdx = i
            } else {
                break
            }
        }
        val firstVocal = lines.indexOfFirst {
            it.timestampMs != null && it.text.isNotBlank()
        }.coerceAtLeast(0)
        val start = if (anchorIdx >= 0 && lines[anchorIdx].text.isNotBlank()) {
            anchorIdx
        } else {
            val nextVocal = (anchorIdx.coerceAtLeast(0) until lines.size).firstOrNull { idx ->
                val l = lines[idx]
                l.timestampMs != null && l.text.isNotBlank()
            }
            nextVocal ?: firstVocal
        }
        // Auto-expand up to 3 lines while keeping <= 22s for an inviting default preview
        var end = start
        val startAudioMs = lines[start].timestampMs?.let { effectiveTimestampMs(it, offset) } ?: 0L
        for (candidate in (start + 1) until minOf(lines.size, start + 3)) {
            val line = lines[candidate]
            if (line.timestampMs == null || line.text.isBlank()) break
            val nextBoundary = findNextLineEndMs(lyrics, candidate, Long.MAX_VALUE)
            if ((nextBoundary - startAudioMs) <= 22_000L) {
                end = candidate
            } else {
                break
            }
        }
        return start..end
    }

    fun updateSyncedSelection(
        currentRange: IntRange,
        tappedIndex: Int,
        lyrics: LyricsData,
        trackDurationMs: Long
    ): IntRange {
        val lines = lyrics.lines
        if (tappedIndex !in lines.indices) return currentRange
        if (lines[tappedIndex].timestampMs == null) return currentRange

        val proposed = when {
            currentRange.isEmpty() -> tappedIndex..tappedIndex
            tappedIndex == currentRange.first && currentRange.first == currentRange.last -> tappedIndex..tappedIndex
            tappedIndex == currentRange.first -> (tappedIndex + 1)..currentRange.last
            tappedIndex == currentRange.last -> currentRange.first..(tappedIndex - 1)
            tappedIndex in currentRange -> tappedIndex..tappedIndex
            tappedIndex < currentRange.first -> tappedIndex..currentRange.last
            else -> currentRange.first..tappedIndex
        }

        val count = (proposed.last - proposed.first + 1)
        if (count >= 1) {
            val hasOnlySynced = (proposed.first..proposed.last).all { lines[it].timestampMs != null }
            if (hasOnlySynced) {
                val window = computeSyncedClipWindow(
                    lyrics = lyrics,
                    translatedLyrics = null,
                    selectedRange = proposed,
                    trackDurationMs = trackDurationMs,
                    includeTranslation = false
                )
                if ((window.endMs - window.startMs) <= MAX_CLIP_DURATION_MS) {
                    return proposed
                }
            }
        }
        return tappedIndex..tappedIndex
    }

    data class SyncedClipWindow(
        val startMs: Long,
        val endMs: Long,
        val verses: List<ShareLyricVerse>,
        val rawSpanMs: Long,
        val wasClampedToMaxDuration: Boolean
    )

    fun computeSyncedClipWindow(
        lyrics: LyricsData,
        translatedLyrics: LyricsData?,
        selectedRange: IntRange,
        trackDurationMs: Long,
        includeTranslation: Boolean,
        contentMode: ShareLyricsContentMode = if (includeTranslation) {
            ShareLyricsContentMode.BILINGUAL
        } else {
            ShareLyricsContentMode.ORIGINAL
        }
    ): SyncedClipWindow {
        val lines = lyrics.lines
        if (lines.isEmpty()) {
            return SyncedClipWindow(0L, 5_000L, emptyList(), 5_000L, false)
        }
        val safeFirst = selectedRange.first.coerceIn(0, lines.lastIndex)
        val safeLast = selectedRange.last.coerceIn(safeFirst, lines.lastIndex)
        val offset = lyrics.offsetMs
        val effectiveDurationMs = trackDurationMs.takeIf { it > 0L } ?: Long.MAX_VALUE

        val firstStartMs = lines[safeFirst].timestampMs
            ?.let { effectiveTimestampMs(it, offset) }
            ?: 0L

        val nextStartMs = findNextLineEndMs(
            lyrics = lyrics,
            lastSelectedIndex = safeLast,
            trackDurationMs = effectiveDurationMs
        )

        val unClampedEnd = nextStartMs.coerceAtLeast(firstStartMs + 1_500L)
            .let { if (trackDurationMs > 0L) it.coerceAtMost(trackDurationMs) else it }
            .coerceAtLeast(firstStartMs + 1_000L)
        val rawSpan = (unClampedEnd - firstStartMs).coerceAtLeast(1_000L)
        val finalEnd = minOf(unClampedEnd, firstStartMs + MAX_CLIP_DURATION_MS)
        val clamped = unClampedEnd > finalEnd

        val transLines = translatedLyrics?.lines
        val needTranslation = contentMode != ShareLyricsContentMode.ORIGINAL
        val verses = (safeFirst..safeLast).map { lineIdx ->
            val line = lines[lineIdx]
            val lineStart = line.timestampMs
                ?.let { effectiveTimestampMs(it, offset) }
                ?: firstStartMs
            val nextLineTs = (lineIdx + 1..safeLast)
                .asSequence()
                .mapNotNull { lines[it].timestampMs?.let { ts -> effectiveTimestampMs(ts, offset) } }
                .firstOrNull()
                ?: finalEnd
            val secondary = if (needTranslation) {
                (transLines?.getOrNull(lineIdx)?.text ?: line.secondaryText)
                    ?.trim()
                    ?.takeIf { candidate ->
                        candidate.isNotEmpty() && (
                            contentMode == ShareLyricsContentMode.TRANSLATION_ONLY ||
                                !candidate.equals(line.text.trim(), ignoreCase = true)
                            )
                    }
            } else null
            ShareLyricVerse(
                startMs = lineStart.coerceIn(firstStartMs, finalEnd),
                endMs = nextLineTs.coerceIn(lineStart.coerceIn(firstStartMs, finalEnd), finalEnd),
                text = line.text.trim(),
                secondaryText = secondary
            )
        }.filter { it.text.isNotEmpty() }

        return SyncedClipWindow(
            startMs = firstStartMs,
            endMs = finalEnd.coerceAtLeast(firstStartMs + 1_000L),
            verses = verses,
            rawSpanMs = rawSpan,
            wasClampedToMaxDuration = clamped
        )
    }

    fun clampManualVideoTrim(
        startMs: Long,
        endMs: Long,
        trackDurationMs: Long
    ): Pair<Long, Long> {
        val minDur = 1_000L
        val safeTrack = trackDurationMs.takeIf { it > 0L }?.coerceAtLeast(minDur)
        val maxEndBound = safeTrack ?: Long.MAX_VALUE
        var safeStart = startMs.coerceIn(0L, (maxEndBound - minDur).coerceAtLeast(0L))
        var safeEnd = endMs.coerceIn(safeStart + minDur, maxEndBound)
        if (safeEnd - safeStart > MAX_CLIP_DURATION_MS) {
            safeEnd = (safeStart + MAX_CLIP_DURATION_MS).coerceAtMost(maxEndBound)
        }
        if (safeEnd - safeStart < minDur) {
            safeStart = (safeEnd - minDur).coerceAtLeast(0L)
        }
        return safeStart to safeEnd
    }

    private fun findNextLineEndMs(
        lyrics: LyricsData,
        lastSelectedIndex: Int,
        trackDurationMs: Long
    ): Long {
        val lines = lyrics.lines
        val offset = lyrics.offsetMs
        val lastLineStart = lines[lastSelectedIndex].timestampMs
            ?.let { effectiveTimestampMs(it, offset) }
            ?: 0L
        for (i in (lastSelectedIndex + 1) until lines.size) {
            val ts = lines[i].timestampMs ?: continue
            val candidateEnd = effectiveTimestampMs(ts, offset)
            if (candidateEnd > lastLineStart) {
                return if (trackDurationMs < Long.MAX_VALUE) {
                    minOf(trackDurationMs, candidateEnd)
                } else {
                    candidateEnd
                }
            }
        }
        return if (trackDurationMs < Long.MAX_VALUE) {
            minOf(trackDurationMs, lastLineStart + EOF_FALLBACK_LINE_MS)
        } else {
            lastLineStart + EOF_FALLBACK_LINE_MS
        }
    }

    data class UnsyncedClipWindow(
        val startMs: Long,
        val endMs: Long,
        val durationMs: Long
    )

    fun computeUnsyncedWindow(
        requestedStartMs: Long,
        requestedDurationMs: Long,
        trackDurationMs: Long
    ): UnsyncedClipWindow {
        val safeTrackDur = trackDurationMs.coerceAtLeast(1_000L)
        val minDur = minOf(MIN_UNSYNCED_DURATION_MS, safeTrackDur)
        val maxDur = minOf(MAX_CLIP_DURATION_MS, safeTrackDur)
        val clampedDur = requestedDurationMs.coerceIn(minDur, maxDur)
        val maxStart = (safeTrackDur - clampedDur).coerceAtLeast(0L)
        val clampedStart = requestedStartMs.coerceIn(0L, maxStart)
        val end = (clampedStart + clampedDur).coerceAtMost(safeTrackDur)
        return UnsyncedClipWindow(
            startMs = clampedStart,
            endMs = end,
            durationMs = (end - clampedStart).coerceAtLeast(1_000L)
        )
    }
}

/**
 * Pure Kotlin PCM normalization, Hi-Res resampling (e.g. 24-bit/32-bit/float & 88.2/96 kHz FLAC ->
 * 16-bit & 44.1/48 kHz AAC-compatible PCM), and 300ms fade-in / 500ms fade-out ramps.
 */
object LyricsShareAudioProcessor {
    const val PCM_ENCODING_16BIT = 2
    const val PCM_ENCODING_8BIT = 3
    const val PCM_ENCODING_FLOAT = 4
    const val PCM_ENCODING_24BIT_PACKED = 21
    const val PCM_ENCODING_32BIT = 22

    private val AAC_SUPPORTED_RATES = intArrayOf(
        8000, 11025, 12000, 16000, 22050, 24000, 32000, 44100, 48000
    )

    fun selectTargetAacSampleRate(inputSampleRateHz: Int): Int {
        if (inputSampleRateHz <= 0) return 44_100
        if (inputSampleRateHz in AAC_SUPPORTED_RATES) return inputSampleRateHz
        return if (inputSampleRateHz % 48_000 == 0 || inputSampleRateHz == 96_000 || inputSampleRateHz == 192_000) {
            48_000
        } else {
            44_100
        }
    }

    fun decodePcmBytesToShorts(bytes: ByteArray, pcmEncoding: Int): ShortArray {
        return when (pcmEncoding) {
            PCM_ENCODING_8BIT -> {
                ShortArray(bytes.size) { i ->
                    (((bytes[i].toInt() and 0xFF) - 128) shl 8).toShort()
                }
            }
            PCM_ENCODING_24BIT_PACKED -> {
                val sampleCount = bytes.size / 3
                ShortArray(sampleCount) { i ->
                    val base = i * 3
                    val b0 = bytes[base].toInt() and 0xFF
                    val b1 = bytes[base + 1].toInt() and 0xFF
                    val b2 = bytes[base + 2].toInt() // signed MSB
                    val sample24 = (b2 shl 16) or (b1 shl 8) or b0
                    (sample24 shr 8).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            PCM_ENCODING_32BIT -> {
                val sampleCount = bytes.size / 4
                val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(sampleCount) {
                    val v32 = bb.getInt()
                    (v32 shr 16).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            PCM_ENCODING_FLOAT -> {
                val sampleCount = bytes.size / 4
                val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(sampleCount) {
                    val f = bb.getFloat().let { if (it.isFinite()) it.coerceIn(-1f, 1f) else 0f }
                    (f * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            else -> {
                // Default PCM 16-bit little-endian
                val sampleCount = bytes.size / 2
                val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(sampleCount) { bb.getShort() }
            }
        }
    }

    fun normalizeChannels(samples: ShortArray, srcChannels: Int): Pair<ShortArray, Int> {
        if (srcChannels <= 1) return samples to 1
        if (srcChannels == 2) return samples to 2
        // Multi-channel (>2ch surround FLAC/WAV) -> downmix cleanly to stereo
        val frameCount = samples.size / srcChannels
        val out = ShortArray(frameCount * 2)
        for (f in 0 until frameCount) {
            val base = f * srcChannels
            var leftSum = samples[base].toInt()
            var rightSum = samples[base + 1].toInt()
            if (srcChannels >= 3) {
                val center = samples[base + 2].toInt() / 2
                leftSum += center
                rightSum += center
            }
            for (ch in 3 until srcChannels) {
                val extra = samples[base + ch].toInt() / 2
                if (ch % 2 == 1) leftSum += extra else rightSum += extra
            }
            val divisor = if (srcChannels >= 3) 2 else 1
            out[f * 2] = (leftSum / divisor).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            out[f * 2 + 1] = (rightSum / divisor).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out to 2
    }

    fun linearResample(
        samples: ShortArray,
        channels: Int,
        srcSampleRate: Int,
        dstSampleRate: Int
    ): ShortArray {
        if (srcSampleRate <= 0 || dstSampleRate <= 0 || srcSampleRate == dstSampleRate || samples.isEmpty()) {
            return samples
        }
        val safeChannels = channels.coerceAtLeast(1)
        val srcFrames = samples.size / safeChannels
        if (srcFrames <= 1) return samples
        val dstFrames = ((srcFrames.toLong() * dstSampleRate.toLong()) / srcSampleRate.toLong())
            .toInt()
            .coerceAtLeast(1)
        val out = ShortArray(dstFrames * safeChannels)
        val ratio = srcSampleRate.toDouble() / dstSampleRate.toDouble()

        for (df in 0 until dstFrames) {
            val srcPos = df * ratio
            val idx0 = srcPos.toInt().coerceIn(0, srcFrames - 1)
            val idx1 = (idx0 + 1).coerceAtMost(srcFrames - 1)
            val frac = (srcPos - idx0).toFloat()
            val outBase = df * safeChannels
            val inBase0 = idx0 * safeChannels
            val inBase1 = idx1 * safeChannels
            for (ch in 0 until safeChannels) {
                val s0 = samples[inBase0 + ch].toFloat()
                val s1 = samples[inBase1 + ch].toFloat()
                val interp = s0 + (s1 - s0) * frac
                out[outBase + ch] = interp.roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return out
    }

    fun applyFadeInOut(
        samples: ShortArray,
        sampleRate: Int,
        channels: Int,
        fadeInMs: Int = 300,
        fadeOutMs: Int = 500
    ) {
        val safeChannels = channels.coerceAtLeast(1)
        val totalFrames = samples.size / safeChannels
        if (totalFrames <= 0 || sampleRate <= 0) return

        val fadeInFrames = ((sampleRate.toLong() * fadeInMs.toLong()) / 1000L)
            .toInt()
            .coerceIn(0, totalFrames / 2)
        val fadeOutFrames = ((sampleRate.toLong() * fadeOutMs.toLong()) / 1000L)
            .toInt()
            .coerceIn(0, totalFrames - fadeInFrames)

        for (f in 0 until fadeInFrames) {
            val gain = if (fadeInFrames <= 1) 1f else f.toFloat() / fadeInFrames.toFloat()
            val base = f * safeChannels
            for (ch in 0 until safeChannels) {
                samples[base + ch] = (samples[base + ch] * gain).roundToInt().toShort()
            }
        }

        val fadeOutStart = totalFrames - fadeOutFrames
        for (f in fadeOutStart until totalFrames) {
            val remaining = (totalFrames - 1 - f).coerceAtLeast(0)
            val gain = if (fadeOutFrames <= 1) 0f else remaining.toFloat() / fadeOutFrames.toFloat()
            val base = f * safeChannels
            for (ch in 0 until safeChannels) {
                samples[base + ch] = (samples[base + ch] * gain).roundToInt().toShort()
            }
        }
    }
}

/**
 * Shared 9:16 card renderer used for both static PNG card generation,
 * H.264 video frame synthesis, and fast API-24+ compatible blurred artwork backgrounds.
 */
object LyricsShareCardRenderer {
    const val VIDEO_WIDTH = 720
    const val VIDEO_HEIGHT = 1280
    const val PNG_WIDTH = 1080
    const val PNG_HEIGHT = 1920

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun loadArtworkBitmap(
        context: Context,
        track: AudioTrack,
        maxSizePx: Int = 640
    ): Bitmap? {
        if (track.contentUri.isNotBlank() && !track.contentUri.startsWith("http", ignoreCase = true)) {
            val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull()
            if (uri != null) {
                val retriever = MediaMetadataRetriever()
                val embeddedBytes = try {
                    retriever.setDataSource(context, uri)
                    retriever.embeddedPicture
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
                if (embeddedBytes != null) {
                    decodeSampledArgb(embeddedBytes, maxSizePx)?.let { return it }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching {
                        context.contentResolver.loadThumbnail(uri, Size(maxSizePx, maxSizePx), null)
                    }.getOrNull()?.let { return it }
                }
            }
        }

        val artStr = track.albumArtUri?.takeIf { it.isNotBlank() } ?: return null
        if (artStr.startsWith("http://", ignoreCase = true) || artStr.startsWith("https://", ignoreCase = true)) {
            val remoteBytes = runCatching {
                val req = Request.Builder().url(artStr).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.bytes() else null
                }
            }.getOrNull()
            if (remoteBytes != null) {
                decodeSampledArgb(remoteBytes, maxSizePx)?.let { return it }
            }
        } else {
            val artUri = runCatching { Uri.parse(artStr) }.getOrNull()
            if (artUri != null) {
                val bytes = runCatching {
                    context.contentResolver.openInputStream(artUri)?.use { it.readBytes() }
                }.getOrNull()
                if (bytes != null) {
                    decodeSampledArgb(bytes, maxSizePx)?.let { return it }
                }
            }
        }
        return null
    }

    fun loadCustomPhotoBitmap(
        context: Context,
        uriString: String?,
        maxSizePx: Int = 1080
    ): Bitmap? {
        val raw = uriString?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return null
        val bytes = runCatching {
            if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
                java.io.File(uri.path!!).takeIf { it.exists() }?.readBytes()
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull() ?: return null
        return decodeSampledArgb(bytes, maxSizePx)
    }

    fun resolveTypeface(
        context: Context?,
        fontChoice: ShareLyricsFont,
        bold: Boolean = false,
        italic: Boolean = false
    ): Typeface {
        val styleFlag = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val base = when (fontChoice) {
            ShareLyricsFont.SANS -> Typeface.DEFAULT
            ShareLyricsFont.SERIF -> Typeface.SERIF
            ShareLyricsFont.PLUS_JAKARTA -> loadFontRes(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT
            ShareLyricsFont.OUTFIT -> loadFontRes(context, R.font.outfit) ?: Typeface.DEFAULT
            ShareLyricsFont.JETBRAINS_MONO -> loadFontRes(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
            ShareLyricsFont.CURSIVE -> runCatching {
                Typeface.create("cursive", Typeface.NORMAL)
            }.getOrNull() ?: Typeface.SERIF
        }
        return runCatching { Typeface.create(base, styleFlag) }.getOrElse { base }
    }

    private fun loadFontRes(context: Context?, fontResId: Int): Typeface? {
        if (context == null) return null
        return runCatching { ResourcesCompat.getFont(context, fontResId) }.getOrNull()
    }

    private fun decodeSampledArgb(bytes: ByteArray, maxSizePx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxSizePx * 2 ||
                (bounds.outHeight / sampleSize) > maxSizePx * 2
            ) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Generates a soft blurred background bitmap compatible from Android 7 (API 24) to Android 16.
     */
    fun createBlurredBackgroundBitmap(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int
    ): Bitmap {
        val smallW = 54
        val smallH = ((targetHeight.toFloat() / targetWidth.toFloat()) * smallW)
            .roundToInt()
            .coerceIn(48, 128)
        val tiny = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val blurredSmall = fastBoxBlur(tiny, radius = 6, passes = 2)
        if (blurredSmall !== tiny && !tiny.isRecycled) {
            tiny.recycle()
        }
        val full = Bitmap.createScaledBitmap(blurredSmall, targetWidth, targetHeight, true)
        if (full !== blurredSmall && !blurredSmall.isRecycled) {
            blurredSmall.recycle()
        }
        return full
    }

    private fun fastBoxBlur(source: Bitmap, radius: Int, passes: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= 1 || h <= 1 || radius <= 0) return source
        var current = IntArray(w * h)
        var next = IntArray(w * h)
        source.getPixels(current, 0, w, 0, 0, w, h)
        val div = radius * 2 + 1

        repeat(passes) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOffset = y * w
                for (x in 0 until w) {
                    var r = 0
                    var g = 0
                    var b = 0
                    for (k in -radius..radius) {
                        val sx = (x + k).coerceIn(0, w - 1)
                        val c = current[rowOffset + sx]
                        r += (c shr 16) and 0xFF
                        g += (c shr 8) and 0xFF
                        b += c and 0xFF
                    }
                    next[rowOffset + x] = (0xFF shl 24) or ((r / div) shl 16) or ((g / div) shl 8) or (b / div)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                for (y in 0 until h) {
                    var r = 0
                    var g = 0
                    var b = 0
                    for (k in -radius..radius) {
                        val sy = (y + k).coerceIn(0, h - 1)
                        val c = next[sy * w + x]
                        r += (c shr 16) and 0xFF
                        g += (c shr 8) and 0xFF
                        b += c and 0xFF
                    }
                    current[y * w + x] = (0xFF shl 24) or ((r / div) shl 16) or ((g / div) shl 8) or (b / div)
                }
            }
        }
        return Bitmap.createBitmap(current, w, h, Bitmap.Config.ARGB_8888)
    }

    fun drawShareCardFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        spec: LyricsShareClipSpec,
        artworkBitmap: Bitmap?,
        blurredBgBitmap: Bitmap?,
        frameElapsedMs: Long,
        isStaticImage: Boolean = false,
        customPhotoBitmap: Bitmap? = null,
        context: Context? = null
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val scale = w / 720f

        val copperAmberInt = 0xFFD98A3A.toInt()
        val accentInt = when (spec.style) {
            ShareCardStyle.COPPER_AMBER_DARK -> copperAmberInt
            ShareCardStyle.DYNAMIC_ARTWORK, ShareCardStyle.BLURRED_ARTWORK -> spec.dynamicAccentColorInt
        }
        val brightness = spec.backgroundBrightness.coerceIn(0.25f, 1.0f)

        // 1. Background fill (Custom Gallery Photo takes precedence when chosen)
        if (customPhotoBitmap != null && !customPhotoBitmap.isRecycled) {
            drawCenterCroppedBitmap(canvas, customPhotoBitmap, RectF(0f, 0f, w, h))
            val scrimAlpha = (((1f - brightness) * 0.72f + 0.16f).coerceIn(0.16f, 0.86f) * 255f).roundToInt()
            val scrimPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(
                        ColorUtils.setAlphaComponent(0x000000, (scrimAlpha * 0.92f).roundToInt().coerceIn(0, 255)),
                        ColorUtils.setAlphaComponent(0x000000, scrimAlpha),
                        ColorUtils.setAlphaComponent(0x000000, (scrimAlpha * 1.15f).roundToInt().coerceIn(0, 240))
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, scrimPaint)
        } else {
            when (spec.style) {
                ShareCardStyle.DYNAMIC_ARTWORK -> {
                    val topBg = ColorUtils.blendARGB(0xFF0B0D12.toInt(), accentInt, 0.48f)
                    val midBg = ColorUtils.blendARGB(0xFF0B0D12.toInt(), accentInt, 0.24f)
                    val botBg = 0xFF080A0E.toInt()
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, h,
                            intArrayOf(topBg, midBg, botBg),
                            floatArrayOf(0f, 0.52f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, bgPaint)
                }
                ShareCardStyle.COPPER_AMBER_DARK -> {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, h,
                            intArrayOf(0xFF171310.toInt(), 0xFF0E0F14.toInt(), 0xFF08090C.toInt()),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, bgPaint)
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            w * 0.5f, h * 0.25f, w * 0.72f,
                            intArrayOf(ColorUtils.setAlphaComponent(copperAmberInt, 62), 0x00000000),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, glowPaint)
                }
                ShareCardStyle.BLURRED_ARTWORK -> {
                    if (blurredBgBitmap != null && !blurredBgBitmap.isRecycled) {
                        val srcRect = Rect(0, 0, blurredBgBitmap.width, blurredBgBitmap.height)
                        val dstRect = RectF(0f, 0f, w, h)
                        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                        canvas.drawBitmap(blurredBgBitmap, srcRect, dstRect, bmpPaint)
                        val scrimPaint = Paint().apply {
                            shader = LinearGradient(
                                0f, 0f, 0f, h,
                                intArrayOf(0x88080A0F.toInt(), 0xA4080A0F.toInt(), 0xCC06070B.toInt()),
                                floatArrayOf(0f, 0.55f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(0f, 0f, w, h, scrimPaint)
                    } else {
                        val fallbackBg = ColorUtils.blendARGB(0xFF0B0D12.toInt(), accentInt, 0.30f)
                        canvas.drawColor(fallbackBg)
                    }
                }
            }
            if (spec.lyricsOnlyMode && brightness < 0.98f) {
                val dimAlpha = ((1f - brightness) * 0.60f * 255f).roundToInt().coerceIn(0, 180)
                if (dimAlpha > 0) {
                    canvas.drawColor(ColorUtils.setAlphaComponent(0x000000, dimAlpha))
                }
            }
        }

        // 2. "Solo letra" pure canvas mode (hides card frame, artwork, title/artist, badge, progress bar & watermark)
        if (spec.lyricsOnlyMode) {
            val contentLeft = 64f * scale
            val contentWidth = (w - 128f * scale).toInt().coerceAtLeast(120)
            val bodyTop = 128f * scale
            val bodyHeight = (h - 256f * scale).coerceAtLeast(240f * scale)
            if (spec.isSyncedLyrics && spec.verses.isNotEmpty()) {
                drawSyncedVersesBody(
                    canvas = canvas,
                    contentLeft = contentLeft,
                    contentWidth = contentWidth,
                    bodyTop = bodyTop,
                    bodyHeight = bodyHeight,
                    spec = spec,
                    accentInt = accentInt,
                    absoluteTimeMs = spec.startMs + frameElapsedMs,
                    isStaticImage = isStaticImage,
                    scale = scale,
                    context = context,
                    hasTextShadow = true
                )
            } else {
                drawLyricsOnlyPlainExcerptBody(
                    canvas = canvas,
                    contentLeft = contentLeft,
                    contentWidth = contentWidth,
                    bodyTop = bodyTop,
                    bodyHeight = bodyHeight,
                    spec = spec,
                    accentInt = accentInt,
                    scale = scale,
                    context = context
                )
            }
            return
        }

        // 3. Main Glass/Elevated Card Container
        val cardMarginX = 48f * scale
        val cardTop = 124f * scale
        val cardBottom = h - 124f * scale
        val cardRect = RectF(cardMarginX, cardTop, w - cardMarginX, cardBottom)
        val cardCorner = 36f * scale

        val cardAlpha = if (customPhotoBitmap != null && !customPhotoBitmap.isRecycled) 196 else 215
        val cardBgColor = when (spec.style) {
            ShareCardStyle.DYNAMIC_ARTWORK -> ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(0xFF10131C.toInt(), accentInt, 0.20f),
                cardAlpha
            )
            ShareCardStyle.COPPER_AMBER_DARK -> ColorUtils.setAlphaComponent(0x14151B, if (customPhotoBitmap != null) 204 else 230)
            ShareCardStyle.BLURRED_ARTWORK -> ColorUtils.setAlphaComponent(0x0F1219, 186)
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardBgColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cardRect, cardCorner, cardCorner, cardFillPaint)

        val borderColor = ColorUtils.setAlphaComponent(accentInt, if (spec.style == ShareCardStyle.COPPER_AMBER_DARK) 115 else 92)
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * scale
        }
        canvas.drawRoundRect(cardRect, cardCorner, cardCorner, cardStrokePaint)

        val innerPad = 34f * scale
        val contentLeft = cardRect.left + innerPad
        val contentRight = cardRect.right - innerPad
        val contentWidth = (contentRight - contentLeft).toInt().coerceAtLeast(100)

        // 4. Header: Artwork + Title + Artist + Format Badge
        val artSize = 112f * scale
        val artTop = cardRect.top + innerPad
        val artRect = RectF(contentLeft, artTop, contentLeft + artSize, artTop + artSize)
        drawRoundedArtwork(canvas, artworkBitmap, artRect, 20f * scale, accentInt, scale)

        val textStart = artRect.right + 22f * scale
        val headerTextWidth = (contentRight - textStart).toInt().coerceAtLeast(80)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 31f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleLayout = buildBoundedStaticLayout(
            text = spec.track.title.ifBlank { "Sin título" },
            paint = titlePaint,
            width = headerTextWidth,
            maxLines = 2
        )

        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xC8FFFFFF.toInt()
            textSize = 23f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val artistLayout = buildBoundedStaticLayout(
            text = spec.track.artist.ifBlank { "Artista desconocido" },
            paint = artistPaint,
            width = headerTextWidth,
            maxLines = 1
        )

        val totalHeaderTextHeight = titleLayout.height + 6f * scale + artistLayout.height + 28f * scale
        var textY = artRect.centerY() - totalHeaderTextHeight / 2f
        if (textY < artRect.top - 4f * scale) textY = artRect.top - 4f * scale

        canvas.save()
        canvas.translate(textStart, textY)
        titleLayout.draw(canvas)
        canvas.restore()

        val artistY = textY + titleLayout.height + 6f * scale
        canvas.save()
        canvas.translate(textStart, artistY)
        artistLayout.draw(canvas)
        canvas.restore()

        // Audio format badge pill
        val isLossless = spec.track.format == AudioFormat.FLAC || spec.track.format == AudioFormat.WAV
        val badgeText = if (isLossless) "${spec.track.format.label} LOSSLESS" else spec.track.format.label
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.35f)
            textSize = 15.5f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeW = badgeTextPaint.measureText(badgeText) + 20f * scale
        val badgeH = 26f * scale
        val badgeTop = artistY + artistLayout.height + 8f * scale
        val badgeRect = RectF(textStart, badgeTop, textStart + badgeW, badgeTop + badgeH)
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(accentInt, 48)
        }
        canvas.drawRoundRect(badgeRect, 13f * scale, 13f * scale, badgeBgPaint)
        canvas.drawText(
            badgeText,
            badgeRect.left + 10f * scale,
            badgeRect.centerY() + badgeTextPaint.textSize * 0.34f,
            badgeTextPaint
        )

        // Subtle divider line below header
        val headerBottom = maxOf(artRect.bottom, badgeRect.bottom) + 26f * scale
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x24FFFFFF.toInt()
            strokeWidth = 1.2f * scale
        }
        canvas.drawLine(contentLeft, headerBottom, contentRight, headerBottom, dividerPaint)

        // Footer zone: progress bar + optional Davoo Player watermark
        val footerAreaHeight = 96f * scale
        val bodyTop = headerBottom + 24f * scale
        val bodyBottom = cardRect.bottom - innerPad - footerAreaHeight
        val bodyHeight = (bodyBottom - bodyTop).coerceAtLeast(120f * scale)

        // 5. Body: Synced Verses OR Unsynced Cover + Spectrum Visualizer
        if (spec.isSyncedLyrics && spec.verses.isNotEmpty()) {
            drawSyncedVersesBody(
                canvas = canvas,
                contentLeft = contentLeft,
                contentWidth = contentWidth,
                bodyTop = bodyTop,
                bodyHeight = bodyHeight,
                spec = spec,
                accentInt = accentInt,
                absoluteTimeMs = spec.startMs + frameElapsedMs,
                isStaticImage = isStaticImage,
                scale = scale,
                context = context,
                hasTextShadow = customPhotoBitmap != null && !customPhotoBitmap.isRecycled
            )
        } else {
            drawUnsyncedVisualizerBody(
                canvas = canvas,
                cardCenterX = cardRect.centerX(),
                contentLeft = contentLeft,
                contentWidth = contentWidth,
                bodyTop = bodyTop,
                bodyHeight = bodyHeight,
                spec = spec,
                artworkBitmap = artworkBitmap,
                accentInt = accentInt,
                frameElapsedMs = frameElapsedMs,
                scale = scale,
                context = context
            )
        }

        // 6. Progress bar & optional Davoo Player watermark
        val progressY = cardRect.bottom - innerPad - 60f * scale
        val progressFraction = if (isStaticImage) {
            0.55f
        } else {
            (frameElapsedMs.toFloat() / spec.clipDurationMs.toFloat()).coerceIn(0f, 1f)
        }

        val trackBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFFFFF.toInt()
            style = Paint.Style.FILL
        }
        val barHeight = 5f * scale
        val barRect = RectF(contentLeft, progressY, contentRight, progressY + barHeight)
        canvas.drawRoundRect(barRect, barHeight / 2f, barHeight / 2f, trackBarPaint)

        val activeBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.25f)
            style = Paint.Style.FILL
        }
        val fillRight = contentLeft + (contentRight - contentLeft) * progressFraction
        if (fillRight > contentLeft) {
            val fillRect = RectF(contentLeft, progressY, fillRight, progressY + barHeight)
            canvas.drawRoundRect(fillRect, barHeight / 2f, barHeight / 2f, activeBarPaint)
        }

        val footerY = cardRect.bottom - innerPad - 12f * scale
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x99FFFFFF.toInt()
            textSize = 18f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val timeLabel = if (isStaticImage) {
            if (spec.isSyncedLyrics) {
                "${formatShareTime(spec.startMs)} · ${formatShareTime(spec.endMs)}"
            } else {
                "${formatShareTime(spec.startMs)} · ${formatShareTime(spec.track.durationMs)}"
            }
        } else {
            "${formatShareTime(frameElapsedMs)} / ${formatShareTime(spec.clipDurationMs)}"
        }
        canvas.drawText(timeLabel, contentLeft, footerY, timePaint)

        if (spec.showWatermark) {
            val brandText = "Davoo Player"
            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCCFFFFFF.toInt()
                textSize = 20f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val brandWidth = brandPaint.measureText(brandText)
            val dotRadius = 6.5f * scale
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.20f)
            }
            canvas.drawCircle(contentRight - brandWidth - 14f * scale, footerY - 6.5f * scale, dotRadius, dotPaint)
            canvas.drawText(brandText, contentRight - brandWidth, footerY, brandPaint)
        }
    }

    private fun drawLyricsOnlyPlainExcerptBody(
        canvas: Canvas,
        contentLeft: Float,
        contentWidth: Int,
        bodyTop: Float,
        bodyHeight: Float,
        spec: LyricsShareClipSpec,
        accentInt: Int,
        scale: Float,
        context: Context?
    ) {
        val excerpt = spec.plainExcerpt?.trim()?.takeIf { it.isNotEmpty() }
            ?: "${spec.track.title}\n${spec.track.artist}"
        val textAlignment = if (spec.alignment == ShareLyricsAlignment.CENTER) {
            Layout.Alignment.ALIGN_CENTER
        } else {
            Layout.Alignment.ALIGN_NORMAL
        }
        var textSize = (36f * spec.textSize.multiplier).coerceAtMost(58f) * scale
        var built: StaticLayout
        var attempt = 0
        while (true) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                this.textSize = textSize
                typeface = resolveTypeface(context, spec.fontChoice, bold = true)
                setShadowLayer(10f * scale, 0f, 3f * scale, ColorUtils.setAlphaComponent(accentInt, 0).let { 0x99000000.toInt() })
            }
            built = buildBoundedStaticLayout(excerpt, paint, contentWidth, maxLines = 10, alignment = textAlignment)
            if (built.height <= bodyHeight || attempt >= 10) break
            textSize *= 0.88f
            attempt++
        }
        val startY = bodyTop + ((bodyHeight - built.height) / 2f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(contentLeft, startY)
        built.draw(canvas)
        canvas.restore()
    }

    private fun drawSyncedVersesBody(
        canvas: Canvas,
        contentLeft: Float,
        contentWidth: Int,
        bodyTop: Float,
        bodyHeight: Float,
        spec: LyricsShareClipSpec,
        accentInt: Int,
        absoluteTimeMs: Long,
        isStaticImage: Boolean,
        scale: Float,
        context: Context?,
        hasTextShadow: Boolean
    ) {
        val verses = spec.verses
        if (verses.isEmpty()) return
        val count = verses.size
        val mode = spec.contentMode
        val showTranslationLine = mode == ShareLyricsContentMode.BILINGUAL &&
            verses.any { !it.secondaryText.isNullOrBlank() }
        val textAlignment = if (spec.alignment == ShareLyricsAlignment.CENTER) {
            Layout.Alignment.ALIGN_CENTER
        } else {
            Layout.Alignment.ALIGN_NORMAL
        }
        fun resolvedPrimaryText(v: ShareLyricVerse): String {
            return if (mode == ShareLyricsContentMode.TRANSLATION_ONLY) {
                v.secondaryText?.takeIf { it.isNotBlank() } ?: v.text
            } else {
                v.text
            }
        }

        if (isStaticImage) {
            val baseSize = when {
                count <= 2 && !showTranslationLine -> 42f
                count <= 3 && !showTranslationLine -> 37f
                count <= 5 && !showTranslationLine -> 31f
                count <= 8 && !showTranslationLine -> 25.5f
                showTranslationLine && count <= 3 -> 30f
                showTranslationLine && count <= 6 -> 24.5f
                else -> 21f
            }
            var primarySizeSp = baseSize * spec.textSize.multiplier * scale
            var verseGap = (when {
                count <= 3 -> 22f
                count <= 6 -> 15f
                else -> 10f
            }) * scale
            var primaryLayouts: List<StaticLayout>
            var secondaryLayouts: List<StaticLayout?>
            var totalHeight: Float
            var attempt = 0
            while (true) {
                val secSizeSp = (primarySizeSp * 0.72f).coerceAtLeast(13f * scale)
                val pList = ArrayList<StaticLayout>(verses.size)
                val sList = ArrayList<StaticLayout?>(verses.size)
                var hAccum = 0f

                for (idx in verses.indices) {
                    val verse = verses[idx]
                    val pPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFFFFFFFF.toInt()
                        textSize = primarySizeSp
                        typeface = resolveTypeface(context, spec.fontChoice, bold = true)
                        if (hasTextShadow) {
                            setShadowLayer(8f * scale, 0f, 2f * scale, 0x88000000.toInt())
                        }
                    }
                    val pLayout = buildBoundedStaticLayout(
                        resolvedPrimaryText(verse),
                        pPaint,
                        contentWidth,
                        maxLines = if (count <= 6) 4 else 3,
                        alignment = textAlignment
                    )
                    pList += pLayout
                    hAccum += pLayout.height

                    val sec = if (showTranslationLine) verse.secondaryText?.takeIf { it.isNotBlank() } else null
                    if (sec != null) {
                        val sPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.55f)
                            textSize = secSizeSp
                            typeface = resolveTypeface(context, spec.fontChoice, italic = true)
                            if (hasTextShadow) {
                                setShadowLayer(6f * scale, 0f, 2f * scale, 0x88000000.toInt())
                            }
                        }
                        val sLayout = buildBoundedStaticLayout(sec, sPaint, contentWidth, maxLines = 2, alignment = textAlignment)
                        sList += sLayout
                        hAccum += 4f * scale + sLayout.height
                    } else {
                        sList += null
                    }
                    if (idx < verses.lastIndex) hAccum += verseGap
                }

                primaryLayouts = pList
                secondaryLayouts = sList
                totalHeight = hAccum
                if (totalHeight <= bodyHeight || attempt >= 14) break
                primarySizeSp *= 0.89f
                verseGap *= 0.88f
                attempt++
            }

            canvas.save()
            canvas.clipRect(contentLeft - 18f * scale, bodyTop, contentLeft + contentWidth + 18f * scale, bodyTop + bodyHeight)
            var cursorY = bodyTop + ((bodyHeight - totalHeight) / 2f).coerceAtLeast(0f)
            for (idx in verses.indices) {
                val pLayout = primaryLayouts[idx]
                val sLayout = secondaryLayouts[idx]
                canvas.save()
                canvas.translate(contentLeft, cursorY)
                pLayout.draw(canvas)
                canvas.restore()
                cursorY += pLayout.height
                if (sLayout != null) {
                    cursorY += 4f * scale
                    canvas.save()
                    canvas.translate(contentLeft, cursorY)
                    sLayout.draw(canvas)
                    canvas.restore()
                    cursorY += sLayout.height
                }
                cursorY += verseGap
            }
            canvas.restore()
            return
        }

        // Animated Spotify-style continuous vertical scroll for MP4 clips (supports any verse count up to 1:30)
        val activeIdx = run {
            var idx = verses.indexOfFirst { absoluteTimeMs >= it.startMs && absoluteTimeMs < it.endMs }
            if (idx < 0) {
                idx = verses.indexOfLast { absoluteTimeMs >= it.startMs }.coerceAtLeast(0)
            }
            idx.coerceIn(0, verses.lastIndex)
        }
        val activeVerse = verses[activeIdx]
        val transitionDurationMs = 380L
        val sinceActiveStartMs = (absoluteTimeMs - activeVerse.startMs).coerceAtLeast(0L)
        val transitionProgress = if (activeIdx > 0 && sinceActiveStartMs < transitionDurationMs) {
            val t = (sinceActiveStartMs.toFloat() / transitionDurationMs.toFloat()).coerceIn(0f, 1f)
            if (t < 0.5f) 4f * t * t * t else 1f - ((-2f * t + 2f) * (-2f * t + 2f) * (-2f * t + 2f)) / 2f
        } else {
            1f
        }

        val primarySizeSp = (if (showTranslationLine) 31f else 36f) * spec.textSize.multiplier * scale
        val secSizeSp = (primarySizeSp * 0.72f).coerceAtLeast(15f * scale)
        val verseGap = (if (showTranslationLine) 28f else 24f) * scale
        val maxActiveWidth = (contentWidth / 1.055f).toInt().coerceAtLeast(120)

        val pLayouts = ArrayList<StaticLayout>(count)
        val sLayouts = ArrayList<StaticLayout?>(count)
        val blockTops = FloatArray(count)
        val blockHeights = FloatArray(count)
        val blockCenters = FloatArray(count)
        var virtualY = 0f

        for (idx in verses.indices) {
            val verse = verses[idx]
            val isCurrent = idx == activeIdx
            val isPreviousTransitioningOut = activeIdx > 0 && idx == activeIdx - 1 && transitionProgress < 1f
            val activeWeight = when {
                isCurrent -> transitionProgress
                isPreviousTransitioningOut -> 1f - transitionProgress
                else -> 0f
            }

            val baseAlpha = (102 + (153f * activeWeight)).roundToInt().coerceIn(95, 255)
            val pColor = ColorUtils.setAlphaComponent(0xFFFFFF, baseAlpha)
            val pPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pColor
                textSize = primarySizeSp
                typeface = resolveTypeface(context, spec.fontChoice, bold = isCurrent)
                if (hasTextShadow) {
                    setShadowLayer(8f * scale, 0f, 2f * scale, 0x88000000.toInt())
                }
            }
            val pLayout = buildBoundedStaticLayout(
                resolvedPrimaryText(verse),
                pPaint,
                maxActiveWidth,
                maxLines = 4,
                alignment = textAlignment
            )
            pLayouts += pLayout

            val sec = if (showTranslationLine) verse.secondaryText?.takeIf { it.isNotBlank() } else null
            val sLayout = if (sec != null) {
                val secBase = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.55f)
                val secAlpha = (108 + (132f * activeWeight)).roundToInt().coerceIn(100, 240)
                val sPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(secBase, secAlpha)
                    textSize = secSizeSp
                    typeface = resolveTypeface(context, spec.fontChoice, italic = true)
                    if (hasTextShadow) {
                        setShadowLayer(6f * scale, 0f, 2f * scale, 0x88000000.toInt())
                    }
                }
                buildBoundedStaticLayout(sec, sPaint, maxActiveWidth, maxLines = 3, alignment = textAlignment)
            } else null
            sLayouts += sLayout

            val blockH = pLayout.height + (sLayout?.let { 6f * scale + it.height } ?: 0f)
            blockTops[idx] = virtualY
            blockHeights[idx] = blockH
            blockCenters[idx] = virtualY + blockH / 2f
            virtualY += blockH + verseGap
        }

        val targetTapeCenterY = if (activeIdx > 0 && transitionProgress < 1f) {
            blockCenters[activeIdx - 1] + (blockCenters[activeIdx] - blockCenters[activeIdx - 1]) * transitionProgress
        } else {
            blockCenters[activeIdx]
        }

        val bodyCenterY = bodyTop + bodyHeight * 0.48f
        val scrollOffsetY = bodyCenterY - targetTapeCenterY
        val bodyBottom = bodyTop + bodyHeight
        val edgeFadeZone = (bodyHeight * 0.14f).coerceAtLeast(24f * scale)
        val drawStartX = if (spec.alignment == ShareLyricsAlignment.CENTER) {
            contentLeft + (contentWidth - maxActiveWidth) / 2f
        } else {
            contentLeft
        }
        val pivotX = if (spec.alignment == ShareLyricsAlignment.CENTER) maxActiveWidth / 2f else 0f

        canvas.save()
        canvas.clipRect(
            contentLeft - 22f * scale,
            bodyTop,
            contentLeft + contentWidth + 22f * scale,
            bodyBottom
        )

        for (idx in verses.indices) {
            val blockTopScreen = blockTops[idx] + scrollOffsetY
            val blockH = blockHeights[idx]
            val blockBottomScreen = blockTopScreen + blockH
            if (blockBottomScreen < bodyTop - 24f * scale || blockTopScreen > bodyBottom + 24f * scale) {
                continue
            }

            val isCurrent = idx == activeIdx
            val isPreviousOut = activeIdx > 0 && idx == activeIdx - 1 && transitionProgress < 1f
            val activeWeight = when {
                isCurrent -> transitionProgress
                isPreviousOut -> 1f - transitionProgress
                else -> 0f
            }

            val blockCenterScreen = blockTopScreen + blockH / 2f
            val distToTop = (blockCenterScreen - bodyTop).coerceAtLeast(0f)
            val distToBottom = (bodyBottom - blockCenterScreen).coerceAtLeast(0f)
            val edgeAlphaFactor = (minOf(distToTop, distToBottom) / edgeFadeZone).coerceIn(0.18f, 1f)

            val pLayout = pLayouts[idx]
            val sLayout = sLayouts[idx]
            val scaleFactor = 1.0f + 0.055f * activeWeight

            val pPaint = pLayout.paint
            val basePrimaryAlpha = (102 + (153f * activeWeight)).roundToInt()
            pPaint.alpha = (basePrimaryAlpha * edgeAlphaFactor).roundToInt().coerceIn(25, 255)
            sLayout?.paint?.let { sp ->
                val baseSecAlpha = (108 + (132f * activeWeight)).roundToInt()
                sp.alpha = (baseSecAlpha * edgeAlphaFactor).roundToInt().coerceIn(25, 240)
            }

            if (activeWeight > 0.05f && spec.alignment == ShareLyricsAlignment.LEFT && !spec.lyricsOnlyMode) {
                val barX = contentLeft - 14f * scale
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(
                        ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.25f),
                        (235f * activeWeight * edgeAlphaFactor).roundToInt().coerceIn(0, 255)
                    )
                }
                canvas.drawRoundRect(
                    RectF(
                        barX,
                        blockTopScreen + 4f * scale,
                        barX + 5f * scale,
                        blockBottomScreen - 4f * scale
                    ),
                    3f * scale,
                    3f * scale,
                    barPaint
                )
            }

            canvas.save()
            canvas.translate(drawStartX, blockTopScreen)
            if (scaleFactor > 1.001f) {
                canvas.scale(scaleFactor, scaleFactor, pivotX, blockH / 2f)
            }
            pLayout.draw(canvas)
            if (sLayout != null) {
                canvas.translate(0f, pLayout.height + 6f * scale)
                sLayout.draw(canvas)
            }
            canvas.restore()
        }

        canvas.restore()
    }

    private fun drawUnsyncedVisualizerBody(
        canvas: Canvas,
        cardCenterX: Float,
        contentLeft: Float,
        contentWidth: Int,
        bodyTop: Float,
        bodyHeight: Float,
        spec: LyricsShareClipSpec,
        artworkBitmap: Bitmap?,
        accentInt: Int,
        frameElapsedMs: Long,
        scale: Float,
        context: Context?
    ) {
        val excerpt = spec.plainExcerpt?.trim()?.takeIf { it.isNotEmpty() }
        val heroArtSize = (if (excerpt != null) 196f else 270f) * scale
        val visualizerH = 92f * scale
        val gap = 24f * scale
        val excerptAlign = if (spec.alignment == ShareLyricsAlignment.LEFT) {
            Layout.Alignment.ALIGN_NORMAL
        } else {
            Layout.Alignment.ALIGN_CENTER
        }

        val excerptLayout = excerpt?.let { text ->
            var excerptSize = (24f * spec.textSize.multiplier).coerceAtMost(38f) * scale
            var built: StaticLayout
            var attempt = 0
            while (true) {
                val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xEAFFFFFF.toInt()
                    textSize = excerptSize
                    typeface = resolveTypeface(context, spec.fontChoice, bold = false)
                }
                built = buildBoundedStaticLayout(text, p, contentWidth, maxLines = 5, alignment = excerptAlign)
                val projectedTotal = heroArtSize + gap + visualizerH + gap + built.height
                if (projectedTotal <= bodyHeight || attempt >= 6) break
                excerptSize *= 0.88f
                attempt++
            }
            built
        }

        val totalBlockH = heroArtSize + gap + visualizerH + (excerptLayout?.let { gap + it.height } ?: 0f)
        var cursorY = bodyTop + ((bodyHeight - totalBlockH) / 2f).coerceAtLeast(0f)

        // Centered album artwork spotlight
        val artRect = RectF(
            cardCenterX - heroArtSize / 2f,
            cursorY,
            cardCenterX + heroArtSize / 2f,
            cursorY + heroArtSize
        )
        drawRoundedArtwork(canvas, artworkBitmap, artRect, 26f * scale, accentInt, scale)
        cursorY += heroArtSize + gap

        // Animated spectrum visualizer (22 symmetric bars)
        val barCount = 22
        val totalBarSpan = contentWidth * 0.86f
        val barSpacing = 6f * scale
        val barW = ((totalBarSpan - barSpacing * (barCount - 1)) / barCount).coerceAtLeast(4f * scale)
        val startX = cardCenterX - (barCount * barW + (barCount - 1) * barSpacing) / 2f
        val timeSec = frameElapsedMs / 1000.0
        val centerIdx = (barCount - 1) / 2.0

        val activeBarColor = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.30f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        for (i in 0 until barCount) {
            val distFromCenter = (abs(i - centerIdx) / centerIdx).toFloat()
            val envelope = (1f - distFromCenter * 0.52f).coerceIn(0.35f, 1f)
            val wave1 = sin(timeSec * 5.2 + i * 0.55)
            val wave2 = cos(timeSec * 3.4 - i * 0.82)
            val level = (0.48 + 0.32 * wave1 + 0.20 * wave2).toFloat().coerceIn(0.18f, 1f)
            val barH = (visualizerH * level * envelope).coerceAtLeast(10f * scale)
            val left = startX + i * (barW + barSpacing)
            val top = cursorY + (visualizerH - barH) / 2f
            barPaint.color = ColorUtils.setAlphaComponent(activeBarColor, (175 + (level * 80).toInt()).coerceIn(140, 255))
            canvas.drawRoundRect(
                RectF(left, top, left + barW, top + barH),
                barW / 2f,
                barW / 2f,
                barPaint
            )
        }
        cursorY += visualizerH

        if (excerptLayout != null) {
            cursorY += gap
            canvas.save()
            canvas.translate(contentLeft, cursorY)
            excerptLayout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawCenterCroppedBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        rect: RectF
    ) {
        val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
        val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
        val targetRatio = rect.width() / rect.height().coerceAtLeast(1f)
        val bmpRatio = bmpW / bmpH
        val srcRect = if (bmpRatio > targetRatio) {
            val cropW = bmpH * targetRatio
            val left = ((bmpW - cropW) / 2f).toInt().coerceIn(0, (bitmap.width - 1).coerceAtLeast(0))
            Rect(left, 0, (left + cropW).toInt().coerceAtMost(bitmap.width), bitmap.height)
        } else {
            val cropH = bmpW / targetRatio
            val top = ((bmpH - cropH) / 2f).toInt().coerceIn(0, (bitmap.height - 1).coerceAtLeast(0))
            Rect(0, top, bitmap.width, (top + cropH).toInt().coerceAtMost(bitmap.height))
        }
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, srcRect, rect, bmpPaint)
    }

    private fun drawRoundedArtwork(
        canvas: Canvas,
        artworkBitmap: Bitmap?,
        rect: RectF,
        cornerRadius: Float,
        accentInt: Int,
        scale: Float
    ) {
        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        if (artworkBitmap != null && !artworkBitmap.isRecycled) {
            drawCenterCroppedBitmap(canvas, artworkBitmap, rect)
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(
                        ColorUtils.blendARGB(0xFF1D2230.toInt(), accentInt, 0.45f),
                        ColorUtils.blendARGB(0xFF11141C.toInt(), accentInt, 0.18f)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, fallbackPaint)
            // Subtle vinyl disc icon in center
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x55FFFFFF.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 3f * scale
            }
            canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.28f, ringPaint)
            val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(accentInt, 210)
            }
            canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.08f, centerPaint)
        }
        canvas.restore()
    }

    private fun buildBoundedStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxLines: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .setLineSpacing(0f, 1.12f)
            .build()
    }

    fun formatShareTime(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format("%d:%02d", mins, secs)
    }
}
