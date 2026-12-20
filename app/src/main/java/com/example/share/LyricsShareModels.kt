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
import com.example.data.remote.SharedHttpClients
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.LyricsData
import okhttp3.OkHttpClient
import okhttp3.Request
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ShareOutputFormat(
    val labelRes: Int,
    val shortLabelRes: Int,
    val mimeType: String,
    val extension: String
) {
    VIDEO_MP4(
        labelRes = R.string.share_format_video,
        shortLabelRes = R.string.share_format_video_short,
        mimeType = "video/mp4",
        extension = "mp4"
    ),
    IMAGE_PNG(
        labelRes = R.string.share_format_image,
        shortLabelRes = R.string.share_format_image_short,
        mimeType = "image/png",
        extension = "png"
    )
}

enum class ShareCardStyle(
    val labelRes: Int,
    val descriptionRes: Int
) {
    DYNAMIC_ARTWORK(
        labelRes = R.string.share_card_dynamic,
        descriptionRes = R.string.share_card_dynamic_description
    ),
    COPPER_AMBER_DARK(
        labelRes = R.string.share_card_copper,
        descriptionRes = R.string.share_card_copper_description
    ),
    BLURRED_ARTWORK(
        labelRes = R.string.share_card_blurred,
        descriptionRes = R.string.share_card_blurred_description
    )
}

enum class ShareLyricsTextSize(
    val labelRes: Int,
    val shortLabelRes: Int,
    val multiplier: Float
) {
    COMPACT(R.string.share_text_size_compact, R.string.share_text_size_compact, 1.0f),
    MEDIUM(R.string.share_text_size_medium, R.string.share_text_size_medium, 1.25f),
    LARGE(R.string.share_text_size_large, R.string.share_text_size_large, 1.48f),
    EXTRA_LARGE(R.string.share_text_size_extra_large, R.string.share_text_size_extra_short, 1.72f)
}

enum class ShareLyricsContentMode(
    val labelRes: Int,
    val shortLabelRes: Int
) {
    ORIGINAL(R.string.share_content_original, R.string.share_content_original),
    BILINGUAL(R.string.share_content_bilingual, R.string.share_content_bilingual),
    TRANSLATION_ONLY(R.string.share_content_translation_only, R.string.share_content_translation_short)
}

enum class ShareLyricsFont(
    val labelRes: Int
) {
    SANS(R.string.share_font_sans),
    SERIF(R.string.share_font_serif),
    PLUS_JAKARTA(R.string.share_font_jakarta),
    OUTFIT(R.string.share_font_outfit),
    JETBRAINS_MONO(R.string.share_font_mono),
    CURSIVE(R.string.share_font_cursive)
}

enum class ShareLyricsAlignment(
    val labelRes: Int
) {
    LEFT(R.string.label_left),
    CENTER(R.string.label_center)
}

enum class ShareOrientation(
    val labelRes: Int,
    val shortLabelRes: Int
) {
    PORTRAIT(R.string.share_orientation_portrait, R.string.share_orientation_portrait_short),
    LANDSCAPE(R.string.share_orientation_landscape, R.string.share_orientation_landscape_short)
}

enum class ShareCardTemplate(
    val labelRes: Int,
    val shortLabelRes: Int
) {
    LYRICS_MENU(R.string.share_template_lyrics_menu, R.string.share_template_lyrics_menu_short),
    LANDSCAPE_PLAYER(R.string.share_template_landscape_player, R.string.share_template_landscape_player_short)
}

enum class ShareVideoResolution(
    val labelRes: Int,
    val shortLabelRes: Int,
    val width: Int,
    val height: Int,
    val bitrateBps: Int
) {
    HD_720P(R.string.share_resolution_720p, R.string.share_resolution_720p_short, 720, 1280, 3_500_000),
    FHD_1080P(R.string.share_resolution_1080p, R.string.share_resolution_1080p_short, 1080, 1920, 6_500_000);

    fun widthFor(orientation: ShareOrientation): Int =
        if (orientation == ShareOrientation.LANDSCAPE) height else width

    fun heightFor(orientation: ShareOrientation): Int =
        if (orientation == ShareOrientation.LANDSCAPE) width else height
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
    val showWatermark: Boolean = true,
    val orientation: ShareOrientation = ShareOrientation.PORTRAIT,
    val template: ShareCardTemplate = ShareCardTemplate.LYRICS_MENU,
    val dynamicBackdropColorInt: Int? = null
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

    fun clampTrimRangeFromSlider(
        previousStartMs: Long,
        previousEndMs: Long,
        requestedStartMs: Long,
        requestedEndMs: Long,
        trackDurationMs: Long
    ): Pair<Long, Long> {
        val minDur = 1_000L
        val safeTrack = trackDurationMs.coerceAtLeast(minDur)
        var start = requestedStartMs.coerceIn(0L, safeTrack - minDur)
        var end = requestedEndMs.coerceIn(minDur, safeTrack)
        if (end < start + minDur) {
            val endDelta = abs(requestedEndMs - previousEndMs)
            val startDelta = abs(requestedStartMs - previousStartMs)
            if (endDelta >= startDelta) {
                start = (end - minDur).coerceAtLeast(0L)
                end = (start + minDur).coerceAtMost(safeTrack)
            } else {
                end = (start + minDur).coerceAtMost(safeTrack)
                start = (end - minDur).coerceAtLeast(0L)
            }
        }
        if (end - start > MAX_CLIP_DURATION_MS) {
            val endDelta = abs(requestedEndMs - previousEndMs)
            val startDelta = abs(requestedStartMs - previousStartMs)
            if (endDelta >= startDelta) {
                start = (end - MAX_CLIP_DURATION_MS).coerceAtLeast(0L)
            } else {
                end = (start + MAX_CLIP_DURATION_MS).coerceAtMost(safeTrack)
            }
        }
        return start.coerceIn(0L, safeTrack - minDur) to end.coerceIn(minDur, safeTrack)
    }

    fun preserveElapsedAcrossRangeChange(
        previousElapsedMs: Long,
        previousStartMs: Long,
        newStartMs: Long,
        newEndMs: Long
    ): Long {
        val newDurationMs = (newEndMs - newStartMs).coerceAtLeast(1_000L)
        val clampedPrev = previousElapsedMs.coerceAtLeast(0L)
        val absolutePosMs = previousStartMs.coerceAtLeast(0L) + clampedPrev
        val shiftedMs = absolutePosMs - newStartMs.coerceAtLeast(0L)
        return when {
            shiftedMs < 0L -> 0L
            shiftedMs > newDurationMs -> newDurationMs
            else -> shiftedMs
        }
    }

    data class PreviewLyricsFitMetrics(
        val primaryFontSp: Float,
        val secondaryFontSp: Float,
        val lineHeightSp: Float,
        val verticalPaddingDp: Float,
        val maxLinesPerVerse: Int,
        val fitsWithoutScrolling: Boolean
    )

    fun computePreviewLyricsFit(
        verseCount: Int,
        totalCharCount: Int,
        availableHeightDp: Float,
        availableWidthDp: Float,
        showTranslationLine: Boolean,
        textSizeMultiplier: Float,
        isCompactSplit: Boolean,
        isStaticImage: Boolean
    ): PreviewLyricsFitMetrics {
        val safeVerses = verseCount.coerceAtLeast(1)
        val safeWidthDp = availableWidthDp.coerceAtLeast(80f)
        val safeHeightDp = availableHeightDp.coerceAtLeast(60f)
        val splitBoost = if (isCompactSplit) 0.88f else 1.0f

        if (!isStaticImage) {
            val baseSp = (if (showTranslationLine) 8.2f else 9.3f) * textSizeMultiplier * splitBoost
            val primarySp = baseSp.coerceIn(7.2f, 13.2f)
            return PreviewLyricsFitMetrics(
                primaryFontSp = primarySp,
                secondaryFontSp = (primarySp * 0.74f).coerceAtLeast(5.6f),
                lineHeightSp = primarySp * 1.22f,
                verticalPaddingDp = 3.5f,
                maxLinesPerVerse = Int.MAX_VALUE,
                fitsWithoutScrolling = true
            )
        }

        val initialPrimary = when {
            safeVerses <= 3 -> 9.6f
            safeVerses <= 6 -> 8.0f
            safeVerses <= 10 -> 6.6f
            else -> 5.6f
        } * textSizeMultiplier * splitBoost
        var primarySp = initialPrimary.coerceIn(4.8f, if (safeVerses <= 6) 13.0f else 9.6f)
        var vPadDp = when {
            safeVerses <= 5 -> 1.6f
            safeVerses <= 10 -> 0.8f
            else -> 0.35f
        }
        val avgCharsPerVerse = (totalCharCount.toFloat() / safeVerses).coerceAtLeast(14f)
        val maxLines = Int.MAX_VALUE

        var attempt = 0
        var estimatedHeightDp = 0f
        while (attempt < 14) {
            val avgGlyphDp = primarySp * 0.56f
            val charsPerLine = (safeWidthDp / avgGlyphDp).coerceAtLeast(10f)
            val estPrimaryLines = (avgCharsPerVerse / charsPerLine)
                .coerceIn(1f, maxLines.toFloat())
            val primaryBlockDp = estPrimaryLines * (primarySp * 1.20f)
            val secSp = (primarySp * 0.74f).coerceAtLeast(4.2f)
            val secBlockDp = if (showTranslationLine) (secSp * 1.18f) + 1f else 0f
            estimatedHeightDp = safeVerses * (primaryBlockDp + secBlockDp + vPadDp * 2f)
            if (estimatedHeightDp <= safeHeightDp * 0.94f || primarySp <= 4.4f) break
            primarySp = (primarySp * 0.88f).coerceAtLeast(4.4f)
            vPadDp = (vPadDp * 0.82f).coerceAtLeast(0.2f)
            attempt++
        }

        val finalSecSp = (primarySp * 0.74f).coerceAtLeast(4.2f)
        return PreviewLyricsFitMetrics(
            primaryFontSp = primarySp,
            secondaryFontSp = finalSecSp,
            lineHeightSp = primarySp * 1.18f,
            verticalPaddingDp = vPadDp,
            maxLinesPerVerse = maxLines,
            fitsWithoutScrolling = estimatedHeightDp <= safeHeightDp * 0.98f
        )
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
 * Shared 9:16 & 16:9 card renderer used for both static PNG card generation,
 * H.264 video frame synthesis, and fast API-24+ compatible blurred artwork backgrounds.
 */
object LyricsShareCardRenderer {
    const val VIDEO_WIDTH = 720
    const val VIDEO_HEIGHT = 1280
    const val PNG_WIDTH = 1080
    const val PNG_HEIGHT = 1920

    fun pngWidthFor(orientation: ShareOrientation): Int =
        if (orientation == ShareOrientation.LANDSCAPE) PNG_HEIGHT else PNG_WIDTH

    fun pngHeightFor(orientation: ShareOrientation): Int =
        if (orientation == ShareOrientation.LANDSCAPE) PNG_WIDTH else PNG_HEIGHT

    class ShareRenderSession internal constructor(
        val primaryBoldTypeface: Typeface,
        val primaryMediumTypeface: Typeface,
        val secondaryBoldTypeface: Typeface,
        val secondaryRegularTypeface: Typeface,
        val uiBoldTypeface: Typeface,
        val uiRegularTypeface: Typeface,
        val bgPaint: Paint,
        val glowPaint: Paint?,
        val scrimPaint: Paint?,
        val bmpPaint: Paint,
        val trackBarPaint: Paint,
        val activeBarPaint: Paint,
        val dividerPaint: Paint,
        internal val cachedSyncedBody: CachedSyncedBody?
    )

    internal class CachedSyncedBody(
        val contentLeft: Float,
        val contentWidth: Int,
        val bodyTop: Float,
        val bodyHeight: Float,
        val scale: Float,
        val brightAccentInt: Int,
        val primaryLayouts: List<StaticLayout>,
        val secondaryLayouts: List<StaticLayout?>,
        val blockTops: FloatArray,
        val blockHeights: FloatArray,
        val blockCenters: FloatArray,
        val drawStartX: Float,
        val pivotX: Float,
        val secondaryGap: Float
    )

    private data class BodyGeometry(
        val contentLeft: Float,
        val contentWidth: Int,
        val bodyTop: Float,
        val bodyHeight: Float,
        val scale: Float,
        val isSplitMode: Boolean
    )

    private val httpClient: OkHttpClient by lazy {
        SharedHttpClients.noCacheClient(
            connectTimeoutSeconds = 8L,
            readTimeoutSeconds = 10L,
            followRedirects = true
        )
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
            val filePath = uri.path
            if (uri.scheme.equals("file", ignoreCase = true) && !filePath.isNullOrBlank()) {
                java.io.File(filePath).takeIf { it.exists() }?.readBytes()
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

    private fun resolvePaletteColors(spec: LyricsShareClipSpec): Triple<Int, Int, IntArray> {
        val copperAmberInt = 0xFFD98A3A.toInt()
        val accentInt = when (spec.style) {
            ShareCardStyle.COPPER_AMBER_DARK -> copperAmberInt
            ShareCardStyle.DYNAMIC_ARTWORK, ShareCardStyle.BLURRED_ARTWORK -> spec.dynamicAccentColorInt
        }
        val brightAccentInt = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.28f)
        val backdropBase = spec.dynamicBackdropColorInt
            ?: ColorUtils.blendARGB(0xFF0C0E13.toInt(), accentInt, 0.22f)
        val sheetTopGlow = ColorUtils.blendARGB(backdropBase, accentInt, 0.24f)
        val sheetBaseBg = backdropBase
        val sheetBottomBg = ColorUtils.blendARGB(0xFF080A0F.toInt(), backdropBase, 0.55f)
        return Triple(accentInt, brightAccentInt, intArrayOf(sheetTopGlow, sheetBaseBg, sheetBottomBg))
    }

    private fun resolveBodyGeometry(
        width: Int,
        height: Int,
        spec: LyricsShareClipSpec
    ): BodyGeometry {
        val w = width.toFloat()
        val h = height.toFloat()
        val isLandscapeCanvas = w > h
        val scale = minOf(w, h) / 720f

        if (spec.lyricsOnlyMode) {
            val padX = (if (isLandscapeCanvas) 88f else 60f) * scale
            val padY = (if (isLandscapeCanvas) 64f else 116f) * scale
            return BodyGeometry(
                contentLeft = padX,
                contentWidth = (w - padX * 2f).toInt().coerceAtLeast(120),
                bodyTop = padY,
                bodyHeight = (h - padY * 2f).coerceAtLeast(200f * scale),
                scale = scale,
                isSplitMode = false
            )
        }

        val useSplit = isLandscapeCanvas || spec.template == ShareCardTemplate.LANDSCAPE_PLAYER
        if (useSplit) {
            if (isLandscapeCanvas) {
                val outerPadX = 56f * scale
                val outerPadY = 44f * scale
                val paneGap = 44f * scale
                val usableW = w - outerPadX * 2f - paneGap
                val leftPaneW = usableW * 0.39f
                val rightLeft = outerPadX + leftPaneW + paneGap
                val rightWidth = (w - outerPadX - rightLeft).toInt().coerceAtLeast(160)
                return BodyGeometry(
                    contentLeft = rightLeft,
                    contentWidth = rightWidth,
                    bodyTop = outerPadY,
                    bodyHeight = (h - outerPadY * 2f).coerceAtLeast(200f * scale),
                    scale = scale,
                    isSplitMode = true
                )
            } else {
                // Portrait 9:16 with LANDSCAPE_PLAYER split card centered vertically
                val cardMarginX = 34f * scale
                val cardTop = (h - w * 0.72f).coerceAtLeast(150f * scale) / 2f
                val cardBottom = h - cardTop
                val innerPad = 26f * scale
                val paneGap = 24f * scale
                val cardInnerW = (w - cardMarginX * 2f) - innerPad * 2f - paneGap
                val leftPaneW = cardInnerW * 0.39f
                val rightLeft = cardMarginX + innerPad + leftPaneW + paneGap
                val rightWidth = (w - cardMarginX - innerPad - rightLeft).toInt().coerceAtLeast(140)
                val bodyTop = cardTop + innerPad
                val bodyHeight = (cardBottom - innerPad - bodyTop).coerceAtLeast(180f * scale)
                return BodyGeometry(
                    contentLeft = rightLeft,
                    contentWidth = rightWidth,
                    bodyTop = bodyTop,
                    bodyHeight = bodyHeight,
                    scale = scale * 0.88f,
                    isSplitMode = true
                )
            }
        }

        // Portrait LYRICS_MENU (faithful to LyricsBottomSheet)
        val marginX = 48f * scale
        val headerTop = 64f * scale
        val artSize = 86f * scale
        val headerBottom = headerTop + artSize + 24f * scale
        val footerHeight = 140f * scale
        val bodyTop = headerBottom + 24f * scale
        val bodyBottom = h - footerHeight
        return BodyGeometry(
            contentLeft = marginX,
            contentWidth = (w - marginX * 2f).toInt().coerceAtLeast(120),
            bodyTop = bodyTop,
            bodyHeight = (bodyBottom - bodyTop).coerceAtLeast(200f * scale),
            scale = scale,
            isSplitMode = false
        )
    }

    fun createRenderSession(
        context: Context?,
        width: Int,
        height: Int,
        spec: LyricsShareClipSpec,
        isStaticImage: Boolean = false
    ): ShareRenderSession {
        val w = width.toFloat()
        val h = height.toFloat()
        val geom = resolveBodyGeometry(width, height, spec)
        val (accentInt, brightAccentInt, sheetGradient) = resolvePaletteColors(spec)
        val brightness = spec.backgroundBrightness.coerceIn(0.25f, 1.0f)

        val primaryBold = resolveTypeface(context, spec.fontChoice, bold = true)
        val primaryMedium = resolveTypeface(context, spec.fontChoice, bold = false)
        val secondaryBold = resolveTypeface(context, spec.fontChoice, bold = true)
        val secondaryRegular = resolveTypeface(context, spec.fontChoice, bold = false)
        val uiBold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val uiRegular = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        var glowPaint: Paint? = null
        var scrimPaint: Paint? = null

        if (!spec.customPhotoUri.isNullOrBlank()) {
            val scrimAlpha = (((1f - brightness) * 0.72f + 0.16f).coerceIn(0.16f, 0.86f) * 255f).roundToInt()
            scrimPaint = Paint().apply {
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
        } else {
            when (spec.style) {
                ShareCardStyle.DYNAMIC_ARTWORK -> {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        sheetGradient,
                        floatArrayOf(0f, 0.50f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                ShareCardStyle.COPPER_AMBER_DARK -> {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        intArrayOf(0xFF171310.toInt(), 0xFF0E0F14.toInt(), 0xFF08090C.toInt()),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        val cx = if (w > h) w * 0.30f else w * 0.5f
                        val cy = if (w > h) h * 0.45f else h * 0.25f
                        shader = RadialGradient(
                            cx, cy, minOf(w, h) * 0.72f,
                            intArrayOf(ColorUtils.setAlphaComponent(0xFFD98A3A.toInt(), 58), 0x00000000),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }
                }
                ShareCardStyle.BLURRED_ARTWORK -> {
                    scrimPaint = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, h,
                            intArrayOf(0x88080A0F.toInt(), 0xA4080A0F.toInt(), 0xCC06070B.toInt()),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                }
            }
        }

        val cachedBody = if (!isStaticImage && spec.isSyncedLyrics && spec.verses.isNotEmpty()) {
            buildCachedSyncedBody(
                spec = spec,
                geom = geom,
                brightAccentInt = brightAccentInt,
                primaryTypeface = primaryBold,
                secondaryTypeface = secondaryBold,
                hasTextShadow = spec.lyricsOnlyMode || !spec.customPhotoUri.isNullOrBlank()
            )
        } else {
            null
        }

        return ShareRenderSession(
            primaryBoldTypeface = primaryBold,
            primaryMediumTypeface = primaryMedium,
            secondaryBoldTypeface = secondaryBold,
            secondaryRegularTypeface = secondaryRegular,
            uiBoldTypeface = uiBold,
            uiRegularTypeface = uiRegular,
            bgPaint = bgPaint,
            glowPaint = glowPaint,
            scrimPaint = scrimPaint,
            bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
            trackBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33FFFFFF.toInt()
                style = Paint.Style.FILL
            },
            activeBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.28f)
                style = Paint.Style.FILL
            },
            dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x1EFFFFFF.toInt()
                strokeWidth = 1.2f * geom.scale
            },
            cachedSyncedBody = cachedBody
        )
    }

    private fun buildCachedSyncedBody(
        spec: LyricsShareClipSpec,
        geom: BodyGeometry,
        brightAccentInt: Int,
        primaryTypeface: Typeface,
        secondaryTypeface: Typeface,
        hasTextShadow: Boolean
    ): CachedSyncedBody {
        val verses = spec.verses
        val scale = geom.scale
        val count = verses.size
        val mode = spec.contentMode
        val showTranslationLine = mode == ShareLyricsContentMode.BILINGUAL &&
            verses.any { !it.secondaryText.isNullOrBlank() }
        val textAlignment = if (spec.alignment == ShareLyricsAlignment.CENTER) {
            Layout.Alignment.ALIGN_CENTER
        } else {
            Layout.Alignment.ALIGN_NORMAL
        }
        val splitBoost = if (geom.isSplitMode) 0.90f else 1.0f
        val primarySizeSp = (if (showTranslationLine) 30f else 35f) * spec.textSize.multiplier * scale * splitBoost
        val secSizeSp = (primarySizeSp * 0.72f).coerceAtLeast(14f * scale)
        val verseGap = (if (showTranslationLine) 28f else 24f) * scale * splitBoost
        val secondaryGap = 6f * scale
        val maxActiveWidth = geom.contentWidth.coerceAtLeast(120)

        val pLayouts = ArrayList<StaticLayout>(count)
        val sLayouts = ArrayList<StaticLayout?>(count)
        val blockTops = FloatArray(count)
        val blockHeights = FloatArray(count)
        val blockCenters = FloatArray(count)
        var virtualY = 0f

        for (idx in verses.indices) {
            val verse = verses[idx]
            val pText = if (mode == ShareLyricsContentMode.TRANSLATION_ONLY) {
                verse.secondaryText?.takeIf { it.isNotBlank() } ?: verse.text
            } else {
                verse.text
            }
            val pPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = primarySizeSp
                typeface = primaryTypeface
                if (hasTextShadow) {
                    setShadowLayer(8f * scale, 0f, 2f * scale, 0x88000000.toInt())
                }
            }
            val pLayout = buildBoundedStaticLayout(
                pText,
                pPaint,
                maxActiveWidth,
                maxLines = Int.MAX_VALUE,
                alignment = textAlignment
            )
            pLayouts += pLayout

            val sec = if (showTranslationLine) verse.secondaryText?.takeIf { it.isNotBlank() } else null
            val sLayout = if (sec != null) {
                val sPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = brightAccentInt
                    textSize = secSizeSp
                    typeface = secondaryTypeface
                    if (hasTextShadow) {
                        setShadowLayer(6f * scale, 0f, 2f * scale, 0x88000000.toInt())
                    }
                }
                buildBoundedStaticLayout(sec, sPaint, maxActiveWidth, maxLines = Int.MAX_VALUE, alignment = textAlignment)
            } else null
            sLayouts += sLayout

            val blockH = pLayout.height + (sLayout?.let { secondaryGap + it.height } ?: 0f)
            blockTops[idx] = virtualY
            blockHeights[idx] = blockH
            blockCenters[idx] = virtualY + blockH / 2f
            virtualY += blockH + verseGap
        }

        val drawStartX = geom.contentLeft
        val pivotX = if (spec.alignment == ShareLyricsAlignment.CENTER) maxActiveWidth / 2f else 0f

        return CachedSyncedBody(
            contentLeft = geom.contentLeft,
            contentWidth = geom.contentWidth,
            bodyTop = geom.bodyTop,
            bodyHeight = geom.bodyHeight,
            scale = scale,
            brightAccentInt = brightAccentInt,
            primaryLayouts = pLayouts,
            secondaryLayouts = sLayouts,
            blockTops = blockTops,
            blockHeights = blockHeights,
            blockCenters = blockCenters,
            drawStartX = drawStartX,
            pivotX = pivotX,
            secondaryGap = secondaryGap
        )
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
        context: Context? = null,
        renderSession: ShareRenderSession? = null
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val isLandscapeCanvas = w > h
        val scale = minOf(w, h) / 720f
        val (accentInt, brightAccentInt, sheetGradient) = resolvePaletteColors(spec)
        val brightness = spec.backgroundBrightness.coerceIn(0.25f, 1.0f)

        // 1. Background fill (Custom Gallery Photo takes precedence when chosen)
        if (customPhotoBitmap != null && !customPhotoBitmap.isRecycled) {
            drawCenterCroppedBitmap(canvas, customPhotoBitmap, RectF(0f, 0f, w, h), renderSession?.bmpPaint)
            val scrimPaint = renderSession?.scrimPaint ?: run {
                val scrimAlpha = (((1f - brightness) * 0.72f + 0.16f).coerceIn(0.16f, 0.86f) * 255f).roundToInt()
                Paint().apply {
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
            }
            canvas.drawRect(0f, 0f, w, h, scrimPaint)
        } else {
            when (spec.style) {
                ShareCardStyle.DYNAMIC_ARTWORK -> {
                    val bgPaint = renderSession?.bgPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, h,
                            sheetGradient,
                            floatArrayOf(0f, 0.50f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, bgPaint)
                }
                ShareCardStyle.COPPER_AMBER_DARK -> {
                    val bgPaint = renderSession?.bgPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, h,
                            intArrayOf(0xFF171310.toInt(), 0xFF0E0F14.toInt(), 0xFF08090C.toInt()),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, bgPaint)
                    val glowPaint = renderSession?.glowPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        val cx = if (isLandscapeCanvas) w * 0.30f else w * 0.5f
                        val cy = if (isLandscapeCanvas) h * 0.45f else h * 0.25f
                        shader = RadialGradient(
                            cx, cy, minOf(w, h) * 0.72f,
                            intArrayOf(ColorUtils.setAlphaComponent(0xFFD98A3A.toInt(), 58), 0x00000000),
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
                        val bmpPaint = renderSession?.bmpPaint ?: Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                        canvas.drawBitmap(blurredBgBitmap, srcRect, dstRect, bmpPaint)
                        val scrimPaint = renderSession?.scrimPaint ?: Paint().apply {
                            shader = LinearGradient(
                                0f, 0f, 0f, h,
                                intArrayOf(0x88080A0F.toInt(), 0xA4080A0F.toInt(), 0xCC06070B.toInt()),
                                floatArrayOf(0f, 0.55f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(0f, 0f, w, h, scrimPaint)
                    } else {
                        val fallbackBg = ColorUtils.blendARGB(0xFF0B0D12.toInt(), accentInt, 0.26f)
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

        val geom = resolveBodyGeometry(width, height, spec)

        // 2. "Solo letra" pure canvas mode (hides card frame, artwork, title/artist, badge, progress bar & watermark)
        if (spec.lyricsOnlyMode) {
            if (spec.isSyncedLyrics && spec.verses.isNotEmpty()) {
                drawSyncedVersesBody(
                    canvas = canvas,
                    geom = geom,
                    spec = spec,
                    brightAccentInt = brightAccentInt,
                    absoluteTimeMs = spec.startMs + frameElapsedMs,
                    isStaticImage = isStaticImage,
                    context = context,
                    hasTextShadow = true,
                    renderSession = renderSession
                )
            } else {
                drawLyricsOnlyPlainExcerptBody(
                    canvas = canvas,
                    contentLeft = geom.contentLeft,
                    contentWidth = geom.contentWidth,
                    bodyTop = geom.bodyTop,
                    bodyHeight = geom.bodyHeight,
                    spec = spec,
                    scale = geom.scale,
                    context = context,
                    renderSession = renderSession
                )
            }
            return
        }

        // 3. Dispatch between Horizontal 2-Pane Split Layout & Portrait Lyrics Menu Layout
        if (isLandscapeCanvas || spec.template == ShareCardTemplate.LANDSCAPE_PLAYER) {
            drawLandscapeSplitLayout(
                canvas = canvas,
                w = w,
                h = h,
                isLandscapeCanvas = isLandscapeCanvas,
                geom = geom,
                spec = spec,
                artworkBitmap = artworkBitmap,
                customPhotoBitmap = customPhotoBitmap,
                accentInt = accentInt,
                brightAccentInt = brightAccentInt,
                frameElapsedMs = frameElapsedMs,
                isStaticImage = isStaticImage,
                context = context,
                renderSession = renderSession
            )
            return
        }

        drawPortraitLyricsMenuLayout(
            canvas = canvas,
            w = w,
            h = h,
            geom = geom,
            spec = spec,
            artworkBitmap = artworkBitmap,
            customPhotoBitmap = customPhotoBitmap,
            accentInt = accentInt,
            brightAccentInt = brightAccentInt,
            frameElapsedMs = frameElapsedMs,
            isStaticImage = isStaticImage,
            context = context,
            renderSession = renderSession
        )
    }

    private fun drawLandscapeSplitLayout(
        canvas: Canvas,
        w: Float,
        h: Float,
        isLandscapeCanvas: Boolean,
        geom: BodyGeometry,
        spec: LyricsShareClipSpec,
        artworkBitmap: Bitmap?,
        customPhotoBitmap: Bitmap?,
        accentInt: Int,
        brightAccentInt: Int,
        frameElapsedMs: Long,
        isStaticImage: Boolean,
        context: Context?,
        renderSession: ShareRenderSession?
    ) {
        val rawScale = minOf(w, h) / 720f
        val uiBold = renderSession?.uiBoldTypeface ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val uiRegular = renderSession?.uiRegularTypeface ?: Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val hasCustomPhoto = customPhotoBitmap != null && !customPhotoBitmap.isRecycled

        val leftPaneLeft: Float
        val leftPaneWidth: Float
        val paneTop: Float
        val paneBottom: Float
        val s: Float

        if (isLandscapeCanvas) {
            val outerPadX = 56f * rawScale
            val outerPadY = 44f * rawScale
            val paneGap = 44f * rawScale
            val usableW = w - outerPadX * 2f - paneGap
            leftPaneLeft = outerPadX
            leftPaneWidth = usableW * 0.39f
            paneTop = outerPadY
            paneBottom = h - outerPadY
            s = rawScale
        } else {
            val cardMarginX = 34f * rawScale
            val cardTop = (h - w * 0.72f).coerceAtLeast(150f * rawScale) / 2f
            val cardBottom = h - cardTop
            val cardRect = RectF(cardMarginX, cardTop, w - cardMarginX, cardBottom)
            val cardCorner = 30f * rawScale
            val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when (spec.style) {
                    ShareCardStyle.DYNAMIC_ARTWORK -> ColorUtils.setAlphaComponent(
                        ColorUtils.blendARGB(0xFF0E121B.toInt(), accentInt, 0.22f),
                        if (hasCustomPhoto) 186 else 168
                    )
                    ShareCardStyle.COPPER_AMBER_DARK -> ColorUtils.setAlphaComponent(0x14151B, 212)
                    ShareCardStyle.BLURRED_ARTWORK -> ColorUtils.setAlphaComponent(0x0F1219, 178)
                }
            }
            canvas.drawRoundRect(cardRect, cardCorner, cardCorner, cardFillPaint)
            val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(accentInt, 92)
                style = Paint.Style.STROKE
                strokeWidth = 2f * rawScale
            }
            canvas.drawRoundRect(cardRect, cardCorner, cardCorner, cardStrokePaint)

            val innerPad = 26f * rawScale
            val paneGap = 24f * rawScale
            val cardInnerW = cardRect.width() - innerPad * 2f - paneGap
            leftPaneLeft = cardRect.left + innerPad
            leftPaneWidth = cardInnerW * 0.39f
            paneTop = cardRect.top + innerPad
            paneBottom = cardRect.bottom - innerPad
            s = rawScale * 0.88f
        }

        val leftCenterX = leftPaneLeft + leftPaneWidth / 2f
        val leftPaneHeight = (paneBottom - paneTop).coerceAtLeast(240f * s)

        // Left pane matches landscape_lyrics_split_layout: Cover -> Title + Artist + Badge -> Scrubber + Watermark
        val artSize = minOf(leftPaneWidth * 0.82f, leftPaneHeight * 0.44f).coerceAtLeast(110f * s)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = (if (isLandscapeCanvas) 28f else 23f) * s
            typeface = uiBold
        }
        val titleLayout = buildBoundedStaticLayout(
            text = spec.track.title.ifBlank { context?.getString(R.string.label_untitled_track) ?: "Untitled" },
            paint = titlePaint,
            width = leftPaneWidth.toInt().coerceAtLeast(80),
            maxLines = 2,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xB8FFFFFF.toInt()
            textSize = (if (isLandscapeCanvas) 21f else 17.5f) * s
            typeface = uiRegular
        }
        val artistLayout = buildBoundedStaticLayout(
            text = spec.track.artist.ifBlank { context?.getString(R.string.label_unknown_artist) ?: "Unknown artist" },
            paint = artistPaint,
            width = leftPaneWidth.toInt().coerceAtLeast(80),
            maxLines = 1,
            alignment = Layout.Alignment.ALIGN_CENTER
        )

        val isLossless = spec.track.format == AudioFormat.FLAC || spec.track.format == AudioFormat.WAV
        val badgeText = if (isLossless) "${spec.track.format.label} LOSSLESS" else spec.track.format.label
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brightAccentInt
            textSize = 14.5f * s
            typeface = uiBold
        }
        val badgeW = badgeTextPaint.measureText(badgeText) + 18f * s
        val badgeH = 24f * s

        val footerBlockH = 54f * s
        val stackHeight = artSize + 20f * s + titleLayout.height + 6f * s + artistLayout.height +
            12f * s + badgeH + 22f * s + footerBlockH
        var cursorY = paneTop + ((leftPaneHeight - stackHeight) / 2f).coerceAtLeast(0f)

        val artRect = RectF(
            leftCenterX - artSize / 2f,
            cursorY,
            leftCenterX + artSize / 2f,
            cursorY + artSize
        )
        drawRoundedArtwork(canvas, artworkBitmap, artRect, 22f * s, accentInt, s, renderSession?.bmpPaint)
        val artBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x26FFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * s
        }
        canvas.drawRoundRect(artRect, 22f * s, 22f * s, artBorderPaint)
        cursorY = artRect.bottom + 20f * s

        canvas.save()
        canvas.translate(leftPaneLeft, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height + 6f * s

        canvas.save()
        canvas.translate(leftPaneLeft, cursorY)
        artistLayout.draw(canvas)
        canvas.restore()
        cursorY += artistLayout.height + 12f * s

        val badgeRect = RectF(
            leftCenterX - badgeW / 2f,
            cursorY,
            leftCenterX + badgeW / 2f,
            cursorY + badgeH
        )
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(accentInt, 46)
        }
        canvas.drawRoundRect(badgeRect, badgeH / 2f, badgeH / 2f, badgeBgPaint)
        canvas.drawText(
            badgeText,
            badgeRect.left + 9f * s,
            badgeRect.centerY() + badgeTextPaint.textSize * 0.34f,
            badgeTextPaint
        )
        cursorY = badgeRect.bottom + 22f * s

        // Scrubber + time + optional Davoo Player watermark
        drawFooterScrubberAndWatermark(
            canvas = canvas,
            left = leftPaneLeft,
            right = leftPaneLeft + leftPaneWidth,
            topY = cursorY,
            scale = s,
            spec = spec,
            accentInt = accentInt,
            frameElapsedMs = frameElapsedMs,
            isStaticImage = isStaticImage,
            uiBold = uiBold,
            uiRegular = uiRegular,
            renderSession = renderSession
        )

        // Subtle divider between left player pane and right lyrics pane
        val dividerX = leftPaneLeft + leftPaneWidth + (geom.contentLeft - (leftPaneLeft + leftPaneWidth)) * 0.5f
        val divPaint = renderSession?.dividerPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x1EFFFFFF.toInt()
            strokeWidth = 1.2f * s
        }
        canvas.drawLine(dividerX, paneTop + 18f * s, dividerX, paneBottom - 18f * s, divPaint)

        // Right Pane: SyncedLyricsList-faithful lyrics OR Unsynced Spectrum Visualizer
        if (spec.isSyncedLyrics && spec.verses.isNotEmpty()) {
            drawSyncedVersesBody(
                canvas = canvas,
                geom = geom,
                spec = spec,
                brightAccentInt = brightAccentInt,
                absoluteTimeMs = spec.startMs + frameElapsedMs,
                isStaticImage = isStaticImage,
                context = context,
                hasTextShadow = hasCustomPhoto,
                renderSession = renderSession
            )
        } else {
            drawUnsyncedVisualizerBody(
                canvas = canvas,
                cardCenterX = geom.contentLeft + geom.contentWidth / 2f,
                contentLeft = geom.contentLeft,
                contentWidth = geom.contentWidth,
                bodyTop = geom.bodyTop,
                bodyHeight = geom.bodyHeight,
                spec = spec,
                artworkBitmap = null, // Artwork is already prominently shown in the left pane
                accentInt = accentInt,
                frameElapsedMs = frameElapsedMs,
                scale = s,
                context = context
            )
        }
    }

    private fun drawPortraitLyricsMenuLayout(
        canvas: Canvas,
        w: Float,
        h: Float,
        geom: BodyGeometry,
        spec: LyricsShareClipSpec,
        artworkBitmap: Bitmap?,
        customPhotoBitmap: Bitmap?,
        accentInt: Int,
        brightAccentInt: Int,
        frameElapsedMs: Long,
        isStaticImage: Boolean,
        context: Context?,
        renderSession: ShareRenderSession?
    ) {
        val scale = geom.scale
        val uiBold = renderSession?.uiBoldTypeface ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val uiRegular = renderSession?.uiRegularTypeface ?: Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val hasCustomPhoto = customPhotoBitmap != null && !customPhotoBitmap.isRecycled

        val marginX = 48f * scale
        val contentRight = w - marginX
        val headerTop = 64f * scale
        val artSize = 86f * scale

        // Optional subtle translucent surface if a user photo or blurred artwork sits behind lyrics
        if (hasCustomPhoto || spec.style == ShareCardStyle.BLURRED_ARTWORK) {
            val scrimRect = RectF(26f * scale, 40f * scale, w - 26f * scale, h - 40f * scale)
            val scrimOverlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(0x0B0D14, if (hasCustomPhoto) 152 else 128)
            }
            canvas.drawRoundRect(scrimRect, 30f * scale, 30f * scale, scrimOverlay)
        }

        // Top Track Header matching LyricsBottomSheet
        val artRect = RectF(marginX, headerTop, marginX + artSize, headerTop + artSize)
        drawRoundedArtwork(canvas, artworkBitmap, artRect, 16f * scale, accentInt, scale, renderSession?.bmpPaint)

        val textStart = artRect.right + 18f * scale
        val headerTextWidth = (contentRight - textStart).toInt().coerceAtLeast(80)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 28f * scale
            typeface = uiBold
        }
        val titleLayout = buildBoundedStaticLayout(
            text = spec.track.title.ifBlank { context?.getString(R.string.label_untitled_track) ?: "Untitled" },
            paint = titlePaint,
            width = headerTextWidth,
            maxLines = 2
        )
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xB8FFFFFF.toInt()
            textSize = 21f * scale
            typeface = uiRegular
        }
        val artistLayout = buildBoundedStaticLayout(
            text = spec.track.artist.ifBlank { context?.getString(R.string.label_unknown_artist) ?: "Unknown artist" },
            paint = artistPaint,
            width = headerTextWidth,
            maxLines = 1
        )
        val totalTextH = titleLayout.height + 4f * scale + artistLayout.height
        val textY = (artRect.centerY() - totalTextH / 2f).coerceAtLeast(artRect.top)
        canvas.save()
        canvas.translate(textStart, textY)
        titleLayout.draw(canvas)
        canvas.restore()

        val artistY = textY + titleLayout.height + 4f * scale
        canvas.save()
        canvas.translate(textStart, artistY)
        artistLayout.draw(canvas)
        canvas.restore()

        // Hairline divider matching LyricsBottomSheet
        val headerBottom = artRect.bottom + 24f * scale
        val divPaint = renderSession?.dividerPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x1EFFFFFF.toInt()
            strokeWidth = 1.2f * scale
        }
        canvas.drawLine(marginX, headerBottom, contentRight, headerBottom, divPaint)

        // Main Lyrics Body
        if (spec.isSyncedLyrics && spec.verses.isNotEmpty()) {
            drawSyncedVersesBody(
                canvas = canvas,
                geom = geom,
                spec = spec,
                brightAccentInt = brightAccentInt,
                absoluteTimeMs = spec.startMs + frameElapsedMs,
                isStaticImage = isStaticImage,
                context = context,
                hasTextShadow = hasCustomPhoto,
                renderSession = renderSession
            )
        } else {
            drawUnsyncedVisualizerBody(
                canvas = canvas,
                cardCenterX = w / 2f,
                contentLeft = geom.contentLeft,
                contentWidth = geom.contentWidth,
                bodyTop = geom.bodyTop,
                bodyHeight = geom.bodyHeight,
                spec = spec,
                artworkBitmap = artworkBitmap,
                accentInt = accentInt,
                frameElapsedMs = frameElapsedMs,
                scale = scale,
                context = context
            )
        }

        // Bottom Scrubber + Time + Optional Davoo Player Watermark
        drawFooterScrubberAndWatermark(
            canvas = canvas,
            left = marginX,
            right = contentRight,
            topY = h - 108f * scale,
            scale = scale,
            spec = spec,
            accentInt = accentInt,
            frameElapsedMs = frameElapsedMs,
            isStaticImage = isStaticImage,
            uiBold = uiBold,
            uiRegular = uiRegular,
            renderSession = renderSession
        )
    }

    private fun drawFooterScrubberAndWatermark(
        canvas: Canvas,
        left: Float,
        right: Float,
        topY: Float,
        scale: Float,
        spec: LyricsShareClipSpec,
        accentInt: Int,
        frameElapsedMs: Long,
        isStaticImage: Boolean,
        uiBold: Typeface,
        uiRegular: Typeface,
        renderSession: ShareRenderSession?
    ) {
        val progressFraction = if (isStaticImage) {
            0.55f
        } else {
            (frameElapsedMs.toFloat() / spec.clipDurationMs.toFloat()).coerceIn(0f, 1f)
        }
        val trackBarPaint = renderSession?.trackBarPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFFFFF.toInt()
            style = Paint.Style.FILL
        }
        val barHeight = 5f * scale
        val barRect = RectF(left, topY, right, topY + barHeight)
        canvas.drawRoundRect(barRect, barHeight / 2f, barHeight / 2f, trackBarPaint)

        val activeBarPaint = renderSession?.activeBarPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.28f)
            style = Paint.Style.FILL
        }
        val fillRight = left + (right - left) * progressFraction
        if (fillRight > left) {
            canvas.drawRoundRect(RectF(left, topY, fillRight, topY + barHeight), barHeight / 2f, barHeight / 2f, activeBarPaint)
        }

        val textBaselineY = topY + barHeight + 30f * scale
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x99FFFFFF.toInt()
            textSize = 17.5f * scale
            typeface = uiRegular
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
        canvas.drawText(timeLabel, left, textBaselineY, timePaint)

        if (spec.showWatermark) {
            val brandText = "Davoo Player"
            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCCFFFFFF.toInt()
                textSize = 19f * scale
                typeface = uiBold
            }
            val brandWidth = brandPaint.measureText(brandText)
            val dotRadius = 5.5f * scale
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.22f)
            }
            canvas.drawCircle(right - brandWidth - 12f * scale, textBaselineY - 6f * scale, dotRadius, dotPaint)
            canvas.drawText(brandText, right - brandWidth, textBaselineY, brandPaint)
        }
    }

    private fun drawLyricsOnlyPlainExcerptBody(
        canvas: Canvas,
        contentLeft: Float,
        contentWidth: Int,
        bodyTop: Float,
        bodyHeight: Float,
        spec: LyricsShareClipSpec,
        scale: Float,
        context: Context?,
        renderSession: ShareRenderSession?
    ) {
        val excerpt = spec.plainExcerpt?.trim()?.takeIf { it.isNotEmpty() }
            ?: "${spec.track.title}\n${spec.track.artist}"
        val textAlignment = if (spec.alignment == ShareLyricsAlignment.CENTER) {
            Layout.Alignment.ALIGN_CENTER
        } else {
            Layout.Alignment.ALIGN_NORMAL
        }
        val boldFace = renderSession?.primaryBoldTypeface ?: resolveTypeface(context, spec.fontChoice, bold = true)
        var textSize = (36f * spec.textSize.multiplier).coerceAtMost(58f) * scale
        var built: StaticLayout
        var attempt = 0
        while (true) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                this.textSize = textSize
                typeface = boldFace
                setShadowLayer(10f * scale, 0f, 3f * scale, 0x99000000.toInt())
            }
            built = buildBoundedStaticLayout(excerpt, paint, contentWidth, maxLines = Int.MAX_VALUE, alignment = textAlignment)
            if (built.height <= bodyHeight || attempt >= 16) break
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
        geom: BodyGeometry,
        spec: LyricsShareClipSpec,
        brightAccentInt: Int,
        absoluteTimeMs: Long,
        isStaticImage: Boolean,
        context: Context?,
        hasTextShadow: Boolean,
        renderSession: ShareRenderSession?
    ) {
        val verses = spec.verses
        if (verses.isEmpty()) return
        val scale = geom.scale
        val contentLeft = geom.contentLeft
        val contentWidth = geom.contentWidth
        val bodyTop = geom.bodyTop
        val bodyHeight = geom.bodyHeight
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
            val splitBoost = if (geom.isSplitMode) 0.90f else 1.0f
            var primarySizeSp = (when {
                count <= 3 -> 36f
                count <= 6 -> 27f
                count <= 10 -> 21f
                else -> 17.5f
            }) * spec.textSize.multiplier * scale * splitBoost
            var verseGap = (when {
                count <= 3 -> 22f
                count <= 6 -> 15f
                count <= 10 -> 10f
                else -> 6f
            }) * scale * splitBoost
            val boldFace = renderSession?.primaryBoldTypeface ?: resolveTypeface(context, spec.fontChoice, bold = true)
            val secFace = renderSession?.secondaryBoldTypeface ?: resolveTypeface(context, spec.fontChoice, bold = true)
            var primaryLayouts: List<StaticLayout>
            var secondaryLayouts: List<StaticLayout?>
            var totalHeight: Float
            var attempt = 0
            while (true) {
                val secSizeSp = (primarySizeSp * 0.72f).coerceAtLeast(7.5f * scale)
                val pList = ArrayList<StaticLayout>(verses.size)
                val sList = ArrayList<StaticLayout?>(verses.size)
                var hAccum = 0f

                for (idx in verses.indices) {
                    val verse = verses[idx]
                    val pPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFFFFFFFF.toInt()
                        textSize = primarySizeSp
                        typeface = boldFace
                        if (hasTextShadow) {
                            setShadowLayer(8f * scale, 0f, 2f * scale, 0x88000000.toInt())
                        }
                    }
                    val pLayout = buildBoundedStaticLayout(
                        resolvedPrimaryText(verse),
                        pPaint,
                        contentWidth,
                        maxLines = Int.MAX_VALUE,
                        alignment = textAlignment
                    )
                    pList += pLayout
                    hAccum += pLayout.height

                    val sec = if (showTranslationLine) verse.secondaryText?.takeIf { it.isNotBlank() } else null
                    if (sec != null) {
                        val sPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = brightAccentInt
                            textSize = secSizeSp
                            typeface = secFace
                            if (hasTextShadow) {
                                setShadowLayer(6f * scale, 0f, 2f * scale, 0x88000000.toInt())
                            }
                        }
                        val sLayout = buildBoundedStaticLayout(
                            sec,
                            sPaint,
                            contentWidth,
                            maxLines = Int.MAX_VALUE,
                            alignment = textAlignment
                        )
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
                if (totalHeight <= bodyHeight || attempt >= 22) break
                primarySizeSp *= 0.88f
                verseGap *= 0.85f
                attempt++
            }

            canvas.save()
            canvas.clipRect(contentLeft - 12f * scale, bodyTop, contentLeft + contentWidth + 12f * scale, bodyTop + bodyHeight)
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

        // SyncedLyricsList-faithful continuous scroll: active line 100% alpha + 1.0x scale,
        // inactive lines 44% alpha + 0.94x scale, brightAccentText bilingual translation, smooth 380ms scroll
        val cached = renderSession?.cachedSyncedBody ?: buildCachedSyncedBody(
            spec = spec,
            geom = geom,
            brightAccentInt = brightAccentInt,
            primaryTypeface = resolveTypeface(context, spec.fontChoice, bold = true),
            secondaryTypeface = resolveTypeface(context, spec.fontChoice, bold = true),
            hasTextShadow = hasTextShadow
        )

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

        val targetTapeCenterY = if (activeIdx > 0 && transitionProgress < 1f) {
            cached.blockCenters[activeIdx - 1] +
                (cached.blockCenters[activeIdx] - cached.blockCenters[activeIdx - 1]) * transitionProgress
        } else {
            cached.blockCenters[activeIdx]
        }

        // Upper-mid anchor (~42% of viewport height) matching SyncedLyricsList bottomReadingPad
        val bodyCenterY = bodyTop + bodyHeight * 0.42f
        val scrollOffsetY = bodyCenterY - targetTapeCenterY
        val bodyBottom = bodyTop + bodyHeight
        val edgeFadeZone = (bodyHeight * 0.14f).coerceAtLeast(24f * scale)

        canvas.save()
        canvas.clipRect(
            contentLeft - 14f * scale,
            bodyTop,
            contentLeft + contentWidth + 14f * scale,
            bodyBottom
        )

        for (idx in verses.indices) {
            val blockTopScreen = cached.blockTops[idx] + scrollOffsetY
            val blockH = cached.blockHeights[idx]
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
            val edgeAlphaFactor = (minOf(distToTop, distToBottom) / edgeFadeZone).coerceIn(0.16f, 1f)

            val pLayout = cached.primaryLayouts[idx]
            val sLayout = cached.secondaryLayouts[idx]
            // Faithful to StandardLyricLineText: 0.94f inactive -> 1.0f active
            val scaleFactor = 0.94f + 0.06f * activeWeight

            // Faithful to SyncedLyricsList: 44% (112) inactive -> 100% (255) active
            val basePrimaryAlpha = (112f + 143f * activeWeight).roundToInt()
            pLayout.paint.alpha = (basePrimaryAlpha * edgeAlphaFactor).roundToInt().coerceIn(22, 255)
            sLayout?.paint?.let { sp ->
                val baseSecAlpha = (115f + 140f * activeWeight).roundToInt()
                sp.alpha = (baseSecAlpha * edgeAlphaFactor).roundToInt().coerceIn(22, 255)
            }

            canvas.save()
            canvas.translate(cached.drawStartX, blockTopScreen)
            canvas.scale(scaleFactor, scaleFactor, cached.pivotX, blockH / 2f)
            pLayout.draw(canvas)
            if (sLayout != null) {
                canvas.translate(0f, pLayout.height + cached.secondaryGap)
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
        val showInlineArtwork = artworkBitmap != null
        val heroArtSize = if (showInlineArtwork) (if (excerpt != null) 186f else 256f) * scale else 0f
        val visualizerH = 88f * scale
        val gap = 22f * scale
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
                built = buildBoundedStaticLayout(text, p, contentWidth, maxLines = Int.MAX_VALUE, alignment = excerptAlign)
                val artSpace = if (showInlineArtwork) heroArtSize + gap else 0f
                val projectedTotal = artSpace + visualizerH + gap + built.height
                if (projectedTotal <= bodyHeight || attempt >= 14) break
                excerptSize *= 0.88f
                attempt++
            }
            built
        }

        val artTotalH = if (showInlineArtwork) heroArtSize + gap else 0f
        val totalBlockH = artTotalH + visualizerH + (excerptLayout?.let { gap + it.height } ?: 0f)
        var cursorY = bodyTop + ((bodyHeight - totalBlockH) / 2f).coerceAtLeast(0f)

        if (showInlineArtwork) {
            val artRect = RectF(
                cardCenterX - heroArtSize / 2f,
                cursorY,
                cardCenterX + heroArtSize / 2f,
                cursorY + heroArtSize
            )
            drawRoundedArtwork(canvas, artworkBitmap, artRect, 26f * scale, accentInt, scale)
            cursorY += heroArtSize + gap
        }

        // Animated spectrum visualizer (22 symmetric bars)
        val barCount = 22
        val totalBarSpan = contentWidth * 0.86f
        val barSpacing = 6f * scale
        val barW = ((totalBarSpan - barSpacing * (barCount - 1)) / barCount).coerceAtLeast(4f * scale)
        val startX = cardCenterX - (barCount * barW + (barCount - 1) * barSpacing) / 2f
        val timeSec = frameElapsedMs / 1000.0
        val centerIdx = (barCount - 1) / 2.0

        val activeBarColor = ColorUtils.blendARGB(accentInt, 0xFFFFFFFF.toInt(), 0.28f)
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
        rect: RectF,
        paint: Paint? = null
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
        val bmpPaint = paint ?: Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, srcRect, rect, bmpPaint)
    }

    private fun drawRoundedArtwork(
        canvas: Canvas,
        artworkBitmap: Bitmap?,
        rect: RectF,
        cornerRadius: Float,
        accentInt: Int,
        scale: Float,
        bmpPaint: Paint? = null
    ) {
        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        if (artworkBitmap != null && !artworkBitmap.isRecycled) {
            drawCenterCroppedBitmap(canvas, artworkBitmap, rect, bmpPaint)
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
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.12f)
        if (maxLines < Int.MAX_VALUE) {
            builder
                .setMaxLines(maxLines)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
        }
        return builder.build()
    }

    fun formatShareTime(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format("%d:%02d", mins, secs)
    }
}
