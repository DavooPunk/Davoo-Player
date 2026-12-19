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
import com.example.data.repository.GeniusLyricsFetcher
import com.example.data.repository.LrcLibLyricsFetcher
import com.example.data.repository.NetEaseLyricsProvider
import com.example.data.repository.OnlineLyricsCandidate
import com.example.data.repository.OnlineLyricsFetcher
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
    fun `artistSplitter splits collaborations by default and preserves exceptions`() = runTest {
        val defaultSettings = ArtistSplitSettings()
        assertTrue("Artist splitting should be enabled by default", defaultSettings.enabled)
        assertEquals(
            listOf("Daft Punk", "Pharrell Williams", "Nile Rodgers"),
            ArtistSplitter.splitArtists("Daft Punk feat. Pharrell Williams & Nile Rodgers", defaultSettings)
        )
        assertEquals(listOf("BABYMETAL", "Spiritbox"), ArtistSplitter.splitArtists("BABYMETAL, Spiritbox"))
        assertEquals(listOf("Bring Me The Horizon", "Artist"), ArtistSplitter.splitArtists("Bring Me The Horizon/Artist"))
        assertEquals(listOf("Tyler, The Creator", "AC/DC"), ArtistSplitter.splitArtists("Tyler, The Creator; AC/DC"))
        assertEquals(listOf("A, B"), ArtistSplitter.splitArtists("A, B", ArtistSplitSettings(enabled = false)))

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
        assertTrue(prefs.loadArtistSplitSettings().enabled)
        prefs.saveArtistSplitSettings(customSettings)
        assertEquals(customSettings, prefs.loadArtistSplitSettings())

        val backupManager = SonoraBackupManager(context, db, prefs)
        val json = backupManager.buildBackupJson()
        prefs.saveArtistSplitSettings(ArtistSplitSettings(enabled = false))
        val restored = backupManager.importFromJsonString(json)
        assertEquals(customSettings, restored.artistSplitSettings)
    }

    @Test
    fun `enhanced lrc strips inline word timestamps cleanly and renders standard line highlight`() {
        val rawEnhanced = """
            [00:10.00]<00:10.00>Hello <00:10.50>karaoke <00:11.20>world
            [00:15.00]Plain second line
        """.trimIndent()

        val parsed = AudioTagParsers.parseLrcText(rawEnhanced, "Test")
        assertNotNull(parsed)
        assertEquals(2, parsed!!.lines.size)
        assertEquals("Hello karaoke world", parsed.lines[0].text)
        assertEquals("Plain second line", parsed.lines[1].text)

        val exported = AudioTagParsers.exportLyricsToLrc(
            trackTitle = "Song",
            trackArtist = "Artist",
            trackAlbum = "Album",
            lyrics = parsed,
            includeTranslation = false
        )
        assertTrue(exported.contains("[00:10.00]Hello karaoke world"))
        assertFalse(exported.contains("<00:10.50>"))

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

        composeTestRule.onAllNodesWithTag("karaoke_active_line_0", useUnmergedTree = true).assertCountEquals(0)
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
    fun `standard lrc renders whole-line mode cleanly and triggers force reload menu action`() = runTest {
        val standardRaw = """
            [00:10.00]Smooth whole line highlight
            [00:15.00]Following line
        """.trimIndent()
        val parsed = AudioTagParsers.parseLrcText(standardRaw, "Archivo .lrc local")!!
        assertEquals(2, parsed.lines.size)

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

        composeTestRule.onAllNodesWithTag("karaoke_active_line_1", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithText("Smooth whole line highlight").assertIsDisplayed()

        composeTestRule.onNodeWithTag("lyrics_manage_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("menu_smooth_karaoke_toggle").assertCountEquals(0)
        composeTestRule.onNodeWithTag("menu_force_reload_lyrics_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertTrue(forceReloadInvoked)
    }

    @Test
    fun `chained online lyrics fetcher prioritizes NetEase then LRCLIB fallback`() = runTest {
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

        val fetcher1 = ChainedOnlineLyricsFetcher(
            netEaseProvider = NetEaseLyricsProvider(client = netEaseClient, baseUrl = "https://netease.test"),
            lrcLibFetcher = LrcLibLyricsFetcher(client = lrcLibClient, baseUrl = "https://lrclib.test")
        )
        val res1 = fetcher1.searchLyrics("Starlight", "Muse", "Black Holes", 210)
        assertTrue(res1.isSuccess)
        val netEaseWinner = res1.getOrThrow().first()
        assertEquals(OnlineLyricsCandidate.PROVIDER_NETEASE, netEaseWinner.sourceProvider)
        assertTrue(netEaseWinner.isSynced)
        assertTrue(netEaseWinner.rawLyrics.contains("[00:10.00]Hold you close"))
        assertFalse(netEaseWinner.rawLyrics.contains("<00:10.00>"))
        assertTrue(capturedHeaders.any { it.first == "NetEase-Referer" && it.second == "https://music.163.com/" })
        assertTrue(capturedHeaders.any { it.first == "NetEase-UA" && !it.second.isNullOrBlank() })

        val fetcher2 = ChainedOnlineLyricsFetcher(
            netEaseProvider = NetEaseLyricsProvider(client = emptyNetEaseClient, baseUrl = "https://netease.test"),
            lrcLibFetcher = LrcLibLyricsFetcher(client = lrcLibClient, baseUrl = "https://lrclib.test")
        )
        val res2 = fetcher2.searchLyrics("Fallback Song", "Artist", "Album", 210)
        assertTrue(res2.isSuccess)
        val lrcLibWinner = res2.getOrThrow().first()
        assertEquals(OnlineLyricsCandidate.PROVIDER_LRCLIB, lrcLibWinner.sourceProvider)
        assertTrue(lrcLibWinner.isSynced)
    }

    @Test
    fun `Genius is queried only after NetEase and LRCLIB return no lyrics`() = runTest {
        var geniusCalls = 0
        val emptyClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val body = if (request.url.host == "netease.test") {
                    """{"code":200,"result":{"songs":[]}}"""
                } else {
                    "[]"
                }
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val geniusFetcher = object : OnlineLyricsFetcher {
            override suspend fun searchLyrics(
                title: String,
                artist: String,
                album: String,
                durationSec: Int?,
                customQuery: String?
            ): Result<List<OnlineLyricsCandidate>> {
                geniusCalls++
                return Result.success(
                    listOf(
                        OnlineLyricsCandidate(
                            id = 100L,
                            title = title,
                            artist = artist,
                            album = album,
                            durationSec = durationSec,
                            rawLyrics = "Genius lyric",
                            isSynced = false,
                            sourceProvider = OnlineLyricsCandidate.PROVIDER_GENIUS
                        )
                    )
                )
            }
        }
        val emptyFetcher = ChainedOnlineLyricsFetcher(
            netEaseProvider = NetEaseLyricsProvider(client = emptyClient, baseUrl = "https://netease.test"),
            lrcLibFetcher = LrcLibLyricsFetcher(client = emptyClient, baseUrl = "https://lrclib.test"),
            geniusFetcher = geniusFetcher
        )

        val fallback = emptyFetcher.searchLyrics("Track", "Artist", "Album", 180).getOrThrow()
        assertEquals(1, geniusCalls)
        assertEquals(OnlineLyricsCandidate.PROVIDER_GENIUS, fallback.single().sourceProvider)

        val existingLyricsClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val body = when {
                    request.url.host == "netease.test" -> """{"code":200,"result":{"songs":[]}}"""
                    request.url.encodedPath.endsWith("/api/get") -> {
                        """{"id":1,"trackName":"Track","artistName":"Artist","albumName":"Album","duration":180,"syncedLyrics":"[00:01.00]Provider lyric"}"""
                    }
                    else -> "[]"
                }
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val primaryFetcher = ChainedOnlineLyricsFetcher(
            netEaseProvider = NetEaseLyricsProvider(client = existingLyricsClient, baseUrl = "https://netease.test"),
            lrcLibFetcher = LrcLibLyricsFetcher(client = existingLyricsClient, baseUrl = "https://lrclib.test"),
            geniusFetcher = geniusFetcher
        )
        val primary = primaryFetcher.searchLyrics("Track", "Artist", "Album", 180).getOrThrow()
        assertEquals(OnlineLyricsCandidate.PROVIDER_LRCLIB, primary.single().sourceProvider)
        assertEquals(1, geniusCalls)
    }

    @Test
    fun `Genius lyrics parser keeps nested lyric text and excludes following page content`() {
        val parsed = GeniusLyricsFetcher.extractLyricsFromHtml(
            """<div data-lyrics-container="true">First line<br><div><span>Second &amp; final</span></div>Third line</div><div>Not lyrics</div>"""
        )

        assertTrue(parsed.contains("First line"))
        assertTrue(parsed.contains("Second & final"))
        assertTrue(parsed.contains("Third line"))
        assertFalse(parsed.contains("Not lyrics"))
    }

    @Test
    fun `musicRepository forceReloadLyrics clears cached lyrics and stores newly fetched NetEase LRC`() = runTest {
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
                    """{"code":200,"yrc":{"lyric":"[5000,2000](5000,500,0)Fresh (5500,700,0)Sync"}}"""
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
        assertEquals(OnlineLyricsCandidate.PROVIDER_NETEASE, outcome.providerLabel)
        assertEquals("Descargada (NetEase)", outcome.lyrics!!.sourceLabel)
        val cached = db.trackLyricsDao().getLyricsForTrack(track.id)
        assertNotNull(cached)
        assertTrue(cached!!.rawLrcText.contains("[00:05.00]Fresh Sync"))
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
