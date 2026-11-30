package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.LyricsData
import com.example.share.LyricsShareCardRenderer
import com.example.share.LyricsShareClipCalculator
import com.example.share.LyricsShareClipSpec
import com.example.share.ShareCardStyle
import com.example.share.ShareExportUiState
import com.example.share.ShareLyricsAlignment
import com.example.share.ShareLyricsContentMode
import com.example.share.ShareLyricsFont
import com.example.share.ShareLyricsTextSize
import com.example.share.ShareOutputFormat
import com.example.share.ShareVideoResolution
import com.example.ui.theme.ArtworkColorExtractor
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.ThemePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LyricsShareSheet(
    track: AudioTrack,
    lyrics: LyricsData?,
    translatedLyrics: LyricsData?,
    initialPositionMs: Long,
    initialIncludeTranslation: Boolean = false,
    dynamicArtworkColorsEnabled: Boolean = true,
    dynamicAccentColor: Color? = null,
    exportState: ShareExportUiState = ShareExportUiState.Idle,
    onStartExport: (LyricsShareClipSpec) -> Unit,
    onCancelExport: () -> Unit,
    onExportReady: (ShareExportUiState.Ready) -> Unit,
    onDismiss: () -> Unit,
    isSavingToDevice: Boolean = false,
    savedToDeviceNotice: String? = null,
    onSaveToDevice: (ShareExportUiState.Ready) -> Unit = {},
    onResetExport: () -> Unit = {}
) {
    val context = LocalContext.current
    val isLossless = track.format == AudioFormat.FLAC || track.format == AudioFormat.WAV
    val baseAccent = if (isLossless) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    var resolvedDynamicColor by remember(track.id) { mutableStateOf(dynamicAccentColor) }
    LaunchedEffect(track.id, track.albumArtUri, dynamicArtworkColorsEnabled, dynamicAccentColor) {
        resolvedDynamicColor = when {
            !dynamicArtworkColorsEnabled -> null
            dynamicAccentColor != null -> dynamicAccentColor
            else -> ArtworkColorExtractor.extractAccentColor(
                context = context,
                audioUri = track.contentUri,
                albumArtUri = track.albumArtUri,
                fallbackColor = baseAccent
            )
        }
    }

    val accentColor by animateColorAsState(
        targetValue = if (dynamicArtworkColorsEnabled) {
            resolvedDynamicColor ?: dynamicAccentColor ?: baseAccent
        } else {
            baseAccent
        },
        animationSpec = tween(durationMillis = 400),
        label = "share_accent_color"
    )

    val syncedLinesExist = remember(lyrics) {
        lyrics != null && lyrics.isSynced && lyrics.lines.any {
            it.timestampMs != null && it.text.isNotBlank()
        }
    }
    val hasTranslationAvailable = remember(lyrics, translatedLyrics) {
        lyrics?.hasEmbeddedTranslation == true ||
            (translatedLyrics != null && translatedLyrics.lines.size == lyrics?.lines?.size)
    }

    var selectedStyle by remember(track.id) { mutableStateOf(ShareCardStyle.DYNAMIC_ARTWORK) }
    var selectedFormat by remember(track.id) { mutableStateOf(ShareOutputFormat.VIDEO_MP4) }
    var selectedTextSize by remember(track.id) { mutableStateOf(ShareLyricsTextSize.LARGE) }
    var selectedResolution by remember(track.id) { mutableStateOf(ShareVideoResolution.FHD_1080P) }
    var contentMode by remember(track.id) {
        mutableStateOf(
            if (initialIncludeTranslation && hasTranslationAvailable) {
                ShareLyricsContentMode.BILINGUAL
            } else {
                ShareLyricsContentMode.ORIGINAL
            }
        )
    }
    var selectedFont by remember(track.id) { mutableStateOf(ShareLyricsFont.SANS) }
    var selectedAlignment by remember(track.id) { mutableStateOf(ShareLyricsAlignment.LEFT) }
    var lyricsOnlyMode by remember(track.id) { mutableStateOf(false) }
    var customPhotoUri by remember(track.id) { mutableStateOf<String?>(null) }
    var backgroundBrightness by remember(track.id) { mutableFloatStateOf(0.65f) }
    var showWatermark by remember(track.id) { mutableStateOf(true) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            customPhotoUri = uri.toString()
        }
    }

    // Synced range state (unlimited lines up to 1:30 duration)
    var syncedRange by remember(track.id, lyrics) {
        mutableStateOf(
            if (syncedLinesExist && lyrics != null) {
                LyricsShareClipCalculator.initialSyncedSelectionRange(lyrics, initialPositionMs)
            } else {
                0..0
            }
        )
    }

    val effectiveTrackDurationMs = track.durationMs.coerceAtLeast(15_000L)
    val initialUnsyncedWindow = remember(track.id, initialPositionMs, effectiveTrackDurationMs) {
        LyricsShareClipCalculator.computeUnsyncedWindow(
            requestedStartMs = initialPositionMs.coerceAtLeast(0L),
            requestedDurationMs = LyricsShareClipCalculator.DEFAULT_UNSYNCED_DURATION_MS,
            trackDurationMs = effectiveTrackDurationMs
        )
    }
    var unsyncedStartMs by remember(track.id) { mutableLongStateOf(initialUnsyncedWindow.startMs) }
    var unsyncedDurationMs by remember(track.id) { mutableLongStateOf(initialUnsyncedWindow.durationMs) }

    val plainLyricsExcerpt = remember(lyrics, translatedLyrics, syncedLinesExist, contentMode, hasTranslationAvailable) {
        if (!syncedLinesExist && lyrics != null && lyrics.lines.isNotEmpty()) {
            val transLines = translatedLyrics?.lines
            val linesSlice = lyrics.lines.take(4)
            when {
                hasTranslationAvailable && contentMode == ShareLyricsContentMode.TRANSLATION_ONLY -> {
                    linesSlice.mapIndexedNotNull { idx, line ->
                        val orig = line.text.trim()
                        if (orig.isEmpty()) return@mapIndexedNotNull null
                        (transLines?.getOrNull(idx)?.text ?: line.secondaryText)?.trim()?.takeIf { it.isNotEmpty() } ?: orig
                    }.joinToString("\n").takeIf { it.isNotBlank() }
                }
                hasTranslationAvailable && contentMode == ShareLyricsContentMode.BILINGUAL -> {
                    linesSlice.mapIndexedNotNull { idx, line ->
                        val orig = line.text.trim()
                        if (orig.isEmpty()) return@mapIndexedNotNull null
                        val sec = (transLines?.getOrNull(idx)?.text ?: line.secondaryText)?.trim()
                        if (!sec.isNullOrEmpty() && !sec.equals(orig, ignoreCase = true)) "$orig\n$sec" else orig
                    }.joinToString("\n").takeIf { it.isNotBlank() }
                }
                else -> {
                    linesSlice.map { it.text.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString("\n")
                        .takeIf { it.isNotBlank() }
                }
            }
        } else null
    }
    var includePlainExcerpt by remember(track.id, plainLyricsExcerpt) {
        mutableStateOf(plainLyricsExcerpt != null)
    }

    val effectiveContentMode = if (hasTranslationAvailable) contentMode else ShareLyricsContentMode.ORIGINAL
    val syncedWindow = remember(lyrics, translatedLyrics, syncedRange, effectiveContentMode, syncedLinesExist, effectiveTrackDurationMs) {
        if (syncedLinesExist && lyrics != null) {
            LyricsShareClipCalculator.computeSyncedClipWindow(
                lyrics = lyrics,
                translatedLyrics = translatedLyrics,
                selectedRange = syncedRange,
                trackDurationMs = effectiveTrackDurationMs,
                includeTranslation = effectiveContentMode == ShareLyricsContentMode.BILINGUAL,
                contentMode = effectiveContentMode
            )
        } else null
    }

    val unsyncedWindow = remember(unsyncedStartMs, unsyncedDurationMs, effectiveTrackDurationMs) {
        LyricsShareClipCalculator.computeUnsyncedWindow(
            requestedStartMs = unsyncedStartMs,
            requestedDurationMs = unsyncedDurationMs,
            trackDurationMs = effectiveTrackDurationMs
        )
    }

    val baseStartMs = syncedWindow?.startMs ?: unsyncedWindow.startMs
    val baseEndMs = syncedWindow?.endMs ?: unsyncedWindow.endMs
    val trimMaxTrackMs = maxOf(effectiveTrackDurationMs, baseEndMs)
    var manualStartMs by remember(track.id, baseStartMs, baseEndMs) { mutableLongStateOf(baseStartMs) }
    var manualEndMs by remember(track.id, baseStartMs, baseEndMs) { mutableLongStateOf(baseEndMs) }

    val clipStartMs = if (selectedFormat == ShareOutputFormat.VIDEO_MP4) manualStartMs else baseStartMs
    val clipEndMs = if (selectedFormat == ShareOutputFormat.VIDEO_MP4) manualEndMs else baseEndMs
    val clipDurationMs = (clipEndMs - clipStartMs).coerceAtLeast(1_000L)

    val clipSpec = remember(
        track,
        clipStartMs,
        clipEndMs,
        syncedLinesExist,
        syncedWindow,
        plainLyricsExcerpt,
        includePlainExcerpt,
        effectiveContentMode,
        selectedStyle,
        selectedFormat,
        selectedTextSize,
        selectedResolution,
        selectedFont,
        selectedAlignment,
        lyricsOnlyMode,
        customPhotoUri,
        backgroundBrightness,
        showWatermark,
        accentColor
    ) {
        LyricsShareClipSpec(
            track = track,
            startMs = clipStartMs,
            endMs = clipEndMs,
            isSyncedLyrics = syncedLinesExist && (syncedWindow?.verses?.isNotEmpty() == true),
            verses = syncedWindow?.verses ?: emptyList(),
            plainExcerpt = if (includePlainExcerpt) plainLyricsExcerpt else null,
            includeTranslation = effectiveContentMode == ShareLyricsContentMode.BILINGUAL,
            style = selectedStyle,
            format = selectedFormat,
            dynamicAccentColorInt = accentColor.toArgb(),
            textSize = selectedTextSize,
            videoResolution = selectedResolution,
            contentMode = effectiveContentMode,
            fontChoice = selectedFont,
            alignment = selectedAlignment,
            lyricsOnlyMode = lyricsOnlyMode,
            customPhotoUri = customPhotoUri,
            backgroundBrightness = backgroundBrightness,
            showWatermark = showWatermark && !lyricsOnlyMode
        )
    }

    // Blurred background bitmap preview for Style 3 (API 24+ compatible)
    val blurredPreviewBitmap by produceState<Bitmap?>(initialValue = null, track.id, selectedStyle, customPhotoUri) {
        if (customPhotoUri != null || selectedStyle != ShareCardStyle.BLURRED_ARTWORK) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val art = LyricsShareCardRenderer.loadArtworkBitmap(context, track, maxSizePx = 320)
                ?: return@withContext null
            try {
                LyricsShareCardRenderer.createBlurredBackgroundBitmap(art, 270, 480)
            } finally {
                if (!art.isRecycled) art.recycle()
            }
        }
    }

    val customPhotoPreviewBitmap by produceState<Bitmap?>(initialValue = null, customPhotoUri) {
        val uri = customPhotoUri
        if (uri.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            LyricsShareCardRenderer.loadCustomPhotoBitmap(context, uri, maxSizePx = 540)
        }
    }

    // Isolated loop audio preview player
    var isPreviewPlaying by remember(track.id) { mutableStateOf(true) }
    var previewElapsedMs by remember(track.id, clipStartMs, clipEndMs) { mutableLongStateOf(0L) }

    val previewPlayer = remember(track.id) {
        runCatching {
            if (track.contentUri.isNotBlank()) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(Uri.parse(track.contentUri)))
                    prepare()
                }
            } else null
        }.getOrNull()
    }

    DisposableEffect(previewPlayer) {
        onDispose {
            runCatching { previewPlayer?.stop() }
            runCatching { previewPlayer?.release() }
        }
    }

    // Pause loop preview while exporting so audio decoder resources aren't contended
    val isExportingActive = exportState is ShareExportUiState.Preparing || exportState is ShareExportUiState.Exporting
    LaunchedEffect(isExportingActive) {
        if (isExportingActive) {
            isPreviewPlaying = false
        }
    }

    // Loop & animate [clipStartMs, clipEndMs]
    LaunchedEffect(previewPlayer, clipStartMs, clipEndMs, isPreviewPlaying) {
        if (previewPlayer != null) {
            runCatching {
                previewPlayer.seekTo(clipStartMs)
                previewPlayer.playWhenReady = isPreviewPlaying
            }
        }
        var lastTickTime = System.currentTimeMillis()
        while (isActive) {
            delay(65L)
            val now = System.currentTimeMillis()
            val delta = (now - lastTickTime).coerceIn(0L, 250L)
            lastTickTime = now

            if (!isPreviewPlaying) continue

            val playerPos = previewPlayer?.let { p ->
                runCatching {
                    if (p.isPlaying && p.playbackState == Player.STATE_READY) p.currentPosition else null
                }.getOrNull()
            }

            if (playerPos != null) {
                if (playerPos >= clipEndMs || playerPos < clipStartMs - 300L) {
                    runCatching { previewPlayer.seekTo(clipStartMs) }
                    previewElapsedMs = 0L
                } else {
                    previewElapsedMs = (playerPos - clipStartMs).coerceIn(0L, clipDurationMs)
                }
            } else {
                // Smooth fallback clock when preview player is buffering or in Robolectric test env
                val next = previewElapsedMs + delta
                previewElapsedMs = if (next >= clipDurationMs) 0L else next
            }
        }
    }

    // Keep Ready state visible with Guardar en el dispositivo / Compartir buttons until dismissed or reset.

    val handleDismiss: () -> Unit = {
        if (isExportingActive) {
            onCancelExport()
        }
        onDismiss()
    }
    BackHandler(onBack = handleDismiss)

    val cardHighlightAccent = when (selectedStyle) {
        ShareCardStyle.COPPER_AMBER_DARK -> CopperAmber
        ShareCardStyle.DYNAMIC_ARTWORK, ShareCardStyle.BLURRED_ARTWORK -> accentColor
    }
    val onAccentText = ThemePalette.bestContrastingTextColor(cardHighlightAccent)

    val listState = rememberLazyListState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("lyrics_share_sheet")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = handleDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("share_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar compartir"
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = "Compartir fragmento",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.title} · ${track.artist}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = cardHighlightAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, cardHighlightAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${formatDuration(clipDurationMs)} / 01:30",
                        style = MaterialTheme.typography.labelMedium,
                        color = cardHighlightAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("share_lazy_column"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Live 9:16 Card Preview + Loop Audio Toggle
                item(key = "preview_card") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ShareCardLivePreview(
                            spec = clipSpec,
                            accentColor = cardHighlightAccent,
                            blurredBgBitmap = blurredPreviewBitmap,
                            customPhotoBitmap = customPhotoPreviewBitmap,
                            elapsedMs = previewElapsedMs,
                            isStaticImage = selectedFormat == ShareOutputFormat.IMAGE_PNG
                        )

                        Surface(
                            onClick = { isPreviewPlaying = !isPreviewPlaying },
                            shape = RoundedCornerShape(100.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, cardHighlightAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("share_preview_play_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPreviewPlaying) "Pausar vista previa" else "Reproducir vista previa",
                                    tint = cardHighlightAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isPreviewPlaying) {
                                        "Bucle en vivo · ${formatDuration(clipStartMs)} – ${formatDuration(clipEndMs)}"
                                    } else {
                                        "Pausado · ${formatDuration(clipStartMs)} – ${formatDuration(clipEndMs)}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // 2a. Output Format
                item(key = "format_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Formato de exportación",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShareOutputFormat.entries.forEach { fmt ->
                                val selected = selectedFormat == fmt
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedFormat = fmt },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (fmt == ShareOutputFormat.VIDEO_MP4) {
                                                Icons.Rounded.VideoFile
                                            } else {
                                                Icons.Rounded.Image
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text(fmt.shortLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent,
                                        selectedLeadingIconColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(
                                            if (fmt == ShareOutputFormat.VIDEO_MP4) {
                                                "share_format_mp4"
                                            } else {
                                                "share_format_png"
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                // 2b. Visual Style + Solo letra + Custom Photo
                item(key = "style_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Estilo visual y fondo",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "style_solo_letra") {
                                FilterChip(
                                    selected = lyricsOnlyMode,
                                    onClick = { lyricsOnlyMode = !lyricsOnlyMode },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (lyricsOnlyMode) Icons.Rounded.Check else Icons.Rounded.TextFields,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Solo letra") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent,
                                        selectedLeadingIconColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier.testTag("share_style_lyrics_only")
                                )
                            }
                            items(ShareCardStyle.entries) { style ->
                                val selected = selectedStyle == style && customPhotoUri == null
                                val tag = when (style) {
                                    ShareCardStyle.DYNAMIC_ARTWORK -> "share_style_dynamic"
                                    ShareCardStyle.COPPER_AMBER_DARK -> "share_style_amber"
                                    ShareCardStyle.BLURRED_ARTWORK -> "share_style_blurred"
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        customPhotoUri = null
                                        selectedStyle = style
                                    },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    },
                                    label = { Text(style.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent,
                                        selectedLeadingIconColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier.testTag(tag)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (customPhotoUri != null) cardHighlightAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_pick_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = if (customPhotoUri != null) cardHighlightAccent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (customPhotoUri != null) "Cambiar foto" else "Foto de galería",
                                    maxLines = 1
                                )
                            }
                            if (customPhotoUri != null) {
                                TextButton(
                                    onClick = { customPhotoUri = null },
                                    modifier = Modifier.testTag("share_clear_photo_button")
                                ) {
                                    Text("Quitar foto")
                                }
                            }
                        }

                        if (customPhotoUri != null || lyricsOnlyMode) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Brightness6,
                                            contentDescription = null,
                                            tint = cardHighlightAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Brillo y contraste de fondo",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${(backgroundBrightness * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cardHighlightAccent
                                    )
                                }
                                Slider(
                                    value = backgroundBrightness,
                                    onValueChange = { backgroundBrightness = it },
                                    valueRange = 0.25f..1.0f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = cardHighlightAccent,
                                        activeTrackColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("share_brightness_slider")
                                )
                            }
                        }
                    }
                }

                // 2c. Typography: Size, Font & Alignment + Watermark Toggle
                item(key = "text_size_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Tamaño de letra",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ShareLyricsTextSize.entries) { textSize ->
                                val selected = selectedTextSize == textSize
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedTextSize = textSize },
                                    label = { Text(textSize.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier.testTag("share_text_size_${textSize.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "Tipografía",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ShareLyricsFont.entries) { font ->
                                val selected = selectedFont == font
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedFont = font },
                                    label = {
                                        Text(
                                            text = font.label,
                                            fontFamily = resolveComposeFontFamily(font)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier.testTag("share_font_${font.name.lowercase()}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = selectedAlignment == ShareLyricsAlignment.LEFT,
                                onClick = { selectedAlignment = ShareLyricsAlignment.LEFT },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.FormatAlignLeft,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Izquierda") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                    selectedLabelColor = cardHighlightAccent,
                                    selectedLeadingIconColor = cardHighlightAccent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_align_left")
                            )
                            FilterChip(
                                selected = selectedAlignment == ShareLyricsAlignment.CENTER,
                                onClick = { selectedAlignment = ShareLyricsAlignment.CENTER },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.FormatAlignCenter,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Centrado") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                    selectedLabelColor = cardHighlightAccent,
                                    selectedLeadingIconColor = cardHighlightAccent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_align_center")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mostrar marca de agua",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (lyricsOnlyMode) {
                                        "Oculta automáticamente en modo Solo letra"
                                    } else {
                                        "Muestra \"Davoo Player\" en la parte inferior"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = showWatermark && !lyricsOnlyMode,
                                enabled = !lyricsOnlyMode,
                                onCheckedChange = { showWatermark = it },
                                modifier = Modifier.testTag("share_watermark_switch")
                            )
                        }
                    }
                }

                // 2d. Video Resolution & Manual Video Trim (when MP4 selected)
                if (selectedFormat == ShareOutputFormat.VIDEO_MP4) {
                    item(key = "resolution_selector") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Resolución de video",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ShareVideoResolution.entries.forEach { resolution ->
                                    val selected = selectedResolution == resolution
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedResolution = resolution },
                                        label = {
                                            Text(
                                                text = resolution.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                            selectedLabelColor = cardHighlightAccent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("share_resolution_${resolution.name.lowercase()}")
                                    )
                                }
                            }

                            ManualVideoTrimCard(
                                startMs = manualStartMs,
                                endMs = manualEndMs,
                                baseStartMs = baseStartMs,
                                baseEndMs = baseEndMs,
                                accentColor = cardHighlightAccent,
                                onAdjustStart = { delta ->
                                    val (s, e) = LyricsShareClipCalculator.clampManualVideoTrim(
                                        startMs = manualStartMs + delta,
                                        endMs = manualEndMs,
                                        trackDurationMs = trimMaxTrackMs
                                    )
                                    manualStartMs = s
                                    manualEndMs = e
                                },
                                onAdjustEnd = { delta ->
                                    val (s, e) = LyricsShareClipCalculator.clampManualVideoTrim(
                                        startMs = manualStartMs,
                                        endMs = manualEndMs + delta,
                                        trackDurationMs = trimMaxTrackMs
                                    )
                                    manualStartMs = s
                                    manualEndMs = e
                                },
                                onReset = {
                                    manualStartMs = baseStartMs
                                    manualEndMs = baseEndMs
                                }
                            )
                        }
                    }
                }

                // 2e. Language Selector (Original / Bilingüe / Solo traducción)
                if (hasTranslationAvailable) {
                    item(key = "language_selector") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = cardHighlightAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Idioma de la letra",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(ShareLyricsContentMode.entries) { mode ->
                                    val tag = when (mode) {
                                        ShareLyricsContentMode.ORIGINAL -> "share_lang_original"
                                        ShareLyricsContentMode.BILINGUAL -> "share_lang_bilingual"
                                        ShareLyricsContentMode.TRANSLATION_ONLY -> "share_lang_translation_only"
                                    }
                                    FilterChip(
                                        selected = contentMode == mode,
                                        onClick = { contentMode = mode },
                                        label = { Text(mode.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                            selectedLabelColor = cardHighlightAccent
                                        ),
                                        modifier = Modifier.testTag(tag)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Error feedback if any
                if (exportState is ShareExportUiState.Error) {
                    item(key = "export_error") {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = exportState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // 4. Smart Selector: Synced LRC verses (max 1:30) OR Unsynced 15s-90s time range
                if (syncedLinesExist && lyrics != null) {
                    item(key = "synced_header") {
                        val selectedCount = (syncedRange.last - syncedRange.first + 1).coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Selecciona versos (máx. 1:30)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$selectedCount ${if (selectedCount == 1) "verso" else "versos"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cardHighlightAccent
                                )
                            }
                            if (syncedWindow?.wasClampedToMaxDuration == true) {
                                Text(
                                    text = "Clip ajustado automáticamente al máximo de 1:30 (90 segundos).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val transLines = translatedLyrics?.lines
                    itemsIndexed(
                        items = lyrics.lines,
                        key = { idx, line -> "share_lrc_${idx}_${line.timestampMs}" },
                        contentType = { _, _ -> "share_lrc_line" }
                    ) { idx, line ->
                        val isSyncedLine = line.timestampMs != null && line.text.isNotBlank()
                        if (isSyncedLine) {
                            val isSelected = idx in syncedRange
                            val candidateTranslation = if (hasTranslationAvailable) {
                                (transLines?.getOrNull(idx)?.text ?: line.secondaryText)?.trim()
                            } else null
                            val displayPrimary = if (effectiveContentMode == ShareLyricsContentMode.TRANSLATION_ONLY) {
                                candidateTranslation?.takeIf { it.isNotEmpty() } ?: line.text.trim()
                            } else {
                                line.text.trim()
                            }
                            val translatedLine = if (effectiveContentMode == ShareLyricsContentMode.BILINGUAL) {
                                candidateTranslation?.takeIf {
                                    it.isNotEmpty() && !it.equals(line.text.trim(), ignoreCase = true)
                                }
                            } else null
                            val adjustedTs = LyricsShareClipCalculator.effectiveTimestampMs(
                                line.timestampMs!!,
                                lyrics.offsetMs
                            )

                            Surface(
                                onClick = {
                                    syncedRange = LyricsShareClipCalculator.updateSyncedSelection(
                                        currentRange = syncedRange,
                                        tappedIndex = idx,
                                        lyrics = lyrics,
                                        trackDurationMs = effectiveTrackDurationMs
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    cardHighlightAccent.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        cardHighlightAccent.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("share_lyric_line_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            syncedRange = LyricsShareClipCalculator.updateSyncedSelection(
                                                currentRange = syncedRange,
                                                tappedIndex = idx,
                                                lyrics = lyrics,
                                                trackDurationMs = effectiveTrackDurationMs
                                            )
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayPrimary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (translatedLine != null) {
                                            Text(
                                                text = translatedLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontStyle = FontStyle.Italic,
                                                color = cardHighlightAccent
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatDuration(adjustedTs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "unsynced_range_selector") {
                        UnsyncedClipRangeSelectorCard(
                            trackDurationMs = effectiveTrackDurationMs,
                            startMs = unsyncedWindow.startMs,
                            durationMs = unsyncedWindow.durationMs,
                            accentColor = cardHighlightAccent,
                            hasPlainLyrics = plainLyricsExcerpt != null,
                            includePlainExcerpt = includePlainExcerpt,
                            onTogglePlainExcerpt = { includePlainExcerpt = it },
                            onStartChange = { newStart ->
                                val updated = LyricsShareClipCalculator.computeUnsyncedWindow(
                                    requestedStartMs = newStart,
                                    requestedDurationMs = unsyncedDurationMs,
                                    trackDurationMs = effectiveTrackDurationMs
                                )
                                unsyncedStartMs = updated.startMs
                                unsyncedDurationMs = updated.durationMs
                            },
                            onDurationChange = { newDur ->
                                val updated = LyricsShareClipCalculator.computeUnsyncedWindow(
                                    requestedStartMs = unsyncedStartMs,
                                    requestedDurationMs = newDur,
                                    trackDurationMs = effectiveTrackDurationMs
                                )
                                unsyncedStartMs = updated.startMs
                                unsyncedDurationMs = updated.durationMs
                            }
                        )
                    }
                }
            }

            // Bottom Share / Save CTA
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                when (exportState) {
                    is ShareExportUiState.Ready -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("share_ready_actions_panel"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = cardHighlightAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = savedToDeviceNotice ?: "Listo: ${exportState.fileName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (savedToDeviceNotice != null) cardHighlightAccent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = onResetExport,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("share_reset_ready_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Otro", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = { onSaveToDevice(exportState) },
                                    enabled = !isSavingToDevice,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("share_save_device_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isSavingToDevice) "Guardando…" else "Guardar",
                                        maxLines = 1,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Button(
                                    onClick = { onExportReady(exportState) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cardHighlightAccent,
                                        contentColor = onAccentText
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("share_ready_system_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Compartir",
                                        maxLines = 1,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (exportState is ShareExportUiState.Error) {
                                Text(
                                    text = exportState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onStartExport(clipSpec) },
                                enabled = !isExportingActive,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cardHighlightAccent,
                                    contentColor = onAccentText
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("share_export_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (selectedFormat == ShareOutputFormat.VIDEO_MP4) {
                                        "Exportar Video (.mp4)"
                                    } else {
                                        "Exportar Imagen (.png)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export progress modal overlay
        if (isExportingActive) {
            val progress = (exportState as? ShareExportUiState.Exporting)?.progress ?: 0f
            val stageLabel = (exportState as? ShareExportUiState.Exporting)?.stageLabel
                ?: "Preparando archivo…"

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .clickable(enabled = true, onClick = {})
                    .testTag("share_export_progress_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cardHighlightAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (selectedFormat == ShareOutputFormat.VIDEO_MP4) {
                                "Generando video 9:16…"
                            } else {
                                "Generando tarjeta PNG…"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stageLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            color = cardHighlightAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .testTag("share_export_progress_bar")
                        )
                        Text(
                            text = "${(progress * 100f).roundToInt().coerceIn(0, 100)}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = cardHighlightAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = onCancelExport,
                            modifier = Modifier.testTag("share_cancel_export_button")
                        ) {
                            Text("Cancelar")
                        }
                    }
                }
            }
        }
    }
}

private fun resolveComposeFontFamily(font: ShareLyricsFont): FontFamily {
    return when (font) {
        ShareLyricsFont.SANS -> FontFamily.SansSerif
        ShareLyricsFont.SERIF -> FontFamily.Serif
        ShareLyricsFont.PLUS_JAKARTA -> PlusJakartaFontFamily
        ShareLyricsFont.OUTFIT -> OutfitFontFamily
        ShareLyricsFont.JETBRAINS_MONO -> JetBrainsMonoFontFamily
        ShareLyricsFont.CURSIVE -> FontFamily.Cursive
    }
}

private fun formatDurationDecimal(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val mins = safeMs / 60_000L
    val secs = (safeMs % 60_000L) / 1000L
    val tenths = ((safeMs % 1000L) / 100L)
    return if (tenths == 0L) {
        String.format("%d:%02d", mins, secs)
    } else {
        String.format("%d:%02d.%d", mins, secs, tenths)
    }
}

@Composable
private fun ManualVideoTrimCard(
    startMs: Long,
    endMs: Long,
    baseStartMs: Long,
    baseEndMs: Long,
    accentColor: Color,
    onAdjustStart: (Long) -> Unit,
    onAdjustEnd: (Long) -> Unit,
    onReset: () -> Unit
) {
    val modified = startMs != baseStartMs || endMs != baseEndMs
    val durationMs = (endMs - startMs).coerceAtLeast(1_000L)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("share_video_trim_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Recorte manual (${formatDurationDecimal(durationMs)})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (modified) {
                    TextButton(
                        onClick = onReset,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("share_trim_reset_button")
                    ) {
                        Text("Restablecer", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrimControlColumn(
                    label = "Inicio",
                    valueText = formatDurationDecimal(startMs),
                    accentColor = accentColor,
                    minusTag = "share_trim_start_minus",
                    plusTag = "share_trim_start_plus",
                    onMinus = { onAdjustStart(-500L) },
                    onPlus = { onAdjustStart(500L) },
                    modifier = Modifier.weight(1f)
                )
                TrimControlColumn(
                    label = "Fin",
                    valueText = formatDurationDecimal(endMs),
                    accentColor = accentColor,
                    minusTag = "share_trim_end_minus",
                    plusTag = "share_trim_end_plus",
                    onMinus = { onAdjustEnd(-500L) },
                    onPlus = { onAdjustEnd(500L) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TrimControlColumn(
    label: String,
    valueText: String,
    accentColor: Color,
    minusTag: String,
    plusTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$label · $valueText",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onMinus,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag(minusTag)
                ) {
                    Text("-0.5s", style = MaterialTheme.typography.labelSmall)
                }
                FilledTonalButton(
                    onClick = onPlus,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                        containerColor = accentColor.copy(alpha = 0.2f),
                        contentColor = accentColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag(plusTag)
                ) {
                    Text("+0.5s", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ShareCardLivePreview(
    spec: LyricsShareClipSpec,
    accentColor: Color,
    blurredBgBitmap: Bitmap?,
    customPhotoBitmap: Bitmap?,
    elapsedMs: Long,
    isStaticImage: Boolean
) {
    val cardModifier = Modifier
        .height(264.dp)
        .aspectRatio(9f / 16f)
        .clip(RoundedCornerShape(20.dp))
        .border(
            width = 1.dp,
            color = accentColor.copy(alpha = 0.45f),
            shape = RoundedCornerShape(20.dp)
        )
        .testTag("share_live_preview_card")

    val fontFamily = remember(spec.fontChoice) { resolveComposeFontFamily(spec.fontChoice) }
    val previewAlign = if (spec.alignment == ShareLyricsAlignment.CENTER) TextAlign.Center else TextAlign.Start
    val previewHorizontalAlign = if (spec.alignment == ShareLyricsAlignment.CENTER) Alignment.CenterHorizontally else Alignment.Start
    val brightness = spec.backgroundBrightness.coerceIn(0.25f, 1.0f)

    Box(modifier = cardModifier) {
        // Background style layer
        if (customPhotoBitmap != null && !customPhotoBitmap.isRecycled) {
            Image(
                bitmap = customPhotoBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val scrimAlpha = ((1f - brightness) * 0.72f + 0.16f).coerceIn(0.16f, 0.86f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        } else {
            when (spec.style) {
                ShareCardStyle.DYNAMIC_ARTWORK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(ColorUtils.blendARGB(0xFF0B0D12.toInt(), accentColor.toArgb(), 0.48f)),
                                        Color(ColorUtils.blendARGB(0xFF0B0D12.toInt(), accentColor.toArgb(), 0.24f)),
                                        Color(0xFF080A0E)
                                    )
                                )
                            )
                    )
                }
                ShareCardStyle.COPPER_AMBER_DARK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF1A1410),
                                        Color(0xFF0E0F14),
                                        Color(0xFF08090C)
                                    )
                                )
                            )
                    )
                }
                ShareCardStyle.BLURRED_ARTWORK -> {
                    if (blurredBgBitmap != null && !blurredBgBitmap.isRecycled) {
                        Image(
                            bitmap = blurredBgBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.56f))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Color(ColorUtils.blendARGB(0xFF0B0D12.toInt(), accentColor.toArgb(), 0.28f))
                                )
                        )
                    }
                }
            }
            if (spec.lyricsOnlyMode && brightness < 0.98f) {
                val dimAlpha = ((1f - brightness) * 0.60f).coerceIn(0f, 0.72f)
                if (dimAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = dimAlpha))
                    )
                }
            }
        }

        if (spec.lyricsOnlyMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                PreviewLyricsBody(
                    spec = spec,
                    accentColor = accentColor,
                    elapsedMs = elapsedMs,
                    isStaticImage = isStaticImage,
                    fontFamily = fontFamily,
                    textAlign = previewAlign,
                    horizontalAlignment = previewHorizontalAlign,
                    hasShadow = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            return@Box
        }

        // Inner card container
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = when (spec.style) {
                ShareCardStyle.COPPER_AMBER_DARK -> Color(0xE614151B)
                ShareCardStyle.BLURRED_ARTWORK -> Color(0xBA0F1219)
                ShareCardStyle.DYNAMIC_ARTWORK -> Color(
                    ColorUtils.setAlphaComponent(
                        ColorUtils.blendARGB(0xFF10131C.toInt(), accentColor.toArgb(), 0.20f),
                        215
                    )
                )
            },
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 11.dp, vertical = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioAlbumArtThumbnail(
                        audioUri = spec.track.contentUri,
                        albumArtUri = spec.track.albumArtUri,
                        contentDescription = spec.track.title,
                        cornerRadius = 6.dp,
                        thumbnailSizePx = 128,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.track.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = spec.track.artist,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                // Body
                PreviewLyricsBody(
                    spec = spec,
                    accentColor = accentColor,
                    elapsedMs = elapsedMs,
                    isStaticImage = isStaticImage,
                    fontFamily = fontFamily,
                    textAlign = previewAlign,
                    horizontalAlignment = previewHorizontalAlign,
                    hasShadow = customPhotoBitmap != null && !customPhotoBitmap.isRecycled,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                // Footer progress + optional Davoo Player watermark
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val progress = if (isStaticImage) {
                        0.55f
                    } else {
                        (elapsedMs.toFloat() / spec.clipDurationMs.toFloat()).coerceIn(0f, 1f)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(accentColor)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isStaticImage) {
                                formatDuration(spec.startMs)
                            } else {
                                "${formatDuration(elapsedMs)} / ${formatDuration(spec.clipDurationMs)}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.8.sp),
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        if (spec.showWatermark) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.testTag("share_preview_watermark")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                Text(
                                    text = "Davoo Player",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.85f)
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
private fun PreviewLyricsBody(
    spec: LyricsShareClipSpec,
    accentColor: Color,
    elapsedMs: Long,
    isStaticImage: Boolean,
    fontFamily: FontFamily,
    textAlign: TextAlign,
    horizontalAlignment: Alignment.Horizontal,
    hasShadow: Boolean,
    modifier: Modifier = Modifier
) {
    val textShadow = if (hasShadow) {
        Shadow(color = Color.Black.copy(alpha = 0.65f), blurRadius = 6f)
    } else null

    if (spec.isSyncedLyrics && spec.verses.isNotEmpty()) {
        val absoluteTimeMs = spec.startMs + elapsedMs
        val verseCount = spec.verses.size
        val mode = spec.contentMode
        val showTranslationLine = mode == ShareLyricsContentMode.BILINGUAL &&
            spec.verses.any { !it.secondaryText.isNullOrBlank() }

        fun primaryTextFor(verse: com.example.share.ShareLyricVerse): String {
            return if (mode == ShareLyricsContentMode.TRANSLATION_ONLY) {
                verse.secondaryText?.takeIf { it.isNotBlank() } ?: verse.text
            } else {
                verse.text
            }
        }

        if (isStaticImage) {
            val baseFont = when {
                verseCount <= 3 -> 9.8f
                verseCount <= 6 -> 8.2f
                else -> 6.8f
            }
            val scaledPrimarySp = (baseFont * spec.textSize.multiplier)
                .coerceAtMost(if (verseCount <= 6) 13.5f else 10.2f)
                .sp
            val scaledLineHeightSp = (scaledPrimarySp.value * 1.24f).sp
            val scaledSecondarySp = (scaledPrimarySp.value * 0.75f).coerceAtLeast(5.8f).sp
            Column(
                modifier = modifier.clipToBounds(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = horizontalAlignment
            ) {
                spec.verses.forEach { verse ->
                    Text(
                        text = primaryTextFor(verse),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = scaledPrimarySp,
                            lineHeight = scaledLineHeightSp,
                            fontFamily = fontFamily,
                            shadow = textShadow
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = textAlign,
                        maxLines = if (verseCount <= 6) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (verseCount <= 6) 1.5.dp else 0.75.dp)
                    )
                    if (showTranslationLine && !verse.secondaryText.isNullOrBlank()) {
                        Text(
                            text = verse.secondaryText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = scaledSecondarySp,
                                lineHeight = (scaledSecondarySp.value * 1.2f).sp,
                                fontFamily = fontFamily,
                                shadow = textShadow
                            ),
                            fontStyle = FontStyle.Italic,
                            color = accentColor,
                            textAlign = textAlign,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            val activeIdx = remember(spec.verses, absoluteTimeMs) {
                val exact = spec.verses.indexOfFirst {
                    absoluteTimeMs >= it.startMs && absoluteTimeMs < it.endMs
                }
                if (exact >= 0) exact
                else spec.verses.indexOfLast { absoluteTimeMs >= it.startMs }.coerceAtLeast(0)
            }.coerceIn(0, spec.verses.lastIndex)

            val scrollBaseSp = (if (showTranslationLine) 8.4f else 9.5f) * spec.textSize.multiplier
            val scaledPrimarySp = scrollBaseSp.coerceIn(7.8f, 13.8f).sp
            val scaledLineHeightSp = (scaledPrimarySp.value * 1.22f).sp
            val scaledSecondarySp = (scaledPrimarySp.value * 0.74f).coerceAtLeast(6f).sp

            val itemHeightsPx = remember(spec.verses, scaledPrimarySp, showTranslationLine) {
                IntArray(spec.verses.size)
            }
            var viewportHeightPx by remember { mutableIntStateOf(0) }

            val animatedIndex by animateFloatAsState(
                targetValue = activeIdx.toFloat(),
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "preview_scroll_idx"
            )

            val scrollOffsetPx = remember(animatedIndex, viewportHeightPx, spec.verses.size) {
                if (viewportHeightPx <= 0 || spec.verses.isEmpty()) 0f
                else {
                    val safeCount = spec.verses.size
                    val floorIdx = animatedIndex.toInt().coerceIn(0, safeCount - 1)
                    val ceilIdx = (floorIdx + 1).coerceIn(0, safeCount - 1)
                    val frac = (animatedIndex - floorIdx).coerceIn(0f, 1f)

                    fun centerYOf(idx: Int): Float {
                        var top = 0f
                        for (i in 0 until idx) {
                            top += (itemHeightsPx.getOrNull(i)?.takeIf { it > 0 } ?: 36).toFloat()
                        }
                        val h = (itemHeightsPx.getOrNull(idx)?.takeIf { it > 0 } ?: 36).toFloat()
                        return top + h / 2f
                    }

                    val y0 = centerYOf(floorIdx)
                    val y1 = centerYOf(ceilIdx)
                    val activeCenterY = y0 + (y1 - y0) * frac
                    (viewportHeightPx * 0.48f) - activeCenterY
                }
            }

            Box(
                modifier = modifier
                    .clipToBounds()
                    .onSizeChanged { viewportHeightPx = it.height }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = scrollOffsetPx
                        },
                    horizontalAlignment = horizontalAlignment
                ) {
                    spec.verses.forEachIndexed { idx, verse ->
                        val isCurrent = idx == activeIdx
                        val alpha by animateFloatAsState(
                            targetValue = if (isCurrent) 1f else 0.40f,
                            animationSpec = tween(durationMillis = 280),
                            label = "verse_alpha_$idx"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isCurrent) 1.05f else 1.0f,
                            animationSpec = tween(durationMillis = 280),
                            label = "verse_scale_$idx"
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { sz ->
                                    if (idx in itemHeightsPx.indices) {
                                        itemHeightsPx[idx] = sz.height
                                    }
                                }
                                .padding(vertical = 4.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    transformOrigin = TransformOrigin(
                                        if (spec.alignment == ShareLyricsAlignment.CENTER) 0.5f else 0f,
                                        0.5f
                                    )
                                },
                            horizontalAlignment = horizontalAlignment
                        ) {
                            Text(
                                text = primaryTextFor(verse),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = scaledPrimarySp,
                                    lineHeight = scaledLineHeightSp,
                                    fontFamily = fontFamily,
                                    shadow = textShadow
                                ),
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = Color.White.copy(alpha = alpha),
                                textAlign = textAlign,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (showTranslationLine && !verse.secondaryText.isNullOrBlank()) {
                                Text(
                                    text = verse.secondaryText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = scaledSecondarySp,
                                        lineHeight = (scaledSecondarySp.value * 1.2f).sp,
                                        fontFamily = fontFamily,
                                        shadow = textShadow
                                    ),
                                    fontStyle = FontStyle.Italic,
                                    color = accentColor.copy(alpha = alpha),
                                    textAlign = textAlign,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    } else if (spec.lyricsOnlyMode) {
        val excerpt = spec.plainExcerpt?.takeIf { it.isNotBlank() }
            ?: "${spec.track.title}\n${spec.track.artist}"
        val excerptPreviewSp = (9.5f * spec.textSize.multiplier).coerceAtMost(14.5f).sp
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = excerpt,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = excerptPreviewSp,
                    lineHeight = (excerptPreviewSp.value * 1.3f).sp,
                    fontFamily = fontFamily,
                    shadow = textShadow
                ),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = textAlign,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AudioAlbumArtThumbnail(
                audioUri = spec.track.contentUri,
                albumArtUri = spec.track.albumArtUri,
                contentDescription = spec.track.title,
                cornerRadius = 10.dp,
                thumbnailSizePx = 220,
                modifier = Modifier.size(62.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            PreviewSpectrumBars(
                accentColor = accentColor,
                elapsedMs = elapsedMs
            )
            if (!spec.plainExcerpt.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                val excerptPreviewSp = (7.8f * spec.textSize.multiplier).coerceAtMost(12.2f).sp
                Text(
                    text = spec.plainExcerpt,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = excerptPreviewSp,
                        lineHeight = (excerptPreviewSp.value * 1.28f).sp,
                        fontFamily = fontFamily
                    ),
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = if (spec.alignment == ShareLyricsAlignment.LEFT) TextAlign.Start else TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PreviewSpectrumBars(
    accentColor: Color,
    elapsedMs: Long
) {
    val barCount = 14
    val center = (barCount - 1) / 2.0
    val timeSec = elapsedMs / 1000.0
    Row(
        modifier = Modifier.height(26.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val env = (1f - (abs(i - center) / center).toFloat() * 0.48f).coerceIn(0.35f, 1f)
            val w1 = sin(timeSec * 5.2 + i * 0.6)
            val w2 = cos(timeSec * 3.4 - i * 0.85)
            val level = (0.48 + 0.32 * w1 + 0.20 * w2).toFloat().coerceIn(0.2f, 1f)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(24.dp)
                    .graphicsLayer {
                        scaleY = (level * env).coerceIn(0.18f, 1f)
                    }
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor.copy(alpha = 0.85f))
            )
        }
    }
}

@Composable
private fun UnsyncedClipRangeSelectorCard(
    trackDurationMs: Long,
    startMs: Long,
    durationMs: Long,
    accentColor: Color,
    hasPlainLyrics: Boolean,
    includePlainExcerpt: Boolean,
    onTogglePlainExcerpt: (Boolean) -> Unit,
    onStartChange: (Long) -> Unit,
    onDurationChange: (Long) -> Unit
) {
    val minDurSec = (minOf(LyricsShareClipCalculator.MIN_UNSYNCED_DURATION_MS, trackDurationMs) / 1000L).coerceAtLeast(1L)
    val maxDurSec = (minOf(LyricsShareClipCalculator.MAX_CLIP_DURATION_MS, trackDurationMs) / 1000L).coerceAtLeast(minDurSec)
    val maxStartMs = (trackDurationMs - durationMs).coerceAtLeast(1L)

    var sliderStartFraction by remember(startMs, maxStartMs) {
        mutableFloatStateOf((startMs.toFloat() / maxStartMs.toFloat()).coerceIn(0f, 1f))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unsynced_range_selector_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Selector de fragmento (15s – 1:30)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Inicio ${formatDuration(startMs)} · Fin ${formatDuration(startMs + durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Posición en la canción",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = sliderStartFraction,
                    onValueChange = { frac ->
                        sliderStartFraction = frac
                        onStartChange((frac * maxStartMs).toLong())
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_unsynced_start_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0:00", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDuration(trackDurationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Duración del clip: ${formatDuration(durationMs)} (máx. 1:30)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val durationOptions = listOf(15L, 30L, 45L, 60L, 90L)
                    .map { rawSec -> rawSec to rawSec.coerceIn(minDurSec, maxDurSec) }
                    .distinctBy { it.second }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(durationOptions) { (rawSec, clampedSec) ->
                        val selected = abs((durationMs / 1000L) - clampedSec) <= 1L
                        val labelText = if (clampedSec >= 60L) {
                            formatDuration(clampedSec * 1000L)
                        } else {
                            "${clampedSec}s"
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onDurationChange(clampedSec * 1000L) },
                            label = { Text(labelText) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.22f),
                                selectedLabelColor = accentColor
                            ),
                            modifier = Modifier.testTag("share_unsynced_dur_${rawSec}s")
                        )
                    }
                }
            }

            if (hasPlainLyrics) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mostrar extracto de letra en la tarjeta",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = includePlainExcerpt,
                        onCheckedChange = onTogglePlainExcerpt
                    )
                }
            }
        }
    }
}
