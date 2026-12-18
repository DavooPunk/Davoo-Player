package com.example.data.local

import androidx.compose.runtime.Immutable
import com.example.R
import com.example.model.AudioTrack
import java.util.Calendar

enum class StatisticsPeriod(val labelRes: Int) {
    SEVEN_DAYS(R.string.statistics_period_week),
    ONE_MONTH(R.string.statistics_period_month),
    TWELVE_MONTHS(R.string.statistics_period_year),
    ALL_TIME(R.string.statistics_period_all_time)
}

enum class StatisticsSection(val labelRes: Int) {
    TOP_TRACKS(R.string.statistics_section_top_tracks),
    FAVORITES(R.string.statistics_section_favorites),
    HISTORY(R.string.statistics_section_history)
}

@Immutable
data class LocalTopTrack(
    val track: AudioTrack,
    val playCount: Int,
    val lastPlayedAt: Long
)

@Immutable
data class LocalHistoryTrack(
    val eventId: Long,
    val playedAt: Long,
    val track: AudioTrack
)

object LocalStatistics {
    fun topTracks(
        history: List<PlayHistoryEntity>,
        tracks: List<AudioTrack>,
        period: StatisticsPeriod,
        nowMs: Long = System.currentTimeMillis()
    ): List<LocalTopTrack> {
        val trackById = tracks.associateBy { it.id }
        return filteredHistory(history, period, nowMs)
            .groupBy { it.trackId }
            .mapNotNull { (trackId, events) ->
                val track = trackById[trackId] ?: return@mapNotNull null
                LocalTopTrack(
                    track = track,
                    playCount = events.size,
                    lastPlayedAt = events.maxOf { it.playedAt }
                )
            }
            .sortedWith(
                compareByDescending<LocalTopTrack> { it.playCount }
                    .thenByDescending { it.lastPlayedAt }
                    .thenBy { it.track.title.lowercase() }
            )
    }

    fun history(
        history: List<PlayHistoryEntity>,
        tracks: List<AudioTrack>,
        period: StatisticsPeriod,
        nowMs: Long = System.currentTimeMillis()
    ): List<LocalHistoryTrack> {
        val trackById = tracks.associateBy { it.id }
        return filteredHistory(history, period, nowMs)
            .sortedWith(compareByDescending<PlayHistoryEntity> { it.playedAt }.thenByDescending { it.id })
            .mapNotNull { event ->
            val track = trackById[event.trackId] ?: return@mapNotNull null
            LocalHistoryTrack(event.id, event.playedAt, track)
        }
    }

    private fun filteredHistory(
        history: List<PlayHistoryEntity>,
        period: StatisticsPeriod,
        nowMs: Long
    ): List<PlayHistoryEntity> {
        val cutoff = period.cutoffMs(nowMs)
        return history.filter { event ->
            event.playedAt <= nowMs && (cutoff == null || event.playedAt >= cutoff)
        }
    }

    private fun StatisticsPeriod.cutoffMs(nowMs: Long): Long? {
        if (this == StatisticsPeriod.ALL_TIME) return null
        val calendar = Calendar.getInstance().apply { timeInMillis = nowMs }
        when (this) {
            StatisticsPeriod.SEVEN_DAYS -> calendar.add(Calendar.DAY_OF_YEAR, -7)
            StatisticsPeriod.ONE_MONTH -> calendar.add(Calendar.MONTH, -1)
            StatisticsPeriod.TWELVE_MONTHS -> calendar.add(Calendar.MONTH, -12)
            StatisticsPeriod.ALL_TIME -> return null
        }
        return calendar.timeInMillis
    }
}
