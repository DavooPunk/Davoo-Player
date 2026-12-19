package com.example.playback

import com.example.R
import com.example.model.AudioTrack
import kotlin.random.Random

enum class PlaybackShuffleMode(val badgeRes: Int) {
    OFF(0),
    ALL(R.string.shuffle_badge_all),
    SONGS(R.string.shuffle_badge_songs),
    CATEGORIES(R.string.shuffle_badge_categories),
    SONGS_AND_CATEGORIES(R.string.shuffle_badge_songs_and_categories)
}

enum class PlaybackCategoryType {
    ALBUM,
    ARTIST_ALBUM,
    FOLDER,
    GENRE,
    PLAYLIST
}

data class PlaybackCategory(
    val id: String,
    val title: String,
    val tracks: List<AudioTrack>
)

data class PlaybackCategoryContext(
    val type: PlaybackCategoryType,
    val categories: List<PlaybackCategory>,
    val selectedCategoryId: String
)

fun createPlaybackCategoryContext(
    type: PlaybackCategoryType,
    categories: List<PlaybackCategory>,
    selectedTracks: List<AudioTrack>,
    preferredCategoryId: String? = null
): PlaybackCategoryContext? {
    val available = categories.filter { it.tracks.isNotEmpty() }.distinctBy { it.id }
    if (available.isEmpty()) return null
    val selectedIds = selectedTracks.mapTo(HashSet()) { it.id }
    val selectedCategory = preferredCategoryId?.takeIf { id -> available.any { it.id == id } }
        ?: available.firstOrNull { category -> category.tracks.any { it.id in selectedIds } }?.id
        ?: available.first().id
    return PlaybackCategoryContext(type, available, selectedCategory)
}

fun orderTracksByDiscAndTrack(tracks: List<AudioTrack>): List<AudioTrack> =
    tracks.sortedWith(
        compareBy<AudioTrack> { it.discNumber.coerceAtLeast(1) }
            .thenBy { it.trackNumber.takeIf { number -> number > 0 } ?: Int.MAX_VALUE }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    )

data class PlaybackQueuePlan(
    val tracks: List<AudioTrack>,
    val startIndex: Int,
    val categoryOrder: List<String>,
    val categoryIdByTrackIndex: List<String>
)

internal enum class PlaybackQueueEndAction { STOP, APPEND_WINDOW, RANDOM_CATEGORY }

object PlaybackQueuePlanner {
    internal fun onQueueEnded(
        mode: PlaybackShuffleMode,
        playWhenReady: Boolean,
        repeatEnabled: Boolean,
        stopAfterCurrent: Boolean,
        hasUnloadedTracks: Boolean
    ): PlaybackQueueEndAction = when {
        !playWhenReady || repeatEnabled || stopAfterCurrent -> PlaybackQueueEndAction.STOP
        hasUnloadedTracks -> PlaybackQueueEndAction.APPEND_WINDOW
        mode == PlaybackShuffleMode.CATEGORIES ||
            mode == PlaybackShuffleMode.SONGS_AND_CATEGORIES -> PlaybackQueueEndAction.RANDOM_CATEGORY
        else -> PlaybackQueueEndAction.STOP
    }

    fun randomNextCategory(
        categoryOrder: List<String>,
        currentId: String,
        random: Random = Random.Default
    ): String? = categoryOrder.distinct().filter { it != currentId }.randomOrNull(random)

    fun create(
        initialTracks: List<AudioTrack>,
        initialTrackIndex: Int,
        context: PlaybackCategoryContext?,
        shuffleMode: PlaybackShuffleMode,
        libraryTracks: List<AudioTrack> = initialTracks,
        random: Random = Random.Default
    ): PlaybackQueuePlan {
        val selectedTrack = initialTracks.getOrNull(initialTrackIndex)
        val categories = context?.categories
            ?.filter { it.tracks.isNotEmpty() }
            ?.distinctBy { it.id }
            .orEmpty()
        val categoryList = if (categories.isNotEmpty()) {
            categories
        } else {
            listOf(
                PlaybackCategory(
                    id = context?.selectedCategoryId ?: "current",
                    title = selectedTrack?.album?.takeIf(String::isNotBlank).orEmpty(),
                    tracks = initialTracks
                )
            )
        }
        val trackIdToCategoryId = HashMap<String, String>()
        categoryList.forEach { category ->
            category.tracks.forEach { track ->
                trackIdToCategoryId.putIfAbsent(track.id, category.id)
            }
        }
        val selectedCategoryId = context?.selectedCategoryId
            ?.takeIf { id ->
                val category = categoryList.firstOrNull { it.id == id }
                category != null && (selectedTrack == null || category.tracks.any { it.id == selectedTrack.id })
            }
            ?: selectedTrack?.let { trackIdToCategoryId[it.id] }
            ?: categoryList.first().id

        if (shuffleMode == PlaybackShuffleMode.ALL) {
            val candidates = (libraryTracks + listOfNotNull(selectedTrack)).distinctBy { it.id }
            val shuffled = candidates.shuffled(random)
            val ordered = if (selectedTrack == null) shuffled else {
                listOf(selectedTrack) + shuffled.filterNot { it.id == selectedTrack.id }
            }
            return PlaybackQueuePlan(
                tracks = ordered,
                startIndex = 0,
                categoryOrder = categoryList.map { it.id },
                categoryIdByTrackIndex = ordered.map { track ->
                    trackIdToCategoryId[track.id] ?: selectedCategoryId
                }
            )
        }

        var orderedCategories = categoryList
        when (shuffleMode) {
            PlaybackShuffleMode.CATEGORIES,
            PlaybackShuffleMode.SONGS_AND_CATEGORIES -> {
                val selected = categoryList.first { it.id == selectedCategoryId }
                orderedCategories = listOf(selected) + categoryList
                    .filterNot { it.id == selectedCategoryId }
                    .shuffled(random)
            }
            else -> Unit
        }

        val orderedTracks = mutableListOf<AudioTrack>()
        val categoryIds = mutableListOf<String>()
        val tracksByCategory = orderedCategories.associate { category ->
            val shouldShuffle = shuffleMode == PlaybackShuffleMode.SONGS_AND_CATEGORIES ||
                shuffleMode == PlaybackShuffleMode.SONGS
            val shuffled = if (shouldShuffle) category.tracks.shuffled(random) else category.tracks
            val selectedFirst = selectedTrack?.takeIf {
                shouldShuffle && category.id == selectedCategoryId &&
                    shuffled.any { candidate -> candidate.id == it.id }
            }
            category.id to if (selectedFirst == null) shuffled else {
                listOf(selectedFirst) + shuffled.filterNot { it.id == selectedFirst.id }
            }
        }
        orderedCategories.forEach { category ->
            val tracks = tracksByCategory.getValue(category.id)
            orderedTracks += tracks
            repeat(tracks.size) { categoryIds += category.id }
        }

        val selectedCategoryStart = orderedCategories
            .takeWhile { it.id != selectedCategoryId }
            .sumOf { it.tracks.size }
        val selectedCategoryTracks = tracksByCategory.getValue(selectedCategoryId)
        val selectedTrackOffset = if (
            shuffleMode == PlaybackShuffleMode.SONGS ||
            shuffleMode == PlaybackShuffleMode.SONGS_AND_CATEGORIES
        ) {
            0
        } else selectedTrack?.let { track ->
            selectedCategoryTracks.indexOfFirst { it.id == track.id }.takeIf { it >= 0 }
        } ?: 0
        val startIndex = (selectedCategoryStart + selectedTrackOffset)
            .coerceIn(0, orderedTracks.lastIndex.coerceAtLeast(0))

        return PlaybackQueuePlan(
            tracks = orderedTracks,
            startIndex = startIndex,
            categoryOrder = orderedCategories.map { it.id },
            categoryIdByTrackIndex = categoryIds
        )
    }
}
