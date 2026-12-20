package com.example.model

import androidx.compose.runtime.Immutable
import com.example.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.longOrNull

enum class UiThemeMode(val labelRes: Int, val descriptionRes: Int) {
    SYSTEM(R.string.ui_theme_system, R.string.ui_theme_system_description),
    LIGHT(R.string.ui_theme_light, R.string.ui_theme_light_description),
    DARK(R.string.ui_theme_dark, R.string.ui_theme_dark_description),
    AMOLED(R.string.ui_theme_amoled, R.string.ui_theme_amoled_description);

    fun toLegacyAppThemeMode(): AppThemeMode = when (this) {
        SYSTEM -> AppThemeMode.SYSTEM
        LIGHT -> AppThemeMode.LIGHT
        DARK, AMOLED -> AppThemeMode.DARK
    }

    companion object {
        fun fromLegacy(mode: AppThemeMode): UiThemeMode = when (mode) {
            AppThemeMode.SYSTEM -> SYSTEM
            AppThemeMode.LIGHT -> LIGHT
            AppThemeMode.DARK -> DARK
        }
    }
}

enum class UiDesignPreset(val labelRes: Int, val descriptionRes: Int) {
    DAVOO_ORIGINAL(R.string.design_preset_davoo_original, R.string.design_preset_davoo_original_desc),
    STREAM_GREEN(R.string.design_preset_stream_green, R.string.design_preset_stream_green_desc),
    LIQUID_GLASS(R.string.design_preset_liquid_glass, R.string.design_preset_liquid_glass_desc),
    DARK_TUBE(R.string.design_preset_dark_tube, R.string.design_preset_dark_tube_desc);

    fun applyTo(base: UiCustomizationConfig): UiCustomizationConfig {
        val preservedScale = base.textScale
        val threeTabReferenceNav = listOf(
            NavTabConfig(NavTabId.LIBRARY, visible = true),
            NavTabConfig(NavTabId.ALBUMS, visible = true),
            NavTabConfig(NavTabId.STATISTICS, visible = true),
            NavTabConfig(NavTabId.PLAYLISTS, visible = false)
        )
        val fullFourTabNav = UiCustomizationConfig.defaultNavTabs()
        val next = when (this) {
            DAVOO_ORIGINAL -> UiCustomizationConfig(
                designPreset = DAVOO_ORIGINAL,
                themeMode = UiThemeMode.DARK,
                materialYouEnabled = false,
                dynamicArtworkColors = true,
                preset = ThemePreset.COPPER_AMBER,
                customColors = CustomThemeColors(),
                miniPlayerBgArgb = null,
                sliderTrackArgb = null,
                fontFamily = UiFontFamily.SYSTEM,
                textScale = preservedScale,
                cornerStyle = UiCornerStyle.ROUNDED,
                iconStyle = UiIconStyle.ROUNDED,
                libraryViewMode = LibraryViewMode.DETAILED_LIST,
                libraryMetadata = LibraryMetadataVisibility(
                    showDuration = true,
                    showFormatBitrate = true,
                    showAlbum = false
                ),
                navTabs = fullFourTabNav,
                artworkStyle = NowPlayingArtworkStyle.ROUNDED,
                progressStyle = NowPlayingProgressStyle.LINE,
                bottomChromeStyle = BottomChromeStyle.PILL_FLOATING,
                fastScrollStyle = UiFastScrollStyle.MODERN_PILL,
                transportButtonShape = TransportButtonShape.SQUIRCLE,
                nowPlayingGestures = NowPlayingGestures(),
                nowPlayingControls = NowPlayingSecondaryControls()
            )

            STREAM_GREEN -> UiCustomizationConfig(
                designPreset = STREAM_GREEN,
                themeMode = UiThemeMode.DARK,
                materialYouEnabled = false,
                dynamicArtworkColors = false,
                preset = ThemePreset.CUSTOM,
                customColors = CustomThemeColors(
                    primaryArgb = 0xFF1DB954L,
                    secondaryArgb = 0xFF1ED760L,
                    backgroundArgb = 0xFF121212L,
                    surfaceArgb = 0xFF1A1A1AL,
                    textArgb = 0xFFFFFFFFL
                ),
                miniPlayerBgArgb = 0xFF242424L,
                sliderTrackArgb = 0xFF4D4D4DL,
                fontFamily = UiFontFamily.ROUNDED_SANS,
                textScale = preservedScale,
                cornerStyle = UiCornerStyle.SOFT,
                iconStyle = UiIconStyle.ROUNDED,
                libraryViewMode = LibraryViewMode.COMPACT_LIST,
                libraryMetadata = LibraryMetadataVisibility(
                    showDuration = false,
                    showFormatBitrate = false,
                    showAlbum = false
                ),
                navTabs = threeTabReferenceNav,
                artworkStyle = NowPlayingArtworkStyle.ROUNDED,
                progressStyle = NowPlayingProgressStyle.THIN_MINIMAL,
                bottomChromeStyle = BottomChromeStyle.CLASSIC_DOCKED,
                fastScrollStyle = UiFastScrollStyle.MODERN_PILL,
                transportButtonShape = TransportButtonShape.CIRCLE,
                nowPlayingGestures = NowPlayingGestures(
                    swipeLeftRightTrack = true,
                    swipeUpLyrics = true
                ),
                nowPlayingControls = NowPlayingSecondaryControls(
                    showShuffle = true,
                    showRepeat = true,
                    showFavorite = true,
                    showBottomTabs = true
                )
            )

            LIQUID_GLASS -> UiCustomizationConfig(
                designPreset = LIQUID_GLASS,
                themeMode = UiThemeMode.AMOLED,
                materialYouEnabled = false,
                dynamicArtworkColors = false,
                preset = ThemePreset.CUSTOM,
                customColors = CustomThemeColors(
                    primaryArgb = 0xFFFA243CL,
                    secondaryArgb = 0xFFFF5C72L,
                    backgroundArgb = 0xFF000000L,
                    surfaceArgb = 0xFF1C1C1EL,
                    textArgb = 0xFFFFFFFFL
                ),
                miniPlayerBgArgb = 0xFF1C1C1EL,
                sliderTrackArgb = 0xFF48484AL,
                fontFamily = UiFontFamily.SYSTEM,
                textScale = preservedScale,
                cornerStyle = UiCornerStyle.PILL,
                iconStyle = UiIconStyle.ROUNDED,
                libraryViewMode = LibraryViewMode.COMPACT_LIST,
                libraryMetadata = LibraryMetadataVisibility(
                    showDuration = false,
                    showFormatBitrate = false,
                    showAlbum = false
                ),
                navTabs = threeTabReferenceNav,
                artworkStyle = NowPlayingArtworkStyle.SQUIRCLE,
                progressStyle = NowPlayingProgressStyle.THIN_MINIMAL,
                bottomChromeStyle = BottomChromeStyle.LIQUID_GLASS_FLOATING,
                fastScrollStyle = UiFastScrollStyle.MINIMAL_LINE,
                transportButtonShape = TransportButtonShape.PLAIN,
                nowPlayingGestures = NowPlayingGestures(
                    swipeLeftRightTrack = true,
                    swipeUpLyrics = true
                ),
                nowPlayingControls = NowPlayingSecondaryControls(
                    showShuffle = false,
                    showRepeat = false,
                    showFavorite = false,
                    showBottomTabs = true
                )
            )

            DARK_TUBE -> UiCustomizationConfig(
                designPreset = DARK_TUBE,
                themeMode = UiThemeMode.AMOLED,
                materialYouEnabled = false,
                dynamicArtworkColors = false,
                preset = ThemePreset.CUSTOM,
                customColors = CustomThemeColors(
                    primaryArgb = 0xFFFF0033L,
                    secondaryArgb = 0xFFFFFFFFL,
                    backgroundArgb = 0xFF000000L,
                    surfaceArgb = 0xFF121212L,
                    textArgb = 0xFFFFFFFFL
                ),
                miniPlayerBgArgb = 0xFF181818L,
                sliderTrackArgb = 0xFF3D3D3DL,
                fontFamily = UiFontFamily.SYSTEM,
                textScale = preservedScale,
                cornerStyle = UiCornerStyle.SOFT,
                iconStyle = UiIconStyle.OUTLINED,
                libraryViewMode = LibraryViewMode.COMPACT_LIST,
                libraryMetadata = LibraryMetadataVisibility(
                    showDuration = false,
                    showFormatBitrate = false,
                    showAlbum = false
                ),
                navTabs = threeTabReferenceNav,
                artworkStyle = NowPlayingArtworkStyle.SQUARE,
                progressStyle = NowPlayingProgressStyle.RECTANGULAR_EXPAND,
                bottomChromeStyle = BottomChromeStyle.COMPACT,
                fastScrollStyle = UiFastScrollStyle.MINIMAL_LINE,
                transportButtonShape = TransportButtonShape.CIRCLE,
                nowPlayingGestures = NowPlayingGestures(
                    swipeLeftRightTrack = true,
                    swipeUpLyrics = true
                ),
                nowPlayingControls = NowPlayingSecondaryControls(
                    showShuffle = true,
                    showRepeat = true,
                    showFavorite = true,
                    showBottomTabs = true
                )
            )
        }
        return next.sanitized()
    }
}

enum class UiFontFamily(val labelRes: Int, val descriptionRes: Int) {
    SYSTEM(R.string.ui_font_system, R.string.ui_font_system_description),
    ROUNDED_SANS(R.string.ui_font_rounded_sans, R.string.ui_font_rounded_sans_description),
    SERIF(R.string.ui_font_serif, R.string.ui_font_serif_description),
    MONOSPACE(R.string.ui_font_monospace, R.string.ui_font_monospace_description)
}

enum class UiCornerStyle(
    val labelRes: Int,
    val cardRadiusDp: Int,
    val smallRadiusDp: Int,
    val controlRadiusDp: Int,
    val pillRadiusDp: Int
) {
    SHARP(R.string.ui_corner_sharp, 2, 2, 2, 4),
    SOFT(R.string.ui_corner_soft, 10, 6, 8, 12),
    ROUNDED(R.string.ui_corner_rounded, 18, 10, 14, 22),
    PILL(R.string.ui_corner_pill, 28, 16, 22, 32)
}

enum class UiIconStyle(val labelRes: Int) {
    OUTLINED(R.string.ui_icon_outlined),
    FILLED(R.string.ui_icon_filled),
    ROUNDED(R.string.ui_icon_rounded),
    SHARP(R.string.ui_icon_sharp)
}

enum class LibraryViewMode(val labelRes: Int, val columns: Int) {
    COMPACT_LIST(R.string.ui_library_compact_list, 1),
    DETAILED_LIST(R.string.ui_library_detailed_list, 1),
    GRID_2(R.string.ui_library_grid_2, 2),
    GRID_3(R.string.ui_library_grid_3, 3),
    GRID_4(R.string.ui_library_grid_4, 4);

    val isGrid: Boolean get() = columns > 1
}

enum class NavTabId(val labelRes: Int) {
    LIBRARY(R.string.label_artist_collection),
    ALBUMS(R.string.label_collection),
    PLAYLISTS(R.string.label_nav_playlists),
    STATISTICS(R.string.label_statistics)
}

@Immutable
data class NavTabConfig(
    val id: NavTabId,
    val visible: Boolean = true
)

enum class NowPlayingArtworkStyle(val labelRes: Int) {
    SQUARE(R.string.ui_artwork_square),
    ROUNDED(R.string.ui_artwork_rounded),
    FIXED_CIRCLE(R.string.ui_artwork_fixed_circle),
    SPINNING_VINYL(R.string.ui_artwork_spinning_vinyl),
    SQUIRCLE(R.string.ui_artwork_squircle),
    FRAMED_SQUARE(R.string.ui_artwork_framed_square),
    FULL_BLEED(R.string.ui_artwork_full_bleed),
    COMPACT_ELEVATED(R.string.ui_artwork_compact_elevated)
}

enum class NowPlayingProgressStyle(val labelRes: Int) {
    LINE(R.string.ui_progress_line),
    PILL(R.string.ui_progress_pill),
    ANIMATED_WAVE(R.string.ui_progress_animated_wave),
    THICK_NO_THUMB(R.string.ui_progress_thick_no_thumb),
    RECTANGULAR_EXPAND(R.string.ui_progress_rectangular_expand),
    THIN_MINIMAL(R.string.ui_progress_thin_minimal)
}

enum class BottomChromeStyle(val labelRes: Int) {
    LIQUID_GLASS_FLOATING(R.string.ui_bottom_chrome_liquid_glass),
    PILL_FLOATING(R.string.ui_bottom_chrome_pill_floating),
    CLASSIC_DOCKED(R.string.ui_bottom_chrome_classic_docked),
    MINIMAL_ICONS(R.string.ui_bottom_chrome_minimal_icons),
    COMPACT(R.string.ui_bottom_chrome_compact)
}

enum class UiFastScrollStyle(val labelRes: Int) {
    MODERN_PILL(R.string.ui_fast_scroll_modern_pill),
    MINIMAL_LINE(R.string.ui_fast_scroll_minimal_line),
    CLASSIC_BUBBLE(R.string.ui_fast_scroll_classic_bubble),
    HIDDEN(R.string.ui_fast_scroll_hidden)
}

enum class TransportButtonShape(val labelRes: Int) {
    CIRCLE(R.string.ui_transport_shape_circle),
    SQUIRCLE(R.string.ui_transport_shape_squircle),
    OUTLINED(R.string.ui_transport_shape_outlined),
    PLAIN(R.string.ui_transport_shape_plain)
}

@Immutable
data class NowPlayingGestures(
    val swipeLeftRightTrack: Boolean = true,
    val swipeUpLyrics: Boolean = true
)

@Immutable
data class LibraryMetadataVisibility(
    val showDuration: Boolean = true,
    val showFormatBitrate: Boolean = true,
    val showAlbum: Boolean = false
)

@Immutable
data class NowPlayingSecondaryControls(
    val showShuffle: Boolean = true,
    val showRepeat: Boolean = true,
    val showFavorite: Boolean = true,
    val showBottomTabs: Boolean = true
)

@Immutable
data class UiCustomizationConfig(
    val designPreset: UiDesignPreset = UiDesignPreset.DAVOO_ORIGINAL,
    val themeMode: UiThemeMode = UiThemeMode.DARK,
    val materialYouEnabled: Boolean = false,
    val dynamicArtworkColors: Boolean = true,
    val preset: ThemePreset = ThemePreset.COPPER_AMBER,
    val customColors: CustomThemeColors = CustomThemeColors(),
    val miniPlayerBgArgb: Long? = null,
    val sliderTrackArgb: Long? = null,
    val fontFamily: UiFontFamily = UiFontFamily.SYSTEM,
    val textScale: Float = 1.0f,
    val cornerStyle: UiCornerStyle = UiCornerStyle.ROUNDED,
    val iconStyle: UiIconStyle = UiIconStyle.ROUNDED,
    val libraryViewMode: LibraryViewMode = LibraryViewMode.DETAILED_LIST,
    val libraryMetadata: LibraryMetadataVisibility = LibraryMetadataVisibility(),
    val navTabs: List<NavTabConfig> = defaultNavTabs(),
    val artworkStyle: NowPlayingArtworkStyle = NowPlayingArtworkStyle.ROUNDED,
    val progressStyle: NowPlayingProgressStyle = NowPlayingProgressStyle.LINE,
    val bottomChromeStyle: BottomChromeStyle = BottomChromeStyle.PILL_FLOATING,
    val fastScrollStyle: UiFastScrollStyle = UiFastScrollStyle.MODERN_PILL,
    val transportButtonShape: TransportButtonShape = TransportButtonShape.CIRCLE,
    val nowPlayingGestures: NowPlayingGestures = NowPlayingGestures(),
    val nowPlayingControls: NowPlayingSecondaryControls = NowPlayingSecondaryControls()
) {
    fun sanitized(): UiCustomizationConfig {
        val safeScale = if (textScale.isFinite()) {
            textScale.coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE)
        } else {
            1.0f
        }
        val safeColors = CustomThemeColors(
            primaryArgb = sanitizeOpaqueArgb(customColors.primaryArgb, 0xFFF5A623L),
            secondaryArgb = sanitizeOpaqueArgb(customColors.secondaryArgb, 0xFF38BDF8L),
            backgroundArgb = sanitizeOpaqueArgb(customColors.backgroundArgb, 0xFF0C0E13L),
            surfaceArgb = sanitizeOpaqueArgb(customColors.surfaceArgb, 0xFF14171FL),
            textArgb = customColors.textArgb?.let { (it and 0x00FFFFFFL) or 0xFF000000L }
        )
        val safeMiniBg = miniPlayerBgArgb?.let { (it and 0x00FFFFFFL) or 0xFF000000L }
        val safeSliderTrack = sliderTrackArgb?.let { (it and 0x00FFFFFFL) or 0xFF000000L }

        val dedupedTabs = LinkedHashMap<NavTabId, NavTabConfig>(NavTabId.entries.size)
        for (entry in navTabs) {
            if (!dedupedTabs.containsKey(entry.id)) {
                dedupedTabs[entry.id] = entry
            }
        }
        for (tab in NavTabId.entries) {
            if (!dedupedTabs.containsKey(tab)) {
                dedupedTabs[tab] = NavTabConfig(tab, visible = true)
            }
        }
        val normalizedTabs = dedupedTabs.values.toMutableList()
        if (normalizedTabs.none { it.visible }) {
            val libIdx = normalizedTabs.indexOfFirst { it.id == NavTabId.LIBRARY }
            if (libIdx >= 0) {
                normalizedTabs[libIdx] = normalizedTabs[libIdx].copy(visible = true)
            } else if (normalizedTabs.isNotEmpty()) {
                normalizedTabs[0] = normalizedTabs[0].copy(visible = true)
            }
        }

        return copy(
            textScale = safeScale,
            customColors = safeColors,
            miniPlayerBgArgb = safeMiniBg,
            sliderTrackArgb = safeSliderTrack,
            navTabs = normalizedTabs
        )
    }

    fun toAppearancePreferences(): AppearancePreferences {
        return AppearancePreferences(
            themeMode = themeMode.toLegacyAppThemeMode(),
            preset = preset,
            customColors = customColors,
            dynamicArtworkColors = dynamicArtworkColors
        )
    }

    fun mergedWithAppearance(appearance: AppearancePreferences): UiCustomizationConfig {
        val nextThemeMode = when {
            themeMode == UiThemeMode.AMOLED && appearance.themeMode == AppThemeMode.DARK -> UiThemeMode.AMOLED
            else -> UiThemeMode.fromLegacy(appearance.themeMode)
        }
        return copy(
            themeMode = nextThemeMode,
            preset = appearance.preset,
            customColors = appearance.customColors,
            dynamicArtworkColors = appearance.dynamicArtworkColors
        ).sanitized()
    }

    companion object {
        const val MIN_TEXT_SCALE = 0.85f
        const val MAX_TEXT_SCALE = 1.30f

        fun defaultNavTabs(): List<NavTabConfig> = listOf(
            NavTabConfig(NavTabId.LIBRARY, visible = true),
            NavTabConfig(NavTabId.ALBUMS, visible = true),
            NavTabConfig(NavTabId.PLAYLISTS, visible = true),
            NavTabConfig(NavTabId.STATISTICS, visible = true)
        )

        fun fromAppearancePreferences(appearance: AppearancePreferences): UiCustomizationConfig {
            return UiCustomizationConfig(
                themeMode = UiThemeMode.fromLegacy(appearance.themeMode),
                preset = appearance.preset,
                customColors = appearance.customColors,
                dynamicArtworkColors = appearance.dynamicArtworkColors
            ).sanitized()
        }

        private fun sanitizeOpaqueArgb(value: Long, fallback: Long): Long {
            val rgb = value and 0x00FFFFFFL
            return if (value == 0L) fallback else (rgb or 0xFF000000L)
        }
    }
}

sealed interface UiConfigImportResult {
    data class Success(
        val config: UiCustomizationConfig,
        val warnings: List<String> = emptyList()
    ) : UiConfigImportResult

    data class Error(val reason: String) : UiConfigImportResult
}

@Serializable
private data class NavTabDto(
    val id: String = NavTabId.LIBRARY.name,
    val visible: Boolean = true
)

@Serializable
private data class LibraryMetadataDto(
    val showDuration: Boolean = true,
    val showFormatBitrate: Boolean = true,
    val showAlbum: Boolean = false
)

@Serializable
private data class NowPlayingControlsDto(
    val showShuffle: Boolean = true,
    val showRepeat: Boolean = true,
    val showFavorite: Boolean = true,
    val showBottomTabs: Boolean = true
)

@Serializable
private data class NowPlayingGesturesDto(
    val swipeLeftRightTrack: Boolean = true,
    val swipeUpLyrics: Boolean = true
)

@Serializable
private data class UiCustomizationExportDto(
    val schemaVersion: Int = 2,
    val designPreset: String = UiDesignPreset.DAVOO_ORIGINAL.name,
    val themeMode: String = UiThemeMode.DARK.name,
    val materialYouEnabled: Boolean = false,
    val dynamicArtworkColors: Boolean = true,
    val preset: String = ThemePreset.COPPER_AMBER.name,
    val primaryArgb: Long = 0xFFF5A623L,
    val secondaryArgb: Long = 0xFF38BDF8L,
    val backgroundArgb: Long = 0xFF0C0E13L,
    val surfaceArgb: Long = 0xFF14171FL,
    val textArgb: Long? = null,
    val miniPlayerBgArgb: Long? = null,
    val sliderTrackArgb: Long? = null,
    val fontFamily: String = UiFontFamily.SYSTEM.name,
    val textScale: Float = 1.0f,
    val cornerStyle: String = UiCornerStyle.ROUNDED.name,
    val iconStyle: String = UiIconStyle.ROUNDED.name,
    val libraryViewMode: String = LibraryViewMode.DETAILED_LIST.name,
    val libraryMetadata: LibraryMetadataDto = LibraryMetadataDto(),
    val navTabs: List<NavTabDto> = UiCustomizationConfig.defaultNavTabs().map {
        NavTabDto(id = it.id.name, visible = it.visible)
    },
    val artworkStyle: String = NowPlayingArtworkStyle.ROUNDED.name,
    val progressStyle: String = NowPlayingProgressStyle.LINE.name,
    val bottomChromeStyle: String = BottomChromeStyle.PILL_FLOATING.name,
    val fastScrollStyle: String = UiFastScrollStyle.MODERN_PILL.name,
    val transportButtonShape: String = TransportButtonShape.CIRCLE.name,
    val nowPlayingGestures: NowPlayingGesturesDto = NowPlayingGesturesDto(),
    @SerialName("nowPlayingControls")
    val nowPlayingControls: NowPlayingControlsDto = NowPlayingControlsDto()
)

object UiCustomizationJson {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
        isLenient = false
    }

    private val recognizedKeys = setOf(
        "schemaVersion",
        "designPreset",
        "themeMode",
        "materialYouEnabled",
        "dynamicArtworkColors",
        "preset",
        "primaryArgb",
        "secondaryArgb",
        "backgroundArgb",
        "surfaceArgb",
        "textArgb",
        "miniPlayerBgArgb",
        "sliderTrackArgb",
        "fontFamily",
        "textScale",
        "cornerStyle",
        "iconStyle",
        "libraryViewMode",
        "libraryMetadata",
        "navTabs",
        "artworkStyle",
        "progressStyle",
        "bottomChromeStyle",
        "fastScrollStyle",
        "transportButtonShape",
        "nowPlayingGestures",
        "nowPlayingControls"
    )

    fun exportJson(config: UiCustomizationConfig): String {
        val clean = config.sanitized()
        val dto = UiCustomizationExportDto(
            schemaVersion = 2,
            designPreset = clean.designPreset.name,
            themeMode = clean.themeMode.name,
            materialYouEnabled = clean.materialYouEnabled,
            dynamicArtworkColors = clean.dynamicArtworkColors,
            preset = clean.preset.name,
            primaryArgb = clean.customColors.primaryArgb,
            secondaryArgb = clean.customColors.secondaryArgb,
            backgroundArgb = clean.customColors.backgroundArgb,
            surfaceArgb = clean.customColors.surfaceArgb,
            textArgb = clean.customColors.textArgb,
            miniPlayerBgArgb = clean.miniPlayerBgArgb,
            sliderTrackArgb = clean.sliderTrackArgb,
            fontFamily = clean.fontFamily.name,
            textScale = clean.textScale,
            cornerStyle = clean.cornerStyle.name,
            iconStyle = clean.iconStyle.name,
            libraryViewMode = clean.libraryViewMode.name,
            libraryMetadata = LibraryMetadataDto(
                showDuration = clean.libraryMetadata.showDuration,
                showFormatBitrate = clean.libraryMetadata.showFormatBitrate,
                showAlbum = clean.libraryMetadata.showAlbum
            ),
            navTabs = clean.navTabs.map { NavTabDto(id = it.id.name, visible = it.visible) },
            artworkStyle = clean.artworkStyle.name,
            progressStyle = clean.progressStyle.name,
            bottomChromeStyle = clean.bottomChromeStyle.name,
            fastScrollStyle = clean.fastScrollStyle.name,
            transportButtonShape = clean.transportButtonShape.name,
            nowPlayingGestures = NowPlayingGesturesDto(
                swipeLeftRightTrack = clean.nowPlayingGestures.swipeLeftRightTrack,
                swipeUpLyrics = clean.nowPlayingGestures.swipeUpLyrics
            ),
            nowPlayingControls = NowPlayingControlsDto(
                showShuffle = clean.nowPlayingControls.showShuffle,
                showRepeat = clean.nowPlayingControls.showRepeat,
                showFavorite = clean.nowPlayingControls.showFavorite,
                showBottomTabs = clean.nowPlayingControls.showBottomTabs
            )
        )
        return json.encodeToString(dto)
    }

    fun decodeOrDefault(raw: String?): UiCustomizationConfig {
        if (raw.isNullOrBlank()) return UiCustomizationConfig()
        return when (val result = importJson(raw)) {
            is UiConfigImportResult.Success -> result.config
            is UiConfigImportResult.Error -> UiCustomizationConfig()
        }
    }

    fun importJson(raw: String): UiConfigImportResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return UiConfigImportResult.Error("El archivo JSON está vacío.")
        }
        val rootElement = runCatching { json.parseToJsonElement(trimmed) }.getOrElse {
            return UiConfigImportResult.Error("Formato JSON inválido o corrupto.")
        }
        val obj = rootElement as? JsonObject
            ?: return UiConfigImportResult.Error("El tema debe ser un objeto JSON válido.")

        if (obj.keys.none { it in recognizedKeys }) {
            return UiConfigImportResult.Error("El JSON no contiene claves reconocidas de Davoo Player.")
        }

        val defaults = UiCustomizationConfig()
        val warnings = mutableListOf<String>()

        fun <T : Enum<T>> readEnum(key: String, entries: List<T>, fallback: T): T {
            val el = obj[key] ?: return fallback
            if (el is JsonNull) return fallback
            val name = (el as? JsonPrimitive)?.content?.trim()
            val match = entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
            if (match == null) {
                warnings += "$key inválido, se aplicó valor predeterminado"
                return fallback
            }
            return match
        }

        fun readBool(key: String, fallback: Boolean): Boolean {
            val el = obj[key] ?: return fallback
            if (el is JsonNull) return fallback
            val prim = el as? JsonPrimitive
            return prim?.booleanOrNull ?: run {
                warnings += "$key inválido"
                fallback
            }
        }

        fun readColorArgb(key: String, fallback: Long?): Long? {
            val el = obj[key] ?: return fallback
            if (el is JsonNull) return null
            val prim = el as? JsonPrimitive ?: run {
                warnings += "$key inválido"
                return fallback
            }
            prim.longOrNull?.let { num ->
                return (num and 0x00FFFFFFL) or 0xFF000000L
            }
            if (prim.isString) {
                val parsed = parseHexColor(prim.content)
                if (parsed != null) return parsed
            }
            warnings += "$key inválido"
            return fallback
        }

        val designPreset = readEnum("designPreset", UiDesignPreset.entries, defaults.designPreset)
        val themeMode = readEnum("themeMode", UiThemeMode.entries, defaults.themeMode)
        val materialYou = readBool("materialYouEnabled", defaults.materialYouEnabled)
        val dynamicArt = readBool("dynamicArtworkColors", defaults.dynamicArtworkColors)
        val preset = readEnum("preset", ThemePreset.entries, defaults.preset)

        val customColors = CustomThemeColors(
            primaryArgb = readColorArgb("primaryArgb", defaults.customColors.primaryArgb)
                ?: defaults.customColors.primaryArgb,
            secondaryArgb = readColorArgb("secondaryArgb", defaults.customColors.secondaryArgb)
                ?: defaults.customColors.secondaryArgb,
            backgroundArgb = readColorArgb("backgroundArgb", defaults.customColors.backgroundArgb)
                ?: defaults.customColors.backgroundArgb,
            surfaceArgb = readColorArgb("surfaceArgb", defaults.customColors.surfaceArgb)
                ?: defaults.customColors.surfaceArgb,
            textArgb = readColorArgb("textArgb", defaults.customColors.textArgb)
        )
        val miniPlayerBgArgb = readColorArgb("miniPlayerBgArgb", defaults.miniPlayerBgArgb)
        val sliderTrackArgb = readColorArgb("sliderTrackArgb", defaults.sliderTrackArgb)

        val fontFamily = readEnum("fontFamily", UiFontFamily.entries, defaults.fontFamily)
        val rawScale = (obj["textScale"] as? JsonPrimitive)?.floatOrNull
        val textScale = if (rawScale != null && rawScale.isFinite()) {
            rawScale.coerceIn(UiCustomizationConfig.MIN_TEXT_SCALE, UiCustomizationConfig.MAX_TEXT_SCALE)
        } else {
            if (obj.containsKey("textScale") && obj["textScale"] !is JsonNull) {
                warnings += "textScale inválido"
            }
            defaults.textScale
        }
        val cornerStyle = readEnum("cornerStyle", UiCornerStyle.entries, defaults.cornerStyle)
        val iconStyle = readEnum("iconStyle", UiIconStyle.entries, defaults.iconStyle)
        val libraryViewMode = readEnum("libraryViewMode", LibraryViewMode.entries, defaults.libraryViewMode)

        val metadataObj = obj["libraryMetadata"] as? JsonObject
        val libraryMetadata = if (metadataObj != null) {
            LibraryMetadataVisibility(
                showDuration = (metadataObj["showDuration"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.libraryMetadata.showDuration,
                showFormatBitrate = (metadataObj["showFormatBitrate"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.libraryMetadata.showFormatBitrate,
                showAlbum = (metadataObj["showAlbum"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.libraryMetadata.showAlbum
            )
        } else {
            defaults.libraryMetadata
        }

        val navTabs = parseNavTabs(obj["navTabs"], defaults.navTabs)
        val artworkStyle = readEnum("artworkStyle", NowPlayingArtworkStyle.entries, defaults.artworkStyle)
        val progressStyle = readEnum("progressStyle", NowPlayingProgressStyle.entries, defaults.progressStyle)
        val bottomChromeStyle = readEnum("bottomChromeStyle", BottomChromeStyle.entries, defaults.bottomChromeStyle)
        val fastScrollStyle = readEnum("fastScrollStyle", UiFastScrollStyle.entries, defaults.fastScrollStyle)
        val transportButtonShape = readEnum("transportButtonShape", TransportButtonShape.entries, defaults.transportButtonShape)

        val gesturesObj = obj["nowPlayingGestures"] as? JsonObject
        val nowPlayingGestures = if (gesturesObj != null) {
            NowPlayingGestures(
                swipeLeftRightTrack = (gesturesObj["swipeLeftRightTrack"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.nowPlayingGestures.swipeLeftRightTrack,
                swipeUpLyrics = (gesturesObj["swipeUpLyrics"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.nowPlayingGestures.swipeUpLyrics
            )
        } else {
            defaults.nowPlayingGestures
        }

        val controlsObj = obj["nowPlayingControls"] as? JsonObject
        val nowPlayingControls = if (controlsObj != null) {
            NowPlayingSecondaryControls(
                showShuffle = (controlsObj["showShuffle"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.nowPlayingControls.showShuffle,
                showRepeat = (controlsObj["showRepeat"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.nowPlayingControls.showRepeat,
                showFavorite = (controlsObj["showFavorite"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.nowPlayingControls.showFavorite,
                showBottomTabs = (controlsObj["showBottomTabs"] as? JsonPrimitive)?.booleanOrNull
                    ?: defaults.nowPlayingControls.showBottomTabs
            )
        } else {
            defaults.nowPlayingControls
        }

        val resolved = UiCustomizationConfig(
            designPreset = designPreset,
            themeMode = themeMode,
            materialYouEnabled = materialYou,
            dynamicArtworkColors = dynamicArt,
            preset = preset,
            customColors = customColors,
            miniPlayerBgArgb = miniPlayerBgArgb,
            sliderTrackArgb = sliderTrackArgb,
            fontFamily = fontFamily,
            textScale = textScale,
            cornerStyle = cornerStyle,
            iconStyle = iconStyle,
            libraryViewMode = libraryViewMode,
            libraryMetadata = libraryMetadata,
            navTabs = navTabs,
            artworkStyle = artworkStyle,
            progressStyle = progressStyle,
            bottomChromeStyle = bottomChromeStyle,
            fastScrollStyle = fastScrollStyle,
            transportButtonShape = transportButtonShape,
            nowPlayingGestures = nowPlayingGestures,
            nowPlayingControls = nowPlayingControls
        ).sanitized()

        return UiConfigImportResult.Success(config = resolved, warnings = warnings)
    }

    private fun parseNavTabs(element: JsonElement?, fallback: List<NavTabConfig>): List<NavTabConfig> {
        val array = element as? JsonArray ?: return fallback
        val parsed = mutableListOf<NavTabConfig>()
        for (item in array) {
            val itemObj = item as? JsonObject ?: continue
            val idStr = (itemObj["id"] as? JsonPrimitive)?.content?.trim() ?: continue
            val id = NavTabId.entries.firstOrNull { it.name.equals(idStr, ignoreCase = true) } ?: continue
            val visible = (itemObj["visible"] as? JsonPrimitive)?.booleanOrNull ?: true
            parsed += NavTabConfig(id = id, visible = visible)
        }
        return if (parsed.isEmpty()) fallback else parsed
    }

    private fun parseHexColor(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X").uppercase()
        val rgbHex = when (cleaned.length) {
            6 -> cleaned
            8 -> cleaned.substring(2)
            else -> return null
        }
        val parsed = rgbHex.toLongOrNull(16) ?: return null
        return 0xFF000000L or parsed
    }
}
