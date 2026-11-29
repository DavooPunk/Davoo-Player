package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.core.graphics.ColorUtils
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.LyricsDisplayMode
import com.example.data.local.PlaybackPreferencesStore
import com.example.data.local.SonoraBackupManager
import com.example.data.local.SonoraDatabase
import com.example.data.repository.AudioTagParsers
import com.example.data.repository.DeviceMusicScanner
import com.example.data.repository.MusicRepository
import com.example.model.ArtistSplitSettings
import com.example.model.ArtistSplitter
import com.example.model.AudioFormat
import com.example.model.AudioTechSpecs
import com.example.model.AudioTrack
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.ai.TranslationEngine
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioSettings
import com.example.model.KaraokeWordInterpolator
import com.example.playback.PlaybackPositionState
import com.example.playback.PlaybackUiState
import com.example.ui.components.LyricsBottomSheet
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ArtworkColorExtractor
import com.example.ui.theme.SonoraTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import com.example.data.repository.ChainedOnlineLyricsFetcher
import com.example.data.repository.LrcLibLyricsFetcher
import com.example.data.repository.NetEaseLyricsProvider
import com.example.data.repository.OnlineLyricsCandidate
import com.example.data.repository.QqMusicLyricsProvider
import com.example.data.local.TrackLyricsEntity
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Features220Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: SonoraDatabase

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
    fun `dominant color extractor prioritizes perimeter crimson over small center blue accent and pure black or white`() {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Outer white frame + dominant red area + small blue center patch + black strip
        val redPaint = Paint().apply { color = android.graphics.Color.rgb(205, 32, 42) }
        val whitePaint = Paint().apply { color = android.graphics.Color.WHITE }
        val blackPaint = Paint().apply { color = android.graphics.Color.BLACK }
        val bluePaint = Paint().apply { color = android.graphics.Color.rgb(20, 90, 245) }

        canvas.drawRect(0f, 0f, 100f, 100f, redPaint)
        canvas.drawRect(0f, 0f, 100f, 5f, whitePaint)
        canvas.drawRect(0f, 95f, 100f, 100f, blackPaint)
        canvas.drawRect(42f, 42f, 58f, 58f, bluePaint)

        val result = ArtworkColorExtractor.computeDominantColorsFromBitmap(
            bitmap = bitmap,
            fallbackAccent = Color(0xFFF5A623)
        )
        bitmap.recycle()

        val accentArgb = result.accentColor.toArgb()
        val accentRed = android.graphics.Color.red(accentArgb)
        val accentBlue = android.graphics.Color.blue(accentArgb)
        assertTrue("Expected dominant red accent > blue accent, got R=$accentRed B=$accentBlue", accentRed > accentBlue + 60)

        val accentHsl = FloatArray(3)
        ColorUtils.colorToHSL(accentArgb, accentHsl)
        assertTrue("Accent saturation should be >= 0.45f, was ${accentHsl[1]}", accentHsl[1] >= 0.45f)

        val backdropHsl = FloatArray(3)
        ColorUtils.colorToHSL(result.backdropBaseColor.toArgb(), backdropHsl)
        assertTrue(
            "Backdrop lightness should be in 0.10..0.18, was ${backdropHsl[2]}",
            backdropHsl[2] in 0.099f..0.181f
        )
    }

    @Test
    fun `nowPlayingScreen renders clean 3-line hierarchy title artist and album without year and hides blank album`() {
        val trackWithYear = AudioTrack(
            id = "np_clean_1",
            contentUri = "content://media/external/audio/media/901",
            title = "Midnight Horizon",
            artist = "Celestial Project",
            album = "Horizon LP",
            albumId = 41L,
            albumArtUri = null,
            durationMs = 215_000L,
            format = AudioFormat.FLAC,
            mimeType = "audio/flac",
            sizeBytes = 24_000_000L,
            dateAddedSec = 700L,
            folderName = "Music",
            year = 2024
        )
        val trackNoAlbum = trackWithYear.copy(id = "np_clean_2", album = "", year = 0)
        val state = MutableStateFlow(
            PlaybackUiState(
                currentTrack = trackWithYear,
                queue = listOf(trackWithYear),
                currentIndex = 0,
                isPlaying = false,
                positionMs = 10_000L,
                durationMs = 215_000L
            )
        )
        var clickedArtist: String? = null
        var clickedAlbum: String? = null

        composeTestRule.setContent {
            val ui by state.collectAsState()
            SonoraTheme {
                NowPlayingScreen(
                    playbackState = ui,
                    onCollapse = {},
                    onTogglePlayPause = {},
                    onSeekTo = {},
                    onSkipPrevious = {},
                    onSkipNext = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onOpenQueue = {},
                    onAddToPlaylist = {},
                    onOpenArtist = { clickedArtist = it },
                    onOpenAlbum = { clickedAlbum = it }
                )
            }
        }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        val artistNode = composeTestRule.onNodeWithTag("now_playing_artist_link")
        val albumNode = composeTestRule.onNodeWithTag("now_playing_album_link")

        artistNode.performScrollTo().assertIsDisplayed().assertTextContains("Celestial Project").performClick()
        albumNode.performScrollTo().assertIsDisplayed().assertTextContains("Horizon LP").performClick()
        composeTestRule.onAllNodesWithText("2024", substring = true).assertCountEquals(0)
        assertEquals("Celestial Project", clickedArtist)
        assertEquals("Horizon LP", clickedAlbum)

        val artistBounds = artistNode.fetchSemanticsNode().boundsInRoot
        val albumBounds = albumNode.fetchSemanticsNode().boundsInRoot
        val favBounds = composeTestRule.onNodeWithTag("now_playing_favorite_button")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected album line (${albumBounds.top}) to sit below artist line (${artistBounds.bottom})",
            albumBounds.top >= artistBounds.bottom - 1f
        )
        assertTrue(
            "Expected artist clickable row (${artistBounds.right}) to wrap content rather than stretch to favorite button (${favBounds.left})",
            artistBounds.right < favBounds.left - 8f
        )
        assertTrue(
            "Expected album clickable row (${albumBounds.right}) to wrap content rather than stretch to favorite button (${favBounds.left})",
            albumBounds.right < favBounds.left - 8f
        )

        state.value = state.value.copy(currentTrack = trackNoAlbum, queue = listOf(trackNoAlbum))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("now_playing_album_link").assertCountEquals(0)
    }

    @Test
    fun `artistSplitter is disabled by default and splits collaborations with exceptions when enabled`() = runTest {
        val defaultSettings = ArtistSplitSettings()
        assertFalse("Artist splitting should be disabled by default", defaultSettings.enabled)
        assertEquals(
            listOf("Daft Punk feat. Pharrell Williams & Nile Rodgers"),
            ArtistSplitter.splitArtists("Daft Punk feat. Pharrell Williams & Nile Rodgers", defaultSettings)
        )

        val enabledSettings = ArtistSplitSettings(enabled = true)
        assertEquals(
            listOf("Daft Punk", "Pharrell Williams", "Nile Rodgers"),
            ArtistSplitter.splitArtists("Daft Punk feat. Pharrell Williams & Nile Rodgers", enabledSettings)
        )
        assertEquals(
            listOf("Bad Bunny", "Jhay Cortez"),
            ArtistSplitter.splitArtists("Bad Bunny / Jhay Cortez", enabledSettings)
        )
        assertEquals(
            listOf("AC/DC"),
            ArtistSplitter.splitArtists("AC/DC", enabledSettings)
        )
        assertEquals(
            listOf("Simon & Garfunkel", "Guests"),
            ArtistSplitter.splitArtists("Simon & Garfunkel feat. Guests", enabledSettings)
        )
        assertEquals(
            listOf("Earth, Wind & Fire", "The Emotions"),
            ArtistSplitter.splitArtists("Earth, Wind & Fire; The Emotions", enabledSettings)
        )

        val customSettings = ArtistSplitSettings(
            enabled = true,
            splitOnSlash = true,
            splitOnSemicolon = true,
            splitOnFeat = true,
            splitOnComma = false,
            splitOnAmpersand = true,
            customExceptions = listOf("Florence + The Machine", "Tyler, The Creator")
        )
        assertEquals(
            listOf("Tyler, The Creator", "Kali Uchis"),
            ArtistSplitter.splitArtists("Tyler, The Creator ft. Kali Uchis", customSettings)
        )

        val prefs = PlaybackPreferencesStore(context)
        assertFalse(prefs.loadArtistSplitSettings().enabled)
        prefs.saveArtistSplitSettings(customSettings)
        assertEquals(customSettings, prefs.loadArtistSplitSettings())

        val backupManager = SonoraBackupManager(context, db, prefs)
        val json = backupManager.buildBackupJson()
        prefs.saveArtistSplitSettings(ArtistSplitSettings(enabled = false))
        val restored = backupManager.importFromJsonString(json)
        assertEquals(customSettings, restored.artistSplitSettings)
    }

    @Test
    fun `enhanced lrc parses exports word tokens and renders live karaoke line highlight`() {
        val rawEnhanced = """
            [00:10.00]<00:10.00>Hello <00:10.50>karaoke <00:11.20>world
            [00:15.00]Plain second line
        """.trimIndent()

        val parsed = AudioTagParsers.parseLrcText(rawEnhanced, "Test")
        assertNotNull(parsed)
        assertEquals(3, parsed!!.lines.size)
        assertTrue(parsed.lines[0].isInstrumental)
        assertEquals("Hello karaoke world", parsed.lines[1].text)
        assertEquals(3, parsed.lines[1].words.size)
        assertEquals(10_500L, parsed.lines[1].words[1].startMs)
        assertTrue(parsed.lines[2].words.isEmpty())

        val exported = AudioTagParsers.exportLyricsToLrc(
            trackTitle = "Song",
            trackArtist = "Artist",
            trackAlbum = "Album",
            lyrics = parsed,
            includeTranslation = false
        )
        assertTrue(exported.contains("<00:10.50>"))

        val track = AudioTrack(
            id = "karaoke_1",
            contentUri = "content://media/external/audio/media/950",
            title = "Karaoke Song",
            artist = "Singer",
            album = "Stage",
            albumId = 1L,
            albumArtUri = null,
            durationMs = 60_000L,
            format = AudioFormat.MP3,
            mimeType = "audio/mpeg",
            sizeBytes = 5_000_000L,
            dateAddedSec = 100L,
            folderName = "Music"
        )
        val posFlow = MutableStateFlow(PlaybackPositionState(positionMs = 10_600L, durationMs = 60_000L))

        composeTestRule.setContent {
            SonoraTheme {
                LyricsBottomSheet(
                    track = track,
                    lyrics = parsed,
                    isLoading = false,
                    positionMs = 10_600L,
                    onSeekTo = {},
                    onPickLrcFile = {},
                    onDismiss = {},
                    isPlaying = true,
                    livePositionFlow = posFlow
                )
            }
        }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("karaoke_active_line_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Hello karaoke world").assertIsDisplayed()
    }

    @Test
    fun `integrated lyrics editor tap to sync saves to Room and companion lrc file`() = runTest {
        val tempDir = File(context.filesDir, "test_sync_dir_${System.nanoTime()}").apply { mkdirs() }
        try {
            val audioFile = File(tempDir, "sync_song.flac").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val track = AudioTrack(
                id = "sync_track_220",
                contentUri = audioFile.toURI().toString(),
                filePath = audioFile.absolutePath,
                title = "Sync Song",
                artist = "Davoo",
                album = "Live Sync",
                albumId = 55L,
                albumArtUri = null,
                durationMs = 120_000L,
                format = AudioFormat.FLAC,
                mimeType = "audio/flac",
                sizeBytes = 10_000_000L,
                dateAddedSec = 500L,
                folderName = tempDir.name
            )
            val repo = MusicRepository(
                context = context,
                scanner = DeviceMusicScanner(context),
                playlistDao = db.playlistDao(),
                importedTrackDao = db.importedTrackDao(),
                trackStatsDao = db.trackStatsDao(),
                trackTagOverrideDao = db.trackTagOverrideDao(),
                excludedFolderDao = db.excludedFolderDao(),
                trackLyricsDao = db.trackLyricsDao(),
                trackLyricsTranslationDao = db.trackLyricsTranslationDao()
            )

            var currentLyrics = AudioTagParsers.parseLrcText("First line\nSecond line", "Manual")
            val posFlow = MutableStateFlow(PlaybackPositionState(positionMs = 12_340L, durationMs = 120_000L))
            var savedOutcomeSidecar = false

            composeTestRule.setContent {
                SonoraTheme {
                    LyricsBottomSheet(
                        track = track,
                        lyrics = currentLyrics,
                        isLoading = false,
                        positionMs = 12_340L,
                        onSeekTo = {},
                        onPickLrcFile = {},
                        onDismiss = {},
                        livePositionFlow = posFlow,
                        onLoadRawLyrics = { "First line\nSecond line" },
                        onSaveEditedLyrics = { raw ->
                            val res = repo.saveEditedLyrics(track, raw)
                            currentLyrics = res.lyrics
                            savedOutcomeSidecar = res.savedSidecarFile
                        }
                    )
                }
            }
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("lyrics_manage_menu_button").performClick()
            composeTestRule.onNodeWithTag("menu_edit_sync_lyrics_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("lyrics_editor_sheet").assertIsDisplayed()

            composeTestRule.onNodeWithTag("lyrics_editor_mode_sync").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("sync_stamp_line_button").performClick()

            posFlow.value = PlaybackPositionState(positionMs = 18_500L, durationMs = 120_000L)
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("sync_stamp_line_button").performClick()

            composeTestRule.onNodeWithTag("lyrics_editor_save_button").performClick()
            val companionLrc = File(tempDir, "sync_song.lrc")
            composeTestRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                savedOutcomeSidecar && companionLrc.exists()
            }

            assertTrue("Expected companion .lrc to be written", savedOutcomeSidecar && companionLrc.exists())
            val lrcText = companionLrc.readText()
            assertTrue("Expected stamped timestamp in saved .lrc, got:\n$lrcText", lrcText.contains("[00:12.34]First line"))
            assertTrue("Expected second stamped timestamp in saved .lrc, got:\n$lrcText", lrcText.contains("[00:18.50]Second line"))

            val dbEntry = db.trackLyricsDao().getLyricsForTrack(track.id)
            assertNotNull(dbEntry)
            assertTrue(dbEntry!!.rawLrcText.contains("[00:12.34]First line"))

            // Also verify Scoped Storage read-only / non-writable folder reports blocked without crashing
            val blockedTrack = track.copy(id = "sync_blocked", filePath = "/nonexistent_ro_dir_999/song.mp3")
            val blockedRes = repo.saveEditedLyrics(blockedTrack, "[00:05.00]Blocked sidecar still in Room")
            assertTrue(blockedRes.savedToRoom)
            assertFalse(blockedRes.savedSidecarFile)
            assertTrue(blockedRes.scopedStorageBlocked)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `karaokeWordInterpolator distributes proportional durations and caps by line length during long pauses`() {
        val verseText = "Hi extraordinary world" // 22 chars -> maxSingDuration = 1430ms
        val tokens = KaraokeWordInterpolator.interpolateWords(
            lineStartMs = 10_000L,
            text = verseText,
            nextLineTimestampMs = 15_000L
        )
        assertEquals(3, tokens.size)
        assertEquals(verseText, tokens.joinToString("") { it.text })
        assertEquals(10_000L, tokens.first().startMs)

        val sweepEndMs = tokens.last().endMs ?: 0L
        val expectedMaxSing = (verseText.length * 65L).coerceIn(1_200L, 4_200L)
        assertEquals(expectedMaxSing, sweepEndMs - 10_000L)

        val shortDur = (tokens[0].endMs ?: 0L) - tokens[0].startMs
        val longDur = (tokens[1].endMs ?: 0L) - tokens[1].startMs
        assertTrue("Expected 'extraordinary' ($longDur ms) > 'Hi' ($shortDur ms)", longDur > shortDur * 2)

        // Short chorus phrase before a 25s instrumental break finishes cleanly at 1200ms
        val shortPhraseTokens = KaraokeWordInterpolator.interpolateWords(
            lineStartMs = 20_000L,
            text = "La, la, la la",
            nextLineTimestampMs = 45_000L
        )
        assertEquals(1_200L, (shortPhraseTokens.last().endMs ?: 0L) - 20_000L)

        // Medium phrase "(Haha) you can't tell me nothing (yeah)" (39 chars -> 2535ms) finishes at natural ~2.5s
        val mediumPhrase = "(Haha) you can't tell me nothing (yeah)"
        val mediumTokens = KaraokeWordInterpolator.interpolateWords(
            lineStartMs = 30_000L,
            text = mediumPhrase,
            nextLineTimestampMs = 45_000L
        )
        assertEquals(39 * 65L, (mediumTokens.last().endMs ?: 0L) - 30_000L)

        // Short window (2000ms) on long verse uses rawWindow * 0.85 = 1700ms
        val tightTokens = KaraokeWordInterpolator.interpolateWords(
            lineStartMs = 50_000L,
            text = "This is a much longer verse that needs rapid vocal pacing across words",
            nextLineTimestampMs = 52_000L
        )
        assertEquals(1_700L, (tightTokens.last().endMs ?: 0L) - 50_000L)
    }

    @Test
    fun `standard lrc renders smooth whole-line mode without fake word sweep and triggers force reload menu action`() = runTest {
        val standardRaw = """
            [00:10.00]Smooth whole line highlight
            [00:15.00]Following line
        """.trimIndent()
        val parsed = AudioTagParsers.parseLrcText(standardRaw, "Archivo .lrc local")!!
        assertTrue(parsed.lines[1].words.isEmpty())

        val track = AudioTrack(
            id = "std_whole_line_1",
            contentUri = "content://media/external/audio/media/970",
            title = "Standard Sync Song",
            artist = "Davoo",
            album = "Clean Sync",
            albumId = 2L,
            albumArtUri = null,
            durationMs = 60_000L,
            format = AudioFormat.FLAC,
            mimeType = "audio/flac",
            sizeBytes = 12_000_000L,
            dateAddedSec = 200L,
            folderName = "Music"
        )
        val posFlow = MutableStateFlow(PlaybackPositionState(positionMs = 11_200L, durationMs = 60_000L))
        var forceReloadInvoked = false

        composeTestRule.setContent {
            SonoraTheme {
                LyricsBottomSheet(
                    track = track,
                    lyrics = parsed,
                    isLoading = false,
                    positionMs = 11_200L,
                    onSeekTo = {},
                    onPickLrcFile = {},
                    onDismiss = {},
                    isPlaying = true,
                    livePositionFlow = posFlow,
                    onForceReloadLyrics = { forceReloadInvoked = true }
                )
            }
        }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        // Standard LRC never renders fake word-by-word karaoke sweep
        composeTestRule.onAllNodesWithTag("karaoke_active_line_1", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithText("Smooth whole line highlight").assertIsDisplayed()

        // Open manage menu -> no obsolete smooth karaoke toggle, Force Reload triggers cleanly
        composeTestRule.onNodeWithTag("lyrics_manage_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("menu_smooth_karaoke_toggle").assertCountEquals(0)
        composeTestRule.onNodeWithTag("menu_force_reload_lyrics_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertTrue(forceReloadInvoked)
    }

    @Test
    fun `elrc word end timestamps prevent premature instrumental icon while singing and trigger only over 9s silence`() {
        // Line 1: starts at 00:05.00, words sing from 05.00 until 13.50 (<13.50> end tag),
        // next line at 00:20.00 -> real silent gap is 6.5s (< 9s) -> MUST NOT show ♪ while singing or in 6.5s break.
        // Line 2: starts at 00:20.00, ends singing at 00:22.00 (<22.00> end tag),
        // next line at 00:32.00 -> real silent gap is 10.0s (> 9s) -> MUST show ♪ at 22_000 ms (after singing ends).
        val rawElrc = """
            [00:05.00]<00:05.00>Singing <00:08.50>long <00:11.00>sustained <00:12.00>note<00:13.50>
            [00:20.00]<00:20.00>Short <00:21.00>phrase<00:22.00>
            [00:32.00]<00:32.00>After <00:32.60>ten <00:33.10>seconds<00:34.00>
        """.trimIndent()

        val parsed = AudioTagParsers.parseLrcText(rawElrc, "Descargada (NetEase Karaoke)")!!
        val lines = parsed.lines
        // 3 vocal lines + 1 instrumental line after line 2 = 4 lines total
        assertEquals(4, lines.size)
        assertFalse(lines[0].isInstrumental)
        assertEquals(13_500L, lines[0].words.last().endMs)
        assertFalse(lines[1].isInstrumental)
        assertEquals(22_000L, lines[1].words.last().endMs)
        assertTrue(lines[2].isInstrumental)
        assertEquals(22_000L, lines[2].timestampMs)
        assertFalse(lines[3].isInstrumental)
        assertEquals(34_000L, lines[3].words.last().endMs)
    }

    @Test
    fun `chained online lyrics fetcher prioritizes NetEase YRC then QQ Music QRC then LRCLIB fallback`() = runTest {
        val capturedHeaders = mutableListOf<Pair<String, String?>>()

        val netEaseClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                capturedHeaders += "NetEase-Referer" to req.header("Referer")
                capturedHeaders += "NetEase-UA" to req.header("User-Agent")
                val jsonBody = when {
                    url.contains("/api/search/get/web") -> """
                        {
                          "code": 200,
                          "result": {
                            "songs": [
                              {
                                "id": 777,
                                "name": "Starlight",
                                "duration": 210000,
                                "artists": [{"name": "Muse"}],
                                "album": {"name": "Black Holes"}
                              }
                            ]
                          }
                        }
                    """.trimIndent()
                    url.contains("/api/song/lyric") -> """
                        {
                          "code": 200,
                          "yrc": {
                            "lyric": "[10000,3000](10000,450,0)Hold (10450,600,0)you (11050,950,0)close"
                          }
                        }
                    """.trimIndent()
                    else -> "{}"
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(jsonBody.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        val qqJsonpBody = """
            MusicJsonCallback({
              "code": 0,
              "lyric": "[15000,2500]Shine(15000,500) on(15500,600) now(16100,900)"
            });
        """.trimIndent()
        val qqClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                capturedHeaders += "QQ-Referer" to req.header("Referer")
                val body = when {
                    url.contains("client_search_cp") -> """
                        {
                          "code": 0,
                          "data": {
                            "song": {
                              "list": [
                                {
                                  "songmid": "001QQMID",
                                  "songid": 888,
                                  "songname": "Shine",
                                  "albumname": "QQ Album",
                                  "interval": 210,
                                  "singer": [{"name": "Band"}]
                                }
                              ]
                            }
                          }
                        }
                    """.trimIndent()
                    url.contains("fcg_query_lyric_new.fcg") -> qqJsonpBody
                    else -> "{}"
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        val emptyNetEaseClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"code":200,"result":{"songs":[]}}""".toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        val lrcLibClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                val body = if (url.contains("/api/get")) {
                    """{"id":999,"trackName":"Fallback Song","artistName":"Artist","albumName":"Album","duration":210,"syncedLyrics":"[00:12.00]Standard line fallback"}"""
                } else {
                    "[]"
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        // 1. Provider 1 (NetEase YRC) wins immediately with ELRC
        val fetcher1 = ChainedOnlineLyricsFetcher(
            netEaseProvider = NetEaseLyricsProvider(client = netEaseClient, baseUrl = "https://netease.test"),
            qqMusicProvider = QqMusicLyricsProvider(client = qqClient, baseUrl = "https://qq.test"),
            lrcLibFetcher = LrcLibLyricsFetcher(client = lrcLibClient, baseUrl = "https://lrclib.test")
        )
        val res1 = fetcher1.searchLyrics("Starlight", "Muse", "Black Holes", 210)
        assertTrue(res1.isSuccess)
        val netEaseWinner = res1.getOrThrow().first()
        assertEquals(OnlineLyricsCandidate.PROVIDER_NETEASE, netEaseWinner.sourceProvider)
        assertTrue(netEaseWinner.isWordSynced)
        assertTrue(netEaseWinner.rawLyrics.contains("[00:10.00] <00:10.00>Hold "))
        assertTrue(netEaseWinner.rawLyrics.contains("<00:12.00>"))
        assertTrue(capturedHeaders.any { it.first == "NetEase-Referer" && it.second == "https://music.163.com/" })
        assertTrue(capturedHeaders.any { it.first == "NetEase-UA" && !it.second.isNullOrBlank() })

        // 2. Provider 2 (QQ Music QRC + JSONP strip) wins when NetEase returns nothing
        val fetcher2 = ChainedOnlineLyricsFetcher(
            netEaseProvider = NetEaseLyricsProvider(client = emptyNetEaseClient, baseUrl = "https://netease.test"),
            qqMusicProvider = QqMusicLyricsProvider(client = qqClient, baseUrl = "https://qq.test"),
            lrcLibFetcher = LrcLibLyricsFetcher(client = lrcLibClient, baseUrl = "https://lrclib.test")
        )
        val res2 = fetcher2.searchLyrics("Shine", "Band", "QQ Album", 210)
        assertTrue(res2.isSuccess)
        val qqWinner = res2.getOrThrow().first()
        assertEquals(OnlineLyricsCandidate.PROVIDER_QQ_MUSIC, qqWinner.sourceProvider)
        assertTrue(qqWinner.isWordSynced)
        assertTrue(qqWinner.rawLyrics.contains("[00:15.00] <00:15.00>Shine<00:15.50> on<00:16.10> now<00:17.00>"))
        assertTrue(capturedHeaders.any { it.first == "QQ-Referer" && it.second == "https://y.qq.com/" })

        // 3. Provider 3 (LRCLIB fallback) wins when both NetEase and QQ Music return empty
        val emptyQqClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"code":0,"data":{"song":{"list":[]}}}""".toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        val fetcher3 = ChainedOnlineLyricsFetcher(
            netEaseProvider = NetEaseLyricsProvider(client = emptyNetEaseClient, baseUrl = "https://netease.test"),
            qqMusicProvider = QqMusicLyricsProvider(client = emptyQqClient, baseUrl = "https://qq.test"),
            lrcLibFetcher = LrcLibLyricsFetcher(client = lrcLibClient, baseUrl = "https://lrclib.test")
        )
        val res3 = fetcher3.searchLyrics("Fallback Song", "Artist", "Album", 210)
        assertTrue(res3.isSuccess)
        val lrcLibWinner = res3.getOrThrow().first()
        assertEquals(OnlineLyricsCandidate.PROVIDER_LRCLIB, lrcLibWinner.sourceProvider)
        assertFalse(lrcLibWinner.isWordSynced)
        assertTrue(lrcLibWinner.isSynced)
    }

    @Test
    fun `musicRepository forceReloadLyrics clears cached lyrics and stores newly fetched ELRC`() = runTest {
        val track = AudioTrack(
            id = "reload_elrc_1",
            contentUri = "content://media/external/audio/media/9911",
            title = "Reload Track",
            artist = "NetEase Artist",
            album = "Test Album",
            albumId = 91L,
            albumArtUri = null,
            durationMs = 180_000L,
            format = AudioFormat.FLAC,
            mimeType = "audio/flac",
            sizeBytes = 10_000_000L,
            dateAddedSec = 500L,
            folderName = "Music"
        )
        db.trackLyricsDao().upsert(
            TrackLyricsEntity(
                trackId = track.id,
                rawLrcText = "[00:05.00]Stale cached standard lyric",
                sourceLabel = AudioTagParsers.ONLINE_LRC_SOURCE_LABEL
            )
        )

        val netEaseMockClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val url = chain.request().url.toString()
                val body = if (url.contains("/api/search/get/web")) {
                    """{"code":200,"result":{"songs":[{"id":321,"name":"Reload Track","duration":180000,"artists":[{"name":"NetEase Artist"}],"album":{"name":"Test Album"}}]}}"""
                } else {
                    """{"code":200,"yrc":{"lyric":"[5000,2000](5000,500,0)Fresh (5500,700,0)ELRC"}}"""
                }
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        val repo = MusicRepository(
            context = context,
            scanner = DeviceMusicScanner(context),
            playlistDao = db.playlistDao(),
            importedTrackDao = db.importedTrackDao(),
            trackStatsDao = db.trackStatsDao(),
            trackTagOverrideDao = db.trackTagOverrideDao(),
            excludedFolderDao = db.excludedFolderDao(),
            trackLyricsDao = db.trackLyricsDao(),
            trackLyricsTranslationDao = db.trackLyricsTranslationDao(),
            onlineLyricsFetcher = ChainedOnlineLyricsFetcher(
                netEaseProvider = NetEaseLyricsProvider(client = netEaseMockClient, baseUrl = "https://netease.test")
            )
        )

        val outcome = repo.forceReloadLyrics(track)
        assertNotNull(outcome.lyrics)
        assertTrue(outcome.isWordSynced)
        assertEquals(OnlineLyricsCandidate.PROVIDER_NETEASE, outcome.providerLabel)
        assertTrue(outcome.lyrics!!.lines.any { it.words.isNotEmpty() })
        assertEquals("Descargada (NetEase Karaoke)", outcome.lyrics!!.sourceLabel)
        val cached = db.trackLyricsDao().getLyricsForTrack(track.id)
        assertNotNull(cached)
        assertTrue(cached!!.rawLrcText.contains("<00:05.00>Fresh "))
    }

    @Test
    fun `lyrics auto scroll follows live playback after async load and Sincronizar scrolls back to active line`() {
        val track = AudioTrack(
            id = "lyr_sync_regression",
            contentUri = "content://media/external/audio/media/9099",
            title = "Auto Scroll Test",
            artist = "Davoo",
            album = "Sync",
            albumId = 909L,
            albumArtUri = null,
            durationMs = 240_000L,
            format = AudioFormat.FLAC,
            mimeType = "audio/flac",
            sizeBytes = 25_000_000L,
            dateAddedSec = 900L,
            folderName = "Music"
        )
        val manyLines = (0 until 45).map { idx ->
            com.example.model.LyricLine(
                timestampMs = idx * 4_000L,
                text = "Synced verse line #$idx for tracking"
            )
        }
        val loadedData = com.example.model.LyricsData(
            lines = manyLines,
            isSynced = true,
            sourceLabel = "Archivo .lrc local"
        )
        val isLoadingFlow = MutableStateFlow(true)
        val lyricsFlow = MutableStateFlow<com.example.model.LyricsData?>(null)
        val livePosFlow = MutableStateFlow(PlaybackPositionState(positionMs = 80_500L, durationMs = 240_000L))

        composeTestRule.setContent {
            val isLoading by isLoadingFlow.collectAsState()
            val lyrics by lyricsFlow.collectAsState()
            SonoraTheme {
                LyricsBottomSheet(
                    track = track,
                    lyrics = lyrics,
                    isLoading = isLoading,
                    positionMs = 80_500L,
                    livePositionFlow = livePosFlow,
                    isPlaying = true,
                    onSeekTo = {},
                    onPickLrcFile = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Simulate async load completing AFTER LyricsBottomSheet opened while playing at 80.5s (line #20)
        lyricsFlow.value = loadedData
        isLoadingFlow.value = false
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.waitForIdle()

        // Auto-scroll must position straight to active line #20 (not stuck at top)
        composeTestRule.onNodeWithText("Synced verse line #20 for tracking").assertIsDisplayed()

        // Playback advances to line #25 -> auto-scroll follows
        livePosFlow.value = PlaybackPositionState(positionMs = 100_500L, durationMs = 240_000L)
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Synced verse line #25 for tracking").assertIsDisplayed()

        // User manually scrolls away to the top -> Sincronizar pill appears
        composeTestRule.onNodeWithTag("spotify_lyrics_list").performTouchInput {
            swipeDown()
            swipeDown()
            swipeDown()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lyrics_sync_resume_button").assertIsDisplayed()

        // Clicking Sincronizar must hide the pill AND scroll back to active line #25
        composeTestRule.onNodeWithTag("lyrics_sync_resume_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("lyrics_sync_resume_button").assertCountEquals(0)
        composeTestRule.onNodeWithText("Synced verse line #25 for tracking").assertIsDisplayed()
    }

    @Test
    fun `settings screen hides artist split option`() {
        composeTestRule.setContent {
            SonoraTheme {
                SettingsScreen(
                    totalTracksCount = 1,
                    isScanning = false,
                    excludedFoldersCount = 0,
                    sdCardFoldersCount = 0,
                    audioSettings = AudioSettings(),
                    isSleepTimerActive = false,
                    preferredTranslationEngine = TranslationEngine.GOOGLE,
                    onBack = {},
                    onRefreshLibrary = {},
                    onImportFiles = {},
                    onOpenFoldersManager = {},
                    onAddSdCardFolder = {},
                    onOpenEqualizer = {},
                    onOpenSleepTimer = {},
                    onUpdateAudioSettings = {},
                    onSelectTranslationEngine = {},
                    onOpenAboutAndLegal = {},
                    bottomContentPadding = PaddingValues(0.dp)
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("settings_artist_split_switch").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Separación de artistas múltiples", substring = true).assertCountEquals(0)
    }

    @Test
    fun `artist detail screen renders albums and tracks and supports navigation`() {
        val sampleTrack = AudioTrack(
            id = "art_det_1",
            contentUri = "content://media/external/audio/media/9501",
            title = "Echoes of Dawn",
            artist = "Aurora Synth",
            album = "Solaris LP",
            albumId = 501L,
            albumArtUri = null,
            durationMs = 215_000L,
            format = AudioFormat.FLAC,
            mimeType = "audio/flac",
            sizeBytes = 24_000_000L,
            dateAddedSec = 500L,
            folderName = "Music"
        )
        val sampleAlbum = AlbumGroup(
            albumName = "Solaris LP",
            artist = "Aurora Synth",
            albumArtUri = null,
            tracks = listOf(sampleTrack),
            totalDurationMs = 215_000L,
            hasFlac = true,
            year = 2024
        )
        val sampleArtist = ArtistGroup(
            artistName = "Aurora Synth",
            albumCount = 1,
            tracks = listOf(sampleTrack),
            albumArtUri = null,
            totalDurationMs = 215_000L
        )
        var clickedAlbumName: String? = null
        var backClicked = false

        composeTestRule.setContent {
            SonoraTheme {
                ArtistDetailScreen(
                    artist = sampleArtist,
                    fallbackArtistName = "Aurora Synth",
                    artistAlbums = listOf(sampleAlbum),
                    playbackState = PlaybackUiState(currentTrack = sampleTrack, isPlaying = false),
                    onBack = { backClicked = true },
                    onAlbumClick = { clickedAlbumName = it.albumName },
                    onPlayTrack = { _, _ -> },
                    onShuffleArtist = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onAddToPlaylist = {},
                    bottomContentPadding = PaddingValues(0.dp)
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("artist_detail_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("artist_detail_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Solaris LP"))
        composeTestRule.onNodeWithText("Solaris LP").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("artist_detail_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Echoes of Dawn"))
        composeTestRule.onNodeWithText("Echoes of Dawn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("artist_back_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Solaris LP", clickedAlbumName)
        assertTrue(backClicked)
    }
}
