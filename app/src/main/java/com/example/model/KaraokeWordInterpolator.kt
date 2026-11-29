package com.example.model

import kotlin.math.roundToLong

object KaraokeWordInterpolator {

    const val DEFAULT_MAX_LINE_WINDOW_MS = 6_500L
    const val MIN_LINE_WINDOW_MS = 350L
    const val SWEEP_COMPLETION_RATIO = 0.85
    const val MS_PER_CHAR_SING = 65L
    const val MIN_SING_DURATION_MS = 1_200L
    const val MAX_SING_DURATION_MS = 4_200L
    private const val MAX_INTER_WORD_GAP_MS = 45L
    private val WORD_CHUNK_REGEX = Regex("\\s*\\S+\\s*")

    fun computeLineWindowMs(
        lineStartMs: Long,
        text: String,
        nextLineTimestampMs: Long?,
        trackDurationMs: Long = 0L,
        maxWindowMs: Long = DEFAULT_MAX_LINE_WINDOW_MS
    ): Long {
        val safeMax = maxWindowMs.coerceAtLeast(MIN_LINE_WINDOW_MS)
        if (nextLineTimestampMs != null && nextLineTimestampMs > lineStartMs) {
            return (nextLineTimestampMs - lineStartMs).coerceIn(MIN_LINE_WINDOW_MS, safeMax)
        }
        val estimatedByLength = (text.trim().length * 75L).coerceAtLeast(2_200L)
        val remainingTrack = if (trackDurationMs > lineStartMs) {
            (trackDurationMs - lineStartMs).coerceAtLeast(MIN_LINE_WINDOW_MS)
        } else {
            safeMax
        }
        return minOf(estimatedByLength, remainingTrack, safeMax)
            .coerceIn(MIN_LINE_WINDOW_MS, safeMax)
    }

    fun interpolateWords(
        lineStartMs: Long,
        text: String,
        nextLineTimestampMs: Long?,
        trackDurationMs: Long = 0L,
        maxWindowMs: Long = DEFAULT_MAX_LINE_WINDOW_MS
    ): List<LyricWordToken> {
        if (text.isBlank()) return emptyList()

        val rawSegments = splitWordSegments(text)
        if (rawSegments.isEmpty()) return emptyList()

        val rawWindowMs = if (nextLineTimestampMs != null && nextLineTimestampMs > lineStartMs) {
            (nextLineTimestampMs - lineStartMs).coerceAtLeast(MIN_LINE_WINDOW_MS)
        } else {
            computeLineWindowMs(
                lineStartMs = lineStartMs,
                text = text,
                nextLineTimestampMs = null,
                trackDurationMs = trackDurationMs,
                maxWindowMs = maxWindowMs
            )
        }
        val maxSingDurationMs = (text.length * MS_PER_CHAR_SING).coerceIn(MIN_SING_DURATION_MS, MAX_SING_DURATION_MS)
        val effectiveDurationMs = minOf(rawWindowMs * SWEEP_COMPLETION_RATIO, maxSingDurationMs.toDouble())
            .roundToLong()
            .coerceIn(minOf(rawWindowMs, 260L), rawWindowMs)
        val sweepDurationMs = effectiveDurationMs

        if (rawSegments.size == 1) {
            return listOf(
                LyricWordToken(
                    startMs = lineStartMs,
                    endMs = lineStartMs + sweepDurationMs,
                    text = rawSegments[0]
                )
            )
        }

        val gapCount = rawSegments.size - 1
        val maxGapBudget = (sweepDurationMs * 0.08f).toLong()
        val gapMs = if (maxGapBudget >= gapCount) {
            (maxGapBudget / gapCount).coerceAtMost(MAX_INTER_WORD_GAP_MS)
        } else {
            0L
        }
        val activeWordBudgetMs = (sweepDurationMs - gapMs * gapCount)
            .coerceAtLeast(rawSegments.size.toLong())

        val weights = rawSegments.map { segment ->
            val trimmed = segment.trim()
            val alphaNumCount = trimmed.count { it.isLetterOrDigit() }
            val effectiveChars = if (alphaNumCount > 0) alphaNumCount else trimmed.length.coerceAtLeast(1)
            effectiveChars.toDouble() + 0.6
        }
        val totalWeight = weights.sum().coerceAtLeast(1.0)

        val durations = LongArray(rawSegments.size)
        var allocated = 0L
        for (i in rawSegments.indices) {
            if (i == rawSegments.lastIndex) {
                durations[i] = (activeWordBudgetMs - allocated).coerceAtLeast(1L)
            } else {
                val share = ((activeWordBudgetMs * (weights[i] / totalWeight)).roundToLong())
                    .coerceAtLeast(1L)
                val maxAllowed = (activeWordBudgetMs - allocated - (rawSegments.size - 1 - i)).coerceAtLeast(1L)
                val bounded = share.coerceAtMost(maxAllowed)
                durations[i] = bounded
                allocated += bounded
            }
        }

        val tokens = ArrayList<LyricWordToken>(rawSegments.size)
        var cursorMs = lineStartMs
        for (i in rawSegments.indices) {
            val wordStart = cursorMs
            val wordEnd = wordStart + durations[i]
            tokens.add(
                LyricWordToken(
                    startMs = wordStart,
                    endMs = wordEnd,
                    text = rawSegments[i]
                )
            )
            cursorMs = wordEnd + if (i < rawSegments.lastIndex) gapMs else 0L
        }
        return tokens
    }

    internal fun splitWordSegments(text: String): List<String> {
        val rawMatches = WORD_CHUNK_REGEX.findAll(text).map { it.value }.toList()
        if (rawMatches.isEmpty()) return emptyList()

        val result = ArrayList<String>(rawMatches.size)
        for (chunk in rawMatches) {
            val leadingSpaceEnd = chunk.indexOfFirst { !it.isWhitespace() }
            if (leadingSpaceEnd < 0) {
                result.add(chunk)
                continue
            }
            val trailingSpaceStart = chunk.indexOfLast { !it.isWhitespace() } + 1
            val leading = chunk.substring(0, leadingSpaceEnd)
            val core = chunk.substring(leadingSpaceEnd, trailingSpaceStart)
            val trailing = chunk.substring(trailingSpaceStart)

            val cjkCount = core.count { isCjkOrKanaOrHangul(it) }
            if (cjkCount >= 4 && cjkCount >= core.length / 2) {
                core.forEachIndexed { idx, ch ->
                    val prefix = if (idx == 0) leading else ""
                    val suffix = if (idx == core.lastIndex) trailing else ""
                    result.add("$prefix$ch$suffix")
                }
            } else {
                result.add(chunk)
            }
        }
        return result
    }

    private fun isCjkOrKanaOrHangul(ch: Char): Boolean {
        val block = Character.UnicodeBlock.of(ch)
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
            block == Character.UnicodeBlock.HIRAGANA ||
            block == Character.UnicodeBlock.KATAKANA ||
            block == Character.UnicodeBlock.HANGUL_SYLLABLES ||
            block == Character.UnicodeBlock.HANGUL_JAMO
    }
}
