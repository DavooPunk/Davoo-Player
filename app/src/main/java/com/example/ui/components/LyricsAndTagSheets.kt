package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.HumanLyricsTranslationLinks
import com.example.ai.LyricsDisplayMode
import com.example.ai.LyricsTranslationLanguage
import com.example.ai.LyricsTranslationUiState
import com.example.ai.TranslationEngine
import com.example.data.repository.AudioTagParsers
import com.example.data.repository.LrcLibLyricsFetcher
import com.example.data.repository.OnlineLyricsCandidate
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.DeezerTagSuggestion
import com.example.model.FolderGroup
import com.example.model.LyricLine
import com.example.model.LyricWordToken
import com.example.model.LyricsData
import com.example.model.SdCardFolder
import com.example.playback.PlaybackPositionState
import com.example.ui.theme.ArtworkColorExtractor
import com.example.ui.theme.ArtworkDynamicColors
import com.example.ui.theme.ThemePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

@Immutable
data class LyricsAdaptivePalette(
    val accentColor: Color,
    val sheetBaseBg: Color,
    val sheetTopGlow: Color,
    val sheetBottomBg: Color,
    val panelSurfaceBg: Color,
    val menuSurfaceBg: Color,
    val resultCardBg: Color,
    val primaryFg: Color,
    val secondaryFg: Color,
    val brightAccentText: Color,
    val onAccentContent: Color
)

@Composable
fun rememberLyricsAdaptivePalette(
    track: AudioTrack,
    dynamicArtworkColorsEnabled: Boolean,
    dynamicAccentColor: Color? = null
): LyricsAdaptivePalette {
    val context = LocalContext.current
    val isLossless = track.format == AudioFormat.FLAC || track.format == AudioFormat.WAV
    val baseAccent = if (isLossless) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    var extractedDynamicColors by remember(track.id) { mutableStateOf<ArtworkDynamicColors?>(null) }
    LaunchedEffect(track.id, track.albumArtUri, dynamicArtworkColorsEnabled, baseAccent) {
        extractedDynamicColors = if (dynamicArtworkColorsEnabled) {
            ArtworkColorExtractor.extractDynamicColors(
                context = context,
                audioUri = track.contentUri,
                albumArtUri = track.albumArtUri,
                fallbackColor = dynamicAccentColor ?: baseAccent
            )
        } else {
            null
        }
    }

    val resolvedDynamicAccent = extractedDynamicColors?.accentColor ?: dynamicAccentColor ?: baseAccent
    val accentColor by animateColorAsState(
        targetValue = if (dynamicArtworkColorsEnabled) resolvedDynamicAccent else baseAccent,
        animationSpec = tween(durationMillis = 550),
        label = "lyrics_accent_color"
    )

    val dynamicBackdropBase = extractedDynamicColors?.backdropBaseColor
        ?: lerp(Color(0xFF0C0E13), accentColor, 0.22f)
    val sheetBaseBg = if (dynamicArtworkColorsEnabled) {
        dynamicBackdropBase
    } else {
        MaterialTheme.colorScheme.background
    }
    val sheetTopGlow = if (dynamicArtworkColorsEnabled) {
        lerp(dynamicBackdropBase, accentColor, 0.24f)
    } else {
        lerp(MaterialTheme.colorScheme.background, accentColor, 0.14f)
    }
    val sheetBottomBg = if (dynamicArtworkColorsEnabled) {
        lerp(Color(0xFF080A0F), dynamicBackdropBase, 0.55f)
    } else {
        MaterialTheme.colorScheme.background
    }
    val panelSurfaceBg = if (dynamicArtworkColorsEnabled) {
        lerp(dynamicBackdropBase, Color(0xFF1A1F2B), 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val menuSurfaceBg = if (dynamicArtworkColorsEnabled) {
        lerp(dynamicBackdropBase, Color(0xFF1D2330), 0.50f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val resultCardBg = if (dynamicArtworkColorsEnabled) {
        lerp(dynamicBackdropBase, Color(0xFF121620), 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val primaryFg = if (dynamicArtworkColorsEnabled) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val secondaryFg = if (dynamicArtworkColorsEnabled) {
        Color.White.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val brightAccentText = if (dynamicArtworkColorsEnabled) {
        lerp(accentColor, Color.White, 0.28f)
    } else {
        ThemePalette.ensureMinimumContrast(accentColor, sheetBaseBg, minRatio = 3.5f)
    }
    val onAccentContent = ThemePalette.bestContrastingTextColor(accentColor)

    return LyricsAdaptivePalette(
        accentColor = accentColor,
        sheetBaseBg = sheetBaseBg,
        sheetTopGlow = sheetTopGlow,
        sheetBottomBg = sheetBottomBg,
        panelSurfaceBg = panelSurfaceBg,
        menuSurfaceBg = menuSurfaceBg,
        resultCardBg = resultCardBg,
        primaryFg = primaryFg,
        secondaryFg = secondaryFg,
        brightAccentText = brightAccentText,
        onAccentContent = onAccentContent
    )
}

@Composable
fun LyricsBottomSheet(
    track: AudioTrack,
    lyrics: LyricsData?,
    isLoading: Boolean,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onPickLrcFile: () -> Unit,
    onDismiss: () -> Unit,
    onClearSavedLyrics: (() -> Unit)? = null,
    onSearchOnlineLyrics: (suspend (customQuery: String?) -> Result<List<OnlineLyricsCandidate>>)? = null,
    onSaveOnlineLyrics: (suspend (OnlineLyricsCandidate) -> Unit)? = null,
    onOpenLyricsify: ((query: String) -> Unit)? = null,
    translationState: LyricsTranslationUiState = LyricsTranslationUiState.Idle,
    selectedEngine: TranslationEngine = TranslationEngine.DEEPL,
    onSelectEngine: ((TranslationEngine) -> Unit)? = null,
    onTranslateLyrics: ((LyricsData, LyricsTranslationLanguage, TranslationEngine) -> Unit)? = null,
    onSaveManualTranslation: ((LyricsData, String, LyricsTranslationLanguage) -> Unit)? = null,
    onClearSavedTranslation: (() -> Unit)? = null,
    onOpenHumanTranslationSite: ((url: String, siteName: String) -> Unit)? = null,
    durationMs: Long = track.durationMs,
    isPlaying: Boolean = false,
    onTogglePlayPause: (() -> Unit)? = null,
    dynamicArtworkColorsEnabled: Boolean = true,
    dynamicAccentColor: Color? = null,
    onAdjustOffset: ((deltaMs: Long) -> Unit)? = null,
    onResetOffset: (() -> Unit)? = null,
    onExportSaveLrc: ((includeTranslation: Boolean) -> Unit)? = null,
    onExportShareLrc: ((includeTranslation: Boolean) -> Unit)? = null,
    livePositionFlow: StateFlow<PlaybackPositionState>? = null,
    onShareSnippet: ((includeTranslation: Boolean) -> Unit)? = null,
    hasDeepSeekApiKey: Boolean = true,
    onOpenTranslatorSettings: (() -> Unit)? = null,
    openTranslateMenuOnStart: Boolean = false,
    onLoadRawLyrics: (suspend () -> String)? = null,
    onSaveEditedLyrics: (suspend (String) -> Unit)? = null,
    onForceReloadLyrics: (suspend () -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    val palette = rememberLyricsAdaptivePalette(
        track = track,
        dynamicArtworkColorsEnabled = dynamicArtworkColorsEnabled,
        dynamicAccentColor = dynamicAccentColor
    )

    var displayMode by remember(track.id) { mutableStateOf(LyricsDisplayMode.BILINGUAL) }
    val hasLoadedLyrics = !isLoading && lyrics != null && lyrics.lines.isNotEmpty()
    val hasNativeBilingual = lyrics?.hasEmbeddedTranslation == true
    val activeTranslationSuccess = (translationState as? LyricsTranslationUiState.Success)
        ?.takeIf { it.trackId == track.id && it.translatedLyrics.lines.size == lyrics?.lines?.size }
    val hasAnyTranslation = hasNativeBilingual || activeTranslationSuccess != null

    val backdropColors = remember(palette.sheetTopGlow, palette.sheetBaseBg, palette.sheetBottomBg) {
        listOf(palette.sheetTopGlow, palette.sheetBaseBg, palette.sheetBottomBg)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val gradient = Brush.verticalGradient(colors = backdropColors)
                onDrawBehind { drawRect(gradient) }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("lyrics_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clean Spotify-style full-screen header: collapse arrow on left, centered bold marquee title + artist
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("lyrics_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Cerrar letras",
                        tint = palette.primaryFg,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryFg,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 1500,
                            velocity = 30.dp
                        )
                    )
                    Text(
                        text = if (hasLoadedLyrics) {
                            track.artist.ifBlank { lyrics?.sourceLabel.orEmpty() }
                        } else {
                            track.artist.ifBlank { lyrics?.sourceLabel ?: "Letras y sincronización (.lrc)" }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryFg,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onShareSnippet != null) {
                    IconButton(
                        onClick = {
                            val includeTrans = hasAnyTranslation && displayMode != LyricsDisplayMode.ORIGINAL
                            onShareSnippet(includeTrans)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lyrics_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Compartir letra o clip",
                            tint = palette.primaryFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            LyricsContentPanel(
                track = track,
                lyrics = lyrics,
                isLoading = isLoading,
                positionMs = positionMs,
                onSeekTo = onSeekTo,
                onPickLrcFile = onPickLrcFile,
                palette = palette,
                displayMode = displayMode,
                onDisplayModeChange = { displayMode = it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                onClearSavedLyrics = onClearSavedLyrics,
                onSearchOnlineLyrics = onSearchOnlineLyrics,
                onSaveOnlineLyrics = onSaveOnlineLyrics,
                onOpenLyricsify = onOpenLyricsify,
                translationState = translationState,
                selectedEngine = selectedEngine,
                onSelectEngine = onSelectEngine,
                onTranslateLyrics = onTranslateLyrics,
                onSaveManualTranslation = onSaveManualTranslation,
                onClearSavedTranslation = onClearSavedTranslation,
                onOpenHumanTranslationSite = onOpenHumanTranslationSite,
                isPlaying = isPlaying,
                onAdjustOffset = onAdjustOffset,
                onResetOffset = onResetOffset,
                onExportSaveLrc = onExportSaveLrc,
                onExportShareLrc = onExportShareLrc,
                livePositionFlow = livePositionFlow,
                onShareSnippet = onShareSnippet,
                showShareButtonInBottomBar = false,
                hasDeepSeekApiKey = hasDeepSeekApiKey,
                onOpenTranslatorSettings = onOpenTranslatorSettings,
                openTranslateMenuOnStart = openTranslateMenuOnStart,
                playbackDurationMs = durationMs.coerceAtLeast(track.durationMs),
                onTogglePlayPause = onTogglePlayPause,
                onLoadRawLyrics = onLoadRawLyrics,
                onSaveEditedLyrics = onSaveEditedLyrics,
                onForceReloadLyrics = onForceReloadLyrics
            )

            // Spotify-style Playback Progress Bar right below the two corner icons (isolated recomposition scope)
            LyricsScrubberSection(
                trackId = track.id,
                fallbackPositionMs = positionMs,
                fallbackDurationMs = durationMs.coerceAtLeast(track.durationMs),
                livePositionFlow = livePositionFlow,
                isPlaying = isPlaying,
                accentColor = palette.accentColor,
                onAccentContent = palette.onAccentContent,
                secondaryFg = palette.secondaryFg,
                onSeekTo = onSeekTo,
                onTogglePlayPause = onTogglePlayPause
            )
        }
    }
}

@Composable
fun LyricsContentPanel(
    track: AudioTrack,
    lyrics: LyricsData?,
    isLoading: Boolean,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onPickLrcFile: () -> Unit,
    palette: LyricsAdaptivePalette,
    displayMode: LyricsDisplayMode,
    onDisplayModeChange: (LyricsDisplayMode) -> Unit,
    modifier: Modifier = Modifier,
    onClearSavedLyrics: (() -> Unit)? = null,
    onSearchOnlineLyrics: (suspend (customQuery: String?) -> Result<List<OnlineLyricsCandidate>>)? = null,
    onSaveOnlineLyrics: (suspend (OnlineLyricsCandidate) -> Unit)? = null,
    onOpenLyricsify: ((query: String) -> Unit)? = null,
    translationState: LyricsTranslationUiState = LyricsTranslationUiState.Idle,
    selectedEngine: TranslationEngine = TranslationEngine.DEEPL,
    onSelectEngine: ((TranslationEngine) -> Unit)? = null,
    onTranslateLyrics: ((LyricsData, LyricsTranslationLanguage, TranslationEngine) -> Unit)? = null,
    onSaveManualTranslation: ((LyricsData, String, LyricsTranslationLanguage) -> Unit)? = null,
    onClearSavedTranslation: (() -> Unit)? = null,
    onOpenHumanTranslationSite: ((url: String, siteName: String) -> Unit)? = null,
    isPlaying: Boolean = false,
    onAdjustOffset: ((deltaMs: Long) -> Unit)? = null,
    onResetOffset: (() -> Unit)? = null,
    onExportSaveLrc: ((includeTranslation: Boolean) -> Unit)? = null,
    onExportShareLrc: ((includeTranslation: Boolean) -> Unit)? = null,
    livePositionFlow: StateFlow<PlaybackPositionState>? = null,
    onShareSnippet: ((includeTranslation: Boolean) -> Unit)? = null,
    showShareButtonInBottomBar: Boolean = false,
    hasDeepSeekApiKey: Boolean = true,
    onOpenTranslatorSettings: (() -> Unit)? = null,
    openTranslateMenuOnStart: Boolean = false,
    playbackDurationMs: Long = track.durationMs,
    onTogglePlayPause: (() -> Unit)? = null,
    onLoadRawLyrics: (suspend () -> String)? = null,
    onSaveEditedLyrics: (suspend (String) -> Unit)? = null,
    onForceReloadLyrics: (suspend () -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val accentColor = palette.accentColor
    val panelSurfaceBg = palette.panelSurfaceBg
    val menuSurfaceBg = palette.menuSurfaceBg
    val resultCardBg = palette.resultCardBg
    val primaryFg = palette.primaryFg
    val secondaryFg = palette.secondaryFg
    val brightAccentText = palette.brightAccentText
    val onAccentContent = palette.onAccentContent

    var showOnlineSearch by remember(track.id) { mutableStateOf(false) }
    var onlineQuery by remember(track.id) {
        mutableStateOf(LrcLibLyricsFetcher.buildDefaultSearchQuery(track.title, track.artist))
    }
    var isSearchingOnline by remember(track.id) { mutableStateOf(false) }
    var onlineResults by remember(track.id) { mutableStateOf<List<OnlineLyricsCandidate>>(emptyList()) }
    var onlineSearchError by remember(track.id) { mutableStateOf<String?>(null) }
    var hasSearchedOnce by remember(track.id) { mutableStateOf(false) }

    var selectedTargetLanguage by remember(track.id) { mutableStateOf(LyricsTranslationLanguage.SPANISH) }
    var showTranslateMenu by remember(track.id, openTranslateMenuOnStart) { mutableStateOf(openTranslateMenuOnStart) }
    var showManageMenu by remember(track.id) { mutableStateOf(false) }
    var showManualTranslationEditor by remember(track.id) { mutableStateOf(false) }
    var manualTranslationDraft by remember(track.id) { mutableStateOf("") }
    var showExportDialog by remember(track.id) { mutableStateOf(false) }
    var exportIncludeTranslation by remember(track.id) { mutableStateOf(false) }
    var showLyricsEditor by remember(track.id) { mutableStateOf(false) }

    val isAutoScrollPausedState = remember(track.id) { mutableStateOf(false) }
    var isDraggingLyrics by remember(track.id) { mutableStateOf(false) }
    var isProgrammaticScrolling by remember(track.id) { mutableStateOf(false) }
    var manualInteractionNonce by remember(track.id) { mutableIntStateOf(0) }
    val resumeScrollNonce = remember(track.id) { mutableIntStateOf(0) }

    val hasLoadedLyrics = !isLoading && lyrics != null && lyrics.lines.isNotEmpty()
    val hasNativeBilingual = lyrics?.hasEmbeddedTranslation == true
    val activeTranslationSuccess = (translationState as? LyricsTranslationUiState.Success)
        ?.takeIf { it.trackId == track.id && it.translatedLyrics.lines.size == lyrics?.lines?.size }
    val hasAnyTranslation = hasNativeBilingual || activeTranslationSuccess != null
    val isTranslating = translationState is LyricsTranslationUiState.Loading
    val translationError = translationState as? LyricsTranslationUiState.Error
    val isPersistedLyrics = lyrics?.sourceLabel == AudioTagParsers.SAVED_LRC_SOURCE_LABEL ||
        AudioTagParsers.isOnlineSourceLabel(lyrics?.sourceLabel)

    LaunchedEffect(activeTranslationSuccess?.language) {
        if (activeTranslationSuccess != null) {
            selectedTargetLanguage = activeTranslationSuccess.language
            if (displayMode == LyricsDisplayMode.ORIGINAL) {
                onDisplayModeChange(LyricsDisplayMode.BILINGUAL)
            }
        }
    }

    val triggerOnlineSearch: (String?) -> Unit = { overrideQuery ->
        val searcher = onSearchOnlineLyrics
        if (searcher != null) {
            showOnlineSearch = true
            isSearchingOnline = true
            onlineSearchError = null
            coroutineScope.launch {
                val res = searcher(overrideQuery)
                isSearchingOnline = false
                hasSearchedOnce = true
                res.onSuccess { list ->
                    onlineResults = list
                    if (list.isEmpty()) {
                        onlineSearchError = "No se encontraron coincidencias en NetEase, QQ Music ni LRCLIB. Prueba editar el texto o buscar en Lyricsify."
                    }
                }.onFailure {
                    onlineResults = emptyList()
                    onlineSearchError = "No se pudo conectar con los proveedores de letras. Revisa tu conexión o busca en Lyricsify."
                }
            }
        }
    }

    val staticPositionMs = if (livePositionFlow == null) positionMs else 0L
    val activeLineIndexState = remember(track.id) { mutableIntStateOf(-1) }
    remember(track.id, lyrics, staticPositionMs) {
        val initPos = if (livePositionFlow == null) positionMs else livePositionFlow.value.positionMs
        val initEffective = (initPos + (lyrics?.offsetMs ?: 0L)).coerceAtLeast(0L)
        activeLineIndexState.intValue = computeActiveLyricLineIndex(lyrics, initEffective)
        Unit
    }
    LaunchedEffect(track.id, livePositionFlow, lyrics) {
        if (livePositionFlow == null) return@LaunchedEffect
        val offset = lyrics?.offsetMs ?: 0L
        livePositionFlow.collect { pos ->
            val nextIdx = computeActiveLyricLineIndex(
                lyrics = lyrics,
                effectivePositionMs = (pos.positionMs + offset).coerceAtLeast(0L)
            )
            if (nextIdx != activeLineIndexState.intValue) {
                activeLineIndexState.intValue = nextIdx
            }
        }
    }

    LaunchedEffect(track.id, listState.interactionSource) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isProgrammaticScrolling = false
                    isDraggingLyrics = true
                    isAutoScrollPausedState.value = true
                    manualInteractionNonce++
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    isDraggingLyrics = false
                    manualInteractionNonce++
                }
            }
        }
    }

    LaunchedEffect(track.id, listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { inProgress ->
                if (!inProgress) {
                    isProgrammaticScrolling = false
                } else if (!isProgrammaticScrolling) {
                    isAutoScrollPausedState.value = true
                    manualInteractionNonce++
                }
            }
    }

    LaunchedEffect(track.id, listState) {
        snapshotFlow {
            if (isAutoScrollPausedState.value && !listState.isScrollInProgress && !isDraggingLyrics) {
                manualInteractionNonce
            } else {
                -1
            }
        }
            .distinctUntilChanged()
            .collectLatest { nonce ->
                if (nonce >= 0) {
                    delay(4_500L)
                    if (!listState.isScrollInProgress && !isDraggingLyrics) {
                        isAutoScrollPausedState.value = false
                    }
                }
            }
    }

    LaunchedEffect(track.id, listState, activeLineIndexState, isAutoScrollPausedState, resumeScrollNonce) {
        snapshotFlow {
            val idx = activeLineIndexState.intValue
            val paused = isAutoScrollPausedState.value
            val resumeTick = resumeScrollNonce.intValue
            val hasItems = listState.layoutInfo.totalItemsCount > 0
            if (!paused && hasItems && (idx >= 0 || resumeTick > 0)) {
                (idx - 1).coerceAtLeast(0) to resumeTick
            } else {
                null
            }
        }
            .distinctUntilChanged()
            .collectLatest { target ->
                if (target != null) {
                    isProgrammaticScrolling = true
                    try {
                        runCatching {
                            listState.animateScrollToItem(target.first)
                        }
                    } finally {
                        if (!listState.isScrollInProgress) {
                            isProgrammaticScrolling = false
                        }
                    }
                }
            }
    }

    Column(
        modifier = modifier.clipToBounds(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

            // Show top action buttons ONLY when no lyrics are loaded yet (clean view once lyrics load)
            if (!hasLoadedLyrics && !isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lyrics_empty_top_actions"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onSearchOnlineLyrics != null) {
                            FilledTonalButton(
                                onClick = {
                                    if (showOnlineSearch && hasSearchedOnce) {
                                        showOnlineSearch = false
                                    } else {
                                        triggerOnlineSearch(null)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = accentColor.copy(alpha = 0.24f),
                                    contentColor = primaryFg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_online_lyrics_button")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = brightAccentText, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (showOnlineSearch) "Ocultar búsqueda" else "Descargar letra",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onPickLrcFile,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryFg),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("load_lrc_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = brightAccentText, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Archivo .lrc",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (onSaveEditedLyrics != null || onForceReloadLyrics != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onSaveEditedLyrics != null) {
                                OutlinedButton(
                                    onClick = { showLyricsEditor = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryFg),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("empty_edit_sync_lyrics_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = brightAccentText, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Editar / Sincronizar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (onForceReloadLyrics != null) {
                                OutlinedButton(
                                    onClick = {
                                        showOnlineSearch = false
                                        coroutineScope.launch { onForceReloadLyrics() }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryFg),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("empty_force_reload_lyrics_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = brightAccentText, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Forzar recarga", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            if (isTranslating) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lyrics_translation_loading"),
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.22f)
                )
            }

            if (translationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lyrics_translation_error")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = translationError.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (translationError.engine == TranslationEngine.DEEPSEEK && onOpenTranslatorSettings != null) {
                                    TextButton(
                                        onClick = onOpenTranslatorSettings,
                                        modifier = Modifier.testTag("error_open_deepseek_settings_button")
                                    ) {
                                        Text("Ir a Opciones")
                                    }
                                }
                                if (lyrics != null && onTranslateLyrics != null &&
                                    (translationError.engine == TranslationEngine.DEEPL ||
                                        translationError.engine == TranslationEngine.DEEPSEEK)
                                ) {
                                    TextButton(
                                        onClick = {
                                            onSelectEngine?.invoke(TranslationEngine.GOOGLE)
                                            onTranslateLyrics(lyrics, translationError.language, TranslationEngine.GOOGLE)
                                        },
                                        modifier = Modifier.testTag("error_switch_to_google_button")
                                    ) {
                                        Text("Usar Google")
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (onSaveManualTranslation != null) {
                                    TextButton(
                                        onClick = { showManualTranslationEditor = true },
                                        modifier = Modifier.testTag("error_paste_translation_button")
                                    ) {
                                        Text("Pegar traducción")
                                    }
                                }
                                if (lyrics != null && onTranslateLyrics != null) {
                                    TextButton(
                                        onClick = {
                                            onTranslateLyrics(lyrics, translationError.language, translationError.engine)
                                        },
                                        modifier = Modifier.testTag("retry_translation_button")
                                    ) {
                                        Text("Reintentar")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showManualTranslationEditor && onSaveManualTranslation != null && lyrics != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = panelSurfaceBg,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_translation_editor_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Traducción humana / edición offline",
                                style = MaterialTheme.typography.titleSmall,
                                color = brightAccentText
                            )
                            IconButton(
                                onClick = { showManualTranslationEditor = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar editor", tint = primaryFg.copy(alpha = 0.8f))
                            }
                        }
                        Text(
                            text = "Pega una traducción línea por línea (o archivo .lrc) y se sincronizará y guardará en tu dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryFg
                        )

                        if (onOpenHumanTranslationSite != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onOpenHumanTranslationSite(
                                            HumanLyricsTranslationLinks.buildLetrasSearchUrl(track.title, track.artist),
                                            "Letras.com"
                                        )
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryFg),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_letras_com_button")
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = brightAccentText, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Letras.com", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onOpenHumanTranslationSite(
                                            HumanLyricsTranslationLinks.buildLyricsTranslateSearchUrl(track.title, track.artist),
                                            "LyricsTranslate"
                                        )
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryFg),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_lyricstranslate_button")
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = brightAccentText, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("LyricsTranslate", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = manualTranslationDraft,
                            onValueChange = { manualTranslationDraft = it },
                            label = { Text("Traducción (${selectedTargetLanguage.displayName})") },
                            placeholder = { Text("Pega aquí la letra traducida, una línea por verso…") },
                            minLines = 2,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = primaryFg,
                                unfocusedTextColor = primaryFg,
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = accentColor.copy(alpha = 0.35f),
                                focusedLabelColor = brightAccentText,
                                unfocusedLabelColor = secondaryFg,
                                cursorColor = accentColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_translation_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onClearSavedTranslation != null && activeTranslationSuccess != null) {
                                TextButton(
                                    onClick = {
                                        onClearSavedTranslation()
                                        manualTranslationDraft = ""
                                        showManualTranslationEditor = false
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = brightAccentText),
                                    modifier = Modifier.testTag("clear_saved_translation_button")
                                ) {
                                    Text("Eliminar")
                                }
                            }
                            Button(
                                onClick = {
                                    lyrics?.let { currentLyrics ->
                                        onSaveManualTranslation?.invoke(
                                            currentLyrics,
                                            manualTranslationDraft,
                                            selectedTargetLanguage
                                        )
                                    }
                                    showManualTranslationEditor = false
                                },
                                enabled = manualTranslationDraft.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = onAccentContent
                                ),
                                modifier = Modifier.testTag("save_manual_translation_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Guardar offline")
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showOnlineSearch) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = panelSurfaceBg,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_lyrics_search_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = onlineQuery,
                                onValueChange = { onlineQuery = it },
                                label = { Text("Artista y canción") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = primaryFg,
                                    unfocusedTextColor = primaryFg,
                                    focusedBorderColor = accentColor,
                                    unfocusedBorderColor = accentColor.copy(alpha = 0.35f),
                                    focusedLabelColor = brightAccentText,
                                    unfocusedLabelColor = secondaryFg,
                                    cursorColor = accentColor
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("online_lyrics_search_input")
                            )
                            IconButton(
                                onClick = { triggerOnlineSearch(onlineQuery) },
                                enabled = onlineQuery.isNotBlank() && !isSearchingOnline,
                                modifier = Modifier.testTag("online_lyrics_search_submit")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Buscar letra en línea",
                                    tint = brightAccentText
                                )
                            }
                            IconButton(
                                onClick = { showOnlineSearch = false },
                                modifier = Modifier.testTag("close_online_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Ocultar búsqueda",
                                    tint = primaryFg.copy(alpha = 0.8f)
                                )
                            }
                        }

                        if (isSearchingOnline) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = accentColor,
                                trackColor = accentColor.copy(alpha = 0.22f)
                            )
                        }

                        onlineSearchError?.let { errorMsg ->
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryFg
                            )
                        }

                        if (onlineResults.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .heightIn(max = 136.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(
                                    items = onlineResults.take(10),
                                    key = { _, item -> item.id },
                                    contentType = { _, _ -> "online_lyrics_candidate" }
                                ) { _, candidate ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = resultCardBg,
                                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.16f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                val saver = onSaveOnlineLyrics ?: return@clickable
                                                coroutineScope.launch {
                                                    saver(candidate)
                                                    showOnlineSearch = false
                                                }
                                            }
                                            .testTag("online_lyrics_result_${candidate.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = candidate.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = primaryFg,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.basicMarquee(
                                                        iterations = Int.MAX_VALUE,
                                                        repeatDelayMillis = 1500,
                                                        velocity = 30.dp
                                                    )
                                                )
                                                val metaLine = buildList {
                                                    add(candidate.artist)
                                                    if (candidate.album.isNotBlank()) add(candidate.album)
                                                    candidate.durationSec?.let { add(formatDuration(it * 1000L)) }
                                                }.joinToString(" · ")
                                                Text(
                                                    text = metaLine,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = secondaryFg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val syncLabel = when {
                                                    candidate.isWordSynced -> "${candidate.sourceProvider} · Karaoke palabra por palabra (ELRC)"
                                                    candidate.isSynced -> "${candidate.sourceProvider} · Sincronizada (.lrc)"
                                                    else -> "${candidate.sourceProvider} · Solo texto"
                                                }
                                                Text(
                                                    text = syncLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (candidate.isSynced) brightAccentText else secondaryFg,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = "Guardar letra",
                                                tint = brightAccentText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (onOpenLyricsify != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "¿Prefieres Lyricsify?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = secondaryFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                TextButton(
                                    onClick = { onOpenLyricsify(onlineQuery.ifBlank { track.title }) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.textButtonColors(contentColor = brightAccentText),
                                    modifier = Modifier.testTag("open_lyricsify_browser_button")
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Buscar en Lyricsify", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Main Lyrics Display Area (fills nearly the entire view cleanly with high contrast)
            if (hasLoadedLyrics || isLoading || !showOnlineSearch) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = brightAccentText)
                            }
                        }

                        lyrics == null || lyrics.lines.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "No se encontró letra para esta canción",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = primaryFg,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Davoo Player busca letras Karaoke palabra por palabra (ELRC) en NetEase y QQ Music, con respaldo en LRCLIB, Lyricsify o archivo .lrc local.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryFg,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                    else -> {
                        val translatedLines = activeTranslationSuccess?.translatedLyrics?.lines
                        SyncedLyricsList(
                            listState = listState,
                            lyrics = lyrics,
                            translatedLines = translatedLines,
                            displayMode = displayMode,
                            activeLineIndexState = activeLineIndexState,
                            positionMs = positionMs,
                            livePositionFlow = livePositionFlow,
                            isPlaying = isPlaying,
                            primaryFg = primaryFg,
                            brightAccentText = brightAccentText,
                            onSeekLine = { lineTs ->
                                isAutoScrollPausedState.value = false
                                onSeekTo((lineTs - lyrics.offsetMs).coerceAtLeast(0L))
                            }
                        )
                    }
                }

                // Floating "Sincronizar" pill while user is manually browsing lyrics
                LyricsSyncResumeOverlay(
                    enabled = hasLoadedLyrics && lyrics?.isSynced == true,
                    isPausedState = isAutoScrollPausedState,
                    accentColor = accentColor,
                    onAccentContent = onAccentContent,
                    onResumeClick = {
                        isAutoScrollPausedState.value = false
                        resumeScrollNonce.intValue++
                    }
                )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            // Minimalist Spotify-style Bottom Corner Bar: ONLY 2 discrete corner icons directly below lyrics
            if (hasLoadedLyrics) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spotify_lyrics_bottom_bar"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Bottom-Left: Compact Translate Menu Icon (文A)
                    Box {
                        val isTranslationShown = hasAnyTranslation && displayMode != LyricsDisplayMode.ORIGINAL
                        Surface(
                            onClick = {
                                val canTranslateOrToggle = onTranslateLyrics != null ||
                                    onSaveManualTranslation != null ||
                                    hasAnyTranslation
                                if (canTranslateOrToggle) {
                                    showTranslateMenu = true
                                }
                            },
                            shape = CircleShape,
                            color = if (isTranslationShown) {
                                accentColor.copy(alpha = 0.24f)
                            } else {
                                accentColor.copy(alpha = 0.12f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isTranslationShown) accentColor.copy(alpha = 0.55f) else accentColor.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lyrics_translate_menu_button")
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = "Traducir o cambiar idioma de letra",
                                    tint = if (isTranslationShown) {
                                        brightAccentText
                                    } else {
                                        primaryFg.copy(alpha = 0.9f)
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showTranslateMenu,
                            onDismissRequest = { showTranslateMenu = false },
                            containerColor = menuSurfaceBg,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .widthIn(min = 250.dp, max = 310.dp)
                                .testTag("lyrics_translate_floating_menu")
                        ) {
                            if (onTranslateLyrics != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isTranslating) {
                                                "Traduciendo con ${selectedEngine.shortLabel}…"
                                            } else if (hasAnyTranslation) {
                                                "Volver a traducir (${selectedEngine.shortLabel} · ${selectedTargetLanguage.displayName})"
                                            } else {
                                                "Traducir letra (${selectedEngine.shortLabel} · ${selectedTargetLanguage.displayName})"
                                            },
                                            color = primaryFg,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = brightAccentText)
                                    },
                                    enabled = !isTranslating,
                                    onClick = {
                                        showTranslateMenu = false
                                        onTranslateLyrics(lyrics, selectedTargetLanguage, selectedEngine)
                                    },
                                    modifier = Modifier.testTag("translate_lyrics_button")
                                )
                            }

                            if (hasAnyTranslation) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Vista de letra",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = secondaryFg
                                        )
                                        if (hasNativeBilingual || activeTranslationSuccess?.isSavedOffline == true) {
                                            Icon(
                                                imageVector = Icons.Rounded.OfflinePin,
                                                contentDescription = "Disponible sin conexión",
                                                tint = brightAccentText,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .testTag("translation_offline_badge")
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .width(268.dp)
                                            .horizontalScroll(rememberScrollState())
                                            .testTag("lyrics_display_mode_row"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LyricsDisplayMode.entries.forEach { mode ->
                                            val isModeSelected = displayMode == mode
                                            FilterChip(
                                                selected = isModeSelected,
                                                onClick = { onDisplayModeChange(mode) },
                                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = primaryFg.copy(alpha = 0.06f),
                                                    labelColor = primaryFg.copy(alpha = 0.85f),
                                                    selectedContainerColor = accentColor.copy(alpha = 0.26f),
                                                    selectedLabelColor = brightAccentText
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isModeSelected,
                                                    borderColor = primaryFg.copy(alpha = 0.16f),
                                                    selectedBorderColor = accentColor.copy(alpha = 0.65f)
                                                ),
                                                modifier = Modifier.testTag("lyrics_mode_${mode.name}")
                                            )
                                        }
                                    }
                                }
                            }

                            if (onTranslateLyrics != null) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = accentColor.copy(alpha = 0.18f)
                                )
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Motor de traducción",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = secondaryFg
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("lyrics_engine_selector_row"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TranslationEngine.entries.forEach { engine ->
                                            val isSelected = selectedEngine == engine
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { onSelectEngine?.invoke(engine) },
                                                label = {
                                                    Text(
                                                        text = engine.shortLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = primaryFg.copy(alpha = 0.06f),
                                                    labelColor = primaryFg.copy(alpha = 0.85f),
                                                    selectedContainerColor = accentColor.copy(alpha = 0.26f),
                                                    selectedLabelColor = brightAccentText
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = primaryFg.copy(alpha = 0.16f),
                                                    selectedBorderColor = accentColor.copy(alpha = 0.65f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("lyrics_engine_${engine.name.lowercase()}")
                                            )
                                        }
                                    }
                                    if (selectedEngine == TranslationEngine.DEEPSEEK && !hasDeepSeekApiKey) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("lyrics_deepseek_missing_key_notice")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "Configura tu API Key de DeepSeek para usar este motor.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = primaryFg
                                                )
                                                if (onOpenTranslatorSettings != null) {
                                                    TextButton(
                                                        onClick = {
                                                            showTranslateMenu = false
                                                            onOpenTranslatorSettings()
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                                        modifier = Modifier.testTag("lyrics_deepseek_configure_button")
                                                    ) {
                                                        Text(
                                                            text = "Opciones > Traductor de letras",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = brightAccentText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Idioma destino",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = secondaryFg
                                    )
                                    Row(
                                        modifier = Modifier
                                            .width(268.dp)
                                            .horizontalScroll(rememberScrollState())
                                            .testTag("translation_language_list"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LyricsTranslationLanguage.entries.forEach { language ->
                                            val isSelected = language == selectedTargetLanguage
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedTargetLanguage = language
                                                    showTranslateMenu = false
                                                    onTranslateLyrics.invoke(lyrics, language, selectedEngine)
                                                },
                                                label = { Text(language.displayName, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = primaryFg.copy(alpha = 0.06f),
                                                    labelColor = primaryFg.copy(alpha = 0.85f),
                                                    selectedContainerColor = accentColor.copy(alpha = 0.26f),
                                                    selectedLabelColor = brightAccentText
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = primaryFg.copy(alpha = 0.16f),
                                                    selectedBorderColor = accentColor.copy(alpha = 0.65f)
                                                ),
                                                modifier = Modifier.testTag("translation_lang_${language.code}")
                                            )
                                        }
                                    }
                                }
                            }

                            if (onSaveManualTranslation != null) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = accentColor.copy(alpha = 0.18f)
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Editar / pegar traducción offline",
                                            color = primaryFg
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = brightAccentText)
                                    },
                                    onClick = {
                                        if (manualTranslationDraft.isBlank()) {
                                            manualTranslationDraft = activeTranslationSuccess?.translatedLyrics
                                                ?.let { AudioTagParsers.serializeTranslationLines(it) }
                                                ?: lyrics.lines.mapNotNull { it.secondaryText }
                                                    .takeIf { it.isNotEmpty() }
                                                    ?.joinToString("\n")
                                                ?: ""
                                        }
                                        showTranslateMenu = false
                                        showManualTranslationEditor = true
                                    },
                                    modifier = Modifier.testTag("edit_translation_button")
                                )
                            }
                        }
                    }

                    // Subtle centered translation status indicator only when translated
                    if (hasAnyTranslation && displayMode != LyricsDisplayMode.ORIGINAL) {
                        Text(
                            text = "${selectedTargetLanguage.code.uppercase()} · ${displayMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = brightAccentText
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    // Bottom-Right: Optional Share Clip Icon + Compact Download / File Management Icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showShareButtonInBottomBar && onShareSnippet != null) {
                            Surface(
                                onClick = {
                                    val includeTrans = hasAnyTranslation && displayMode != LyricsDisplayMode.ORIGINAL
                                    onShareSnippet(includeTrans)
                                },
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("lyrics_bottom_share_button")
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Compartir letra o clip",
                                        tint = primaryFg.copy(alpha = 0.9f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Box {
                        Surface(
                            onClick = { showManageMenu = true },
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lyrics_manage_menu_button")
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = "Opciones de descarga y archivo .lrc",
                                    tint = primaryFg.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showManageMenu,
                            onDismissRequest = { showManageMenu = false },
                            containerColor = menuSurfaceBg,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
                            modifier = Modifier.testTag("lyrics_manage_floating_menu")
                        ) {
                            if (onForceReloadLyrics != null) {
                                DropdownMenuItem(
                                    text = { Text("Forzar recarga de letra", color = primaryFg, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = brightAccentText)
                                    },
                                    onClick = {
                                        showManageMenu = false
                                        showOnlineSearch = false
                                        coroutineScope.launch { onForceReloadLyrics() }
                                    },
                                    modifier = Modifier.testTag("menu_force_reload_lyrics_button")
                                )
                            }
                            if (onSearchOnlineLyrics != null) {
                                DropdownMenuItem(
                                    text = { Text("Buscar nueva letra (ELRC / LRCLIB)", color = primaryFg) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = brightAccentText)
                                    },
                                    onClick = {
                                        showManageMenu = false
                                        triggerOnlineSearch(null)
                                    },
                                    modifier = Modifier.testTag("menu_download_online_lyrics_button")
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Seleccionar archivo .lrc local", color = primaryFg) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = brightAccentText)
                                },
                                onClick = {
                                    showManageMenu = false
                                    onPickLrcFile()
                                },
                                modifier = Modifier.testTag("menu_load_lrc_button")
                            )
                            if (onSaveEditedLyrics != null) {
                                DropdownMenuItem(
                                    text = { Text("Editar / Sincronizar letra", color = primaryFg) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = brightAccentText)
                                    },
                                    onClick = {
                                        showManageMenu = false
                                        showLyricsEditor = true
                                    },
                                    modifier = Modifier.testTag("menu_edit_sync_lyrics_button")
                                )
                            }
                            if (onOpenLyricsify != null) {
                                DropdownMenuItem(
                                    text = { Text("Buscar en Lyricsify", color = primaryFg) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = primaryFg.copy(alpha = 0.85f))
                                    },
                                    onClick = {
                                        showManageMenu = false
                                        onOpenLyricsify(onlineQuery.ifBlank { track.title })
                                    },
                                    modifier = Modifier.testTag("menu_open_lyricsify_button")
                                )
                            }
                            if (lyrics?.isSynced == true && onAdjustOffset != null) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = accentColor.copy(alpha = 0.18f)
                                )
                                Column(
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("lyrics_offset_controls"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = brightAccentText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Sincronización: ${formatLyricsOffsetLabel(lyrics.offsetMs)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = primaryFg,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { onAdjustOffset(-500L) },
                                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryFg),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("lyrics_offset_minus_button")
                                        ) {
                                            Text("-0.5s", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onResetOffset?.invoke() },
                                            enabled = lyrics.offsetMs != 0L,
                                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = brightAccentText),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("lyrics_offset_reset_button")
                                        ) {
                                            Text("0.0s", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onAdjustOffset(500L) },
                                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryFg),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("lyrics_offset_plus_button")
                                        ) {
                                            Text("+0.5s", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                            if (hasLoadedLyrics && (onExportSaveLrc != null || onExportShareLrc != null)) {
                                DropdownMenuItem(
                                    text = { Text("Exportar / Compartir .lrc", color = primaryFg) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Share, contentDescription = null, tint = brightAccentText)
                                    },
                                    onClick = {
                                        showManageMenu = false
                                        exportIncludeTranslation = hasAnyTranslation && displayMode != LyricsDisplayMode.ORIGINAL
                                        showExportDialog = true
                                    },
                                    modifier = Modifier.testTag("menu_export_lrc_button")
                                )
                            }
                            if (onClearSavedLyrics != null && isPersistedLyrics) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = accentColor.copy(alpha = 0.18f)
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Eliminar letra actual",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showManageMenu = false
                                        onClearSavedLyrics()
                                    },
                                    modifier = Modifier.testTag("clear_saved_lrc_button")
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

    if (showExportDialog && lyrics != null) {
        val suggestedName = remember(track.id) {
            AudioTagParsers.buildSafeLrcFileName(track.artist, track.title)
        }
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Exportar letra .lrc") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Archivo: $suggestedName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (lyrics.offsetMs != 0L) {
                        Text(
                            text = "Se incluirá el ajuste de sincronización (${formatLyricsOffsetLabel(lyrics.offsetMs)}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (hasAnyTranslation) {
                        Text(
                            text = "Contenido a exportar",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = !exportIncludeTranslation,
                                onClick = { exportIncludeTranslation = false },
                                label = { Text("Original") },
                                modifier = Modifier.testTag("export_mode_original")
                            )
                            FilterChip(
                                selected = exportIncludeTranslation,
                                onClick = { exportIncludeTranslation = true },
                                label = { Text("Bilingüe") },
                                modifier = Modifier.testTag("export_mode_bilingual")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onExportShareLrc != null) {
                        TextButton(
                            onClick = {
                                showExportDialog = false
                                onExportShareLrc(exportIncludeTranslation)
                            },
                            modifier = Modifier.testTag("export_share_lrc_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Compartir")
                        }
                    }
                    if (onExportSaveLrc != null) {
                        Button(
                            onClick = {
                                showExportDialog = false
                                onExportSaveLrc(exportIncludeTranslation)
                            },
                            modifier = Modifier.testTag("export_save_lrc_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar .lrc")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancelar")
                }
            },
            modifier = Modifier.testTag("lyrics_export_dialog")
        )
    }

    if (showLyricsEditor && onSaveEditedLyrics != null) {
        LyricsEditorAndSyncSheet(
            track = track,
            existingLyrics = lyrics,
            palette = palette,
            fallbackPositionMs = positionMs,
            durationMs = playbackDurationMs.coerceAtLeast(track.durationMs),
            isPlaying = isPlaying,
            livePositionFlow = livePositionFlow,
            onSeekTo = onSeekTo,
            onTogglePlayPause = onTogglePlayPause,
            onLoadRawLyrics = onLoadRawLyrics,
            onSaveEditedLyrics = onSaveEditedLyrics,
            onDismiss = { showLyricsEditor = false }
        )
    }
}

private enum class LyricsEditorTab(val label: String, val tag: String) {
    TEXT("Modo Texto", "lyrics_editor_mode_text"),
    SYNC("Sincronizador en vivo", "lyrics_editor_mode_sync")
}

private data class EditableSyncLine(
    val id: Int,
    val text: String,
    val timestampMs: Long?
)

private val editorTimestampLineRegex = Regex("^(\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?\\])+(.*)$")
private val editorMetadataTagRegex = Regex("^\\[(ti|ar|al|au|by|length|re|ve|offset):.*\\]$", RegexOption.IGNORE_CASE)

private fun parseRawTextForSyncEditor(rawText: String): Pair<List<String>, List<EditableSyncLine>> {
    val headers = mutableListOf<String>()
    val lines = mutableListOf<EditableSyncLine>()
    var nextId = 0
    rawText.lineSequence().forEach { rawLine ->
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return@forEach
        if (editorMetadataTagRegex.matches(trimmed)) {
            headers += trimmed
            return@forEach
        }
        val tsMatch = editorTimestampLineRegex.find(trimmed)
        if (tsMatch != null) {
            val parsed = AudioTagParsers.parseLrcText(trimmed, "Editor")
            val firstLine = parsed?.lines?.firstOrNull()
            val cleanBody = firstLine?.text?.trim()?.ifEmpty { trimmed.replace(Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?\\]"), "").trim() }
                ?: trimmed.replace(Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?\\]"), "").trim()
            if (cleanBody.isNotEmpty() && firstLine?.isInstrumental != true) {
                lines += EditableSyncLine(
                    id = nextId++,
                    text = cleanBody,
                    timestampMs = firstLine?.timestampMs
                )
            }
        } else {
            lines += EditableSyncLine(
                id = nextId++,
                text = trimmed,
                timestampMs = null
            )
        }
    }
    return headers to lines
}

private fun serializeSyncEditorToRaw(
    headers: List<String>,
    syncLines: List<EditableSyncLine>
): String {
    val sb = StringBuilder()
    headers.forEach { sb.appendLine(it) }
    syncLines.forEach { line ->
        val ts = line.timestampMs
        if (ts != null) {
            sb.appendLine("${AudioTagParsers.formatLrcTimestamp(ts)}${line.text}")
        } else {
            sb.appendLine(line.text)
        }
    }
    return sb.toString().trimEnd()
}

@Composable
private fun KaraokeLyricLineText(
    words: List<LyricWordToken>,
    fallbackText: String,
    nextLineTimestampMs: Long?,
    offsetMs: Long,
    staticPositionMs: Long,
    livePositionFlow: StateFlow<PlaybackPositionState>?,
    isPlaying: Boolean,
    primaryFg: Color,
    brightAccentText: Color,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val isStarted = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    val livePosState = livePositionFlow?.collectAsStateWithLifecycle()?.value
    val rawPosMs = livePosState?.positionMs ?: staticPositionMs

    val maxLineEndMs = remember(words, nextLineTimestampMs, offsetMs) {
        val lastEnd = words.lastOrNull()?.endMs
            ?: nextLineTimestampMs
            ?: ((words.lastOrNull()?.startMs ?: 0L) + 1_200L)
        (lastEnd - offsetMs).coerceAtLeast(0L)
    }

    val animatedRawPos = remember(words) { Animatable(rawPosMs.toFloat()) }
    LaunchedEffect(rawPosMs, isPlaying, isStarted, livePositionFlow, maxLineEndMs) {
        if (!isPlaying || !isStarted || livePositionFlow == null) {
            animatedRawPos.snapTo(rawPosMs.toFloat())
        } else {
            if (abs(animatedRawPos.value - rawPosMs.toFloat()) > 700f) {
                animatedRawPos.snapTo(rawPosMs.toFloat())
            }
            val targetMs = (rawPosMs + 350L)
                .coerceAtMost(maxOf(rawPosMs, maxLineEndMs))
                .toFloat()
            if (targetMs > animatedRawPos.value) {
                animatedRawPos.animateTo(
                    targetValue = targetMs,
                    animationSpec = tween(durationMillis = 350, easing = LinearEasing)
                )
            } else {
                animatedRawPos.snapTo(rawPosMs.toFloat())
            }
        }
    }

    var textLayoutResult by remember(words, fallbackText) { mutableStateOf<TextLayoutResult?>(null) }

    val wordCharRanges = remember(words) {
        val ranges = ArrayList<IntRange>(words.size)
        var cursor = 0
        for (token in words) {
            val start = cursor
            val end = start + token.text.length
            ranges.add(start until end)
            cursor = end
        }
        ranges
    }

    val futureWordColor = remember(primaryFg) { primaryFg.copy(alpha = 0.45f) }
    val sweepLeadColor = remember(primaryFg, brightAccentText) {
        lerp(primaryFg, brightAccentText, 0.25f)
    }

    val annotated by remember(
        words,
        fallbackText,
        nextLineTimestampMs,
        offsetMs,
        primaryFg,
        futureWordColor,
        sweepLeadColor
    ) {
        derivedStateOf {
            if (words.isEmpty()) {
                buildAnnotatedString { append(fallbackText) }
            } else {
                val effectiveMs = (animatedRawPos.value.toLong() + offsetMs).coerceAtLeast(0L)
                val layout = textLayoutResult
                val layoutTextLen = layout?.layoutInput?.text?.length ?: 0

                buildAnnotatedString {
                    words.forEachIndexed { idx, token ->
                        val nextWordStart = words.getOrNull(idx + 1)?.startMs
                        val fallbackLastEnd = token.startMs + maxOf(450L, token.text.trim().length * 90L)
                        val cappedNextLine = nextLineTimestampMs?.takeIf { it > token.startMs }
                        val wordEnd = (token.endMs
                            ?: nextWordStart
                            ?: minOf(cappedNextLine ?: Long.MAX_VALUE, fallbackLastEnd))
                            .coerceAtLeast(token.startMs + 1L)

                        val spanStyle = when {
                            effectiveMs >= wordEnd -> SpanStyle(
                                color = primaryFg,
                                fontWeight = FontWeight.Bold
                            )
                            effectiveMs >= token.startMs -> {
                                val wordSpanMs = (wordEnd - token.startMs).coerceAtLeast(1L)
                                val progress = ((effectiveMs - token.startMs).toFloat() / wordSpanMs.toFloat())
                                    .coerceIn(0f, 1f)
                                val charRange = wordCharRanges.getOrNull(idx)
                                val trimmedLen = token.text.trimEnd().length
                                val sweepEndChar = if (charRange != null && trimmedLen > 0) {
                                    charRange.first + trimmedLen
                                } else {
                                    charRange?.last?.plus(1) ?: 0
                                }

                                val gradientBrush = if (layout != null &&
                                    charRange != null &&
                                    charRange.first < sweepEndChar &&
                                    sweepEndChar <= layoutTextLen
                                ) {
                                    val startLine = layout.getLineForOffset(charRange.first)
                                    val endLine = layout.getLineForOffset((sweepEndChar - 1).coerceAtLeast(charRange.first))
                                    if (startLine == endLine) {
                                        val leftX = layout.getHorizontalPosition(charRange.first, usePrimaryDirection = true)
                                        val rightX = layout.getHorizontalPosition(sweepEndChar, usePrimaryDirection = false)
                                        val minX = minOf(leftX, rightX)
                                        val maxX = maxOf(leftX, rightX)
                                        if (minX.isFinite() && maxX.isFinite() && (maxX - minX) >= 4f) {
                                            val feather = 0.14f
                                            val solidStop = (progress - feather).coerceIn(0f, 1f)
                                            val leadStop = progress.coerceIn(solidStop, 1f)
                                            val fadeStop = (progress + feather).coerceIn(leadStop, 1f)
                                            Brush.horizontalGradient(
                                                colorStops = arrayOf(
                                                    0f to primaryFg,
                                                    solidStop to primaryFg,
                                                    leadStop to sweepLeadColor,
                                                    fadeStop to futureWordColor,
                                                    1f to futureWordColor
                                                ),
                                                startX = minX,
                                                endX = maxX
                                            )
                                        } else null
                                    } else null
                                } else null

                                if (gradientBrush != null) {
                                    SpanStyle(
                                        brush = gradientBrush,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    SpanStyle(
                                        color = lerp(futureWordColor, primaryFg, progress),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            else -> SpanStyle(
                                color = futureWordColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        withStyle(spanStyle) {
                            append(token.text)
                        }
                    }
                }
            }
        }
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        onTextLayout = { textLayoutResult = it },
        modifier = modifier
    )
}

@Composable
private fun LyricsEditorAndSyncSheet(
    track: AudioTrack,
    existingLyrics: LyricsData?,
    palette: LyricsAdaptivePalette,
    fallbackPositionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    livePositionFlow: StateFlow<PlaybackPositionState>?,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: (() -> Unit)?,
    onLoadRawLyrics: (suspend () -> String)?,
    onSaveEditedLyrics: suspend (String) -> Unit,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val syncListState = rememberLazyListState()

    var activeTab by remember(track.id) { mutableStateOf(LyricsEditorTab.TEXT) }
    var rawTextDraft by remember(track.id) {
        mutableStateOf(
            existingLyrics?.let {
                AudioTagParsers.exportLyricsToLrc(
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    trackAlbum = track.album,
                    lyrics = it,
                    includeTranslation = false
                )
            }.orEmpty()
        )
    }
    var metadataHeaders by remember(track.id) { mutableStateOf<List<String>>(emptyList()) }
    var syncLines by remember(track.id) { mutableStateOf<List<EditableSyncLine>>(emptyList()) }
    var currentSyncIndex by remember(track.id) { mutableIntStateOf(0) }
    var isLoadingInitial by remember(track.id) { mutableStateOf(onLoadRawLyrics != null) }
    var isSaving by remember(track.id) { mutableStateOf(false) }

    LaunchedEffect(track.id) {
        if (onLoadRawLyrics != null) {
            isLoadingInitial = true
            val loaded = runCatching { onLoadRawLyrics() }.getOrDefault("")
            if (loaded.isNotBlank()) {
                rawTextDraft = loaded
            }
            isLoadingInitial = false
        }
        val (headers, parsedLines) = parseRawTextForSyncEditor(rawTextDraft)
        metadataHeaders = headers
        syncLines = parsedLines
        val firstUntimed = parsedLines.indexOfFirst { it.timestampMs == null }
        currentSyncIndex = if (firstUntimed >= 0) firstUntimed else 0
    }

    val livePosState = livePositionFlow?.collectAsStateWithLifecycle()?.value
    val currentPosMs = (livePosState?.positionMs ?: fallbackPositionMs).coerceAtLeast(0L)
    val totalDurationMs = (livePosState?.durationMs?.takeIf { it > 0L } ?: durationMs).coerceAtLeast(1L)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("lyrics_editor_sheet"),
            color = palette.sheetBaseBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.sheetTopGlow, palette.sheetBaseBg, palette.sheetBottomBg)
                        )
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lyrics_editor_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar editor de letras",
                            tint = palette.primaryFg
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Editar y sincronizar letra",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            val finalRaw = if (activeTab == LyricsEditorTab.SYNC && syncLines.isNotEmpty()) {
                                serializeSyncEditorToRaw(metadataHeaders, syncLines)
                            } else {
                                rawTextDraft
                            }
                            if (finalRaw.isNotBlank() && !isSaving) {
                                isSaving = true
                                coroutineScope.launch {
                                    onSaveEditedLyrics(finalRaw)
                                    isSaving = false
                                    onDismiss()
                                }
                            }
                        },
                        enabled = !isSaving && (rawTextDraft.isNotBlank() || syncLines.isNotEmpty()),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentColor,
                            contentColor = palette.onAccentContent
                        ),
                        modifier = Modifier.testTag("lyrics_editor_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = palette.onAccentContent
                            )
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LyricsEditorTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (activeTab != tab) {
                                    if (tab == LyricsEditorTab.SYNC) {
                                        val (headers, parsed) = parseRawTextForSyncEditor(rawTextDraft)
                                        metadataHeaders = headers
                                        syncLines = parsed
                                        val firstUntimed = parsed.indexOfFirst { it.timestampMs == null }
                                        currentSyncIndex = if (firstUntimed >= 0) firstUntimed else 0
                                    } else if (syncLines.isNotEmpty()) {
                                        rawTextDraft = serializeSyncEditorToRaw(metadataHeaders, syncLines)
                                    }
                                    activeTab = tab
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = palette.primaryFg.copy(alpha = 0.08f),
                                labelColor = palette.primaryFg.copy(alpha = 0.85f),
                                selectedContainerColor = palette.accentColor.copy(alpha = 0.28f),
                                selectedLabelColor = palette.brightAccentText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = palette.primaryFg.copy(alpha = 0.18f),
                                selectedBorderColor = palette.accentColor.copy(alpha = 0.70f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(tab.tag)
                        )
                    }
                }

                if (isLoadingInitial) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.brightAccentText)
                    }
                } else if (activeTab == LyricsEditorTab.TEXT) {
                    Text(
                        text = "Escribe o pega la letra línea por línea (admite marcas [mm:ss.xx] y <mm:ss.xx>). Se guarda en la base de datos y como archivo .lrc junto a la pista cuando Android lo permite.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryFg
                    )
                    OutlinedTextField(
                        value = rawTextDraft,
                        onValueChange = { rawTextDraft = it },
                        placeholder = { Text("Pega o escribe la letra de la canción aquí…") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.primaryFg,
                            unfocusedTextColor = palette.primaryFg,
                            focusedBorderColor = palette.accentColor,
                            unfocusedBorderColor = palette.accentColor.copy(alpha = 0.35f),
                            focusedContainerColor = palette.panelSurfaceBg.copy(alpha = 0.65f),
                            unfocusedContainerColor = palette.panelSurfaceBg.copy(alpha = 0.50f),
                            cursorColor = palette.accentColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("lyrics_editor_raw_input")
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.panelSurfaceBg,
                        border = BorderStroke(1.dp, palette.accentColor.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${formatDuration(currentPosMs)} / ${formatDuration(totalDurationMs)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.brightAccentText,
                                    modifier = Modifier.testTag("sync_live_clock")
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onSeekTo((currentPosMs - 3000L).coerceAtLeast(0L))
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        border = BorderStroke(1.dp, palette.accentColor.copy(alpha = 0.45f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.primaryFg),
                                        modifier = Modifier.testTag("sync_rewind_3s_button")
                                    ) {
                                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("-3s", style = MaterialTheme.typography.labelMedium)
                                    }
                                    if (onTogglePlayPause != null) {
                                        Surface(
                                            onClick = onTogglePlayPause,
                                            shape = CircleShape,
                                            color = palette.accentColor,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("sync_play_pause_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                                    tint = palette.onAccentContent
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (syncLines.isEmpty()) {
                                        "Agrega versos en Modo Texto primero"
                                    } else {
                                        "Línea ${currentSyncIndex + 1} de ${syncLines.size}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryFg
                                )
                                TextButton(
                                    onClick = {
                                        if (syncLines.isNotEmpty()) {
                                            val prevIdx = (currentSyncIndex - 1).coerceAtLeast(0)
                                            val prevTs = syncLines.getOrNull(prevIdx)?.timestampMs
                                            currentSyncIndex = prevIdx
                                            if (prevTs != null) {
                                                onSeekTo((prevTs - 1500L).coerceAtLeast(0L))
                                            }
                                            coroutineScope.launch {
                                                runCatching {
                                                    syncListState.animateScrollToItem((prevIdx - 1).coerceAtLeast(0))
                                                }
                                            }
                                        }
                                    },
                                    enabled = syncLines.isNotEmpty() && currentSyncIndex > 0,
                                    modifier = Modifier.testTag("sync_step_back_button")
                                ) {
                                    Text("Reajustar línea anterior", color = palette.brightAccentText)
                                }
                            }
                        }
                    }

                    if (syncLines.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Pega o escribe la letra en «Modo Texto» para comenzar a marcar tiempos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryFg,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = syncListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("sync_lines_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                items = syncLines,
                                key = { _, line -> line.id },
                                contentType = { _, _ -> "editable_sync_line" }
                            ) { index, line ->
                                val isCurrent = index == currentSyncIndex
                                val tsLabel = line.timestampMs?.let { AudioTagParsers.formatLrcTimestamp(it) } ?: "[--:--.--]"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCurrent) {
                                        palette.accentColor.copy(alpha = 0.24f)
                                    } else {
                                        palette.resultCardBg
                                    },
                                    border = if (isCurrent) {
                                        BorderStroke(1.5.dp, palette.accentColor)
                                    } else {
                                        BorderStroke(1.dp, palette.primaryFg.copy(alpha = 0.10f))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { currentSyncIndex = index }
                                        .testTag("sync_line_row_$index")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (line.timestampMs != null) {
                                                palette.accentColor.copy(alpha = 0.22f)
                                            } else {
                                                palette.primaryFg.copy(alpha = 0.08f)
                                            }
                                        ) {
                                            Text(
                                                text = tsLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (line.timestampMs != null) palette.brightAccentText else palette.secondaryFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = line.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            color = palette.primaryFg,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (syncLines.isNotEmpty()) {
                                val targetIdx = currentSyncIndex.coerceIn(0, syncLines.lastIndex)
                                val stamped = syncLines.toMutableList()
                                stamped[targetIdx] = stamped[targetIdx].copy(timestampMs = currentPosMs)
                                syncLines = stamped
                                rawTextDraft = serializeSyncEditorToRaw(metadataHeaders, stamped)
                                val nextIdx = (targetIdx + 1).coerceAtMost(stamped.lastIndex)
                                currentSyncIndex = nextIdx
                                coroutineScope.launch {
                                    runCatching {
                                        syncListState.animateScrollToItem((nextIdx - 1).coerceAtLeast(0))
                                    }
                                }
                            }
                        },
                        enabled = syncLines.isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentColor,
                            contentColor = palette.onAccentContent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("sync_stamp_line_button")
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Marcar línea actual (⏱)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun formatLyricsOffsetLabel(offsetMs: Long): String {
    if (offsetMs == 0L) return "0.0 s"
    val seconds = offsetMs / 1000.0
    val sign = if (offsetMs > 0) "+" else ""
    return String.format("%s%.1f s", sign, seconds)
}

@Composable
fun TagEditorBottomSheet(
    track: AudioTrack,
    pickedArtworkUri: String?,
    onPickCoverImage: () -> Unit,
    onClearCustomCover: () -> Unit,
    onSave: (
        fileNameBase: String,
        title: String,
        artist: String,
        album: String,
        albumArtist: String,
        genre: String,
        year: Int,
        trackNumber: Int,
        customArtworkUri: String?
    ) -> Unit,
    onDismiss: () -> Unit,
    onSearchDeezerTags: suspend (track: AudioTrack, customQuery: String?) -> Result<List<DeezerTagSuggestion>> = { _, _ ->
        Result.success(emptyList())
    },
    onResolveDeezerTagSuggestion: suspend (DeezerTagSuggestion) -> Pair<DeezerTagSuggestion, String?> = { it to null },
    onApplyDeezerArtworkUri: (String?) -> Unit = {}
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val fileParts = remember(track.id, track.filePath, track.contentUri) {
        com.example.data.repository.AudioTagWriter.splitFileName(track, context)
    }
    var fileNameBase by remember(track.id) { mutableStateOf(fileParts.baseName) }
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var albumArtist by remember(track.id) { mutableStateOf(track.albumArtist) }
    var genre by remember(track.id) { mutableStateOf(track.genre) }
    var yearStr by remember(track.id) { mutableStateOf(if (track.year > 0) track.year.toString() else "") }
    var trackNumStr by remember(track.id) {
        mutableStateOf(if (track.trackNumber > 0) track.trackNumber.toString() else "")
    }
    var deezerArtworkUri by remember(track.id) { mutableStateOf<String?>(null) }

    var showDeezerPanel by remember(track.id) { mutableStateOf(false) }
    var deezerQuery by remember(track.id) {
        val cleanArtist = artist.takeUnless {
            it.equals("Artista desconocido", ignoreCase = true) ||
                it.equals("Unknown Artist", ignoreCase = true) ||
                it.equals("<unknown>", ignoreCase = true)
        }.orEmpty()
        mutableStateOf(listOf(cleanArtist, title).filter { it.isNotBlank() }.joinToString(" "))
    }
    var isSearchingDeezer by remember(track.id) { mutableStateOf(false) }
    var isApplyingDeezer by remember(track.id) { mutableStateOf(false) }
    var deezerSuggestions by remember(track.id) { mutableStateOf<List<DeezerTagSuggestion>>(emptyList()) }
    var deezerError by remember(track.id) { mutableStateOf<String?>(null) }
    var deezerAppliedNotice by remember(track.id) { mutableStateOf<String?>(null) }

    val triggerDeezerSearch: (String?) -> Unit = { explicitQuery ->
        coroutineScope.launch {
            isSearchingDeezer = true
            deezerError = null
            deezerAppliedNotice = null
            val res = onSearchDeezerTags(
                track.copy(title = title, artist = artist, album = album),
                explicitQuery?.takeIf { it.isNotBlank() }
            )
            isSearchingDeezer = false
            res.onSuccess { items ->
                deezerSuggestions = items
                if (items.isEmpty()) {
                    deezerError = "Sin coincidencias en Deezer. Ajusta la búsqueda e inténtalo de nuevo."
                }
            }.onFailure { err ->
                deezerError = err.message ?: "No se pudo consultar la API pública de Deezer."
            }
        }
    }

    val effectiveArtwork = pickedArtworkUri ?: deezerArtworkUri ?: track.albumArtUri

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Editar etiquetas y archivo", style = MaterialTheme.typography.titleLarge)
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_tag_editor_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar editor")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("tag_editor_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AudioAlbumArtThumbnail(
                    audioUri = track.contentUri,
                    albumArtUri = effectiveArtwork,
                    contentDescription = album,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(72.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onPickCoverImage,
                        modifier = Modifier.testTag("pick_cover_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cambiar carátula")
                    }
                    if (pickedArtworkUri != null || deezerArtworkUri != null) {
                        TextButton(
                            onClick = {
                                deezerArtworkUri = null
                                onClearCustomCover()
                            }
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Usar carátula original")
                        }
                    }
                }
            }

            // Public Deezer Metadata Auto-fill trigger & expandable search panel
            FilledTonalButton(
                onClick = {
                    val opening = !showDeezerPanel
                    showDeezerPanel = opening
                    if (opening && deezerSuggestions.isEmpty() && !isSearchingDeezer) {
                        triggerDeezerSearch(deezerQuery)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tag_editor_deezer_autofill_button")
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Autocompletar metadatos desde Deezer")
            }

            AnimatedVisibility(visible = deezerAppliedNotice != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_editor_deezer_applied_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = deezerAppliedNotice.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showDeezerPanel) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_editor_deezer_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = deezerQuery,
                                onValueChange = { deezerQuery = it },
                                label = { Text("Buscar en Deezer (Artista / Canción)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tag_editor_deezer_query_input")
                            )
                            IconButton(
                                onClick = { triggerDeezerSearch(deezerQuery) },
                                enabled = !isSearchingDeezer && !isApplyingDeezer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tag_editor_deezer_search_button")
                            ) {
                                if (isSearchingDeezer) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Search, contentDescription = "Buscar en Deezer")
                                }
                            }
                        }

                        if (isApplyingDeezer) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Descargando carátula HD y metadatos…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        deezerError?.let { errText ->
                            Text(
                                text = errText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        deezerSuggestions.forEachIndexed { idx, item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isApplyingDeezer) {
                                        coroutineScope.launch {
                                            isApplyingDeezer = true
                                            deezerError = null
                                            val (resolved, localCoverUri) = onResolveDeezerTagSuggestion(item)
                                            title = resolved.title.ifBlank { title }
                                            artist = resolved.artist.ifBlank { artist }
                                            album = resolved.album.ifBlank { album }
                                            if (resolved.albumArtist.isNotBlank()) {
                                                albumArtist = resolved.albumArtist
                                            }
                                            if (resolved.genre.isNotBlank()) {
                                                genre = resolved.genre
                                            }
                                            if (resolved.year > 0) {
                                                yearStr = resolved.year.toString()
                                            }
                                            if (resolved.trackNumber > 0) {
                                                trackNumStr = resolved.trackNumber.toString()
                                            }
                                            if (!localCoverUri.isNullOrBlank()) {
                                                deezerArtworkUri = localCoverUri
                                                onApplyDeezerArtworkUri(localCoverUri)
                                            }
                                            isApplyingDeezer = false
                                            showDeezerPanel = false
                                            deezerAppliedNotice = if (!localCoverUri.isNullOrBlank()) {
                                                "Etiquetas y carátula HD aplicadas desde Deezer. Pulsa Guardar cambios."
                                            } else {
                                                "Etiquetas aplicadas desde Deezer. Pulsa Guardar cambios."
                                            }
                                        }
                                    }
                                    .testTag("tag_editor_deezer_result_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AsyncImage(
                                        model = item.coverXlUrl,
                                        contentDescription = item.album,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.basicMarquee(
                                                iterations = Int.MAX_VALUE,
                                                repeatDelayMillis = 1500,
                                                velocity = 30.dp
                                            )
                                        )
                                        Text(
                                            text = "${item.artist} · ${item.album}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (item.durationSec > 0) {
                                        Text(
                                            text = formatDuration(item.durationSec * 1000L),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = fileNameBase,
                onValueChange = { raw ->
                    fileNameBase = raw.replace('/', '_').replace('\\', '_')
                },
                label = { Text("Nombre físico del archivo") },
                suffix = {
                    Text(
                        text = fileParts.extensionWithDot,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                supportingText = {
                    Text("Se conservará automáticamente la extensión ${fileParts.extensionWithDot}")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tag_filename_input")
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tag_title_input")
            )
            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it },
                label = { Text("Artista") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tag_artist_input")
            )
            OutlinedTextField(
                value = album,
                onValueChange = { album = it },
                label = { Text("Álbum") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tag_album_input")
            )
            OutlinedTextField(
                value = albumArtist,
                onValueChange = { albumArtist = it },
                label = { Text("Artista del álbum") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Género") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = yearStr,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) yearStr = it },
                    label = { Text("Año") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = trackNumStr,
                    onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) trackNumStr = it },
                    label = { Text("N.º") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f)
                )
            }

            Button(
                onClick = {
                    onSave(
                        fileNameBase.ifBlank { fileParts.baseName },
                        title.ifBlank { track.title },
                        artist.ifBlank { track.artist },
                        album.ifBlank { track.album },
                        albumArtist,
                        genre,
                        yearStr.toIntOrNull() ?: 0,
                        trackNumStr.toIntOrNull() ?: 0,
                        effectiveArtwork
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && fileNameBase.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_tags_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar cambios")
            }
            }
        }
    }
}

@Composable
fun FoldersExclusionSheet(
    folders: List<FolderGroup>,
    onToggleExclude: (folderName: String, currentlyExcluded: Boolean) -> Unit,
    onDismiss: () -> Unit,
    sdCardFolders: List<SdCardFolder> = emptyList(),
    removingSdFolders: Map<String, String> = emptyMap(),
    onAddSdCardFolder: () -> Unit = {},
    onRemoveSdCardFolder: (String) -> Unit = {}
) {
    BackHandler(onBack = onDismiss)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("folders_exclusion_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Carpetas y Tarjeta SD", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Vincula tu tarjeta SD u oculta carpetas que no quieras ver",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_folders_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar carpetas")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // SD Card / SAF folder section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.SdCard, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tarjeta SD / Carpetas externas", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Selecciona tu tarjeta SD para leer música directamente sin duplicar archivos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onAddSdCardFolder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_sd_folder_button")
                    ) {
                        Icon(Icons.Rounded.SdCard, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Vincular carpeta o tarjeta SD")
                    }

                    removingSdFolders.forEach { (uri, name) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .testTag("removing_sd_folder_row_$uri"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag("removing_sd_folder_indicator_$uri"),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Quitando «$name» en segundo plano…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    sdCardFolders.forEach { sd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sd.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 1500,
                                        velocity = 30.dp
                                    )
                                )
                                Text(
                                    text = "${sd.trackCount} pistas indexadas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onRemoveSdCardFolder(sd.treeUri) },
                                modifier = Modifier.testTag("remove_sd_folder_${sd.displayName}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Desvincular ${sd.displayName}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Visibilidad de carpetas detectadas",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (folders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aún no se han detectado carpetas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = folders,
                        key = { _, folder -> folder.folderName },
                        contentType = { _, _ -> "excluded_folder_row" }
                    ) { _, folder ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = if (folder.isExcluded) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            } else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (folder.isExcluded) Icons.Rounded.FolderOff else Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = if (folder.isExcluded) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.folderName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            repeatDelayMillis = 1500,
                                            velocity = 30.dp
                                        )
                                    )
                                    Text(
                                        text = "${folder.tracks.size} pistas · ${if (folder.isExcluded) "Oculta" else "Visible"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = !folder.isExcluded,
                                    onCheckedChange = {
                                        onToggleExclude(folder.folderName, folder.isExcluded)
                                    },
                                    modifier = Modifier.testTag("folder_toggle_${folder.folderName}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.LyricsSyncResumeOverlay(
    enabled: Boolean,
    isPausedState: State<Boolean>,
    accentColor: Color,
    onAccentContent: Color,
    onResumeClick: () -> Unit
) {
    AnimatedVisibility(
        visible = enabled && isPausedState.value,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 12.dp)
    ) {
        FilledTonalButton(
            onClick = onResumeClick,
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = accentColor,
                contentColor = onAccentContent
            ),
            modifier = Modifier.testTag("lyrics_sync_resume_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sincronizar", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SyncedLyricsList(
    listState: LazyListState,
    lyrics: LyricsData,
    translatedLines: List<LyricLine>?,
    displayMode: LyricsDisplayMode,
    activeLineIndexState: State<Int>,
    positionMs: Long,
    livePositionFlow: StateFlow<PlaybackPositionState>?,
    isPlaying: Boolean,
    primaryFg: Color,
    brightAccentText: Color,
    onSeekLine: (Long) -> Unit
) {
    val nextTimestampByIndex = remember(lyrics) {
        val lines = lyrics.lines
        LongArray(lines.size) { -1L }.also { result ->
            var nextTs = -1L
            for (i in lines.lastIndex downTo 0) {
                result[i] = nextTs
                val ts = lines[i].timestampMs
                if (ts != null) {
                    nextTs = ts
                }
            }
        }
    }
    val lineClipShape = remember { RoundedCornerShape(10.dp) }
    val inactivePrimaryColor = remember(primaryFg, lyrics.isSynced) {
        primaryFg.copy(alpha = if (lyrics.isSynced) 0.44f else 0.86f)
    }
    val inactiveTranslatedColor = remember(brightAccentText, lyrics.isSynced) {
        brightAccentText.copy(alpha = if (lyrics.isSynced) 0.45f else 0.72f)
    }
    val lineTextStyle = if (lyrics.isSynced) {
        MaterialTheme.typography.titleLarge
    } else {
        MaterialTheme.typography.titleMedium
    }
    val lineFontWeight = if (lyrics.isSynced) FontWeight.Bold else FontWeight.Medium
    val translatedTextStyle = if (lyrics.isSynced) {
        MaterialTheme.typography.bodyLarge
    } else {
        MaterialTheme.typography.bodyMedium
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("spotify_lyrics_list"),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        itemsIndexed(
            items = lyrics.lines,
            key = { index, line -> (index.toLong() shl 32) xor ((line.timestampMs ?: -1L) and 0xFFFFFFFFL) },
            contentType = { _, line -> if (line.isInstrumental) "instrumental_note" else "lyric_line" }
        ) { index, line ->
            val isActive by remember(index, activeLineIndexState) {
                derivedStateOf { activeLineIndexState.value == index }
            }
            val lineTs = line.timestampMs
            val clickableMod = if (lineTs != null) {
                Modifier
                    .clip(lineClipShape)
                    .clickable { onSeekLine(lineTs) }
            } else Modifier

            if (line.isInstrumental) {
                InstrumentalLyricNoteRow(
                    index = index,
                    isActive = isActive,
                    isPlaying = isPlaying,
                    isSynced = lyrics.isSynced,
                    accentTint = brightAccentText,
                    activeTint = primaryFg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(clickableMod)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                )
            } else {
                val resolvedTranslatedText = translatedLines?.getOrNull(index)?.text
                    ?: line.secondaryText
                val cleanOriginalLine = line.text.trim()
                val cleanTranslatedLine = resolvedTranslatedText?.trim()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(clickableMod)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val primaryText = when {
                        !cleanTranslatedLine.isNullOrBlank() && displayMode == LyricsDisplayMode.TRANSLATED ->
                            cleanTranslatedLine
                        else -> line.text
                    }
                    // Word-by-word karaoke ONLY when explicit Enhanced LRC <mm:ss.xx> tags exist
                    val useEnhancedKaraoke = isActive &&
                        displayMode != LyricsDisplayMode.TRANSLATED &&
                        line.words.isNotEmpty()
                    if (useEnhancedKaraoke) {
                        val nextLineTs = nextTimestampByIndex.getOrNull(index)?.takeIf { it >= 0L }
                        KaraokeLyricLineText(
                            words = line.words,
                            fallbackText = primaryText,
                            nextLineTimestampMs = nextLineTs,
                            offsetMs = lyrics.offsetMs,
                            staticPositionMs = positionMs,
                            livePositionFlow = livePositionFlow,
                            isPlaying = isPlaying,
                            primaryFg = primaryFg,
                            brightAccentText = brightAccentText,
                            modifier = Modifier.testTag("karaoke_active_line_$index")
                        )
                    } else {
                        StandardLyricLineText(
                            text = primaryText,
                            isActive = isActive,
                            isSynced = lyrics.isSynced,
                            style = lineTextStyle,
                            fontWeight = lineFontWeight,
                            activeColor = primaryFg,
                            inactiveColor = inactivePrimaryColor
                        )
                    }
                    if (!cleanTranslatedLine.isNullOrBlank() &&
                        displayMode == LyricsDisplayMode.BILINGUAL &&
                        !cleanTranslatedLine.equals(cleanOriginalLine, ignoreCase = true)
                    ) {
                        Text(
                            text = cleanTranslatedLine,
                            style = translatedTextStyle,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isActive) brightAccentText else inactiveTranslatedColor,
                            modifier = Modifier.testTag("lyrics_translated_line_$index")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardLyricLineText(
    text: String,
    isActive: Boolean,
    isSynced: Boolean,
    style: androidx.compose.ui.text.TextStyle,
    fontWeight: FontWeight,
    activeColor: Color,
    inactiveColor: Color
) {
    val targetColor = if (isActive) activeColor else inactiveColor
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 240),
        label = "standard_lrc_line_color"
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (!isSynced || isActive) 1.0f else 0.94f,
        animationSpec = tween(durationMillis = 240),
        label = "standard_lrc_line_scale"
    )
    Text(
        text = text,
        style = style,
        fontWeight = fontWeight,
        color = animatedColor,
        modifier = if (isSynced) {
            Modifier.graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
        } else {
            Modifier
        }
    )
}

private fun computeActiveLyricLineIndex(
    lyrics: LyricsData?,
    effectivePositionMs: Long
): Int {
    if (lyrics == null || !lyrics.isSynced) return -1
    val lines = lyrics.lines
    val target = effectivePositionMs + 150L
    for (i in lines.lastIndex downTo 0) {
        val ts = lines[i].timestampMs
        if (ts != null && ts <= target) return i
    }
    return -1
}

@Composable
private fun InstrumentalLyricNoteRow(
    index: Int,
    isActive: Boolean,
    isPlaying: Boolean,
    isSynced: Boolean,
    accentTint: Color,
    activeTint: Color,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val isStarted = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    val pulseScale: Float
    val pulseAlpha: Float
    if (isActive && isPlaying && isStarted) {
        val transition = rememberInfiniteTransition(label = "instrumental_pulse")
        val s by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 760, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "note_scale"
        )
        val a by transition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 760, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "note_alpha"
        )
        pulseScale = s
        pulseAlpha = a
    } else {
        pulseScale = if (isActive) 1.08f else 1.0f
        pulseAlpha = 1f
    }

    val tint = if (isActive) {
        activeTint
    } else {
        accentTint.copy(alpha = if (isSynced) 0.42f else 0.75f)
    }

    Row(
        modifier = modifier.testTag("lyrics_instrumental_note_$index"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = "Interludio instrumental",
            tint = tint,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                    alpha = pulseAlpha
                }
        )
    }
}

@Composable
private fun LyricsScrubberSection(
    trackId: String,
    fallbackPositionMs: Long,
    fallbackDurationMs: Long,
    livePositionFlow: StateFlow<PlaybackPositionState>?,
    isPlaying: Boolean,
    accentColor: Color,
    onAccentContent: Color,
    secondaryFg: Color,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: (() -> Unit)?
) {
    val livePos = livePositionFlow?.collectAsStateWithLifecycle()?.value
    val resolvedPositionMs = livePos?.positionMs ?: fallbackPositionMs
    val totalDurationMs = (livePos?.durationMs?.takeIf { it > 0L } ?: fallbackDurationMs).coerceAtLeast(1L)

    var isScrubbing by remember(trackId) { mutableStateOf(false) }
    var scrubFraction by remember(trackId) { mutableFloatStateOf(0f) }
    val progressFraction = if (isScrubbing) {
        scrubFraction
    } else {
        (resolvedPositionMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lyrics_playback_progress_bar")
    ) {
        Slider(
            value = progressFraction,
            onValueChange = { fraction ->
                isScrubbing = true
                scrubFraction = fraction
            },
            onValueChangeFinished = {
                onSeekTo((scrubFraction * totalDurationMs).toLong())
                isScrubbing = false
            },
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = accentColor.copy(alpha = 0.24f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lyrics_playback_slider")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val displayedPos = if (isScrubbing) (scrubFraction * totalDurationMs).toLong() else resolvedPositionMs
            Text(
                text = formatDuration(displayedPos),
                style = MaterialTheme.typography.labelSmall,
                color = secondaryFg
            )
            if (onTogglePlayPause != null) {
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("lyrics_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                            tint = onAccentContent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Text(
                text = formatDuration(totalDurationMs),
                style = MaterialTheme.typography.labelSmall,
                color = secondaryFg
            )
        }
    }
}

