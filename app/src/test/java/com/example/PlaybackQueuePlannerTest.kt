package com.example

import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.playback.PlaybackCategory
import com.example.playback.PlaybackCategoryContext
import com.example.playback.PlaybackCategoryType
import com.example.playback.PlaybackQueuePlanner
import com.example.playback.PlaybackShuffleMode
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackQueuePlannerTest {
    private val firstAlbum = listOf(track("a1", "Album A"), track("a2", "Album A"))
    private val secondAlbum = listOf(track("b1", "Album B"), track("b2", "Album B"))
    private val categories = listOf(
        PlaybackCategory("a", "Album A", firstAlbum),
        PlaybackCategory("b", "Album B", secondAlbum)
    )

    @Test
    fun normalModeKeepsCategoriesOrderedAndStartsAtSelectedTrack() {
        val plan = plan(PlaybackShuffleMode.OFF, secondAlbum, 1)

        assertEquals(listOf("a1", "a2", "b1", "b2"), plan.tracks.map { it.id })
        assertEquals(3, plan.startIndex)
    }

    @Test
    fun categoryShuffleKeepsEachAlbumTogetherAndSelectedAlbumFirst() {
        val plan = plan(PlaybackShuffleMode.CATEGORIES, secondAlbum, 0)

        assertEquals(listOf("b", "b", "a", "a"), plan.categoryIdByTrackIndex)
        assertEquals("b", plan.categoryOrder.first())
        assertEquals(0, plan.startIndex)
    }

    @Test
    fun songsShuffleStaysInsideTheSelectedAlbumAndStartsWithTheChosenTrack() {
        val plan = plan(PlaybackShuffleMode.SONGS, secondAlbum, 1)

        assertEquals("b2", plan.tracks[plan.startIndex].id)
        assertEquals(listOf("a", "a", "b", "b"), plan.categoryIdByTrackIndex)
        assertEquals(setOf("a1", "a2", "b1", "b2"), plan.tracks.map { it.id }.toSet())
    }

    @Test
    fun songsAndCategoriesShuffleKeepsTheSelectedTrackAtTheStart() {
        val plan = plan(PlaybackShuffleMode.SONGS_AND_CATEGORIES, secondAlbum, 1)

        assertEquals("b2", plan.tracks[plan.startIndex].id)
        assertEquals("b", plan.categoryIdByTrackIndex[plan.startIndex])
        assertEquals(listOf("b", "b", "a", "a"), plan.categoryIdByTrackIndex)
    }

    @Test
    fun shuffleAllUsesTheLibraryAndStartsWithTheChosenTrack() {
        val library = firstAlbum + secondAlbum + track("c1", "Album C")
        val plan = PlaybackQueuePlanner.create(
            initialTracks = secondAlbum,
            initialTrackIndex = 0,
            context = context("b"),
            shuffleMode = PlaybackShuffleMode.ALL,
            libraryTracks = library,
            random = Random(4)
        )

        assertEquals("b1", plan.tracks.first().id)
        assertEquals(library.map { it.id }.toSet(), plan.tracks.map { it.id }.toSet())
        assertTrue(plan.tracks.size == library.size)
    }

    private fun plan(
        mode: PlaybackShuffleMode,
        tracks: List<AudioTrack>,
        startIndex: Int
    ) = PlaybackQueuePlanner.create(
        initialTracks = tracks,
        initialTrackIndex = startIndex,
        context = context("b"),
        shuffleMode = mode,
        random = Random(4)
    )

    private fun context(selectedId: String) = PlaybackCategoryContext(
        type = PlaybackCategoryType.ARTIST_ALBUM,
        categories = categories,
        selectedCategoryId = selectedId
    )

    private fun track(id: String, album: String) = AudioTrack(
        id = id,
        contentUri = "content://media/$id",
        title = id,
        artist = "Artist",
        album = album,
        albumId = 1L,
        albumArtUri = null,
        durationMs = 1000L,
        format = AudioFormat.MP3,
        mimeType = "audio/mpeg",
        sizeBytes = 1000L,
        dateAddedSec = 1L,
        folderName = "Music"
    )
}
