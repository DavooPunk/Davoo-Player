package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.PlaybackPreferencesStore
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SonoraDatabase
import com.example.data.repository.AppUpdateChecker
import com.example.data.repository.AppUpdateInfo
import com.example.data.repository.UpdateCheckResult
import com.example.model.AudioFormat
import com.example.model.AudioSettings
import com.example.model.AudioTrack
import com.example.model.LyricLine
import com.example.model.LyricsData
import com.example.model.PlaylistSummary
import com.example.model.VisualizerDensity
import com.example.model.VisualizerPreferences
import com.example.model.VisualizerStyle
import com.example.playback.PlaybackUiState
import com.example.ui.components.CreditsBottomSheet
import com.example.ui.components.LyricsBottomSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NowPlayingTab
import com.example.ui.components.NowPlayingTabsOverlay
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.computeAnalogVuSegments
import com.example.ui.screens.computePlaylistDragAutoScrollDeltaPx
import com.example.ui.theme.SonoraTheme
import com.example.ui.viewmodel.SonoraViewModel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h900dp")
class Features224Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: SonoraDatabase

    private val baseTrack = AudioTrack(
        id = "track_224_1",
        contentUri = "content://media/external/audio/media/2241",
        title = "Signal Horizon",
        artist = "Davoo Quartet",
        album = "Calibration Sessions",
        albumId = 224L,
        albumArtUri = null,
        durationMs = 240_000L,
        format = AudioFormat.FLAC,
        mimeType = "audio/flac",
        sizeBytes = 36_000_000L,
        dateAddedSec = 1_710_000_000L,
        folderName = "HiRes"
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SonoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `analog vu visualizer always generates a single horizontal row without vertical stacking`() {
        val expectedCounts = mapOf(
            VisualizerDensity.LOW to 12,
            VisualizerDensity.MEDIUM to 18,
            VisualizerDensity.HIGH to 26
        )

        expectedCounts.forEach { (density, count) ->
            val segments = computeAnalogVuSegments(
                width = 900f,
                height = 120f,
                density = density,
                level = 0.65f,
                peakLevel = 0.85f
            )
            assertEquals("Segment count must match density $density", count, segments.size)
            assertEquals("All segments must share 1 single row top Y", 1, segments.map { it.top }.distinct().size)
            assertEquals("All segments must share 1 uniform row height", 1, segments.map { it.height }.distinct().size)
            assertTrue("Row height must remain compact inside canvas", segments.first().height in 6f..120f)
            assertTrue("Row must stay within bounds", segments.first().top >= 0f && (segments.first().top + segments.first().height) <= 120f)
            assertTrue("Segments must advance strictly left to right", segments.zipWithNext().all { (a, b) -> a.left + a.width < b.left })
            assertEquals(1, segments.count { it.isPeak })
            assertTrue(segments.any { it.isLit } && segments.any { !it.isLit })
        }

        assertTrue(computeAnalogVuSegments(0f, 100f, VisualizerDensity.MEDIUM, 0.5f, 0.5f).isEmpty())
    }

    @Test
    fun `visualizer supports all 7 styles and densities cleanly in NowPlayingScreen`() {
        var visualizerState by mutableStateOf(
            VisualizerPreferences(
                enabled = true,
                style = VisualizerStyle.ANALOG_VU,
                density = VisualizerDensity.MEDIUM
            )
        )
        val playbackState = PlaybackUiState(
            currentTrack = baseTrack,
            isPlaying = true,
            durationMs = baseTrack.durationMs
        )

        composeTestRule.setContent {
            SonoraTheme {
                NowPlayingScreen(
                    playbackState = playbackState,
                    audioSettings = AudioSettings(dynamicArtworkColors = false),
                    onCollapse = {},
                    onTogglePlayPause = {},
                    onSeekTo = {},
                    onSkipPrevious = {},
                    onSkipNext = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onOpenQueue = {},
                    onAddToPlaylist = {},
                    visualizerPreferences = visualizerState
                )
            }
        }

        VisualizerStyle.entries.forEach { style ->
            VisualizerDensity.entries.forEach { density ->
                visualizerState = visualizerState.copy(style = style, density = density)
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithTag("now_playing_audio_visualizer").assertIsDisplayed()
            }
        }
    }

    @Test
    fun `playlist edge auto scroll math scales progressively and respects scroll bounds`() {
        val topNear = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 120f,
            viewportHeightPx = 1000f,
            edgeZonePx = 200f,
            maxStepPx = 28f,
            canScrollBackward = true,
            canScrollForward = true
        )
        val topDeep = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 10f,
            viewportHeightPx = 1000f,
            edgeZonePx = 200f,
            maxStepPx = 28f,
            canScrollBackward = true,
            canScrollForward = true
        )
        assertTrue("Top edge must scroll backward (negative)", topNear < 0f && topDeep < topNear)

        val center = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 500f,
            viewportHeightPx = 1000f,
            edgeZonePx = 200f,
            maxStepPx = 28f,
            canScrollBackward = true,
            canScrollForward = true
        )
        assertEquals(0f, center, 0.001f)

        val bottomDeep = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 990f,
            viewportHeightPx = 1000f,
            edgeZonePx = 200f,
            maxStepPx = 28f,
            canScrollBackward = true,
            canScrollForward = true
        )
        assertTrue("Bottom edge must scroll forward (positive)", bottomDeep > 0f)

        val bottomNear = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 880f,
            viewportHeightPx = 1000f,
            edgeZonePx = 200f,
            maxStepPx = 28f,
            canScrollBackward = true,
            canScrollForward = true
        )
        assertTrue("Bottom edge speed must increase toward the edge", bottomDeep > bottomNear && bottomNear > 0f)

        val outsideTop = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 200f,
            viewportHeightPx = 1000f,
            edgeZonePx = 200f,
            maxStepPx = 28f,
            canScrollBackward = true,
            canScrollForward = true
        )
        val outsideBottom = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 800f,
            viewportHeightPx = 1000f,
            edgeZonePx = 200f,
            maxStepPx = 28f,
            canScrollBackward = true,
            canScrollForward = true
        )
        assertEquals("Leaving the top edge must stop scrolling", 0f, outsideTop, 0.001f)
        assertEquals("Leaving the bottom edge must stop scrolling", 0f, outsideBottom, 0.001f)

        val blockedBottom = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 990f,
            viewportHeightPx = 1000f,
            edgeZonePx = 200f,
            maxStepPx = 28f,
            canScrollBackward = true,
            canScrollForward = false
        )
        assertEquals(0f, blockedBottom, 0.001f)
    }

    @Test
    fun `playlist multi-item continuous drag reorders across multiple tracks and persists in Room`() = runTest {
        val pid = db.playlistDao().insertPlaylist(
            PlaylistEntity(name = "Live Queue", description = "Drag test", createdAt = 100L)
        )
        fun makeEntry(trackId: String, title: String, position: Int) = PlaylistTrackEntity(
            playlistId = pid,
            trackId = trackId,
            contentUri = "content://media/external/audio/media/$trackId",
            title = title,
            artist = baseTrack.artist,
            album = baseTrack.album,
            albumId = baseTrack.albumId,
            albumArtUri = null,
            durationMs = baseTrack.durationMs,
            formatName = baseTrack.format.name,
            mimeType = baseTrack.mimeType,
            sizeBytes = baseTrack.sizeBytes,
            folderName = baseTrack.folderName,
            isSafImported = false,
            position = position
        )
        val e1 = db.playlistDao().insertPlaylistTrack(makeEntry("t1", "Track A", 0))
        val e2 = db.playlistDao().insertPlaylistTrack(makeEntry("t2", "Track B", 1))
        val e3 = db.playlistDao().insertPlaylistTrack(makeEntry("t3", "Track C", 2))
        val e4 = db.playlistDao().insertPlaylistTrack(makeEntry("t1", "Track A", 3)) // repeated copy

        val initialTracks = listOf(
            baseTrack.copy(id = "t1", title = "Track A", playlistEntryId = e1),
            baseTrack.copy(id = "t2", title = "Track B", playlistEntryId = e2),
            baseTrack.copy(id = "t3", title = "Track C", playlistEntryId = e3),
            baseTrack.copy(id = "t1", title = "Track A", playlistEntryId = e4)
        )
        var playlistState by mutableStateOf(
            PlaylistSummary(id = pid, name = "Live Queue", description = "Drag test", createdAt = 100L, tracks = initialTracks)
        )

        composeTestRule.setContent {
            SonoraTheme {
                Box(modifier = Modifier.requiredSize(400.dp, 780.dp)) {
                    PlaylistDetailScreen(
                        playlist = playlistState,
                        allTracks = initialTracks,
                        playbackState = PlaybackUiState(),
                        onBack = {},
                        onPlayTracks = { _, _ -> },
                        onShuffleTracks = {},
                        onPlayNext = {},
                        onAddToQueue = {},
                        onAddToOtherPlaylist = {},
                        onAddSelectedTracks = { _, _, _ -> },
                        onRemoveTrack = { _, _ -> },
                        onMoveTrack = { _, from, to ->
                            val updated = playlistState.tracks.toMutableList()
                            if (from in updated.indices && to in updated.indices) {
                                val item = updated.removeAt(from)
                                updated.add(to, item)
                                playlistState = playlistState.copy(tracks = updated)
                            }
                        },
                        onUpdatePlaylist = { _, _, _ -> },
                        onDeletePlaylist = {},
                        bottomContentPadding = PaddingValues(0.dp)
                    )
                }
            }
        }

        // Handles must be hidden outside selection mode
        composeTestRule.onAllNodesWithTag("playlist_reorder_handle_$e4").assertCountEquals(0)

        // Enter selection mode by long-pressing repeated last entry (index 3)
        composeTestRule.onNodeWithTag("playlist_detail_lazy_column")
            .performScrollToNode(hasTestTag("track_row_$e4"))
        composeTestRule.onNodeWithTag("track_row_$e4").performTouchInput {
            longClick(durationMillis = 800L)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("playlist_detail_lazy_column")
            .performScrollToNode(hasTestTag("playlist_reorder_handle_$e4"))
        composeTestRule.onNodeWithTag("playlist_reorder_handle_$e4").assertIsDisplayed()

        // Continuous upward drag across multiple items (from bottom index 3 to top index 0)
        composeTestRule.onNodeWithTag("playlist_reorder_handle_$e4").performTouchInput {
            val start = center
            down(start)
            moveTo(start.copy(y = start.y - 280.dp.toPx()), delayMillis = 320L)
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals(
            "Repeated entry should move to index 0 while leaving original t1 intact",
            listOf(e4, e1, e2, e3),
            playlistState.tracks.mapNotNull { it.playlistEntryId }
        )

        // Verify Room DAO reorderTrack persists the exact step sequence accurately
        db.playlistDao().reorderTrack(pid, 3, 2)
        db.playlistDao().reorderTrack(pid, 2, 1)
        db.playlistDao().reorderTrack(pid, 1, 0)
        val persistedEntries = db.playlistDao().getEntriesOrdered(pid)
        assertEquals(listOf(e4, e1, e2, e3), persistedEntries.map { it.entryId })
        assertEquals(listOf(0, 1, 2, 3), persistedEntries.map { it.position })
    }

    @Test
    fun `update checker parses web redirect fallback and automatic rules retry after error without suppressing alerts`() {
        val newer = AppUpdateChecker.parseWebRedirectUrl(
            resolvedUrl = "https://github.com/DavooPunk/Davoo-Player/releases/tag/v2.2.5",
            currentVersion = "2.2.4",
            fallbackReleasesUrl = "https://github.com/DavooPunk/Davoo-Player/releases"
        )
        assertTrue(newer is UpdateCheckResult.UpdateAvailable)
        assertEquals("2.2.5", (newer as UpdateCheckResult.UpdateAvailable).info.latestVersion)

        val same = AppUpdateChecker.parseWebRedirectUrl(
            resolvedUrl = "https://github.com/DavooPunk/Davoo-Player/releases/tag/v2.2.4",
            currentVersion = "2.2.4",
            fallbackReleasesUrl = "https://github.com/DavooPunk/Davoo-Player/releases"
        )
        assertTrue(same is UpdateCheckResult.UpToDate)

        assertNull(
            AppUpdateChecker.parseWebRedirectUrl(
                resolvedUrl = "https://github.com/DavooPunk/Davoo-Player/releases",
                currentVersion = "2.2.4",
                fallbackReleasesUrl = "https://github.com/DavooPunk/Davoo-Player/releases"
            )
        )

        // Startup with autoCheckEnabled triggers automatic check even if not manual
        assertTrue(
            SonoraViewModel.UpdateCheckRules.shouldTriggerAutomaticUpdateCheck(
                autoCheckEnabled = true,
                isChecking = false,
                repoConfigured = true,
                nowMs = 100_000L,
                lastSuccessfulCheckMs = 0L,
                lastAttemptInSessionMs = 0L,
                forceImmediate = false
            )
        )
        assertFalse(
            SonoraViewModel.UpdateCheckRules.shouldTriggerAutomaticUpdateCheck(
                autoCheckEnabled = true,
                isChecking = false,
                repoConfigured = true,
                nowMs = AppUpdateChecker.PERIODIC_INTERVAL_MS + 200_000L,
                lastSuccessfulCheckMs = 200_000L + 1L,
                lastAttemptInSessionMs = 0L,
                forceImmediate = false
            )
        )
        assertTrue(
            SonoraViewModel.UpdateCheckRules.shouldTriggerAutomaticUpdateCheck(
                autoCheckEnabled = true,
                isChecking = false,
                repoConfigured = true,
                nowMs = AppUpdateChecker.PERIODIC_INTERVAL_MS + 200_000L,
                lastSuccessfulCheckMs = 200_000L,
                lastAttemptInSessionMs = 0L,
                forceImmediate = false
            )
        )

        // Error result MUST NOT persist successful check timestamp (allows retry on next foreground resume)
        val errorDecision = SonoraViewModel.UpdateCheckRules.evaluateAutomaticOrManualUpdateResult(
            result = UpdateCheckResult.Error("HTTP 403"),
            manual = false,
            lastNotifiedVersion = "",
            dismissedInSession = null
        )
        assertFalse(errorDecision.persistSuccessfulCheckTimestamp)
        assertFalse(errorDecision.shouldNotify)

        // Cooldown prevents instant spam within 30s, then allows automatic retry afterward
        assertFalse(
            SonoraViewModel.UpdateCheckRules.shouldTriggerAutomaticUpdateCheck(
                autoCheckEnabled = true,
                isChecking = false,
                repoConfigured = true,
                nowMs = 110_000L,
                lastSuccessfulCheckMs = 0L,
                lastAttemptInSessionMs = 100_000L,
                forceImmediate = false
            )
        )
        assertTrue(
            SonoraViewModel.UpdateCheckRules.shouldTriggerAutomaticUpdateCheck(
                autoCheckEnabled = true,
                isChecking = false,
                repoConfigured = true,
                nowMs = 140_000L,
                lastSuccessfulCheckMs = 0L,
                lastAttemptInSessionMs = 100_000L,
                forceImmediate = false
            )
        )

        // Automatic UpdateAvailable triggers both notification and dialog on first detection
        val info = AppUpdateInfo(
            latestVersion = "2.2.5",
            releaseUrl = "https://github.com/DavooPunk/Davoo-Player/releases/tag/v2.2.5",
            releaseNotes = "Nueva versión"
        )
        val autoAlertDecision = SonoraViewModel.UpdateCheckRules.evaluateAutomaticOrManualUpdateResult(
            result = UpdateCheckResult.UpdateAvailable(info),
            manual = false,
            lastNotifiedVersion = "",
            dismissedInSession = null
        )
        assertTrue(autoAlertDecision.persistSuccessfulCheckTimestamp)
        assertTrue(autoAlertDecision.shouldNotify)
        assertEquals(info, autoAlertDecision.dialogUpdate)

        // Subsequent automatic check skips duplicate notification once recorded
        val repeatDecision = SonoraViewModel.UpdateCheckRules.evaluateAutomaticOrManualUpdateResult(
            result = UpdateCheckResult.UpdateAvailable(info),
            manual = false,
            lastNotifiedVersion = "2.2.5",
            dismissedInSession = "2.2.5"
        )
        assertFalse(repeatDecision.shouldNotify)
        assertNull(repeatDecision.dialogUpdate)
    }

    @Test
    fun `lyrics sheet and overlay preserve displayMode and scrolled position across state restoration and rotation`() {
        val stateRestorationTester = StateRestorationTester(composeTestRule)
        val lyrics = LyricsData(
            lines = (1..36).map { idx ->
                LyricLine(
                    timestampMs = null,
                    text = "Original line number $idx",
                    secondaryText = "Línea traducida número $idx"
                )
            },
            isSynced = false,
            sourceLabel = "LRCLIB",
            hasEmbeddedTranslation = true
        )
        var isLandscape by mutableStateOf(false)

        stateRestorationTester.setContent {
            SonoraTheme {
                Box(
                    modifier = Modifier.requiredSize(
                        width = if (isLandscape) 820.dp else 400.dp,
                        height = if (isLandscape) 400.dp else 780.dp
                    )
                ) {
                    LyricsBottomSheet(
                        track = baseTrack,
                        lyrics = lyrics,
                        isLoading = false,
                        positionMs = 0L,
                        onSeekTo = {},
                        onPickLrcFile = {},
                        onDismiss = {},
                        landscapeLyricsEnabled = true
                    )
                }
            }
        }

        // Switch display mode to ORIGINAL, close menu, and scroll deep down in the lyrics list
        composeTestRule.onNodeWithTag("lyrics_translate_menu_button").performClick()
        composeTestRule.onNodeWithTag("lyrics_mode_ORIGINAL").performClick()
        composeTestRule.onNodeWithTag("lyrics_translate_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("spotify_lyrics_list").performScrollToIndex(24)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Original line number 25").assertIsDisplayed()

        // Simulate Activity recreation + orientation change from portrait to landscape split layout
        isLandscape = true
        stateRestorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("landscape_lyrics_split_layout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("spotify_lyrics_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("Original line number 25").assertIsDisplayed()
        // Translated secondary line stays hidden because displayMode remained ORIGINAL across rotation
        composeTestRule.onAllNodesWithTag("spotify_lyrics_bottom_bar").assertCountEquals(1)
        composeTestRule.onNodeWithText("Línea traducida número 25").assertDoesNotExist()
    }

    @Test
    fun `nowPlayingTabsOverlay keeps lyrics scroll and landscape split layout across rotation`() {
        val stateRestorationTester = StateRestorationTester(composeTestRule)
        val lyrics = LyricsData(
            lines = (1..30).map { idx ->
                LyricLine(timestampMs = null, text = "Overlay verse $idx")
            },
            isSynced = false,
            sourceLabel = "NetEase"
        )
        var isLandscape by mutableStateOf(false)

        stateRestorationTester.setContent {
            SonoraTheme {
                Box(
                    modifier = Modifier.requiredSize(
                        width = if (isLandscape) 820.dp else 400.dp,
                        height = if (isLandscape) 400.dp else 780.dp
                    )
                ) {
                    NowPlayingTabsOverlay(
                        track = baseTrack,
                        activeTab = NowPlayingTab.LYRICS,
                        onSelectTab = {},
                        onCollapse = {},
                        playbackState = PlaybackUiState(currentTrack = baseTrack, isPlaying = false),
                        onTogglePlayPause = {},
                        onSelectQueueIndex = {},
                        onRemoveQueueIndex = {},
                        onMoveQueueItem = { _, _ -> },
                        lyrics = lyrics,
                        isLoadingLyrics = false,
                        onSeekTo = {},
                        onPickLrcFile = {},
                        metadata = null,
                        isLoadingMetadata = false,
                        landscapeLyricsEnabled = true
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("spotify_lyrics_list").performScrollToIndex(20)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Overlay verse 21").assertIsDisplayed()

        isLandscape = true
        stateRestorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("landscape_lyrics_split_layout").assertIsDisplayed()
        composeTestRule.onNodeWithText("Overlay verse 21").assertIsDisplayed()
    }

    @Test
    fun `in-app changelog lists v2_2_4 as current release`() {
        composeTestRule.setContent {
            SonoraTheme {
                CreditsBottomSheet(onDismiss = {})
            }
        }

        composeTestRule.onNodeWithTag("about_tab_changelog").performClick()
        composeTestRule.onNodeWithText("v2.2.4").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Actual").assertIsDisplayed()
    }

    @Test
    fun `visualizer preferences safely fall back to bars on unknown style`() {
        val prefsStore = PlaybackPreferencesStore(context)
        context.getSharedPreferences("sonora_audio_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString(
                "visualizer_preferences_json",
                """{"enabled":true,"styleName":"UNKNOWN_V225","densityName":"MEDIUM","colorModeName":"DYNAMIC_ARTWORK"}"""
            )
            .commit()
        val loaded = prefsStore.loadVisualizerPreferences()
        assertNotNull(loaded)
        assertEquals(VisualizerStyle.BARS, loaded.style)
    }

    @Test
    fun `statistics screen bounds sit cleanly above floating mini player without cutting bottom card`() {
        val sampleTracks = (1..12).map { index ->
            baseTrack.copy(
                id = "stat_$index",
                contentUri = "content://media/external/audio/media/${3000 + index}",
                title = "Activity Track $index"
            )
        }
        val history = sampleTracks.mapIndexed { idx, track ->
            PlayHistoryEntity(
                id = idx.toLong() + 1L,
                trackId = track.id,
                playedAt = System.currentTimeMillis() - idx * 60_000L
            )
        }
        val playbackState = PlaybackUiState(
            currentTrack = sampleTracks.first(),
            isPlaying = true,
            positionMs = 15_000L,
            durationMs = 240_000L
        )

        composeTestRule.setContent {
            SonoraTheme {
                Box(modifier = Modifier.requiredSize(360.dp, 740.dp)) {
                    Scaffold(
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                MiniPlayerBar(
                                    playbackState = playbackState,
                                    onOpenNowPlaying = {},
                                    onTogglePlayPause = {},
                                    onSkipNext = {},
                                    modifier = Modifier
                                        .widthIn(max = 680.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                                NavigationBar(modifier = Modifier.fillMaxWidth()) {
                                    NavigationBarItem(
                                        selected = true,
                                        onClick = {},
                                        icon = {},
                                        label = { Text("Actividad") }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    top = innerPadding.calculateTopPadding(),
                                    bottom = innerPadding.calculateBottomPadding()
                                )
                        ) {
                            StatisticsScreen(
                                allTracks = sampleTracks,
                                favoriteTracks = sampleTracks,
                                playHistory = history,
                                playbackState = playbackState,
                                onPlayTracks = { _, _ -> },
                                onPlayNext = {},
                                onAddToQueue = {},
                                onAddToPlaylist = {},
                                onToggleFavorite = {},
                                onShowLyrics = {},
                                onEditTags = {},
                                onShowMetadata = {},
                                onClearHistory = {},
                                bottomContentPadding = PaddingValues(0.dp)
                            )
                        }
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        val listBounds = composeTestRule.onNodeWithTag("statistics_track_list").getUnclippedBoundsInRoot()
        val miniBarBounds = composeTestRule.onNodeWithTag("mini_player_bar").getUnclippedBoundsInRoot()

        assertTrue(
            "Statistics track list bottom (${listBounds.bottom}) must not cross under floating bar top (${miniBarBounds.top})",
            listBounds.bottom <= miniBarBounds.top + 1.dp
        )
        assertTrue(
            "Floating mini player bar must keep a positive height and stay inside root bounds",
            (miniBarBounds.bottom - miniBarBounds.top) >= 56.dp && miniBarBounds.bottom < 740.dp
        )

        composeTestRule.onNodeWithTag("statistics_track_list").performScrollToIndex(sampleTracks.lastIndex)
        composeTestRule.waitForIdle()
        val lastRowBounds = composeTestRule.onNodeWithTag("track_row_${sampleTracks.last().id}").getUnclippedBoundsInRoot()
        assertTrue(
            "Scrolled last card (${lastRowBounds.bottom}) must remain completely above floating mini bar (${miniBarBounds.top})",
            lastRowBounds.bottom <= miniBarBounds.top + 1.dp
        )
    }

    @Test
    fun `playlist drag follows finger directly, halts auto-scroll immediately when leaving bottom edge, and settles cleanly`() = runTest {
        val pid = db.playlistDao().insertPlaylist(
            PlaylistEntity(name = "Long Drag Queue", description = "Auto-scroll brake test", createdAt = 200L)
        )
        val createdTracks = (1..16).map { index ->
            val entity = PlaylistTrackEntity(
                playlistId = pid,
                trackId = "long_t_$index",
                contentUri = "content://media/external/audio/media/${4000 + index}",
                title = "Long Track $index",
                artist = baseTrack.artist,
                album = baseTrack.album,
                albumId = baseTrack.albumId,
                albumArtUri = null,
                durationMs = baseTrack.durationMs,
                formatName = baseTrack.format.name,
                mimeType = baseTrack.mimeType,
                sizeBytes = baseTrack.sizeBytes,
                folderName = baseTrack.folderName,
                isSafImported = false,
                position = index - 1
            )
            val entryId = db.playlistDao().insertPlaylistTrack(entity)
            baseTrack.copy(
                id = entity.trackId,
                title = entity.title,
                playlistEntryId = entryId
            )
        }
        var playlistState by mutableStateOf(
            PlaylistSummary(
                id = pid,
                name = "Long Drag Queue",
                description = "Auto-scroll brake test",
                createdAt = 200L,
                tracks = createdTracks
            )
        )

        composeTestRule.setContent {
            SonoraTheme {
                Box(modifier = Modifier.requiredSize(400.dp, 780.dp)) {
                    PlaylistDetailScreen(
                        playlist = playlistState,
                        allTracks = createdTracks,
                        playbackState = PlaybackUiState(),
                        onBack = {},
                        onPlayTracks = { _, _ -> },
                        onShuffleTracks = {},
                        onPlayNext = {},
                        onAddToQueue = {},
                        onAddToOtherPlaylist = {},
                        onAddSelectedTracks = { _, _, _ -> },
                        onRemoveTrack = { _, _ -> },
                        onMoveTrack = { _, from, to ->
                            val updated = playlistState.tracks.toMutableList()
                            if (from in updated.indices && to in updated.indices) {
                                val item = updated.removeAt(from)
                                updated.add(to, item)
                                playlistState = playlistState.copy(tracks = updated)
                            }
                        },
                        onUpdatePlaylist = { _, _, _ -> },
                        onDeletePlaylist = {},
                        bottomContentPadding = PaddingValues(0.dp)
                    )
                }
            }
        }

        val firstEntry = createdTracks.first()
        val firstEntryId = firstEntry.playlistEntryId ?: error("Missing entryId")
        composeTestRule.onNodeWithTag("playlist_detail_lazy_column")
            .performScrollToNode(hasTestTag("track_row_$firstEntryId"))
        composeTestRule.onNodeWithTag("track_row_$firstEntryId").performTouchInput {
            longClick(durationMillis = 800L)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("playlist_reorder_handle_$firstEntryId").assertIsDisplayed()

        val listBounds = composeTestRule.onNodeWithTag("playlist_detail_lazy_column").getUnclippedBoundsInRoot()
        val handleBounds = composeTestRule.onNodeWithTag("playlist_reorder_handle_$firstEntryId").getUnclippedBoundsInRoot()

        // Drag the first item straight into the bottom auto-scroll zone, hold briefly to scroll down,
        // then pull back up into the safe middle zone and verify auto-scroll stops and tracks move upward.
        composeTestRule.onNodeWithTag("playlist_reorder_handle_$firstEntryId").performTouchInput {
            val start = center
            val handleMidY = (handleBounds.top + handleBounds.bottom) / 2f
            val deltaToBottomEdge = (listBounds.bottom - handleMidY - 20.dp).toPx().coerceAtLeast(120f)
            val bottomHold = start.copy(y = start.y + deltaToBottomEdge)
            val safeMiddle = bottomHold.copy(y = bottomHold.y - 160.dp.toPx())
            down(start)
            moveTo(bottomHold, delayMillis = 220L)
            advanceEventTime(260L)
            moveTo(safeMiddle, delayMillis = 160L)
            advanceEventTime(180L)
            up()
        }
        composeTestRule.waitForIdle()

        val movedIndexAfterPullBack = playlistState.tracks.indexOfFirst { it.playlistEntryId == firstEntryId }
        assertTrue(
            "Track should move down during edge scroll and stop cleanly without sticking at the bottom (index=$movedIndexAfterPullBack)",
            movedIndexAfterPullBack in 1 until createdTracks.lastIndex
        )

        val snapshotAfterRelease = playlistState.tracks.mapNotNull { it.playlistEntryId }
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()
        assertEquals(
            "Playlist order must remain completely frozen after finger release",
            snapshotAfterRelease,
            playlistState.tracks.mapNotNull { it.playlistEntryId }
        )

        // Check NaN safety and zero auto-scroll in neutral middle zone
        assertEquals(
            0f,
            computePlaylistDragAutoScrollDeltaPx(
                pointerYInViewport = Float.NaN,
                viewportHeightPx = 1000f,
                edgeZonePx = 160f,
                maxStepPx = 28f,
                canScrollBackward = true,
                canScrollForward = true
            ),
            0.001f
        )
    }
}
