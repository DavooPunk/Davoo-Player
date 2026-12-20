@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.foundation.rememberScrollState
import com.example.BuildConfig
import com.example.data.local.AutoScanInterval
import com.example.ai.DeepSeekTestUiState
import com.example.ai.TranslationEngine
import com.example.model.AppThemeMode
import com.example.model.AppearancePreferences
import com.example.model.ArtistSplitSettings
import com.example.model.AudioSettings
import com.example.model.CollectionLayoutPreferences
import com.example.model.CollectionViewStyle
import com.example.model.FastScrollStyle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.graphics.Brush
import com.example.model.ThemePreset
import com.example.model.UiDesignPreset
import com.example.model.VisualizerColorMode
import com.example.model.VisualizerDensity
import com.example.model.VisualizerPreferences
import com.example.model.VisualizerStyle
import com.example.ui.theme.ThemePalette
import com.example.ui.viewmodel.ArtistInfoScanState

private enum class SettingsCategory(
    val titleRes: Int,
    val descriptionRes: Int,
    val icon: ImageVector,
    val testTag: String
) {
    LIBRARY(
        titleRes = R.string.category_library,
        descriptionRes = R.string.category_library_description,
        icon = Icons.Rounded.FolderOpen,
        testTag = "settings_category_library"
    ),
    AUDIO(
        titleRes = R.string.category_audio_playback,
        descriptionRes = R.string.category_audio_description,
        icon = Icons.Rounded.Equalizer,
        testTag = "settings_category_audio"
    ),
    APPEARANCE(
        titleRes = R.string.category_appearance,
        descriptionRes = R.string.category_appearance_description,
        icon = Icons.Rounded.Palette,
        testTag = "settings_category_appearance"
    ),
    LYRICS_METADATA(
        titleRes = R.string.category_lyrics_metadata,
        descriptionRes = R.string.category_lyrics_description,
        icon = Icons.Rounded.Lyrics,
        testTag = "settings_category_lyrics"
    ),
    DATA_APP(
        titleRes = R.string.category_app_data,
        descriptionRes = R.string.category_data_description,
        icon = Icons.Rounded.Info,
        testTag = "settings_category_data"
    )
}

@Composable
fun SettingsScreen(
    totalTracksCount: Int,
    isScanning: Boolean,
    excludedFoldersCount: Int,
    sdCardFoldersCount: Int,
    audioSettings: AudioSettings,
    isSleepTimerActive: Boolean,
    preferredTranslationEngine: TranslationEngine,
    onBack: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onImportFiles: () -> Unit,
    onOpenFoldersManager: () -> Unit,
    onAddSdCardFolder: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onUpdateAudioSettings: (AudioSettings) -> Unit,
    onSelectTranslationEngine: (TranslationEngine) -> Unit,
    onOpenAboutAndLegal: () -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    appearancePreferences: AppearancePreferences = AppearancePreferences(),
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onOpenAppearanceCustomization: () -> Unit = {},
    onToggleDynamicArtworkColors: (Boolean) -> Unit = { enabled ->
        onUpdateAudioSettings(audioSettings.copy(dynamicArtworkColors = enabled))
    },
    isBackupBusy: Boolean = false,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    autoCheckUpdatesEnabled: Boolean = true,
    isCheckingUpdates: Boolean = false,
    updateStatusSubtitle: String? = null,
    githubRepoConfigured: Boolean = false,
    enableGithubUpdater: Boolean = BuildConfig.ENABLE_GITHUB_UPDATER,
    onCheckUpdatesNow: () -> Unit = {},
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    onConfigureGithubRepo: () -> Unit = {},
    onOpenBatchAutoTag: () -> Unit = {},
    onOpenBatchLyrics: () -> Unit = {},
    replayGainCachedCount: Int = 0,
    onOpenReplayGainScanner: () -> Unit = {},
    deepSeekApiKey: String = "",
    deepLApiKey: String = "",
    fetchArtistInfoEnabled: Boolean = false,
    onToggleFetchArtistInfo: (Boolean) -> Unit = {},
    onSaveDeepLApiKey: (String) -> Unit = {},
    deepSeekTestState: DeepSeekTestUiState = DeepSeekTestUiState.Idle,
    onSaveDeepSeekApiKey: (String) -> Unit = {},
    onTestDeepSeekConnection: (String) -> Unit = {},
    focusTranslatorSection: Boolean = false,
    onConsumedTranslatorFocus: () -> Unit = {},
    visualizerPreferences: VisualizerPreferences = VisualizerPreferences(),
    onUpdateVisualizerPreferences: (VisualizerPreferences) -> Unit = {},
    landscapeLyricsEnabled: Boolean = true,
    onToggleLandscapeLyrics: (Boolean) -> Unit = {},
    collectionLayoutPreferences: CollectionLayoutPreferences = CollectionLayoutPreferences(),
    onUpdateCollectionLayoutPreferences: (CollectionLayoutPreferences) -> Unit = {},
    artistInfoScan: ArtistInfoScanState = ArtistInfoScanState(),
    onStartArtistInfoScan: () -> Unit = {},
    onCancelArtistInfoScan: () -> Unit = {},
    artistSplitSettings: ArtistSplitSettings = ArtistSplitSettings(),
    onUpdateArtistSplitSettings: (ArtistSplitSettings) -> Unit = {},
    onAddArtistSplitException: (String) -> Unit = {},
    onRemoveArtistSplitException: (String) -> Unit = {},
    autoScanInterval: AutoScanInterval = AutoScanInterval.EVERY_6_HOURS,
    lastLibraryScanAtMs: Long = 0L,
    onSelectAutoScanInterval: (AutoScanInterval) -> Unit = {},
    selectedDesignPreset: UiDesignPreset = UiDesignPreset.DAVOO_ORIGINAL,
    onSelectDesignPreset: (UiDesignPreset) -> Unit = {}
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val listState = rememberLazyListState()
    var selectedCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }
    var focusTranslatorOnOpen by remember { mutableStateOf(false) }

    LaunchedEffect(focusTranslatorSection) {
        if (focusTranslatorSection) {
            focusTranslatorOnOpen = true
            selectedCategory = SettingsCategory.LYRICS_METADATA
            onConsumedTranslatorFocus()
        }
    }
    LaunchedEffect(selectedCategory) {
        if (selectedCategory == SettingsCategory.LYRICS_METADATA && focusTranslatorOnOpen) {
            listState.scrollToItem(1)
        } else {
            focusTranslatorOnOpen = false
            listState.scrollToItem(0)
        }
    }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen")
    ) {
        // Clean Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (selectedCategory == null) onBack() else selectedCategory = null
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(
                        if (selectedCategory == null) R.string.settings_back_to_music else R.string.settings_back_to_options
                    )
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedCategory?.let { stringResource(it.titleRes) }
                        ?: stringResource(R.string.label_options),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = selectedCategory?.let { stringResource(it.descriptionRes) }
                        ?: stringResource(R.string.settings_tagline, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (selectedCategory == null) {
                item(key = "settings_quick_access") {
                    SettingsQuickAccess(
                        themeMode = appearancePreferences.themeMode,
                        onSelectThemeMode = onSelectThemeMode,
                        dynamicArtworkColors = appearancePreferences.dynamicArtworkColors,
                        onToggleDynamicArtworkColors = onToggleDynamicArtworkColors,
                        onOpenEqualizer = onOpenEqualizer,
                        onOpenSleepTimer = onOpenSleepTimer,
                        isSleepTimerActive = isSleepTimerActive,
                        primaryColor = primaryColor,
                        secondaryColor = secondaryColor
                    )
                }
                item(key = "settings_categories") {
                    Column(modifier = Modifier.testTag("settings_categories")) {
                        SettingsSectionCard(title = stringResource(R.string.section_categories)) {
                            SettingsCategory.entries.forEachIndexed { index, category ->
                                SettingsActionRow(
                                    icon = category.icon,
                                    iconTint = primaryColor,
                                    title = stringResource(category.titleRes),
                                    subtitle = stringResource(category.descriptionRes),
                                    onClick = { selectedCategory = category },
                                    testTag = category.testTag
                                )
                                if (index < SettingsCategory.entries.lastIndex) {
                                    SettingsDivider()
                                }
                            }
                        }
                    }
                }
            }

            // 1. Memoria y Biblioteca
            if (selectedCategory == SettingsCategory.LIBRARY) item(key = "section_storage") {
                SettingsSectionCard(title = stringResource(R.string.section_memory_library)) {
                    val lastScanSubtitle = if (lastLibraryScanAtMs > 0L) {
                        val elapsedMs = (System.currentTimeMillis() - lastLibraryScanAtMs).coerceAtLeast(0L)
                        val elapsedMinutes = elapsedMs / 60_000L
                        val elapsedHours = elapsedMinutes / 60L
                        val elapsedDays = elapsedHours / 24L
                        val relative = when {
                            elapsedMinutes < 1L -> stringResource(R.string.settings_last_scan_just_now)
                            elapsedHours < 1L -> stringResource(R.string.settings_last_scan_minutes, elapsedMinutes.toInt())
                            elapsedDays < 1L -> stringResource(R.string.settings_last_scan_hours, elapsedHours.toInt())
                            else -> stringResource(R.string.settings_last_scan_days, elapsedDays.toInt())
                        }
                        stringResource(R.string.settings_track_count_with_scan, totalTracksCount, relative)
                    } else {
                        stringResource(R.string.settings_track_count, totalTracksCount)
                    }
                    SettingsActionRow(
                        icon = Icons.Rounded.Refresh,
                        iconTint = primaryColor,
                        title = stringResource(R.string.settings_scan_library),
                        subtitle = if (isScanning) {
                            stringResource(R.string.settings_scanning_memory)
                        } else {
                            lastScanSubtitle
                        },
                        onClick = onRefreshLibrary,
                        testTag = "settings_refresh_library_row",
                        trailing = {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_auto_scan_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_auto_scan_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AutoScanInterval.entries.forEach { option ->
                                    val selected = option == autoScanInterval
                                    Surface(
                                        onClick = { onSelectAutoScanInterval(option) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) {
                                            primaryColor.copy(alpha = 0.18f)
                                        } else {
                                            Color.Transparent
                                        },
                                        border = if (selected) {
                                            BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f))
                                        } else {
                                            null
                                        },
                                        modifier = Modifier
                                            .weight(if (option == AutoScanInterval.MANUAL) 1.35f else 1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_auto_scan_${option.hours}h_chip")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Text(
                                                text = stringResource(option.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) {
                                                    primaryColor
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.FolderOpen,
                        iconTint = primaryColor,
                        title = stringResource(R.string.action_import_audio),
                        subtitle = stringResource(R.string.settings_import_audio_desc),
                        onClick = onImportFiles,
                        testTag = "settings_import_audio_row"
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.SdCard,
                        iconTint = secondaryColor,
                        title = stringResource(R.string.settings_link_sd_card),
                        subtitle = if (sdCardFoldersCount > 0) {
                            stringResource(
                                if (sdCardFoldersCount == 1) R.string.settings_sd_folder_count_one
                                else R.string.settings_sd_folder_count,
                                sdCardFoldersCount
                            )
                        } else {
                            stringResource(R.string.settings_external_storage_hint)
                        },
                        onClick = onAddSdCardFolder,
                        testTag = "settings_sd_card_row"
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.FolderOff,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        title = stringResource(R.string.settings_manage_folders),
                        subtitle = if (excludedFoldersCount > 0) {
                            stringResource(
                                if (excludedFoldersCount == 1) R.string.settings_hidden_folder_count_one
                                else R.string.settings_hidden_folder_count,
                                excludedFoldersCount
                            )
                        } else {
                            stringResource(R.string.settings_hide_folder_hint)
                        },
                        onClick = onOpenFoldersManager,
                        testTag = "settings_folders_manager_row"
                    )
                }
            }

            if (selectedCategory == SettingsCategory.LIBRARY) item(key = "section_artist_splitting") {
                @OptIn(ExperimentalLayoutApi::class)
                SettingsSectionCard(title = stringResource(R.string.settings_split_artists)) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.Person,
                        iconTint = if (artistSplitSettings.enabled) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        title = stringResource(R.string.settings_split_artists),
                        subtitle = stringResource(R.string.settings_split_artists_description),
                        checked = artistSplitSettings.enabled,
                        onCheckedChange = { onUpdateArtistSplitSettings(artistSplitSettings.copy(enabled = it)) },
                        testTag = "settings_split_artists"
                    )
                    AnimatedVisibility(
                        visible = artistSplitSettings.enabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsDivider()
                            val delimiters = listOf(
                                Triple(",", ",", artistSplitSettings.splitOnComma) to { value: Boolean ->
                                    artistSplitSettings.copy(splitOnComma = value)
                                },
                                Triple("/", "/", artistSplitSettings.splitOnSlash) to { value: Boolean ->
                                    artistSplitSettings.copy(splitOnSlash = value)
                                },
                                Triple(";", ";", artistSplitSettings.splitOnSemicolon) to { value: Boolean ->
                                    artistSplitSettings.copy(splitOnSemicolon = value)
                                },
                                Triple("ft", "feat. / ft.", artistSplitSettings.splitOnFeat) to { value: Boolean ->
                                    artistSplitSettings.copy(splitOnFeat = value)
                                },
                                Triple("&", "&", artistSplitSettings.splitOnAmpersand) to { value: Boolean ->
                                    artistSplitSettings.copy(splitOnAmpersand = value)
                                }
                            )
                            delimiters.forEachIndexed { index, (meta, update) ->
                                val (symbol, label, checked) = meta
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onUpdateArtistSplitSettings(update(!checked)) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("settings_split_delimiter_$label"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (checked) {
                                            secondaryColor.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = symbol,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = if (checked) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_split_delimiter),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = checked,
                                        onCheckedChange = { onUpdateArtistSplitSettings(update(it)) }
                                    )
                                }
                                if (index < delimiters.lastIndex) {
                                    SettingsDivider()
                                }
                            }
                            SettingsDivider()
                            var exceptionDraft by rememberSaveable { mutableStateOf("") }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = exceptionDraft,
                                        onValueChange = { exceptionDraft = it },
                                        label = { Text(stringResource(R.string.settings_artist_exception)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (exceptionDraft.isNotBlank()) {
                                                    onAddArtistSplitException(exceptionDraft)
                                                    exceptionDraft = ""
                                                }
                                            }
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilledTonalIconButton(
                                        onClick = {
                                            onAddArtistSplitException(exceptionDraft)
                                            exceptionDraft = ""
                                        },
                                        enabled = exceptionDraft.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = stringResource(R.string.settings_add_artist_exception)
                                        )
                                    }
                                }
                                if (artistSplitSettings.customExceptions.isNotEmpty()) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        artistSplitSettings.customExceptions.forEach { exception ->
                                            InputChip(
                                                selected = false,
                                                onClick = { onRemoveArtistSplitException(exception) },
                                                label = { Text(exception, maxLines = 1) },
                                                trailingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = stringResource(R.string.settings_remove_artist_exception),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                shape = RoundedCornerShape(50),
                                                colors = InputChipDefaults.inputChipColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1b. Etiquetas y letras en línea (lotes)
            if (selectedCategory == SettingsCategory.LYRICS_METADATA) item(key = "section_enrichment") {
                SettingsSectionCard(title = stringResource(R.string.section_tags_lyrics)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.AutoFixHigh,
                        iconTint = primaryColor,
                        title = stringResource(R.string.settings_deezer_tagging),
                        subtitle = stringResource(R.string.settings_deezer_tagging_desc),
                        onClick = onOpenBatchAutoTag,
                        testTag = "settings_batch_autotag_row"
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Lyrics,
                        iconTint = secondaryColor,
                        title = stringResource(R.string.settings_download_lyrics),
                        subtitle = stringResource(R.string.settings_download_lyrics_desc),
                        onClick = onOpenBatchLyrics,
                        testTag = "settings_batch_lyrics_row"
                    )
                }
            }

            // 2. Audio y Ecualización (Crossfade, Gapless & ReplayGain live in Ecualizador y DSP; Scanner & Fade-on-Pause live only here in Opciones)
            if (selectedCategory == SettingsCategory.AUDIO) item(key = "section_audio") {
                SettingsSectionCard(title = stringResource(R.string.section_audio_equalization)) {
                    val basicEqSummary = stringResource(R.string.settings_audio_eq_summary)
                    val eqSummary = buildList {
                        if (audioSettings.eqEnabled) {
                            add(
                                stringResource(
                                    R.string.label_eq_preset_summary,
                                    audioSettings.activeProfileName
                                        ?: stringResource(audioSettings.eqPreset.labelRes)
                                )
                            )
                        } else {
                            add(basicEqSummary)
                        }
                        if (audioSettings.crossfadeSeconds > 0) {
                            add(stringResource(R.string.label_crossfade_seconds_summary, audioSettings.crossfadeSeconds))
                        }
                        if (audioSettings.replayGainEnabled) add(stringResource(R.string.label_normalize_volume))
                        if (audioSettings.gaplessEnabled) add(stringResource(R.string.label_gapless_short))
                    }.joinToString(" · ")
                    SettingsActionRow(
                        icon = Icons.Rounded.Equalizer,
                        iconTint = secondaryColor,
                        title = stringResource(R.string.settings_equalizer),
                        subtitle = if (audioSettings.eqEnabled) {
                            eqSummary
                        } else {
                            "10 bandas, Preamp, Crossfade, Gapless y Normalizar volumen"
                        },
                        onClick = onOpenEqualizer,
                        testTag = "settings_equalizer_row"
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.GraphicEq,
                        iconTint = primaryColor,
                        title = stringResource(R.string.settings_replaygain),
                        subtitle = if (replayGainCachedCount > 0) {
                            stringResource(R.string.settings_replaygain_scanned, replayGainCachedCount)
                        } else {
                            stringResource(R.string.settings_replaygain_calculate)
                        },
                        onClick = onOpenReplayGainScanner,
                        testTag = "settings_replaygain_scanner_row"
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.GraphicEq,
                        iconTint = if (audioSettings.fadeOnPauseEnabled) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        title = stringResource(R.string.settings_smooth_fade),
                        subtitle = stringResource(R.string.settings_smooth_fade_desc),
                        checked = audioSettings.fadeOnPauseEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateAudioSettings(audioSettings.copy(fadeOnPauseEnabled = enabled))
                        },
                        testTag = "settings_fade_on_pause_switch"
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Bedtime,
                        iconTint = if (isSleepTimerActive) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        title = stringResource(R.string.label_sleep_timer),
                        subtitle = if (isSleepTimerActive) {
                            stringResource(R.string.settings_timer_active)
                        } else {
                            stringResource(R.string.settings_timer_configure)
                        },
                        onClick = onOpenSleepTimer,
                        testTag = "settings_sleep_timer_row"
                    )
                }
            }

            // 2b. Preamp ReplayGain (3.5 mm / DAC) — exclusivo en Opciones
            if (selectedCategory == SettingsCategory.AUDIO) item(key = "section_replaygain_preamp") {
                var draftTaggedPreamp by remember(audioSettings.replayGainPreampDb) {
                    mutableFloatStateOf(audioSettings.replayGainPreampDb.coerceIn(-6f, 12f))
                }
                var draftUntaggedPreamp by remember(audioSettings.replayGainUntaggedPreampDb) {
                    mutableFloatStateOf(audioSettings.replayGainUntaggedPreampDb.coerceIn(-12f, 0f))
                }
                SettingsSectionCard(title = stringResource(R.string.settings_preamp_title)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("settings_replaygain_preamp_card"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_loudness_compensation),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (audioSettings.replayGainEnabled) {
                                        stringResource(R.string.settings_loudness_compensation_desc)
                                    } else {
                                        stringResource(R.string.settings_loudness_enable)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    draftTaggedPreamp = 3.0f
                                    draftUntaggedPreamp = -4.0f
                                    onUpdateAudioSettings(
                                        audioSettings.copy(
                                            replayGainPreampDb = 3.0f,
                                            replayGainUntaggedPreampDb = -4.0f
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("settings_replaygain_preamp_reset_button")
                            ) {
                                Text(stringResource(R.string.action_reset), style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_tagged_tracks),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", draftTaggedPreamp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                modifier = Modifier.testTag("settings_replaygain_preamp_value")
                            )
                        }
                        Slider(
                            value = draftTaggedPreamp,
                            onValueChange = { raw ->
                                val stepped = ((raw * 2f).roundToInt() / 2f).coerceIn(-6f, 12f)
                                draftTaggedPreamp = stepped
                            },
                            onValueChangeFinished = {
                                onUpdateAudioSettings(audioSettings.copy(replayGainPreampDb = draftTaggedPreamp))
                            },
                            valueRange = -6f..12f,
                            steps = 35,
                            colors = SliderDefaults.colors(
                                thumbColor = primaryColor,
                                activeTrackColor = primaryColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_replaygain_preamp_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_untagged_tracks),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", draftUntaggedPreamp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryColor,
                                modifier = Modifier.testTag("settings_replaygain_untagged_preamp_value")
                            )
                        }
                        Slider(
                            value = draftUntaggedPreamp,
                            onValueChange = { raw ->
                                val stepped = ((raw * 2f).roundToInt() / 2f).coerceIn(-12f, 0f)
                                draftUntaggedPreamp = stepped
                            },
                            onValueChangeFinished = {
                                onUpdateAudioSettings(audioSettings.copy(replayGainUntaggedPreampDb = draftUntaggedPreamp))
                            },
                            valueRange = -12f..0f,
                            steps = 23,
                            colors = SliderDefaults.colors(
                                thumbColor = secondaryColor,
                                activeTrackColor = secondaryColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_replaygain_untagged_preamp_slider")
                        )
                    }
                }
            }

            // 3. Preajustes de Diseño Completo (1 toque)
            if (selectedCategory == SettingsCategory.APPEARANCE) item(key = "section_design_presets") {
                SettingsSectionCard(title = stringResource(R.string.settings_design_presets_title)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_design_presets_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        UiDesignPreset.entries.chunked(2).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowPresets.forEach { preset ->
                                    DesignPresetPreviewCard(
                                        preset = preset,
                                        isSelected = selectedDesignPreset == preset,
                                        onClick = { onSelectDesignPreset(preset) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowPresets.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 3a. Apariencia (Tema Oscuro / Claro / Sistema + Personalización manual + Colores dinámicos)
            if (selectedCategory == SettingsCategory.APPEARANCE) item(key = "section_personalization") {
                SettingsSectionCard(title = stringResource(R.string.label_appearance)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = when (appearancePreferences.themeMode) {
                                    AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                    AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                },
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_theme_mode),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(appearancePreferences.themeMode.descriptionRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = appearancePreferences.themeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectThemeMode(mode) },
                                    label = {
                                        Text(
                                            text = stringResource(mode.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (mode) {
                                                AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                                AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_theme_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }

                    SettingsDivider()
                    val presetDescription = if (appearancePreferences.preset == ThemePreset.CUSTOM) {
                        stringResource(R.string.label_custom_colors_count, 5)
                    } else {
                        stringResource(
                            R.string.label_theme_preset_summary,
                            stringResource(appearancePreferences.preset.labelRes)
                        )
                    }
                    SettingsActionRow(
                        icon = Icons.Rounded.ColorLens,
                        iconTint = primaryColor,
                        title = stringResource(R.string.settings_customization_title),
                        subtitle = stringResource(R.string.settings_customization_desc, presetDescription),
                        onClick = onOpenAppearanceCustomization,
                        testTag = "settings_customize_colors_row",
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary)
                                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )

                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Palette,
                        iconTint = if (appearancePreferences.dynamicArtworkColors) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        title = stringResource(R.string.settings_dynamic_artwork),
                        subtitle = stringResource(R.string.settings_dynamic_colors_desc),
                        checked = appearancePreferences.dynamicArtworkColors,
                        onCheckedChange = onToggleDynamicArtworkColors,
                        testTag = "settings_dynamic_colors_switch"
                    )

                    SettingsDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_fast_scroll_style),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FastScrollStyle.entries.forEach { style ->
                                val selected = collectionLayoutPreferences.fastScrollStyle == style
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateCollectionLayoutPreferences(
                                            collectionLayoutPreferences.copy(fastScrollStyle = style)
                                        )
                                    },
                                    label = {
                                        Text(
                                            stringResource(style.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_fast_scroll_${style.name.lowercase()}")
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.settings_fast_scroll_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3b. Visualizador y Letras
            if (selectedCategory == SettingsCategory.APPEARANCE) item(key = "section_visualizer_lyrics") {
                SettingsSectionCard(title = stringResource(R.string.section_visualizer_lyrics)) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.GraphicEq,
                        iconTint = if (visualizerPreferences.enabled) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        title = stringResource(R.string.settings_visualizer),
                        subtitle = stringResource(R.string.settings_visualizer_desc),
                        checked = visualizerPreferences.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateVisualizerPreferences(visualizerPreferences.copy(enabled = enabled))
                        },
                        testTag = "settings_visualizer_switch"
                    )

                    if (visualizerPreferences.enabled) {
                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_visualizer_style),
                                style = MaterialTheme.typography.titleSmall
                            )
                            VisualizerStyle.entries.chunked(2).forEach { styleRow ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    styleRow.forEach { style ->
                                        val selected = visualizerPreferences.style == style
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                onUpdateVisualizerPreferences(visualizerPreferences.copy(style = style))
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(style.labelRes),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_visualizer_style_${style.name.lowercase()}")
                                        )
                                    }
                                    if (styleRow.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.settings_density_size),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VisualizerDensity.entries.forEach { density ->
                                    val selected = visualizerPreferences.density == density
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateVisualizerPreferences(visualizerPreferences.copy(density = density))
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(density.labelRes),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_visualizer_density_${density.name.lowercase()}")
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.settings_visualizer_color),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VisualizerColorMode.entries.forEach { colorMode ->
                                    val selected = visualizerPreferences.colorMode == colorMode
                                    val label = stringResource(colorMode.labelRes)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateVisualizerPreferences(visualizerPreferences.copy(colorMode = colorMode))
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_visualizer_color_${colorMode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                }
            }

            // 3c. Colección (Álbumes y Artistas)
            if (selectedCategory == SettingsCategory.LIBRARY) item(key = "section_collection_layout") {
                SettingsSectionCard(title = stringResource(R.string.section_collection)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_view_style),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CollectionViewStyle.entries.forEach { viewStyle ->
                                val selected = collectionLayoutPreferences.viewStyle == viewStyle
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateCollectionLayoutPreferences(
                                            collectionLayoutPreferences.copy(viewStyle = viewStyle)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(viewStyle.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_collection_style_${viewStyle.name.lowercase()}")
                                )
                            }
                        }

                        if (collectionLayoutPreferences.viewStyle != CollectionViewStyle.LIST) {
                            Text(
                                text = stringResource(R.string.settings_columns_per_row),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(2, 3, 4).forEach { cols ->
                                    val selected = collectionLayoutPreferences.safeColumns == cols
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateCollectionLayoutPreferences(
                                                collectionLayoutPreferences.copy(columnsPerRow = cols)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(R.string.settings_column_count, cols),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_collection_cols_$cols")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Traductor de Letras
            if (selectedCategory == SettingsCategory.LYRICS_METADATA) item(key = "section_translator") {
                SettingsSectionCard(title = stringResource(R.string.section_lyrics_translation)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = secondaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_translation_engine),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(preferredTranslationEngine.descriptionRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TranslationEngine.entries.forEach { engine ->
                                    val selected = preferredTranslationEngine == engine
                                    Surface(
                                        onClick = { onSelectTranslationEngine(engine) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            Color.Transparent
                                        },
                                        tonalElevation = if (selected) 2.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_engine_${engine.name.lowercase()}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = engine.shortLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_translation_storage),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (preferredTranslationEngine == TranslationEngine.DEEPSEEK) {
                        var deepSeekDraft by remember(deepSeekApiKey) { mutableStateOf(deepSeekApiKey) }
                        var revealKey by rememberSaveable { mutableStateOf(false) }
                        val hasSavedKey = deepSeekApiKey.isNotBlank()
                        val hasUnsavedChanges = deepSeekDraft.trim() != deepSeekApiKey.trim()
                        val isTesting = deepSeekTestState is DeepSeekTestUiState.Testing

                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_deepseek_credentials_panel"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = if (hasSavedKey) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_deepseek_credentials),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (hasSavedKey) {
                                            stringResource(R.string.settings_api_key_saved)
                                        } else {
                                            stringResource(R.string.settings_api_key_hint)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (hasSavedKey) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = deepSeekDraft,
                                onValueChange = { deepSeekDraft = it },
                                label = { Text(stringResource(R.string.label_api_key)) },
                                placeholder = { Text(stringResource(R.string.label_api_key_placeholder)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                visualTransformation = if (revealKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (hasUnsavedChanges || (deepSeekDraft.isBlank() && hasSavedKey)) {
                                            onSaveDeepSeekApiKey(deepSeekDraft)
                                        }
                                    }
                                ),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { revealKey = !revealKey },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("settings_deepseek_visibility_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (revealKey) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = if (revealKey) {
                                                stringResource(R.string.settings_hide_api_key)
                                            } else {
                                                stringResource(R.string.settings_show_api_key)
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_deepseek_api_key_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onTestDeepSeekConnection(deepSeekDraft) },
                                    enabled = !isTesting && deepSeekDraft.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1.18f)
                                        .height(48.dp)
                                        .testTag("settings_deepseek_test_button")
                                ) {
                                    if (isTesting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.label_testing),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.label_test_connection),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Button(
                                    onClick = { onSaveDeepSeekApiKey(deepSeekDraft) },
                                    enabled = hasUnsavedChanges || (deepSeekDraft.isBlank() && hasSavedKey),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(0.82f)
                                        .height(48.dp)
                                        .testTag("settings_deepseek_save_button")
                                ) {
                                    Text(
                                        text = if (deepSeekDraft.isBlank() && hasSavedKey) {
                                            stringResource(R.string.settings_clear_key)
                                        } else {
                                            stringResource(R.string.action_save)
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            when (deepSeekTestState) {
                                is DeepSeekTestUiState.Success -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_deepseek_test_success")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = deepSeekTestState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                                is DeepSeekTestUiState.Error -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_deepseek_test_error")
                                    ) {
                                        Text(
                                            text = deepSeekTestState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                DeepSeekTestUiState.Idle, DeepSeekTestUiState.Testing -> Unit
                            }
                        }
                    }

                    if (preferredTranslationEngine == TranslationEngine.DEEPL) {
                        var deepLDraft by remember(deepLApiKey) { mutableStateOf(deepLApiKey) }
                        var revealDeepLKey by rememberSaveable { mutableStateOf(false) }
                        val hasSavedDeepLKey = deepLApiKey.isNotBlank()
                        val hasUnsavedDeepLChanges = deepLDraft.trim() != deepLApiKey.trim()

                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_deepl_credentials_panel"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = if (hasSavedDeepLKey) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_deepl_credentials),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = stringResource(
                                            if (hasSavedDeepLKey) R.string.settings_deepl_key_saved
                                            else R.string.settings_deepl_key_hint
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (hasSavedDeepLKey) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = deepLDraft,
                                onValueChange = { deepLDraft = it },
                                label = { Text(stringResource(R.string.label_deepl_api_key_placeholder)) },
                                placeholder = { Text("xxxxxxxx-...:fx") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                visualTransformation = if (revealDeepLKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (hasUnsavedDeepLChanges || (deepLDraft.isBlank() && hasSavedDeepLKey)) {
                                            onSaveDeepLApiKey(deepLDraft)
                                        }
                                    }
                                ),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { revealDeepLKey = !revealDeepLKey },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("settings_deepl_visibility_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (revealDeepLKey) Icons.Rounded.VisibilityOff
                                            else Icons.Rounded.Visibility,
                                            contentDescription = stringResource(
                                                if (revealDeepLKey) R.string.settings_hide_api_key
                                                else R.string.settings_show_api_key
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_deepl_api_key_input")
                            )
                            Button(
                                onClick = { onSaveDeepLApiKey(deepLDraft) },
                                enabled = hasUnsavedDeepLChanges ||
                                    (deepLDraft.isBlank() && hasSavedDeepLKey),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_deepl_save_button")
                            ) {
                                Text(
                                    text = stringResource(
                                        if (deepLDraft.isBlank() && hasSavedDeepLKey) R.string.settings_clear_key
                                        else R.string.action_save
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (selectedCategory == SettingsCategory.LYRICS_METADATA) {
                item(key = "section_artist_online_info") {
                    SettingsSectionCard(title = stringResource(R.string.settings_artist_online_info)) {
                        SettingsToggleRow(
                            icon = Icons.Rounded.Person,
                            iconTint = if (fetchArtistInfoEnabled) secondaryColor
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            title = stringResource(R.string.settings_fetch_artist_info),
                            subtitle = stringResource(R.string.settings_fetch_artist_info_description),
                            checked = fetchArtistInfoEnabled,
                            onCheckedChange = onToggleFetchArtistInfo,
                            testTag = "settings_fetch_artist_info_toggle"
                        )
                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (artistInfoScan.isRunning) {
                                val scanProgress = if (artistInfoScan.total > 0) {
                                    (artistInfoScan.processed.toFloat() / artistInfoScan.total.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.artist_info_scan_progress,
                                                    artistInfoScan.currentArtist,
                                                    artistInfoScan.processed,
                                                    artistInfoScan.total
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { scanProgress },
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                        )
                                        OutlinedButton(
                                            onClick = onCancelArtistInfoScan,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.action_cancel))
                                        }
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onStartArtistInfoScan,
                                    enabled = fetchArtistInfoEnabled,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.artist_info_scan_start),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (artistInfoScan.total > 0) {
                                    val allGood = artistInfoScan.failed == 0
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (allGood) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        } else {
                                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (allGood) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = if (allGood) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.error
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.artist_info_scan_result,
                                                    artistInfoScan.processed,
                                                    artistInfoScan.total,
                                                    artistInfoScan.failed
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (allGood) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onErrorContainer
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedCategory == SettingsCategory.LYRICS_METADATA) {
                item(key = "section_lyrics_display") {
                    SettingsSectionCard(title = stringResource(R.string.section_lyrics_playback)) {
                        SettingsToggleRow(
                            icon = Icons.Rounded.Lyrics,
                            iconTint = if (landscapeLyricsEnabled) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            title = stringResource(R.string.settings_lyrics_landscape),
                            subtitle = stringResource(R.string.settings_landscape_desc),
                            checked = landscapeLyricsEnabled,
                            onCheckedChange = onToggleLandscapeLyrics,
                            testTag = "settings_landscape_lyrics_switch"
                        )
                    }
                }
            }

            // 6. Copia de Seguridad y Restauración (.json)
            if (selectedCategory == SettingsCategory.DATA_APP) item(key = "section_backup") {
                SettingsSectionCard(title = stringResource(R.string.section_backup)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Upload,
                        iconTint = primaryColor,
                        title = stringResource(R.string.settings_backup_export),
                        subtitle = stringResource(R.string.settings_backup_export_desc),
                        onClick = { if (!isBackupBusy) onExportBackup() },
                        testTag = "settings_export_backup_row",
                        trailing = {
                            if (isBackupBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Download,
                        iconTint = secondaryColor,
                        title = stringResource(R.string.settings_backup_import),
                        subtitle = stringResource(R.string.settings_backup_import_desc),
                        onClick = { if (!isBackupBusy) onImportBackup() },
                        testTag = "settings_import_backup_row"
                    )
                }
            }

            // 7. Créditos, Actualizaciones y Soporte
            if (selectedCategory == SettingsCategory.DATA_APP) item(key = "section_about") {
                SettingsSectionCard(title = stringResource(R.string.section_credits)) {
                    if (enableGithubUpdater) {
                        SettingsActionRow(
                            icon = Icons.Rounded.SystemUpdate,
                            iconTint = secondaryColor,
                            title = stringResource(R.string.settings_check_updates),
                            subtitle = when {
                                isCheckingUpdates -> stringResource(R.string.settings_checking_github)
                                !updateStatusSubtitle.isNullOrBlank() -> updateStatusSubtitle
                                githubRepoConfigured -> stringResource(R.string.settings_search_github_releases)
                                else -> stringResource(R.string.settings_check_or_link_github)
                            },
                            onClick = onCheckUpdatesNow,
                            testTag = "settings_check_updates_row",
                            trailing = {
                                if (isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.Refresh,
                            iconTint = if (autoCheckUpdatesEnabled) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            title = stringResource(R.string.settings_auto_updates),
                            subtitle = if (githubRepoConfigured) {
                                stringResource(R.string.settings_daily_update_check)
                            } else {
                                stringResource(R.string.settings_optional_updates_link_repo)
                            },
                            checked = autoCheckUpdatesEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !githubRepoConfigured) {
                                    onConfigureGithubRepo()
                                }
                                onToggleAutoCheckUpdates(enabled)
                            },
                            testTag = "settings_auto_updates_switch"
                        )
                        SettingsDivider()
                    }
                    SettingsActionRow(
                        icon = Icons.Rounded.Info,
                        iconTint = primaryColor,
                        title = stringResource(R.string.settings_about),
                        subtitle = stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME),
                        onClick = onOpenAboutAndLegal,
                        testTag = "settings_about_legal_row"
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsQuickAccess(
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    dynamicArtworkColors: Boolean,
    onToggleDynamicArtworkColors: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    isSleepTimerActive: Boolean,
    primaryColor: Color,
    secondaryColor: Color
) {
    SettingsSectionCard(title = stringResource(R.string.action_settings_shortcuts)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.action_theme), style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppThemeMode.entries.forEach { mode ->
                    val selected = themeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectThemeMode(mode) },
                        label = {
                            Text(
                                text = stringResource(mode.labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = when (mode) {
                                    AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                    AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_theme_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }
        SettingsDivider()
        SettingsToggleRow(
            icon = Icons.Rounded.Palette,
            iconTint = if (dynamicArtworkColors) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
            title = stringResource(R.string.settings_dynamic_artwork),
            subtitle = stringResource(R.string.settings_dynamic_artwork_desc),
            checked = dynamicArtworkColors,
            onCheckedChange = onToggleDynamicArtworkColors,
            testTag = "settings_dynamic_colors_switch"
        )
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Rounded.Equalizer,
            iconTint = primaryColor,
            title = stringResource(R.string.settings_equalizer),
            subtitle = stringResource(R.string.settings_eq_dsp_desc),
            onClick = onOpenEqualizer,
            testTag = "settings_quick_equalizer_row"
        )
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Rounded.Bedtime,
            iconTint = secondaryColor,
            title = stringResource(R.string.label_sleep_timer),
            subtitle = if (isSleepTimerActive) {
                stringResource(R.string.settings_sleep_timer_active)
            } else {
                stringResource(R.string.settings_sleep_timer_configure)
            },
            onClick = onOpenSleepTimer,
            testTag = "settings_quick_sleep_timer_row"
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                softWrap = true
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = true
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                softWrap = true
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = true
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun DesignPresetPreviewCard(
    preset: UiDesignPreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatches = remember(preset) { ThemePalette.designPresetPreviewColors(preset) }
    val accent = swatches.getOrElse(0) { MaterialTheme.colorScheme.primary }
    val secondary = swatches.getOrElse(1) { MaterialTheme.colorScheme.secondary }
    val bgColor = swatches.getOrElse(2) { Color(0xFF121212) }
    val surfaceColor = swatches.getOrElse(3) { Color(0xFF1E1E1E) }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("design_preset_card_${preset.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Miniature player preview representing each preset's layout & palette
            val previewModifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (preset == UiDesignPreset.LIQUID_GLASS) {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF6B3F9E),
                                    Color(0xFF2B2447),
                                    Color(0xFF181E30)
                                )
                            )
                        )
                    } else {
                        Modifier.background(bgColor)
                    }
                )
                .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))

            Box(modifier = previewModifier) {
                when (preset) {
                    UiDesignPreset.DAVOO_ORIGINAL -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        Brush.linearGradient(listOf(accent.copy(alpha = 0.85f), secondary.copy(alpha = 0.7f)))
                                    )
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.9f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.2f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.55f)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(accent)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 16.dp, height = 14.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(accent)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(surfaceColor)
                            )
                        }
                    }

                    UiDesignPreset.STREAM_GREEN -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        Brush.linearGradient(listOf(accent, Color(0xFF0E6B32)))
                                    )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.6f)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(surfaceColor)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth(0.45f)
                                        .height(2.dp)
                                        .background(accent)
                                )
                            }
                        }
                    }

                    UiDesignPreset.LIQUID_GLASS -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(listOf(accent.copy(alpha = 0.85f), secondary.copy(alpha = 0.85f)))
                                    )
                                    .border(0.75.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.48f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.92f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(Color.White.copy(alpha = 0.9f))
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 6.dp, height = 8.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.7f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 8.dp, height = 10.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 6.dp, height = 8.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.7f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .border(0.6.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(100.dp))
                            )
                        }
                    }

                    UiDesignPreset.DARK_TUBE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        Brush.linearGradient(listOf(accent, Color(0xFF5A0012)))
                                    )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(Color.White.copy(alpha = 0.16f))
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(Color.White.copy(alpha = 0.22f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.45f)
                                        .height(3.dp)
                                        .background(accent)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(surfaceColor)
                            )
                        }
                    }
                }

                if (isSelected) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.design_preset_active_badge),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = stringResource(R.string.design_preset_active_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(preset.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(preset.descriptionRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Palette swatch dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
                    )
                }
            }
        }
    }
}

