@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.components

import androidx.compose.foundation.basicMarquee

import com.example.R
import androidx.compose.ui.res.stringResource
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextOverflow
import com.example.model.AppearancePreferences
import com.example.model.BottomChromeStyle
import com.example.model.CustomizableColorSlot
import com.example.model.LibraryViewMode
import com.example.model.NowPlayingArtworkStyle
import com.example.model.NowPlayingProgressStyle
import com.example.model.ThemePreset
import com.example.model.TransportButtonShape
import com.example.model.UiConfigImportResult
import com.example.model.UiCornerStyle
import com.example.model.UiCustomizationConfig
import com.example.model.UiCustomizationJson
import com.example.model.UiFastScrollStyle
import com.example.model.UiFontFamily
import com.example.model.UiIconStyle
import com.example.model.UiThemeMode
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.ThemePalette
import com.example.ui.theme.UiIconProvider
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private val quickColorSwatches = listOf(
    0xFFF5A623L, // Ámbar Cobre
    0xFF38BDF8L, // Cian Lossless
    0xFF10B981L, // Esmeralda
    0xFFA855F7L, // Violeta Neón
    0xFFF43F5EL, // Carmesí
    0xFFEC4899L, // Magenta
    0xFF0C0E13L, // Obsidiana
    0xFF14171FL, // Superficie Oscura
    0xFF000000L, // Negro AMOLED
    0xFFF8F7F4L, // Marfil Claro
    0xFFFFFFFFL  // Blanco Puro
)

private enum class StudioSection(val labelRes: Int) {
    THEME_COLORS(R.string.studio_section_theme_colors),
    TYPOGRAPHY(R.string.studio_section_typography),
    SHAPES_ICONS(R.string.studio_section_shapes_icons),
    LISTS_NAV(R.string.studio_section_lists_navigation),
    NOW_PLAYING(R.string.studio_section_player),
    BACKUP_JSON(R.string.studio_section_backup_json)
}

private enum class StudioColorTarget(
    val labelRes: Int,
    val descriptionRes: Int,
    val legacySlot: CustomizableColorSlot?
) {
    PRIMARY(
        labelRes = CustomizableColorSlot.PRIMARY.labelRes,
        descriptionRes = CustomizableColorSlot.PRIMARY.descriptionRes,
        legacySlot = CustomizableColorSlot.PRIMARY
    ),
    SECONDARY(
        labelRes = CustomizableColorSlot.SECONDARY.labelRes,
        descriptionRes = CustomizableColorSlot.SECONDARY.descriptionRes,
        legacySlot = CustomizableColorSlot.SECONDARY
    ),
    BACKGROUND(
        labelRes = CustomizableColorSlot.BACKGROUND.labelRes,
        descriptionRes = CustomizableColorSlot.BACKGROUND.descriptionRes,
        legacySlot = CustomizableColorSlot.BACKGROUND
    ),
    SURFACE(
        labelRes = CustomizableColorSlot.SURFACE.labelRes,
        descriptionRes = CustomizableColorSlot.SURFACE.descriptionRes,
        legacySlot = CustomizableColorSlot.SURFACE
    ),
    TEXT(
        labelRes = CustomizableColorSlot.TEXT.labelRes,
        descriptionRes = CustomizableColorSlot.TEXT.descriptionRes,
        legacySlot = CustomizableColorSlot.TEXT
    ),
    MINI_PLAYER_BG(
        labelRes = R.string.color_slot_mini_player,
        descriptionRes = R.string.color_slot_mini_player_description,
        legacySlot = null
    ),
    SLIDER_TRACK(
        labelRes = R.string.color_slot_slider_track,
        descriptionRes = R.string.color_slot_slider_track_description,
        legacySlot = null
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceCustomizationSheet(
    appearance: AppearancePreferences,
    onUpdateAppearance: (AppearancePreferences) -> Unit,
    onSelectPreset: (ThemePreset) -> Unit,
    onResetToDefaults: () -> Unit,
    onDismiss: () -> Unit,
    uiCustomization: UiCustomizationConfig? = null,
    onUpdateUiCustomization: ((UiCustomizationConfig) -> Unit)? = null,
    onSelectUiThemeMode: ((UiThemeMode) -> Unit)? = null,
    onExportThemeJson: (() -> Unit)? = null,
    onImportThemeJsonFile: (() -> Unit)? = null,
    onImportThemeJsonText: ((String) -> UiConfigImportResult)? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        val clipboardManager = LocalClipboardManager.current
        val coroutineScope = rememberCoroutineScope()
        val scrollState = rememberScrollState()
        val systemDark = isSystemInDarkTheme()
        val inheritedUiConfig = LocalUiCustomization.current
        val effectiveConfig = remember(uiCustomization, inheritedUiConfig, appearance) {
            (uiCustomization ?: inheritedUiConfig).mergedWithAppearance(appearance)
        }
        val resolvedPalette = remember(effectiveConfig, systemDark) {
            ThemePalette.resolve(effectiveConfig, systemDark)
        }
        val activeColors = remember(effectiveConfig, resolvedPalette) {
            if (effectiveConfig.preset == ThemePreset.CUSTOM) {
                effectiveConfig.customColors
            } else {
                ThemePalette.seedCustomColorsFromPreset(effectiveConfig.preset, resolvedPalette.isDark)
            }
        }
        var draftCustomColors by remember { mutableStateOf(activeColors) }

        LaunchedEffect(effectiveConfig.preset, effectiveConfig.customColors, resolvedPalette.isDark) {
            draftCustomColors = if (effectiveConfig.preset == ThemePreset.CUSTOM) {
                effectiveConfig.customColors
            } else {
                ThemePalette.seedCustomColorsFromPreset(effectiveConfig.preset, resolvedPalette.isDark)
            }
        }

        val commitConfig: (UiCustomizationConfig) -> Unit = { updated ->
            val sanitized = updated.sanitized()
            if (onUpdateUiCustomization != null) {
                onUpdateUiCustomization(sanitized)
            } else {
                onUpdateAppearance(sanitized.toAppearancePreferences())
            }
        }

        var selectedTarget by remember { mutableStateOf(StudioColorTarget.PRIMARY) }
        val fallbackOutlineArgb = MaterialTheme.colorScheme.outline.toArgb().toLong() and 0xFFFFFFFFL

        val currentSlotArgb = remember(
            draftCustomColors,
            selectedTarget,
            resolvedPalette.primaryText,
            effectiveConfig.miniPlayerBgArgb,
            effectiveConfig.sliderTrackArgb,
            fallbackOutlineArgb
        ) {
            val legacy = selectedTarget.legacySlot
            when {
                legacy != null -> ThemePalette.slotValueArgb(
                    draftCustomColors,
                    legacy,
                    resolvedPalette.primaryText
                )
                selectedTarget == StudioColorTarget.MINI_PLAYER_BG -> {
                    effectiveConfig.miniPlayerBgArgb ?: draftCustomColors.surfaceArgb
                }
                else -> {
                    effectiveConfig.sliderTrackArgb ?: fallbackOutlineArgb
                }
            }
        }
        val currentSlotColor = remember(currentSlotArgb) { Color(currentSlotArgb.toInt()) }

        var hue by remember { mutableFloatStateOf(0f) }
        var saturation by remember { mutableFloatStateOf(1f) }
        var brightness by remember { mutableFloatStateOf(1f) }
        var hexDraft by remember { mutableStateOf(ThemePalette.argbToHexString(currentSlotArgb)) }
        var isHexError by remember { mutableStateOf(false) }

        LaunchedEffect(selectedTarget, currentSlotArgb) {
            val hsv = ThemePalette.colorToHsv(Color(currentSlotArgb.toInt()))
            hue = hsv[0]
            saturation = hsv[1]
            brightness = hsv[2]
            hexDraft = ThemePalette.argbToHexString(currentSlotArgb)
            isHexError = false
        }

        val applyColorChange: (Color) -> Unit = { newColor ->
            val newArgb = (newColor.toArgb().toLong() and 0x00FFFFFFL) or 0xFF000000L
            hexDraft = ThemePalette.argbToHexString(newArgb)
            isHexError = false
            val legacy = selectedTarget.legacySlot
            if (legacy != null) {
                val updatedCustom = ThemePalette.updateSlot(draftCustomColors, legacy, newArgb)
                draftCustomColors = updatedCustom
                val nextConfig = effectiveConfig.copy(
                    preset = ThemePreset.CUSTOM,
                    customColors = updatedCustom
                )
                if (onUpdateUiCustomization != null) {
                    onUpdateUiCustomization(nextConfig.sanitized())
                } else {
                    onUpdateAppearance(
                        appearance.copy(
                            preset = ThemePreset.CUSTOM,
                            customColors = updatedCustom
                        )
                    )
                }
            } else if (selectedTarget == StudioColorTarget.MINI_PLAYER_BG) {
                commitConfig(effectiveConfig.copy(miniPlayerBgArgb = newArgb))
            } else if (selectedTarget == StudioColorTarget.SLIDER_TRACK) {
                commitConfig(effectiveConfig.copy(sliderTrackArgb = newArgb))
            }
        }

        val sectionOffsets = remember { mutableMapOf<StudioSection, Int>() }
        var showPasteJsonDialog by remember { mutableStateOf(false) }
        var pasteJsonInput by remember { mutableStateOf("") }
        var pasteJsonError by remember { mutableStateOf<String?>(null) }
        var copiedJsonFeedback by remember { mutableStateOf(false) }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("appearance_customization_sheet"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_appearance_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.label_close_customization),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_customization_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(
                                R.string.label_appearance_summary,
                                stringResource(effectiveConfig.themeMode.labelRes),
                                stringResource(effectiveConfig.preset.labelRes),
                                stringResource(effectiveConfig.fontFamily.labelRes)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onResetToDefaults,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("appearance_header_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.label_reset_theme),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Quick section jump bar (keeps all sections mounted inside single scroll container)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("studio_section_jumps")
                ) {
                    items(
                        items = StudioSection.entries,
                        key = { it.name },
                        contentType = { "studio_section" }
                    ) { section ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val targetY = sectionOffsets[section] ?: 0
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(targetY)
                                }
                            },
                            label = { Text(stringResource(section.labelRes), maxLines = 1) },
                            modifier = Modifier.testTag("studio_jump_${section.name.lowercase()}")
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // 0. Live Interactive Preview Card
                    Text(
                        text = stringResource(R.string.label_live_preview),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    val previewCardShape = RoundedCornerShape(effectiveConfig.cornerStyle.cardRadiusDp.dp)
                    val previewSmallShape = RoundedCornerShape(effectiveConfig.cornerStyle.smallRadiusDp.dp)
                    val previewMiniBg = effectiveConfig.miniPlayerBgArgb?.let { Color(it.toInt()) }
                        ?: MaterialTheme.colorScheme.surface
                    val previewSliderTrack = effectiveConfig.sliderTrackArgb?.let { Color(it.toInt()) }
                        ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

                    Surface(
                        shape = previewCardShape,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("appearance_live_preview")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(effectiveConfig.cornerStyle.controlRadiusDp.dp),
                                color = previewMiniBg,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val previewArtShape = when (effectiveConfig.artworkStyle) {
                                        NowPlayingArtworkStyle.SQUARE,
                                        NowPlayingArtworkStyle.FRAMED_SQUARE,
                                        NowPlayingArtworkStyle.FULL_BLEED -> RoundedCornerShape(0.dp)
                                        NowPlayingArtworkStyle.ROUNDED,
                                        NowPlayingArtworkStyle.COMPACT_ELEVATED -> previewSmallShape
                                        NowPlayingArtworkStyle.SQUIRCLE -> RoundedCornerShape(14.dp)
                                        NowPlayingArtworkStyle.FIXED_CIRCLE,
                                        NowPlayingArtworkStyle.SPINNING_VINYL -> CircleShape
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(previewArtShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.label_example_hires_track),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ThemePalette.ensureMinimumContrast(
                                                MaterialTheme.colorScheme.onSurface,
                                                previewMiniBg,
                                                4.5f
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = previewSmallShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.filter_flac),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = stringResource(
                                                    R.string.label_bit_depth_text_scale,
                                                    (effectiveConfig.textScale * 100f).roundToInt()
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ThemePalette.ensureMinimumContrast(
                                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                                    previewMiniBg,
                                                    3.5f
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    val previewPlayShape = when (effectiveConfig.transportButtonShape) {
                                        TransportButtonShape.CIRCLE -> CircleShape
                                        TransportButtonShape.SQUIRCLE -> RoundedCornerShape(12.dp)
                                        TransportButtonShape.OUTLINED -> CircleShape
                                        TransportButtonShape.PLAIN -> CircleShape
                                    }
                                    val previewPlayBg = when (effectiveConfig.transportButtonShape) {
                                        TransportButtonShape.CIRCLE,
                                        TransportButtonShape.SQUIRCLE -> MaterialTheme.colorScheme.primary
                                        TransportButtonShape.OUTLINED,
                                        TransportButtonShape.PLAIN -> Color.Transparent
                                    }
                                    val previewPlayFg = when (effectiveConfig.transportButtonShape) {
                                        TransportButtonShape.CIRCLE,
                                        TransportButtonShape.SQUIRCLE -> MaterialTheme.colorScheme.onPrimary
                                        TransportButtonShape.OUTLINED,
                                        TransportButtonShape.PLAIN -> MaterialTheme.colorScheme.primary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(previewPlayShape)
                                            .background(previewPlayBg)
                                            .then(
                                                if (effectiveConfig.transportButtonShape == TransportButtonShape.OUTLINED) {
                                                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, previewPlayShape)
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = UiIconProvider.play(effectiveConfig.iconStyle),
                                            contentDescription = null,
                                            tint = previewPlayFg
                                        )
                                    }
                                }
                            }

                            // Mini slider track preview
                            val previewTrackHeight = when (effectiveConfig.progressStyle) {
                                NowPlayingProgressStyle.THICK_NO_THUMB -> 10.dp
                                NowPlayingProgressStyle.THIN_MINIMAL -> 3.dp
                                NowPlayingProgressStyle.PILL -> 8.dp
                                NowPlayingProgressStyle.RECTANGULAR_EXPAND -> 6.dp
                                else -> 5.dp
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(previewTrackHeight)
                            ) {
                                val h = size.height
                                val radius = if (effectiveConfig.progressStyle == NowPlayingProgressStyle.RECTANGULAR_EXPAND) {
                                    CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                } else {
                                    CornerRadius(h / 2f, h / 2f)
                                }
                                drawRoundRect(
                                    color = previewSliderTrack,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, h),
                                    cornerRadius = radius
                                )
                                drawRoundRect(
                                    color = resolvedPalette.primary,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width * 0.62f, h),
                                    cornerRadius = radius
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = previewSmallShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_primary_accent),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                                Surface(
                                    shape = previewSmallShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_secondary_accent),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // SECTION 1: TEMA Y COLORES
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                sectionOffsets[StudioSection.THEME_COLORS] = it.positionInParent().y.toInt()
                            },
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(stringResource(R.string.studio_section_theme_colors))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("studio_theme_modes_row")
                        ) {
                            UiThemeMode.entries.forEach { mode ->
                                val selected = effectiveConfig.themeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (onSelectUiThemeMode != null) {
                                            onSelectUiThemeMode(mode)
                                        } else {
                                            commitConfig(effectiveConfig.copy(themeMode = mode))
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(mode.labelRes),
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier.testTag("theme_mode_chip_${mode.name.lowercase()}")
                                )
                            }
                        }

                        StudioSwitchCard(
                            title = stringResource(R.string.label_material_you),
                            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                stringResource(R.string.label_material_you_available_desc)
                            } else {
                                stringResource(R.string.label_material_you_android_min_desc)
                            },
                            checked = effectiveConfig.materialYouEnabled,
                            onCheckedChange = { enabled ->
                                commitConfig(effectiveConfig.copy(materialYouEnabled = enabled))
                            },
                            testTag = "material_you_switch"
                        )

                        StudioSwitchCard(
                            title = stringResource(R.string.label_dynamic_artwork_colors),
                            subtitle = stringResource(R.string.label_dynamic_artwork_desc),
                            checked = effectiveConfig.dynamicArtworkColors,
                            onCheckedChange = { enabled ->
                                commitConfig(effectiveConfig.copy(dynamicArtworkColors = enabled))
                            },
                            testTag = "studio_dynamic_colors_switch"
                        )

                        Text(
                            text = stringResource(R.string.label_preset_themes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                            modifier = Modifier.testTag("theme_presets_row")
                        ) {
                            items(ThemePreset.entries, key = { it.name }, contentType = { "theme_preset" }) { preset ->
                                val isSelected = effectiveConfig.preset == preset
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (preset != ThemePreset.CUSTOM) {
                                            draftCustomColors = ThemePalette.seedCustomColorsFromPreset(
                                                preset,
                                                resolvedPalette.isDark
                                            )
                                        }
                                        onSelectPreset(preset)
                                    },
                                    leadingIcon = {
                                        Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (preset == ThemePreset.CUSTOM) {
                                                            Color(activeColors.primaryArgb.toInt())
                                                        } else {
                                                            Color(preset.primaryPreviewArgb.toInt())
                                                        }
                                                    )
                                                    .border(0.75.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (preset == ThemePreset.CUSTOM) {
                                                            Color(activeColors.secondaryArgb.toInt())
                                                        } else {
                                                            Color(preset.secondaryPreviewArgb.toInt())
                                                        }
                                                    )
                                                    .border(0.75.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(preset.labelRes),
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("theme_preset_${preset.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.label_editing_item),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("color_slots_row")
                        ) {
                            items(
                                items = StudioColorTarget.entries,
                                key = { it.name },
                                contentType = { "color_target" }
                            ) { target ->
                                val isSlotSelected = selectedTarget == target
                                val slotArgb = when {
                                    target.legacySlot != null -> ThemePalette.slotValueArgb(
                                        activeColors,
                                        target.legacySlot,
                                        resolvedPalette.primaryText
                                    )
                                    target == StudioColorTarget.MINI_PLAYER_BG -> {
                                        effectiveConfig.miniPlayerBgArgb ?: activeColors.surfaceArgb
                                    }
                                    else -> {
                                        effectiveConfig.sliderTrackArgb ?: 0xFF64748BL
                                    }
                                }
                                FilterChip(
                                    selected = isSlotSelected,
                                    onClick = { selectedTarget = target },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(Color(slotArgb.toInt()))
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    },
                                    label = { Text(stringResource(target.labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("color_slot_${target.name.lowercase()}")
                                )
                            }
                        }

                        // Interactive HSV Picker + Hex Input
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(selectedTarget.labelRes),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = stringResource(selectedTarget.descriptionRes),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(currentSlotColor)
                                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                }

                                if (selectedTarget == StudioColorTarget.TEXT) {
                                    val isAutoText = effectiveConfig.preset != ThemePreset.CUSTOM ||
                                        effectiveConfig.customColors.textArgb == null
                                    val bgColor = Color(activeColors.backgroundArgb.toInt())
                                    val ratio = ThemePalette.wcagContrastRatio(currentSlotColor, bgColor)
                                    val ratioLabel = String.format(Locale.US, "%.1f:1", ratio)
                                    val gradeLabel = when {
                                        ratio >= 7.0f -> stringResource(R.string.label_wcag_aaa)
                                        ratio >= 4.5f -> stringResource(R.string.label_wcag_aa)
                                        else -> stringResource(R.string.label_low_contrast)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilterChip(
                                            selected = isAutoText,
                                            onClick = {
                                                val updatedCustom = draftCustomColors.copy(textArgb = null)
                                                draftCustomColors = updatedCustom
                                                if (onUpdateUiCustomization != null) {
                                                    onUpdateUiCustomization(
                                                        effectiveConfig.copy(
                                                            preset = ThemePreset.CUSTOM,
                                                            customColors = updatedCustom
                                                        ).sanitized()
                                                    )
                                                } else {
                                                    onUpdateAppearance(
                                                        appearance.copy(
                                                            preset = ThemePreset.CUSTOM,
                                                            customColors = updatedCustom
                                                        )
                                                    )
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(stringResource(R.string.label_auto_wcag)) },
                                            modifier = Modifier.testTag("text_color_auto_wcag_chip")
                                        )

                                        Text(
                                            text = "$ratioLabel · $gradeLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (ratio >= 4.5f) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.error
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("text_wcag_ratio_badge")
                                        )
                                    }
                                } else if (selectedTarget == StudioColorTarget.MINI_PLAYER_BG ||
                                    selectedTarget == StudioColorTarget.SLIDER_TRACK
                                ) {
                                    val isAutoToken = if (selectedTarget == StudioColorTarget.MINI_PLAYER_BG) {
                                        effectiveConfig.miniPlayerBgArgb == null
                                    } else {
                                        effectiveConfig.sliderTrackArgb == null
                                    }
                                    FilterChip(
                                        selected = isAutoToken,
                                        onClick = {
                                            val next = if (selectedTarget == StudioColorTarget.MINI_PLAYER_BG) {
                                                effectiveConfig.copy(miniPlayerBgArgb = null)
                                            } else {
                                                effectiveConfig.copy(sliderTrackArgb = null)
                                            }
                                            commitConfig(next)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.label_auto_theme)) },
                                        modifier = Modifier.testTag("token_auto_chip_${selectedTarget.name.lowercase()}")
                                    )
                                }

                                // 2D Saturation / Brightness (SV) Box
                                SvColorSquare(
                                    hue = hue,
                                    saturation = saturation,
                                    brightness = brightness,
                                    onSatBrightnessChanged = { newSat, newBright ->
                                        saturation = newSat
                                        brightness = newBright
                                        applyColorChange(ThemePalette.hsvToColor(hue, newSat, newBright))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(172.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .testTag("color_picker_sv_box")
                                )

                                // Rainbow Hue Bar
                                HueSliderBar(
                                    hue = hue,
                                    onHueChanged = { newHue ->
                                        hue = newHue
                                        applyColorChange(ThemePalette.hsvToColor(newHue, saturation, brightness))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .testTag("color_picker_hue_bar")
                                )

                                // Quick swatches
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(
                                        items = quickColorSwatches,
                                        key = { it },
                                        contentType = { "color_swatch" }
                                    ) { swatchArgb ->
                                        val swatchColor = Color(swatchArgb.toInt())
                                        val isMatch = (currentSlotArgb and 0x00FFFFFFL) == (swatchArgb and 0x00FFFFFFL)
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    width = if (isMatch) 2.5.dp else 1.dp,
                                                    color = if (isMatch) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                                    },
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    val hsv = ThemePalette.colorToHsv(swatchColor)
                                                    hue = hsv[0]
                                                    saturation = hsv[1]
                                                    brightness = hsv[2]
                                                    applyColorChange(swatchColor)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isMatch) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = ThemePalette.bestContrastingTextColor(swatchColor),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Hex input row
                                OutlinedTextField(
                                    value = hexDraft,
                                    onValueChange = { raw ->
                                        val filtered = raw.uppercase()
                                            .filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }
                                            .take(9)
                                        hexDraft = filtered
                                        val parsed = ThemePalette.hexStringToArgb(filtered)
                                        if (parsed != null) {
                                            isHexError = false
                                            val c = Color(parsed.toInt())
                                            val hsv = ThemePalette.colorToHsv(c)
                                            hue = hsv[0]
                                            saturation = hsv[1]
                                            brightness = hsv[2]
                                            applyColorChange(c)
                                        } else {
                                            isHexError = filtered.removePrefix("#").isNotEmpty()
                                        }
                                    },
                                    label = { Text(stringResource(R.string.label_hex_color)) },
                                    singleLine = true,
                                    isError = isHexError,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = null,
                                            tint = currentSlotColor
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("color_picker_hex_input")
                                )
                            }
                        }
                    }

                    // =========================================================================
                    // SECTION 2: TIPOGRAFÍA
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                sectionOffsets[StudioSection.TYPOGRAPHY] = it.positionInParent().y.toInt()
                            },
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(stringResource(R.string.studio_section_typography))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_font_family),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UiFontFamily.entries.forEach { family ->
                                        val selected = effectiveConfig.fontFamily == family
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(fontFamily = family)) },
                                            label = { Text(stringResource(family.labelRes)) },
                                            modifier = Modifier.testTag("font_family_${family.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                var draftScale by remember(effectiveConfig.textScale) {
                                    mutableFloatStateOf(effectiveConfig.textScale)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.label_global_text_size),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.label_text_scale_range,
                                                (draftScale * 100f).roundToInt()
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            draftScale = 1.0f
                                            commitConfig(effectiveConfig.copy(textScale = 1.0f))
                                        },
                                        modifier = Modifier.testTag("text_scale_reset_button")
                                    ) {
                                        Text(stringResource(R.string.label_percentage_full))
                                    }
                                }
                                Slider(
                                    value = draftScale,
                                    onValueChange = { raw ->
                                        draftScale = ((raw * 20f).roundToInt() / 20f)
                                            .coerceIn(
                                                UiCustomizationConfig.MIN_TEXT_SCALE,
                                                UiCustomizationConfig.MAX_TEXT_SCALE
                                            )
                                    },
                                    onValueChangeFinished = {
                                        commitConfig(effectiveConfig.copy(textScale = draftScale))
                                    },
                                    valueRange = UiCustomizationConfig.MIN_TEXT_SCALE..UiCustomizationConfig.MAX_TEXT_SCALE,
                                    steps = 8,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("text_scale_slider")
                                )
                            }
                        }
                    }

                    // =========================================================================
                    // SECTION 3: FORMAS E ICONOS
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                sectionOffsets[StudioSection.SHAPES_ICONS] = it.positionInParent().y.toInt()
                            },
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(stringResource(R.string.studio_section_shapes_icons))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_card_button_roundness),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UiCornerStyle.entries.forEach { corner ->
                                        val selected = effectiveConfig.cornerStyle == corner
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(cornerStyle = corner)) },
                                            label = { Text(stringResource(corner.labelRes)) },
                                            modifier = Modifier.testTag("corner_style_${corner.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text(
                                    text = stringResource(R.string.label_icon_style),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UiIconStyle.entries.forEach { style ->
                                        val selected = effectiveConfig.iconStyle == style
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(iconStyle = style)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = UiIconProvider.favorite(style, isFavorite = true),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(stringResource(style.labelRes)) },
                                            modifier = Modifier.testTag("icon_style_${style.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // SECTION 4: LISTAS Y NAVEGACIÓN
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                sectionOffsets[StudioSection.LISTS_NAV] = it.positionInParent().y.toInt()
                            },
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(stringResource(R.string.studio_section_lists_navigation))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_library_view_mode),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LibraryViewMode.entries.forEach { mode ->
                                        val selected = effectiveConfig.libraryViewMode == mode
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(libraryViewMode = mode)) },
                                            label = { Text(stringResource(mode.labelRes)) },
                                            modifier = Modifier.testTag("library_view_${mode.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text(
                                    text = stringResource(R.string.ui_bottom_chrome_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("bottom_chrome_style_row")
                                ) {
                                    BottomChromeStyle.entries.forEach { style ->
                                        val selected = effectiveConfig.bottomChromeStyle == style
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(bottomChromeStyle = style)) },
                                            label = { Text(stringResource(style.labelRes)) },
                                            modifier = Modifier.testTag("bottom_chrome_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text(
                                    text = stringResource(R.string.ui_fast_scroll_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("fast_scroll_style_row")
                                ) {
                                    UiFastScrollStyle.entries.forEach { style ->
                                        val selected = effectiveConfig.fastScrollStyle == style
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(fastScrollStyle = style)) },
                                            label = { Text(stringResource(style.labelRes)) },
                                            modifier = Modifier.testTag("fast_scroll_style_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text(
                                    text = stringResource(R.string.label_visible_metadata),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.label_show_duration_metadata),
                                    checked = effectiveConfig.libraryMetadata.showDuration,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                libraryMetadata = effectiveConfig.libraryMetadata.copy(showDuration = v)
                                            )
                                        )
                                    },
                                    testTag = "meta_duration_switch"
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.label_show_format_quality_metadata),
                                    checked = effectiveConfig.libraryMetadata.showFormatBitrate,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                libraryMetadata = effectiveConfig.libraryMetadata.copy(showFormatBitrate = v)
                                            )
                                        )
                                    },
                                    testTag = "meta_format_switch"
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.label_show_album_metadata),
                                    checked = effectiveConfig.libraryMetadata.showAlbum,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                libraryMetadata = effectiveConfig.libraryMetadata.copy(showAlbum = v)
                                            )
                                        )
                                    },
                                    testTag = "meta_album_switch"
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Column {
                                    Text(
                                        text = stringResource(R.string.label_bottom_tabs),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = stringResource(R.string.label_reorder_hide_tabs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                val visibleCount = effectiveConfig.navTabs.count { it.visible }
                                effectiveConfig.navTabs.forEachIndexed { index, tabCfg ->
                                    val canDisable = !tabCfg.visible || visibleCount > 1
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = UiIconProvider.navTabIcon(
                                                tabCfg.id,
                                                effectiveConfig.iconStyle,
                                                selected = tabCfg.visible
                                            ),
                                            contentDescription = null,
                                            tint = if (tabCfg.visible) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(tabCfg.id.labelRes),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            enabled = index > 0,
                                            onClick = {
                                                val mutable = effectiveConfig.navTabs.toMutableList()
                                                val item = mutable.removeAt(index)
                                                mutable.add(index - 1, item)
                                                commitConfig(effectiveConfig.copy(navTabs = mutable))
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("nav_tab_up_${tabCfg.id.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = stringResource(
                                                    R.string.label_move_nav_tab_up,
                                                    stringResource(tabCfg.id.labelRes)
                                                ),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            enabled = index < effectiveConfig.navTabs.lastIndex,
                                            onClick = {
                                                val mutable = effectiveConfig.navTabs.toMutableList()
                                                val item = mutable.removeAt(index)
                                                mutable.add(index + 1, item)
                                                commitConfig(effectiveConfig.copy(navTabs = mutable))
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("nav_tab_down_${tabCfg.id.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = stringResource(
                                                    R.string.label_move_nav_tab_down,
                                                    stringResource(tabCfg.id.labelRes)
                                                ),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Switch(
                                            checked = tabCfg.visible,
                                            enabled = canDisable,
                                            onCheckedChange = { newVisible ->
                                                if (!newVisible && visibleCount <= 1) return@Switch
                                                val mutable = effectiveConfig.navTabs.map {
                                                    if (it.id == tabCfg.id) it.copy(visible = newVisible) else it
                                                }
                                                commitConfig(effectiveConfig.copy(navTabs = mutable))
                                            },
                                            modifier = Modifier.testTag("nav_tab_toggle_${tabCfg.id.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // SECTION 5: REPRODUCTOR NOW PLAYING
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                sectionOffsets[StudioSection.NOW_PLAYING] = it.positionInParent().y.toInt()
                            },
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(stringResource(R.string.studio_section_player))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_artwork_style),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NowPlayingArtworkStyle.entries.forEach { style ->
                                        val selected = effectiveConfig.artworkStyle == style
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(artworkStyle = style)) },
                                            label = { Text(stringResource(style.labelRes)) },
                                            modifier = Modifier.testTag("artwork_style_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text(
                                    text = stringResource(R.string.label_progress_style),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NowPlayingProgressStyle.entries.forEach { style ->
                                        val selected = effectiveConfig.progressStyle == style
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(progressStyle = style)) },
                                            label = { Text(stringResource(style.labelRes)) },
                                            modifier = Modifier.testTag("progress_style_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text(
                                    text = stringResource(R.string.ui_transport_shape_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("transport_shape_row")
                                ) {
                                    TransportButtonShape.entries.forEach { shape ->
                                        val selected = effectiveConfig.transportButtonShape == shape
                                        FilterChip(
                                            selected = selected,
                                            onClick = { commitConfig(effectiveConfig.copy(transportButtonShape = shape)) },
                                            label = { Text(stringResource(shape.labelRes)) },
                                            modifier = Modifier.testTag("transport_shape_${shape.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text(
                                    text = stringResource(R.string.ui_gestures_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.ui_gesture_swipe_track),
                                    checked = effectiveConfig.nowPlayingGestures.swipeLeftRightTrack,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                nowPlayingGestures = effectiveConfig.nowPlayingGestures.copy(
                                                    swipeLeftRightTrack = v
                                                )
                                            )
                                        )
                                    },
                                    testTag = "np_gesture_swipe_track_switch"
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.ui_gesture_swipe_lyrics),
                                    checked = effectiveConfig.nowPlayingGestures.swipeUpLyrics,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                nowPlayingGestures = effectiveConfig.nowPlayingGestures.copy(
                                                    swipeUpLyrics = v
                                                )
                                            )
                                        )
                                    },
                                    testTag = "np_gesture_swipe_lyrics_switch"
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text(
                                    text = stringResource(R.string.label_secondary_controls),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.label_show_shuffle),
                                    checked = effectiveConfig.nowPlayingControls.showShuffle,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                nowPlayingControls = effectiveConfig.nowPlayingControls.copy(showShuffle = v)
                                            )
                                        )
                                    },
                                    testTag = "np_shuffle_switch"
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.label_show_repeat),
                                    checked = effectiveConfig.nowPlayingControls.showRepeat,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                nowPlayingControls = effectiveConfig.nowPlayingControls.copy(showRepeat = v)
                                            )
                                        )
                                    },
                                    testTag = "np_repeat_switch"
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.label_show_favorites),
                                    checked = effectiveConfig.nowPlayingControls.showFavorite,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                nowPlayingControls = effectiveConfig.nowPlayingControls.copy(showFavorite = v)
                                            )
                                        )
                                    },
                                    testTag = "np_favorite_switch"
                                )
                                StudioInlineToggle(
                                    label = stringResource(R.string.label_show_bottom_tabs),
                                    checked = effectiveConfig.nowPlayingControls.showBottomTabs,
                                    onCheckedChange = { v ->
                                        commitConfig(
                                            effectiveConfig.copy(
                                                nowPlayingControls = effectiveConfig.nowPlayingControls.copy(showBottomTabs = v)
                                            )
                                        )
                                    },
                                    testTag = "np_bottom_tabs_switch"
                                )
                            }
                        }
                    }

                    // =========================================================================
                    // EXPORT / IMPORT THEME JSON
                    // =========================================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                sectionOffsets[StudioSection.BACKUP_JSON] = it.positionInParent().y.toInt()
                            },
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(stringResource(R.string.studio_section_backup_json))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_share_customization),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (onExportThemeJson != null) {
                                        OutlinedButton(
                                            onClick = onExportThemeJson,
                                            modifier = Modifier.testTag("theme_export_json_button")
                                        ) {
                                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.label_export_theme))
                                        }
                                    }
                                    if (onImportThemeJsonFile != null) {
                                        OutlinedButton(
                                            onClick = onImportThemeJsonFile,
                                            modifier = Modifier.testTag("theme_import_json_button")
                                        ) {
                                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.label_import_theme))
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val exported = UiCustomizationJson.exportJson(effectiveConfig)
                                            clipboardManager.setText(AnnotatedString(exported))
                                            copiedJsonFeedback = true
                                        },
                                        modifier = Modifier.testTag("theme_copy_json_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            stringResource(
                                                if (copiedJsonFeedback) R.string.label_json_copied
                                                else R.string.action_copy_json
                                            )
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pasteJsonInput = ""
                                            pasteJsonError = null
                                            showPasteJsonDialog = true
                                        },
                                        modifier = Modifier.testTag("theme_paste_json_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.label_paste_json))
                                    }
                                }
                            }
                        }
                    }

                    // Reset to Defaults & Done buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetToDefaults,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("appearance_reset_defaults_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.label_reset_theme),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("appearance_done_button")
                        ) {
                            Text(stringResource(R.string.action_done))
                        }
                    }
                }
            }
        }

        if (showPasteJsonDialog) {
            AlertDialog(
                onDismissRequest = { showPasteJsonDialog = false },
                title = { Text(stringResource(R.string.label_import_theme_json)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_json_paste_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = pasteJsonInput,
                            onValueChange = {
                                pasteJsonInput = it
                                pasteJsonError = null
                            },
                            label = { Text(stringResource(R.string.label_theme_json)) },
                            minLines = 5,
                            maxLines = 9,
                            isError = pasteJsonError != null,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_paste_json_input")
                        )
                        pasteJsonError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val result = onImportThemeJsonText?.invoke(pasteJsonInput)
                                ?: UiCustomizationJson.importJson(pasteJsonInput)
                            when (result) {
                                is UiConfigImportResult.Success -> {
                                    if (onImportThemeJsonText == null) {
                                        commitConfig(result.config)
                                    }
                                    showPasteJsonDialog = false
                                }
                                is UiConfigImportResult.Error -> {
                                    pasteJsonError = result.reason
                                }
                            }
                        },
                        modifier = Modifier.testTag("theme_paste_json_confirm")
                    ) {
                        Text(stringResource(R.string.action_apply_theme))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPasteJsonDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun StudioSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun StudioSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun StudioInlineToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SvColorSquare(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onSatBrightnessChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val huePureColor = remember(hue) { ThemePalette.hsvToColor(hue, 1f, 1f) }
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val s = (offset.x / w).coerceIn(0f, 1f)
                    val v = (1f - offset.y / h).coerceIn(0f, 1f)
                    onSatBrightnessChanged(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val s = (change.position.x / w).coerceIn(0f, 1f)
                    val v = (1f - change.position.y / h).coerceIn(0f, 1f)
                    onSatBrightnessChanged(s, v)
                }
            }
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White, huePureColor)
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black)
            )
        )
        val cx = saturation.coerceIn(0f, 1f) * size.width
        val cy = (1f - brightness.coerceIn(0f, 1f)) * size.height
        drawCircle(
            color = Color.Black.copy(alpha = 0.55f),
            radius = 12.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 10.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
}

@Composable
private fun HueSliderBar(
    hue: Float,
    onHueChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val rainbowColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val newHue = ((offset.x / w).coerceIn(0f, 1f) * 360f)
                    onHueChanged(newHue)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val newHue = ((change.position.x / w).coerceIn(0f, 1f) * 360f)
                    onHueChanged(newHue)
                }
            }
    ) {
        drawRect(brush = Brush.horizontalGradient(rainbowColors))
        val cx = ((hue.coerceIn(0f, 360f) / 360f) * size.width)
            .coerceIn(size.height / 2f, (size.width - size.height / 2f).coerceAtLeast(size.height / 2f))
        val cy = size.height / 2f
        drawCircle(
            color = Color.White,
            radius = (size.height * 0.42f),
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )
    }
}
