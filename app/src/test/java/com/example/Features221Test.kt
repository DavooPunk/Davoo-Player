package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PlaybackPreferencesStore
import com.example.data.local.SonoraBackupManager
import com.example.data.local.SonoraDatabase
import com.example.data.repository.AudioTagParsers
import com.example.data.repository.NetEaseLyricsProvider
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioFormat
import com.example.model.AudioSettings
import com.example.model.AudioTechSpecs
import com.example.model.AudioTrack
import com.example.model.CollectionLayoutPreferences
import com.example.model.CollectionViewStyle
import com.example.model.LyricLine
import com.example.model.LyricsData
import com.example.model.VisualizerColorMode
import com.example.model.VisualizerDensity
import com.example.model.VisualizerPreferences
import com.example.model.VisualizerStyle
import com.example.playback.PlaybackUiState
import com.example.share.LyricsShareCardRenderer
import com.example.share.LyricsShareClipCalculator
import com.example.share.LyricsShareClipSpec
import com.example.share.ShareCardStyle
import com.example.share.ShareCardTemplate
import com.example.share.ShareLyricVerse
import com.example.share.ShareLyricsAlignment
import com.example.share.ShareLyricsContentMode
import com.example.share.ShareLyricsFont
import com.example.share.ShareOrientation
import com.example.share.ShareOutputFormat
import com.example.share.ShareVideoResolution
import com.example.ui.components.LyricsBottomSheet
import com.example.ui.components.LyricsShareSheet
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SonoraTheme
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Features221Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: SonoraDatabase

    private val sampleTrack = AudioTrack(
        id = "track_221",
        contentUri = "content://media/external/audio/media/2210",
        title = "Amber Resonance",
        artist = "Davoo Quintet",
        album = "Analog Sessions",
        albumId = 221L,
        albumArtUri = null,
        durationMs = 210_000L,
        format = AudioFormat.FLAC,
        mimeType = "audio/flac",
        sizeBytes = 32_000_000L,
        dateAddedSec = 1_700_000_000L,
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
    fun `netease yrc conversion and parser omit karaoke word tokens and instrumental symbols`() {
        val rawYrc = """
            [12500,3400](12500,500,0)First (13000,700,0)line (13700,800,0)sings
            [18000,1500](18000,1500,0)♪
            [21000,2800](21000,900,0)Second (21900,900,0)verse
        """.trimIndent()

        val standardLrc = NetEaseLyricsProvider.convertYrcToStandardLrc(rawYrc)
        assertNotNull(standardLrc)
        assertFalse("Converted LRC must not contain word-level <mm:ss.xx> tags", standardLrc!!.contains("<"))

        val parsed = AudioTagParsers.parseLrcText(
            rawText = "$standardLrc\n[00:25.00]<00:25.20>Extra <00:25.60>clean\n[00:30.00]Instrumental",
            sourceLabel = "NetEase"
        )
        assertNotNull(parsed)
        assertEquals("Descargada (NetEase)", AudioTagParsers.resolveOnlineSourceLabel("NetEase"))
        assertEquals(3, parsed!!.lines.size)
        assertEquals("First line sings", parsed.lines[0].text)
        assertEquals("Second verse", parsed.lines[1].text)
        assertEquals("Extra clean", parsed.lines[2].text)
        assertTrue(parsed.lines.none { it.text.contains("♪") })
    }

    @Test
    fun `manual video trim clamps duration and share renderer supports custom photo, fonts, alignment and lyrics only`() {
        val (s1, e1) = LyricsShareClipCalculator.clampManualVideoTrim(
            startMs = -500L,
            endMs = 200L,
            trackDurationMs = 120_000L
        )
        assertEquals(0L, s1)
        assertEquals(1_000L, e1)

        val (s2, e2) = LyricsShareClipCalculator.clampManualVideoTrim(
            startMs = 10_000L,
            endMs = 115_000L,
            trackDurationMs = 120_000L
        )
        assertEquals(10_000L, s2)
        assertEquals(100_000L, e2) // Clamped to 90s max

        val tempPhotoFile = File(context.cacheDir, "share_bg_test_221.png")
        val photoBmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(30, 110, 180))
        }
        FileOutputStream(tempPhotoFile).use { out ->
            photoBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        photoBmp.recycle()

        val loadedCustomPhoto = LyricsShareCardRenderer.loadCustomPhotoBitmap(
            context = context,
            uriString = android.net.Uri.fromFile(tempPhotoFile).toString(),
            maxSizePx = 240
        )
        assertNotNull(loadedCustomPhoto)

        val spec = LyricsShareClipSpec(
            track = sampleTrack,
            startMs = 5_000L,
            endMs = 15_000L,
            isSyncedLyrics = true,
            verses = listOf(
                ShareLyricVerse(
                    startMs = 5_000L,
                    endMs = 10_000L,
                    text = "Original line",
                    secondaryText = "Línea traducida"
                )
            ),
            style = ShareCardStyle.DYNAMIC_ARTWORK,
            format = ShareOutputFormat.IMAGE_PNG,
            contentMode = ShareLyricsContentMode.TRANSLATION_ONLY,
            fontChoice = ShareLyricsFont.OUTFIT,
            alignment = ShareLyricsAlignment.CENTER,
            lyricsOnlyMode = true,
            customPhotoUri = android.net.Uri.fromFile(tempPhotoFile).toString(),
            backgroundBrightness = 0.45f,
            showWatermark = false
        )

        val outBmp = Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888)
        LyricsShareCardRenderer.drawShareCardFrame(
            canvas = Canvas(outBmp),
            width = 360,
            height = 640,
            spec = spec,
            artworkBitmap = null,
            blurredBgBitmap = null,
            frameElapsedMs = 2_000L,
            isStaticImage = true,
            customPhotoBitmap = loadedCustomPhoto,
            context = context
        )
        assertEquals(360, outBmp.width)
        assertEquals(640, outBmp.height)
        outBmp.recycle()
        loadedCustomPhoto?.recycle()
        tempPhotoFile.delete()
    }

    @Test
    fun `lyrics share sheet supports manual trim, solo letra mode, alignment, font and translation-only`() {
        val lyrics = LyricsData(
            lines = listOf(
                LyricLine(timestampMs = 10_000L, text = "First line", secondaryText = "Primera línea"),
                LyricLine(timestampMs = 14_000L, text = "Second line", secondaryText = "Segunda línea"),
                LyricLine(timestampMs = 19_000L, text = "Third line", secondaryText = "Tercera línea")
            ),
            isSynced = true,
            sourceLabel = "NetEase",
            hasEmbeddedTranslation = true
        )

        composeTestRule.setContent {
            SonoraTheme {
                LyricsShareSheet(
                    track = sampleTrack,
                    lyrics = lyrics,
                    translatedLyrics = null,
                    initialPositionMs = 10_500L,
                    onStartExport = {},
                    onCancelExport = {},
                    onExportReady = {},
                    onDismiss = {}
                )
            }
        }

        // Default MP4 mode shows preview watermark & trim panel
        composeTestRule.onNodeWithTag("share_preview_watermark").assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_video_trim_panel"))
        composeTestRule.onNodeWithTag("share_video_trim_panel").assertIsDisplayed()

        // Free-use RangeSlider trim control replaces manual jump buttons
        composeTestRule.onNodeWithTag("share_trim_range_slider").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_trim_start_label").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_trim_end_label").performScrollTo().assertIsDisplayed()

        // Switch alignment & font & translation-only
        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_align_center"))
        composeTestRule.onNodeWithTag("share_align_center").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("share_font_outfit").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_lang_translation_only"))
        composeTestRule.onNodeWithTag("share_lang_translation_only").performScrollTo().performClick()

        // Enable Solo letra -> hides watermark preview and disables watermark switch
        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_style_lyrics_only"))
        composeTestRule.onNodeWithTag("share_style_lyrics_only").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_watermark_switch"))
        composeTestRule.onNodeWithTag("share_watermark_switch").performScrollTo().assertIsNotEnabled()

        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_live_preview_card"))
        composeTestRule.onNodeWithTag("share_live_preview_card").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("share_preview_watermark").assertCountEquals(0)
    }

    @Test
    fun `preferences and backup round-trip visualizer, landscape lyrics, and collection layout`() = runTest {
        val prefsStore = PlaybackPreferencesStore(context)
        val customVisualizer = VisualizerPreferences(
            enabled = true,
            style = VisualizerStyle.ANALOG_VU,
            density = VisualizerDensity.HIGH,
            colorMode = VisualizerColorMode.THEME_ACCENT
        )
        val customCollection = CollectionLayoutPreferences(
            viewStyle = CollectionViewStyle.CIRCLES,
            columnsPerRow = 3
        )
        prefsStore.saveVisualizerPreferences(customVisualizer)
        prefsStore.saveLandscapeLyricsEnabled(false)
        prefsStore.saveCollectionLayoutPreferences(customCollection)

        assertEquals(customVisualizer, prefsStore.loadVisualizerPreferences())
        assertFalse(prefsStore.loadLandscapeLyricsEnabled())
        assertEquals(customCollection, prefsStore.loadCollectionLayoutPreferences())

        val backupManager = SonoraBackupManager(context, db, prefsStore)
        val exportedJson = backupManager.buildBackupJson()

        // Reset to defaults before restoring
        prefsStore.saveVisualizerPreferences(VisualizerPreferences(enabled = false))
        prefsStore.saveLandscapeLyricsEnabled(true)
        prefsStore.saveCollectionLayoutPreferences(CollectionLayoutPreferences(CollectionViewStyle.LIST, 2))

        val restored = backupManager.importFromJsonString(exportedJson)
        assertEquals(customVisualizer, restored.visualizerPreferences)
        assertFalse(restored.landscapeLyricsEnabled)
        assertEquals(customCollection, restored.collectionLayoutPreferences)
        assertEquals(customVisualizer, prefsStore.loadVisualizerPreferences())
        assertFalse(prefsStore.loadLandscapeLyricsEnabled())
        assertEquals(customCollection, prefsStore.loadCollectionLayoutPreferences())

        // Backward compatibility with v2.2.0 JSON lacking v2.2.1 keys
        val legacyJson = """{"schemaVersion":1,"appName":"Davoo Player"}"""
        val legacyRestored = backupManager.importFromJsonString(legacyJson)
        assertEquals(VisualizerPreferences(), legacyRestored.visualizerPreferences)
        assertTrue(legacyRestored.landscapeLyricsEnabled)
        assertEquals(CollectionLayoutPreferences(), legacyRestored.collectionLayoutPreferences)

        context.getSharedPreferences("sonora_audio_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString(
                "visualizer_preferences_json",
                """{"enabled":false,"styleName":"FUTURE_STYLE","densityName":"HIGH","colorModeName":"THEME_ACCENT"}"""
            )
            .commit()
        assertEquals(
            VisualizerPreferences(
                enabled = false,
                style = VisualizerStyle.BARS,
                density = VisualizerDensity.HIGH,
                colorMode = VisualizerColorMode.THEME_ACCENT
            ),
            prefsStore.loadVisualizerPreferences()
        )
    }

    @Test
    fun `albumsScreen keeps persistent settings button and supports grid, circles and list layouts`() {
        val albums = listOf(
            AlbumGroup(
                albumName = "Analog Sessions",
                artist = "Davoo Quintet",
                albumArtUri = null,
                tracks = listOf(sampleTrack),
                totalDurationMs = sampleTrack.durationMs,
                hasFlac = true,
                year = 2024
            )
        )
        val artists = listOf(
            ArtistGroup(
                artistName = "Davoo Quintet",
                albumCount = 1,
                tracks = listOf(sampleTrack),
                albumArtUri = null,
                totalDurationMs = sampleTrack.durationMs
            )
        )
        var settingsClicks = 0
        var layoutState by mutableStateOf(CollectionLayoutPreferences(CollectionViewStyle.GRID, 3))

        composeTestRule.setContent {
            SonoraTheme {
                AlbumsScreen(
                    albums = albums,
                    artists = artists,
                    onAlbumClick = {},
                    onOpenSettings = { settingsClicks++ },
                    collectionLayout = layoutState,
                    bottomContentPadding = PaddingValues(0.dp)
                )
            }
        }

        composeTestRule.onNodeWithTag("albums_settings_button").assertIsDisplayed().performClick()
        assertEquals(1, settingsClicks)
        composeTestRule.onNodeWithTag("albums_collection_grid").assertIsDisplayed()

        // Switch to CIRCLES -> still uses grid layout for both Albums and Artists
        layoutState = CollectionLayoutPreferences(CollectionViewStyle.CIRCLES, 4)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("albums_collection_grid").assertIsDisplayed()

        composeTestRule.onNodeWithTag("collection_tab_artists").performClick()
        composeTestRule.onNodeWithTag("artists_collection_grid").assertIsDisplayed()

        // Switch to LIST -> uses list containers for Artists and Albums
        layoutState = CollectionLayoutPreferences(CollectionViewStyle.LIST, 2)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("artists_collection_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("collection_tab_albums").performClick()
        composeTestRule.onNodeWithTag("albums_collection_list").assertIsDisplayed()
    }

    @Test
    fun `settingsScreen updates visualizer, landscape split and collection layout options`() {
        var visualizerState by mutableStateOf(VisualizerPreferences())
        var landscapeState by mutableStateOf(true)
        var collectionState by mutableStateOf(CollectionLayoutPreferences())

        composeTestRule.setContent {
            SonoraTheme {
                SettingsScreen(
                    totalTracksCount = 12,
                    isScanning = false,
                    excludedFoldersCount = 0,
                    sdCardFoldersCount = 0,
                    audioSettings = AudioSettings(),
                    isSleepTimerActive = false,
                    preferredTranslationEngine = com.example.ai.TranslationEngine.GOOGLE,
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
                    bottomContentPadding = PaddingValues(0.dp),
                    visualizerPreferences = visualizerState,
                    onUpdateVisualizerPreferences = { visualizerState = it },
                    landscapeLyricsEnabled = landscapeState,
                    onToggleLandscapeLyrics = { landscapeState = it },
                    collectionLayoutPreferences = collectionState,
                    onUpdateCollectionLayoutPreferences = { collectionState = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_categories"))
        composeTestRule.onNodeWithTag("settings_category_appearance").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_visualizer_style_wave"))
        composeTestRule.onNodeWithTag("settings_visualizer_style_wave").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VisualizerStyle.WAVE, visualizerState.style)

        for (style in listOf(
            VisualizerStyle.SQUARES,
            VisualizerStyle.ANALOG_VU,
            VisualizerStyle.MIRRORED,
            VisualizerStyle.DOTS
        )) {
            val styleTag = "settings_visualizer_style_${style.name.lowercase()}"
            composeTestRule.onNodeWithTag("settings_list")
                .performScrollToNode(hasTestTag(styleTag))
            composeTestRule.onNodeWithTag(styleTag).performScrollTo().performClick()
            composeTestRule.waitForIdle()
            assertEquals(style, visualizerState.style)
        }

        composeTestRule.onNodeWithTag("settings_visualizer_density_high").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VisualizerDensity.HIGH, visualizerState.density)

        composeTestRule.onNodeWithTag("settings_visualizer_color_theme_accent").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VisualizerColorMode.THEME_ACCENT, visualizerState.colorMode)

        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_categories"))
        composeTestRule.onNodeWithTag("settings_category_lyrics").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_landscape_lyrics_switch"))
        composeTestRule.onNodeWithTag("settings_landscape_lyrics_switch")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        composeTestRule.waitForIdle()
        assertFalse(landscapeState)

        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_categories"))
        composeTestRule.onNodeWithTag("settings_category_library").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_collection_style_circles"))
        composeTestRule.onNodeWithTag("settings_collection_style_circles").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CollectionViewStyle.CIRCLES, collectionState.viewStyle)

        composeTestRule.onNodeWithTag("settings_collection_cols_3").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, collectionState.columnsPerRow)
    }

    @Test
    fun `nowPlayingScreen renders audio visualizer and adaptive badges according to settings`() {
        var visualizerState by mutableStateOf(VisualizerPreferences(enabled = true))
        val playbackState = PlaybackUiState(
            currentTrack = sampleTrack,
            isPlaying = true,
            durationMs = sampleTrack.durationMs,
            techSpecs = AudioTechSpecs(
                sampleRateHz = 96_000,
                bitrateBps = 2_850_000,
                channelCount = 2,
                bitsPerSample = 24
            )
        )

        composeTestRule.setContent {
            SonoraTheme {
                NowPlayingScreen(
                    playbackState = playbackState,
                    audioSettings = AudioSettings(dynamicArtworkColors = true),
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

        composeTestRule.onNodeWithTag("now_playing_audio_visualizer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("now_playing_tech_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("now_playing_output_badge").assertIsDisplayed()

        for (style in VisualizerStyle.entries) {
            visualizerState = visualizerState.copy(style = style)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("now_playing_audio_visualizer").assertIsDisplayed()
        }

        visualizerState = visualizerState.copy(enabled = false)
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("now_playing_audio_visualizer").assertCountEquals(0)
    }

    @Test
    fun `lyricsBottomSheet shows landscape split layout when enabled and hides it when disabled`() {
        var landscapeEnabled by mutableStateOf(true)
        val lyrics = LyricsData(
            lines = (1..12).map { i ->
                LyricLine(timestampMs = i * 3_000L, text = "Verse line number $i")
            },
            isSynced = true,
            sourceLabel = "NetEase"
        )

        composeTestRule.setContent {
            SonoraTheme {
                Box(modifier = Modifier.requiredSize(width = 800.dp, height = 400.dp)) {
                    LyricsBottomSheet(
                        track = sampleTrack,
                        lyrics = lyrics,
                        isLoading = false,
                        positionMs = 36_000L,
                        onSeekTo = {},
                        onPickLrcFile = {},
                        onDismiss = {},
                        landscapeLyricsEnabled = landscapeEnabled
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("landscape_lyrics_split_layout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("spotify_lyrics_list").assertIsDisplayed()

        landscapeEnabled = false
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("landscape_lyrics_split_layout").assertCountEquals(0)
        composeTestRule.onNodeWithTag("spotify_lyrics_list").assertIsDisplayed()
    }

    @Test
    fun `share renderer supports landscape 16-9 player split, portrait lyrics menu, render session cache, and edge cases`() {
        assertEquals(720, ShareVideoResolution.HD_720P.widthFor(ShareOrientation.PORTRAIT))
        assertEquals(1280, ShareVideoResolution.HD_720P.heightFor(ShareOrientation.PORTRAIT))
        assertEquals(1280, ShareVideoResolution.HD_720P.widthFor(ShareOrientation.LANDSCAPE))
        assertEquals(720, ShareVideoResolution.HD_720P.heightFor(ShareOrientation.LANDSCAPE))
        assertEquals(1920, ShareVideoResolution.FHD_1080P.widthFor(ShareOrientation.LANDSCAPE))
        assertEquals(1080, ShareVideoResolution.FHD_1080P.heightFor(ShareOrientation.LANDSCAPE))
        assertEquals(1920, LyricsShareCardRenderer.pngWidthFor(ShareOrientation.LANDSCAPE))
        assertEquals(1080, LyricsShareCardRenderer.pngHeightFor(ShareOrientation.LANDSCAPE))

        val verses = listOf(
            ShareLyricVerse(startMs = 5_000L, endMs = 9_000L, text = "First amber verse", secondaryText = "Primer verso ámbar"),
            ShareLyricVerse(startMs = 9_000L, endMs = 14_000L, text = "Second verse resonates", secondaryText = "El segundo verso resuena"),
            ShareLyricVerse(startMs = 14_000L, endMs = 19_000L, text = "Closing chorus line", secondaryText = "Línea final del estribillo")
        )
        val landscapeSpec = LyricsShareClipSpec(
            track = sampleTrack,
            startMs = 4_000L, // starts slightly before first verse
            endMs = 20_000L, // extends past last verse
            isSyncedLyrics = true,
            verses = verses,
            style = ShareCardStyle.DYNAMIC_ARTWORK,
            format = ShareOutputFormat.VIDEO_MP4,
            contentMode = ShareLyricsContentMode.BILINGUAL,
            fontChoice = ShareLyricsFont.PLUS_JAKARTA,
            alignment = ShareLyricsAlignment.LEFT,
            lyricsOnlyMode = false,
            showWatermark = true,
            orientation = ShareOrientation.LANDSCAPE,
            template = ShareCardTemplate.LANDSCAPE_PLAYER,
            dynamicAccentColorInt = 0xFFD98A3A.toInt(),
            dynamicBackdropColorInt = 0xFF19120B.toInt()
        )

        val landscapeBmp = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
        val landscapeSession = LyricsShareCardRenderer.createRenderSession(
            context = context,
            width = 640,
            height = 360,
            spec = landscapeSpec,
            isStaticImage = false
        )
        // Render frame at start (before first verse), mid transition, and tail (past last verse)
        listOf(0L, 5_150L, 15_500L).forEach { elapsed ->
            LyricsShareCardRenderer.drawShareCardFrame(
                canvas = Canvas(landscapeBmp),
                width = 640,
                height = 360,
                spec = landscapeSpec,
                artworkBitmap = null,
                blurredBgBitmap = null,
                frameElapsedMs = elapsed,
                isStaticImage = false,
                customPhotoBitmap = null,
                context = context,
                renderSession = landscapeSession
            )
        }
        assertEquals(640, landscapeBmp.width)
        assertEquals(360, landscapeBmp.height)
        landscapeBmp.recycle()

        // Portrait Lyrics Menu + static PNG + Unsynced landscape lyrics-only fallback
        val portraitSpec = landscapeSpec.copy(
            orientation = ShareOrientation.PORTRAIT,
            template = ShareCardTemplate.LYRICS_MENU,
            format = ShareOutputFormat.IMAGE_PNG
        )
        val portraitBmp = Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888)
        LyricsShareCardRenderer.drawShareCardFrame(
            canvas = Canvas(portraitBmp),
            width = 360,
            height = 640,
            spec = portraitSpec,
            artworkBitmap = null,
            blurredBgBitmap = null,
            frameElapsedMs = 0L,
            isStaticImage = true,
            context = context
        )
        portraitBmp.recycle()

        val unsyncedLandscapeOnlySpec = LyricsShareClipSpec(
            track = sampleTrack,
            startMs = 0L,
            endMs = 15_000L,
            isSyncedLyrics = false,
            verses = emptyList(),
            plainExcerpt = "Line one without timestamps\nLine two without timestamps",
            lyricsOnlyMode = true,
            orientation = ShareOrientation.LANDSCAPE,
            template = ShareCardTemplate.LANDSCAPE_PLAYER,
            showWatermark = false
        )
        val unsyncedBmp = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
        LyricsShareCardRenderer.drawShareCardFrame(
            canvas = Canvas(unsyncedBmp),
            width = 640,
            height = 360,
            spec = unsyncedLandscapeOnlySpec,
            artworkBitmap = null,
            blurredBgBitmap = null,
            frameElapsedMs = 4_000L,
            isStaticImage = false,
            context = context
        )
        unsyncedBmp.recycle()
    }

    @Test
    fun `lyrics share sheet switches between landscape player template and portrait lyrics menu and emits matching export spec`() {
        val lyrics = LyricsData(
            lines = listOf(
                LyricLine(timestampMs = 10_000L, text = "First line", secondaryText = "Primera línea"),
                LyricLine(timestampMs = 14_000L, text = "Second line", secondaryText = "Segunda línea"),
                LyricLine(timestampMs = 19_000L, text = "Third line", secondaryText = "Tercera línea")
            ),
            isSynced = true,
            sourceLabel = "NetEase",
            hasEmbeddedTranslation = true
        )
        var capturedSpec: LyricsShareClipSpec? = null

        composeTestRule.setContent {
            SonoraTheme {
                LyricsShareSheet(
                    track = sampleTrack,
                    lyrics = lyrics,
                    translatedLyrics = null,
                    initialPositionMs = 10_500L,
                    onStartExport = { capturedSpec = it },
                    onCancelExport = {},
                    onExportReady = {},
                    onDismiss = {}
                )
            }
        }

        // Select Reproductor horizontal template -> switches orientation to LANDSCAPE and shows preview + watermark
        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_template_landscape_player"))
        composeTestRule.onNodeWithTag("share_template_landscape_player").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("share_export_button").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(capturedSpec)
        assertEquals(ShareCardTemplate.LANDSCAPE_PLAYER, capturedSpec!!.template)
        assertEquals(ShareOrientation.LANDSCAPE, capturedSpec!!.orientation)
        assertTrue(capturedSpec!!.showWatermark)
        assertFalse(capturedSpec!!.lyricsOnlyMode)

        // Switch orientation back to PORTRAIT while keeping LANDSCAPE_PLAYER template, and pick Outfit font
        composeTestRule.onNodeWithTag("share_orientation_portrait").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_font_outfit"))
        composeTestRule.onNodeWithTag("share_font_outfit").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("share_export_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(ShareOrientation.PORTRAIT, capturedSpec!!.orientation)
        assertEquals(ShareCardTemplate.LANDSCAPE_PLAYER, capturedSpec!!.template)
        assertEquals(ShareLyricsFont.OUTFIT, capturedSpec!!.fontChoice)
    }
}
