package com.example

import com.example.model.AppThemeMode
import com.example.model.AppearancePreferences
import com.example.model.BottomChromeStyle
import com.example.model.CustomThemeColors
import com.example.model.LibraryMetadataVisibility
import com.example.model.LibraryViewMode
import com.example.model.NavTabConfig
import com.example.model.NavTabId
import com.example.model.NowPlayingArtworkStyle
import com.example.model.NowPlayingProgressStyle
import com.example.model.NowPlayingSecondaryControls
import com.example.model.ThemePreset
import com.example.model.UiConfigImportResult
import com.example.model.UiCornerStyle
import com.example.model.UiCustomizationConfig
import com.example.model.UiCustomizationJson
import com.example.model.UiDesignPreset
import com.example.model.UiFontFamily
import com.example.model.UiIconStyle
import com.example.model.UiThemeMode
import com.example.ui.screens.uniqueCollectionKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiCustomizationConfigTest {

    @Test
    fun `default config has expected safe defaults`() {
        val defaults = UiCustomizationConfig()
        assertEquals(UiThemeMode.DARK, defaults.themeMode)
        assertFalse(defaults.materialYouEnabled)
        assertTrue(defaults.dynamicArtworkColors)
        assertEquals(ThemePreset.COPPER_AMBER, defaults.preset)
        assertEquals(UiFontFamily.SYSTEM, defaults.fontFamily)
        assertEquals(1.0f, defaults.textScale, 0.0001f)
        assertEquals(UiCornerStyle.ROUNDED, defaults.cornerStyle)
        assertEquals(UiIconStyle.ROUNDED, defaults.iconStyle)
        assertEquals(LibraryViewMode.DETAILED_LIST, defaults.libraryViewMode)
        assertEquals(4, defaults.navTabs.size)
        assertTrue(defaults.navTabs.all { it.visible })
        assertEquals(NowPlayingArtworkStyle.ROUNDED, defaults.artworkStyle)
        assertEquals(NowPlayingProgressStyle.LINE, defaults.progressStyle)
        assertNull(defaults.miniPlayerBgArgb)
        assertNull(defaults.sliderTrackArgb)
    }

    @Test
    fun `export and import json roundtrips full customization config`() {
        val custom = UiCustomizationConfig(
            themeMode = UiThemeMode.AMOLED,
            materialYouEnabled = true,
            dynamicArtworkColors = false,
            preset = ThemePreset.CUSTOM,
            customColors = CustomThemeColors(
                primaryArgb = 0xFF12AB34L,
                secondaryArgb = 0xFF56CD78L,
                backgroundArgb = 0xFF000000L,
                surfaceArgb = 0xFF0A0A0EL,
                textArgb = 0xFFF8FAFCAL and 0xFFFFFFFFL
            ),
            miniPlayerBgArgb = 0xFF161822L,
            sliderTrackArgb = 0xFF334155L,
            fontFamily = UiFontFamily.MONOSPACE,
            textScale = 1.25f,
            cornerStyle = UiCornerStyle.PILL,
            iconStyle = UiIconStyle.SHARP,
            libraryViewMode = LibraryViewMode.GRID_3,
            libraryMetadata = LibraryMetadataVisibility(
                showDuration = false,
                showFormatBitrate = true,
                showAlbum = true
            ),
            navTabs = listOf(
                NavTabConfig(NavTabId.PLAYLISTS, visible = true),
                NavTabConfig(NavTabId.LIBRARY, visible = true),
                NavTabConfig(NavTabId.STATISTICS, visible = false),
                NavTabConfig(NavTabId.ALBUMS, visible = true)
            ),
            artworkStyle = NowPlayingArtworkStyle.SPINNING_VINYL,
            progressStyle = NowPlayingProgressStyle.ANIMATED_WAVE,
            nowPlayingControls = NowPlayingSecondaryControls(
                showShuffle = false,
                showRepeat = true,
                showFavorite = false,
                showBottomTabs = true
            )
        ).sanitized()

        val exported = UiCustomizationJson.exportJson(custom)
        val result = UiCustomizationJson.importJson(exported)

        assertTrue(result is UiConfigImportResult.Success)
        val imported = (result as UiConfigImportResult.Success).config
        assertEquals(custom, imported)
    }

    @Test
    fun `partial json fills omitted properties with defaults`() {
        val partialJson = """
            {
              "themeMode": "AMOLED",
              "fontFamily": "SERIF",
              "primaryArgb": "#E11D48"
            }
        """.trimIndent()

        val result = UiCustomizationJson.importJson(partialJson)
        assertTrue(result is UiConfigImportResult.Success)
        val config = (result as UiConfigImportResult.Success).config
        assertEquals(UiThemeMode.AMOLED, config.themeMode)
        assertEquals(UiFontFamily.SERIF, config.fontFamily)
        assertEquals(0xFFE11D48L, config.customColors.primaryArgb)
        assertEquals(UiCornerStyle.ROUNDED, config.cornerStyle)
        assertEquals(LibraryViewMode.DETAILED_LIST, config.libraryViewMode)
        assertEquals(4, config.navTabs.size)
    }

    @Test
    fun `invalid and empty json return Error and decodeOrDefault falls back safely`() {
        val blank = UiCustomizationJson.importJson("   ")
        val corrupt = UiCustomizationJson.importJson("{not valid json")
        val arrayRoot = UiCustomizationJson.importJson("[1, 2, 3]")
        val unrelated = UiCustomizationJson.importJson("""{"hello": "world"}""")

        assertTrue(blank is UiConfigImportResult.Error)
        assertTrue(corrupt is UiConfigImportResult.Error)
        assertTrue(arrayRoot is UiConfigImportResult.Error)
        assertTrue(unrelated is UiConfigImportResult.Error)

        assertEquals(UiCustomizationConfig(), UiCustomizationJson.decodeOrDefault("corrupt{"))
        assertEquals(UiCustomizationConfig(), UiCustomizationJson.decodeOrDefault(null))
    }

    @Test
    fun `sanitization clamps textScale deduplicates navTabs and guarantees one visible tab`() {
        val outOfBounds = UiCustomizationConfig(
            textScale = 3.4f,
            navTabs = listOf(
                NavTabConfig(NavTabId.ALBUMS, visible = false),
                NavTabConfig(NavTabId.ALBUMS, visible = false),
                NavTabConfig(NavTabId.PLAYLISTS, visible = false)
            )
        ).sanitized()

        assertEquals(UiCustomizationConfig.MAX_TEXT_SCALE, outOfBounds.textScale, 0.0001f)
        assertEquals(4, outOfBounds.navTabs.size)
        assertEquals(4, outOfBounds.navTabs.map { it.id }.distinct().size)
        assertTrue(outOfBounds.navTabs.any { it.visible })
        assertTrue(outOfBounds.navTabs.first { it.id == NavTabId.LIBRARY }.visible)

        val nanScale = UiCustomizationConfig(textScale = Float.NaN).sanitized()
        assertEquals(1.0f, nanScale.textScale, 0.0001f)
    }

    @Test
    fun `invalid enums in json produce warnings and keep valid sibling fields`() {
        val json = """
            {
              "themeMode": "UNKNOWN_MODE",
              "libraryViewMode": "GRID_4",
              "textScale": 0.40
            }
        """.trimIndent()

        val result = UiCustomizationJson.importJson(json)
        assertTrue(result is UiConfigImportResult.Success)
        val success = result as UiConfigImportResult.Success
        assertTrue(success.warnings.isNotEmpty())
        assertEquals(UiThemeMode.DARK, success.config.themeMode)
        assertEquals(LibraryViewMode.GRID_4, success.config.libraryViewMode)
        assertEquals(UiCustomizationConfig.MIN_TEXT_SCALE, success.config.textScale, 0.0001f)
    }

    @Test
    fun `mergedWithAppearance preserves AMOLED when appearance uses dark mode`() {
        val amoledConfig = UiCustomizationConfig(
            themeMode = UiThemeMode.AMOLED,
            fontFamily = UiFontFamily.ROUNDED_SANS
        )
        val updatedAppearance = AppearancePreferences(
            themeMode = AppThemeMode.DARK,
            preset = ThemePreset.EMERALD,
            dynamicArtworkColors = false
        )

        val merged = amoledConfig.mergedWithAppearance(updatedAppearance)
        assertEquals(UiThemeMode.AMOLED, merged.themeMode)
        assertEquals(ThemePreset.EMERALD, merged.preset)
        assertFalse(merged.dynamicArtworkColors)
        assertEquals(UiFontFamily.ROUNDED_SANS, merged.fontFamily)

        val switchedLight = merged.mergedWithAppearance(updatedAppearance.copy(themeMode = AppThemeMode.LIGHT))
        assertEquals(UiThemeMode.LIGHT, switchedLight.themeMode)
    }

    @Test
    fun `uniqueCollectionKey produces 100 percent unique keys even when names collide`() {
        val duplicateAlbumNames = listOf(
            0L to "Greatest Hits",
            0L to "Greatest Hits",
            42L to "Greatest Hits",
            42L to "Greatest Hits",
            0L to "",
            0L to ""
        )
        val albumKeys = duplicateAlbumNames.mapIndexed { idx, (id, name) ->
            uniqueCollectionKey("album", "${id}_$name", idx)
        }
        assertEquals(albumKeys.size, albumKeys.distinct().size)

        val duplicateArtists = listOf("Various Artists", "Various Artists", "")
        val artistKeys = duplicateArtists.mapIndexed { idx, name ->
            uniqueCollectionKey("artist", name, idx)
        }
        assertEquals(artistKeys.size, artistKeys.distinct().size)

        val duplicateFolders = listOf("Music/CD1", "Music/CD1", "Download")
        val folderKeys = duplicateFolders.mapIndexed { idx, path ->
            uniqueCollectionKey("dir", path, idx)
        }
        assertEquals(folderKeys.size, folderKeys.distinct().size)

        val duplicateTrackIds = listOf("track-1", "track-1", "track-2", "track-1")
        val trackKeys = duplicateTrackIds.mapIndexed { idx, id ->
            uniqueCollectionKey("album_track_d1", id, idx)
        }
        assertEquals(trackKeys.size, trackKeys.distinct().size)
    }

    @Test
    fun `reference design presets disable dynamic artwork bleed and use exact brand accents`() {
        val base = UiCustomizationConfig(
            dynamicArtworkColors = true,
            libraryViewMode = LibraryViewMode.GRID_2
        )

        val liquidGlass = UiDesignPreset.LIQUID_GLASS.applyTo(base)
        assertEquals(UiThemeMode.AMOLED, liquidGlass.themeMode)
        assertFalse(liquidGlass.dynamicArtworkColors)
        assertEquals(0xFFFA243CL, liquidGlass.customColors.primaryArgb)
        assertEquals(0xFF000000L, liquidGlass.customColors.backgroundArgb)
        assertEquals(0xFF1C1C1EL, liquidGlass.customColors.surfaceArgb)
        assertEquals(BottomChromeStyle.LIQUID_GLASS_FLOATING, liquidGlass.bottomChromeStyle)
        assertEquals(LibraryViewMode.COMPACT_LIST, liquidGlass.libraryViewMode)
        assertEquals(NowPlayingProgressStyle.THIN_MINIMAL, liquidGlass.progressStyle)
        assertFalse(liquidGlass.nowPlayingControls.showShuffle)
        assertFalse(liquidGlass.nowPlayingControls.showRepeat)
        assertFalse(liquidGlass.nowPlayingControls.showFavorite)

        val streamGreen = UiDesignPreset.STREAM_GREEN.applyTo(base)
        assertFalse(streamGreen.dynamicArtworkColors)
        assertEquals(0xFF1DB954L, streamGreen.customColors.primaryArgb)
        assertEquals(0xFF121212L, streamGreen.customColors.backgroundArgb)
        assertEquals(0xFF242424L, streamGreen.miniPlayerBgArgb)
        assertEquals(BottomChromeStyle.CLASSIC_DOCKED, streamGreen.bottomChromeStyle)
        assertEquals(LibraryViewMode.COMPACT_LIST, streamGreen.libraryViewMode)

        val darkTube = UiDesignPreset.DARK_TUBE.applyTo(base)
        assertFalse(darkTube.dynamicArtworkColors)
        assertEquals(0xFFFF0033L, darkTube.customColors.primaryArgb)
        assertEquals(0xFF000000L, darkTube.customColors.backgroundArgb)
        assertEquals(BottomChromeStyle.COMPACT, darkTube.bottomChromeStyle)
        assertEquals(LibraryViewMode.COMPACT_LIST, darkTube.libraryViewMode)
    }
}
