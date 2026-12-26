package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PlaybackPreferencesStore
import com.example.model.AudioFormat
import com.example.model.AudioSettings
import com.example.model.AudioTrack
import com.example.model.EqBandInfo
import com.example.model.EqualizerProCalculator
import com.example.model.HeadphoneEqProfile
import com.example.model.LyricLine
import com.example.model.LyricsData
import com.example.model.TEN_BAND_CENTERS_HZ
import com.example.share.LyricsShareClipCalculator
import com.example.ui.components.CreditsBottomSheet
import com.example.ui.components.EqualizerAndDspSheet
import com.example.ui.components.LyricsShareSheet
import com.example.ui.screens.computePlaylistDragAutoScrollDeltaPx
import com.example.ui.screens.smoothPlaylistDragAutoScrollStepPx
import com.example.ui.theme.SonoraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Block2Features230Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val sampleTrack = AudioTrack(
        id = "track_230",
        contentUri = "content://media/external/audio/media/230",
        title = "Midnight Telemetry",
        artist = "DavooPunk",
        album = "Horizon 2.3",
        albumId = 230L,
        albumArtUri = null,
        durationMs = 240_000L,
        format = AudioFormat.FLAC,
        mimeType = "audio/flac",
        sizeBytes = 28_000_000L,
        dateAddedSec = 1_700_000_000L,
        folderName = "Music"
    )

    @Test
    fun `preview lyrics fit scales many verses without collapsing font size`() {
        val sixLineMetrics = LyricsShareClipCalculator.computePreviewLyricsFit(
            verseCount = 6,
            totalCharCount = 190,
            availableHeightDp = 170f,
            availableWidthDp = 210f,
            showTranslationLine = false,
            textSizeMultiplier = 1.0f,
            isCompactSplit = false,
            isStaticImage = true
        )
        val manyBilingualMetrics = LyricsShareClipCalculator.computePreviewLyricsFit(
            verseCount = 22,
            totalCharCount = 920,
            availableHeightDp = 170f,
            availableWidthDp = 210f,
            showTranslationLine = true,
            textSizeMultiplier = 1.15f,
            isCompactSplit = true,
            isStaticImage = true
        )

        assertTrue(sixLineMetrics.primaryFontSp >= manyBilingualMetrics.primaryFontSp)
        assertTrue(manyBilingualMetrics.primaryFontSp >= 4.4f)
        assertTrue(manyBilingualMetrics.secondaryFontSp >= 4.2f)
        assertFalse(manyBilingualMetrics.fitsWithoutScrolling)
    }

    @Test
    fun `preserveElapsedAcrossRangeChange keeps playback continuous when adding or removing lines`() {
        // Playing at absolute position 17_500ms (start 12_000 + elapsed 5_500)
        val expandedElapsed = LyricsShareClipCalculator.preserveElapsedAcrossRangeChange(
            previousElapsedMs = 5_500L,
            previousStartMs = 12_000L,
            newStartMs = 9_000L,
            newEndMs = 30_000L
        )
        assertEquals(8_500L, expandedElapsed)

        // When user shrinks the start past current absolute position, clamp to 0 instead of negative
        val shrunkStartElapsed = LyricsShareClipCalculator.preserveElapsedAcrossRangeChange(
            previousElapsedMs = 2_000L,
            previousStartMs = 10_000L,
            newStartMs = 15_000L,
            newEndMs = 28_000L
        )
        assertEquals(0L, shrunkStartElapsed)

        // When end shrinks before absolute position, clamp cleanly to new duration
        val shrunkEndElapsed = LyricsShareClipCalculator.preserveElapsedAcrossRangeChange(
            previousElapsedMs = 14_000L,
            previousStartMs = 10_000L,
            newStartMs = 10_000L,
            newEndMs = 18_000L
        )
        assertEquals(8_000L, shrunkEndElapsed)
    }

    @Test
    fun `clampTrimRangeFromSlider enforces min 1s max 90s and pushes active thumb boundary`() {
        val expandedOverMax = LyricsShareClipCalculator.clampTrimRangeFromSlider(
            previousStartMs = 20_000L,
            previousEndMs = 50_000L,
            requestedStartMs = 20_000L,
            requestedEndMs = 135_000L,
            trackDurationMs = 240_000L
        )
        assertEquals(135_000L, expandedOverMax.second)
        assertEquals(45_000L, expandedOverMax.first)
        assertEquals(LyricsShareClipCalculator.MAX_CLIP_DURATION_MS, expandedOverMax.second - expandedOverMax.first)

        val tooShort = LyricsShareClipCalculator.clampTrimRangeFromSlider(
            previousStartMs = 10_000L,
            previousEndMs = 20_000L,
            requestedStartMs = 19_800L,
            requestedEndMs = 20_000L,
            trackDurationMs = 240_000L
        )
        assertEquals(1_000L, tooShort.second - tooShort.first)
    }

    @Test
    fun `equalizer pro calculator sculpts bands, maps touch coords, and computes safe preamp`() {
        val (firstBand, firstGain) = EqualizerProCalculator.mapTouchToBandAndGain(0f, 0f)
        assertEquals(0, firstBand)
        assertEquals(1200, firstGain)

        val (lastBand, lastGain) = EqualizerProCalculator.mapTouchToBandAndGain(1f, 1f)
        assertEquals(9, lastBand)
        assertEquals(-1200, lastGain)

        val flat = List(10) { 0 }
        val sculpted = EqualizerProCalculator.sculptBandsAlongDrag(
            currentGainsMb = flat,
            previousBandIdx = 2,
            targetBandIdx = 6,
            targetGainMb = 800
        )
        assertEquals(200, sculpted[3])
        assertEquals(400, sculpted[4])
        assertEquals(600, sculpted[5])
        assertEquals(800, sculpted[6])

        assertEquals(-8.0f, EqualizerProCalculator.recommendSafePreampDb(sculpted), 0.01f)
        assertEquals(0f, EqualizerProCalculator.recommendSafePreampDb(listOf(-400, -200, 0, -100, -50)), 0.01f)
    }

    @Test
    fun `custom eq profiles support save, rename, and delete round-trip`() {
        val prefsStore = PlaybackPreferencesStore(context)
        prefsStore.saveCustomEqProfiles(emptyList())

        val profile = HeadphoneEqProfile(
            id = "custom_test_1",
            brand = "Personal",
            model = "Mi Curva Studio",
            formFactor = "Perfil guardado",
            preampDb = -3.5f,
            bandGainsMb = listOf(300, 250, 100, 0, -50, 50, 150, 200, 250, 150),
            isCustom = true
        )
        prefsStore.saveCustomEqProfile(profile)
        assertEquals("Mi Curva Studio", prefsStore.loadCustomEqProfiles().first().model)

        // Blank rename is safely ignored
        prefsStore.renameCustomEqProfile(profile.id, "   ")
        assertEquals("Mi Curva Studio", prefsStore.loadCustomEqProfiles().first().model)

        // Valid rename trims extra whitespace and persists
        prefsStore.renameCustomEqProfile(profile.id, "  Monitor   IEM  Pro ")
        val renamed = prefsStore.loadCustomEqProfiles()
        assertEquals(1, renamed.size)
        assertEquals("Monitor IEM Pro", renamed.first().model)

        prefsStore.deleteCustomEqProfile(profile.id)
        assertTrue(prefsStore.loadCustomEqProfiles().isEmpty())
    }

    @Test
    fun `playlist drag auto-scroll stops cleanly on edge exit and direction reversal`() {
        // Middle of viewport -> 0
        assertEquals(
            0f,
            computePlaylistDragAutoScrollDeltaPx(
                pointerYInViewport = 500f,
                viewportHeightPx = 1000f,
                edgeZonePx = 120f,
                maxStepPx = 24f,
                canScrollBackward = true,
                canScrollForward = true
            ),
            0.001f
        )

        val downTarget = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 960f,
            viewportHeightPx = 1000f,
            edgeZonePx = 120f,
            maxStepPx = 24f,
            canScrollBackward = true,
            canScrollForward = true
        )
        assertTrue(downTarget > 0f)

        // Smooth ramp on first frame then progress
        val frame1 = smoothPlaylistDragAutoScrollStepPx(0f, downTarget, 16f)
        val frame2 = smoothPlaylistDragAutoScrollStepPx(frame1, downTarget, 16f)
        assertTrue(frame1 > 0f && frame2 > frame1 && frame2 <= downTarget)

        // Moving finger out of edge -> immediate 0
        assertEquals(0f, smoothPlaylistDragAutoScrollStepPx(frame2, 0f, 16f), 0.001f)

        // Instant direction flip -> immediate 0 without downward carryover
        val upTarget = computePlaylistDragAutoScrollDeltaPx(
            pointerYInViewport = 30f,
            viewportHeightPx = 1000f,
            edgeZonePx = 120f,
            maxStepPx = 24f,
            canScrollBackward = true,
            canScrollForward = true
        )
        assertTrue(upTarget < 0f)
        assertEquals(0f, smoothPlaylistDragAutoScrollStepPx(frame2, upTarget, 16f), 0.001f)
    }

    @Test
    fun `lyrics share sheet keeps many lines visible and exposes scrub slider`() {
        val longLines = (1..18).map { i ->
            LyricLine(
                timestampMs = i * 4_000L,
                text = "Verso extendido número $i de prueba continua",
                secondaryText = "Extended verse number $i"
            )
        }
        val lyrics = LyricsData(
            lines = longLines,
            isSynced = true,
            sourceLabel = "LRCLIB",
            hasEmbeddedTranslation = true
        )

        composeTestRule.setContent {
            SonoraTheme {
                LyricsShareSheet(
                    track = sampleTrack,
                    lyrics = lyrics,
                    translatedLyrics = null,
                    initialPositionMs = 8_000L,
                    onStartExport = {},
                    onCancelExport = {},
                    onExportReady = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("share_live_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_preview_scrub_slider"))
        composeTestRule.onNodeWithTag("share_preview_scrub_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_lazy_column")
            .performScrollToNode(hasTestTag("share_trim_range_slider"))
        composeTestRule.onNodeWithTag("share_trim_range_slider").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `equalizer pro sheet exposes interactive curve, auto preamp, stereo reset, and custom rename`() {
        val bands = TEN_BAND_CENTERS_HZ.mapIndexed { idx, hz ->
            EqBandInfo(index = idx, centerFreqHz = hz, minLevelMb = -1200, maxLevelMb = 1200, currentLevelMb = if (idx == 0) 600 else 0)
        }
        val customProfile = HeadphoneEqProfile(
            id = "custom_ui_1",
            brand = "Personal",
            model = "Perfil Inicial",
            formFactor = "Perfil guardado",
            preampDb = -2.0f,
            bandGainsMb = bands.map { it.currentLevelMb },
            isCustom = true
        )
        var latestSettings = AudioSettings(
            eqEnabled = true,
            bandGainsMb = bands.map { it.currentLevelMb },
            preampDb = 0f,
            stereoBalance = 0.5f,
            activeProfileId = customProfile.id,
            activeProfileName = customProfile.fullName
        )
        var renamedTo: String? = null

        composeTestRule.setContent {
            SonoraTheme {
                EqualizerAndDspSheet(
                    settings = latestSettings,
                    bands = bands,
                    onUpdateSettings = { latestSettings = it },
                    onDismiss = {},
                    customProfiles = listOf(customProfile),
                    onRenameCustomProfile = { _, name -> renamedTo = name }
                )
            }
        }

        composeTestRule.onNodeWithTag("eq_frequency_curve_canvas").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("preamp_auto_button").performScrollTo().performClick()
        assertEquals(-6.0f, latestSettings.preampDb, 0.01f)

        composeTestRule.onNodeWithTag("rename_custom_eq_profile_${customProfile.id}")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("rename_custom_eq_profile_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rename_custom_eq_profile_name_input")
            .performTextReplacement("Perfil Renombrado")
        composeTestRule.onNodeWithTag("confirm_rename_eq_profile_button").performClick()
        assertEquals("Perfil Renombrado", renamedTo)

        composeTestRule.onNodeWithTag("stereo_balance_reset_button").performScrollTo().performClick()
        assertEquals(0f, latestSettings.stereoBalance, 0.01f)
    }

    @Test
    fun `in-app changelog promotes v2_3_0 as current release`() {
        composeTestRule.setContent {
            SonoraTheme {
                CreditsBottomSheet(onDismiss = {})
            }
        }

        val currentLabel = context.getString(R.string.label_release_current)
        val currentVersion = context.getString(R.string.changelog_232_version)
        composeTestRule.onNodeWithTag("about_tab_changelog").performClick()
        composeTestRule.onNodeWithTag("about_content_list")
            .performScrollToNode(androidx.compose.ui.test.hasText(currentVersion))
        composeTestRule.onNodeWithText(currentVersion).assertIsDisplayed()
        composeTestRule.onNodeWithText(currentLabel).assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_content_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("v2.3.0"))
        composeTestRule.onNodeWithText("v2.3.0").assertIsDisplayed()
    }
}
