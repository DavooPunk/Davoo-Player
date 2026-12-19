@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.components

import androidx.compose.foundation.basicMarquee

import com.example.R
import androidx.compose.ui.res.stringResource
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop169
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ViewAgenda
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
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.lerp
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
import com.example.share.ShareCardTemplate
import com.example.share.ShareExportUiState
import com.example.share.ShareLyricVerse
import com.example.share.ShareLyricsAlignment
import com.example.share.ShareLyricsContentMode
import com.example.share.ShareLyricsFont
import com.example.share.ShareLyricsTextSize
import com.example.share.ShareOrientation
import com.example.share.ShareOutputFormat
import com.example.share.ShareVideoResolution
import com.example.ui.theme.ArtworkColorExtractor
import com.example.ui.theme.ArtworkDynamicColors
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
    onResetExport: () -> Unit = {},
    initialOrientation: ShareOrientation = ShareOrientation.PORTRAIT,
    initialTemplate: ShareCardTemplate = ShareCardTemplate.LYRICS_MENU
) {
    val context = LocalContext.current
    val isLossless = track.format == AudioFormat.FLAC || track.format == AudioFormat.WAV
    val baseAccent = if (isLossless) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    val fallbackColor = dynamicAccentColor ?: baseAccent
    var extractedColors by remember(
        track.id,
        track.albumId,
        track.album,
        track.albumArtUri,
        dynamicArtworkColorsEnabled,
        fallbackColor
    ) {
        mutableStateOf(
            if (dynamicArtworkColorsEnabled) {
                ArtworkColorExtractor.peekCachedDynamicColors(
                    audioUri = track.contentUri,
                    albumArtUri = track.albumArtUri,
                    fallbackColor = fallbackColor,
                    albumId = track.albumId,
                    album = track.album,
                    albumArtist = track.albumArtist,
                    artist = track.artist
                )
            } else {
                null
            }
        )
    }
    LaunchedEffect(
        track.id,
        track.albumId,
        track.album,
        track.albumArtist,
        track.artist,
        track.albumArtUri,
        dynamicArtworkColorsEnabled,
        fallbackColor
    ) {
        extractedColors = if (dynamicArtworkColorsEnabled) {
            ArtworkColorExtractor.extractDynamicColors(
                context = context,
                audioUri = track.contentUri,
                albumArtUri = track.albumArtUri,
                fallbackColor = fallbackColor,
                albumId = track.albumId,
                album = track.album,
                albumArtist = track.albumArtist,
                artist = track.artist
            )
        } else {
            null
        }
    }

    val resolvedAccentTarget = if (dynamicArtworkColorsEnabled) {
        extractedColors?.accentColor ?: dynamicAccentColor ?: baseAccent
    } else {
        baseAccent
    }
    val accentColor by animateColorAsState(
        targetValue = resolvedAccentTarget,
        animationSpec = tween(durationMillis = 400),
        label = "share_accent_color"
    )
    val dynamicBackdropColor = if (dynamicArtworkColorsEnabled) {
        extractedColors?.backdropBaseColor ?: lerp(Color(0xFF0C0E13), accentColor, 0.22f)
    } else {
        null
    }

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
    var selectedOrientation by remember(track.id, initialOrientation) { mutableStateOf(initialOrientation) }
    var selectedTemplate by remember(track.id, initialTemplate) { mutableStateOf(initialTemplate) }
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

    val effectiveSyncedVerses = remember(
        lyrics,
        translatedLyrics,
        syncedLinesExist,
        syncedWindow,
        clipStartMs,
        clipEndMs,
        baseStartMs,
        baseEndMs,
        effectiveContentMode,
        effectiveTrackDurationMs
    ) {
        if (!syncedLinesExist || lyrics == null) {
            emptyList()
        } else if (clipStartMs == baseStartMs && clipEndMs == baseEndMs) {
            syncedWindow?.verses ?: emptyList()
        } else {
            val offset = lyrics.offsetMs
            val syncedIndices = lyrics.lines.indices.filter { idx ->
                val line = lyrics.lines[idx]
                line.timestampMs != null && line.text.isNotBlank()
            }
            val inTrimIndices = syncedIndices.filter { idx ->
                val rawTs = lyrics.lines[idx].timestampMs ?: return@filter false
                val ts = LyricsShareClipCalculator.effectiveTimestampMs(rawTs, offset)
                val nextIdxPos = syncedIndices.indexOf(idx)
                val nextRawTs = syncedIndices.getOrNull(nextIdxPos + 1)?.let { nIdx ->
                    lyrics.lines[nIdx].timestampMs
                }
                val nextTs = nextRawTs?.let {
                    LyricsShareClipCalculator.effectiveTimestampMs(it, offset)
                } ?: (ts + LyricsShareClipCalculator.EOF_FALLBACK_LINE_MS).coerceAtMost(effectiveTrackDurationMs)
                nextTs > clipStartMs && ts < clipEndMs
            }
            if (inTrimIndices.isEmpty()) {
                syncedWindow?.verses ?: emptyList()
            } else {
                val trimRange = inTrimIndices.first()..inTrimIndices.last()
                LyricsShareClipCalculator.computeSyncedClipWindow(
                    lyrics = lyrics,
                    translatedLyrics = translatedLyrics,
                    selectedRange = trimRange,
                    trackDurationMs = maxOf(effectiveTrackDurationMs, clipEndMs),
                    includeTranslation = effectiveContentMode == ShareLyricsContentMode.BILINGUAL,
                    contentMode = effectiveContentMode
                ).verses
            }
        }
    }

    val clipSpec = remember(
        track,
        clipStartMs,
        clipEndMs,
        syncedLinesExist,
        effectiveSyncedVerses,
        plainLyricsExcerpt,
        includePlainExcerpt,
        effectiveContentMode,
        selectedStyle,
        selectedFormat,
        selectedOrientation,
        selectedTemplate,
        selectedTextSize,
        selectedResolution,
        selectedFont,
        selectedAlignment,
        lyricsOnlyMode,
        customPhotoUri,
        backgroundBrightness,
        showWatermark,
        accentColor,
        dynamicBackdropColor
    ) {
        LyricsShareClipSpec(
            track = track,
            startMs = clipStartMs,
            endMs = clipEndMs,
            isSyncedLyrics = syncedLinesExist && effectiveSyncedVerses.isNotEmpty(),
            verses = effectiveSyncedVerses,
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
            showWatermark = showWatermark && !lyricsOnlyMode,
            orientation = selectedOrientation,
            template = selectedTemplate,
            dynamicBackdropColorInt = dynamicBackdropColor?.toArgb()
        )
    }

    // Blurred background bitmap preview for Style 3 (API 24+ compatible)
    val blurredPreviewBitmap by produceState<Bitmap?>(
        initialValue = null,
        track.id,
        selectedStyle,
        customPhotoUri,
        selectedOrientation
    ) {
        if (customPhotoUri != null || selectedStyle != ShareCardStyle.BLURRED_ARTWORK) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val art = LyricsShareCardRenderer.loadArtworkBitmap(context, track, maxSizePx = 320)
                ?: return@withContext null
            try {
                val bw = if (selectedOrientation == ShareOrientation.LANDSCAPE) 480 else 270
                val bh = if (selectedOrientation == ShareOrientation.LANDSCAPE) 270 else 480
                LyricsShareCardRenderer.createBlurredBackgroundBitmap(art, bw, bh)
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
    var previewElapsedMs by remember(track.id) { mutableLongStateOf(0L) }
    var trackedPreviewStartMs by remember(track.id) { mutableLongStateOf(clipStartMs) }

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

    // Loop & animate [clipStartMs, clipEndMs] without resetting elapsed playback when lines change
    LaunchedEffect(previewPlayer, clipStartMs, clipEndMs, isPreviewPlaying) {
        val preservedElapsed = LyricsShareClipCalculator.preserveElapsedAcrossRangeChange(
            previousElapsedMs = previewElapsedMs,
            previousStartMs = trackedPreviewStartMs,
            newStartMs = clipStartMs,
            newEndMs = clipEndMs
        )
        if (preservedElapsed != previewElapsedMs) {
            previewElapsedMs = preservedElapsed
        }
        trackedPreviewStartMs = clipStartMs

        if (previewPlayer != null) {
            runCatching {
                val targetAbs = clipStartMs + preservedElapsed
                val currentPos = previewPlayer.currentPosition
                if (abs(currentPos - targetAbs) > 450L) {
                    previewPlayer.seekTo(targetAbs)
                }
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
                        contentDescription = stringResource(R.string.label_close_share)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_share_clip),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = stringResource(R.string.label_current_track_line, track.title, track.artist),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.basicMarquee()
                    )
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = cardHighlightAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, cardHighlightAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(R.string.label_clip_counter, formatDuration(clipDurationMs)),
                        style = MaterialTheme.typography.labelMedium,
                        color = cardHighlightAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isWideLandscapeSheet = maxWidth > maxHeight && maxWidth >= 560.dp

                val previewSection: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ShareCardLivePreview(
                            spec = clipSpec,
                            accentColor = cardHighlightAccent,
                            backdropBaseColor = dynamicBackdropColor,
                            blurredBgBitmap = blurredPreviewBitmap,
                            customPhotoBitmap = customPhotoPreviewBitmap,
                            elapsedMsProvider = { previewElapsedMs },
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
                                    contentDescription = stringResource(
                                        if (isPreviewPlaying) R.string.action_pause_preview
                                        else R.string.action_play_preview
                                    ),
                                    tint = cardHighlightAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isPreviewPlaying) {
                                        stringResource(
                                            R.string.label_preview_playing_time,
                                            formatDurationDecimal(clipStartMs + previewElapsedMs)
                                        )
                                    } else {
                                        stringResource(
                                            R.string.label_preview_paused_time,
                                            formatDurationDecimal(clipStartMs + previewElapsedMs)
                                        )
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (selectedFormat == ShareOutputFormat.VIDEO_MP4 && clipDurationMs > 1_000L) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Slider(
                                    value = previewElapsedMs.coerceIn(0L, clipDurationMs).toFloat(),
                                    onValueChange = { targetElapsed ->
                                        val clamped = targetElapsed.toLong().coerceIn(0L, clipDurationMs)
                                        previewElapsedMs = clamped
                                        runCatching {
                                            previewPlayer?.seekTo(clipStartMs + clamped)
                                        }
                                    },
                                    valueRange = 0f..clipDurationMs.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = cardHighlightAccent,
                                        activeTrackColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("share_preview_scrub_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatDurationDecimal(clipStartMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.label_elapsed_duration,
                                            formatDurationDecimal(clipStartMs + previewElapsedMs),
                                            formatDurationDecimal(clipEndMs)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cardHighlightAccent,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = formatDurationDecimal(clipEndMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                @Composable
                fun ControlsColumn(modifier: Modifier) {
                    LazyColumn(
                        state = listState,
                        modifier = modifier.testTag("share_lazy_column"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!isWideLandscapeSheet) {
                            item(key = "preview_card") {
                                previewSection()
                            }
                        }

                // 2a. Output Format
                item(key = "format_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_export_format),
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
                                    label = { Text(stringResource(fmt.shortLabelRes)) },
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

                // 2a-bis. Template & Orientation (Vertical 9:16 vs Horizontal 16:9 / Horizontal Player split)
                item(key = "template_orientation_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_layout_orientation),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShareCardTemplate.entries.forEach { tmpl ->
                                val selected = selectedTemplate == tmpl && !lyricsOnlyMode
                                val tag = when (tmpl) {
                                    ShareCardTemplate.LYRICS_MENU -> "share_template_lyrics_menu"
                                    ShareCardTemplate.LANDSCAPE_PLAYER -> "share_template_landscape_player"
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        lyricsOnlyMode = false
                                        selectedTemplate = tmpl
                                        if (tmpl == ShareCardTemplate.LANDSCAPE_PLAYER) {
                                            selectedOrientation = ShareOrientation.LANDSCAPE
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (tmpl == ShareCardTemplate.LANDSCAPE_PLAYER) {
                                                Icons.Rounded.Splitscreen
                                            } else {
                                                Icons.Rounded.ViewAgenda
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tmpl.shortLabelRes),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.basicMarquee()
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent,
                                        selectedLeadingIconColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(tag)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShareOrientation.entries.forEach { orient ->
                                val selected = selectedOrientation == orient
                                val tag = when (orient) {
                                    ShareOrientation.PORTRAIT -> "share_orientation_portrait"
                                    ShareOrientation.LANDSCAPE -> "share_orientation_landscape"
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedOrientation = orient },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (orient == ShareOrientation.LANDSCAPE) {
                                                Icons.Rounded.Crop169
                                            } else {
                                                Icons.Rounded.CropPortrait
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(orient.shortLabelRes),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.basicMarquee()
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent,
                                        selectedLeadingIconColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(tag)
                                )
                            }
                        }
                    }
                }

                // 2b. Visual Style + Solo letra + Custom Photo
                item(key = "style_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_visual_style_background),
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
                                    label = { Text(stringResource(R.string.label_only_lyrics)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent,
                                        selectedLeadingIconColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier.testTag("share_style_lyrics_only")
                                )
                            }
                            items(
                                items = ShareCardStyle.entries,
                                key = { it.name },
                                contentType = { "share_card_style" }
                            ) { style ->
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
                                    label = { Text(stringResource(style.labelRes)) },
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
                                    text = stringResource(
                                        if (customPhotoUri != null) R.string.label_change_photo
                                        else R.string.label_gallery_photo
                                    ),
                                    maxLines = 1
                                )
                            }
                            if (customPhotoUri != null) {
                                TextButton(
                                    onClick = { customPhotoUri = null },
                                    modifier = Modifier.testTag("share_clear_photo_button")
                                ) {
                                    Text(stringResource(R.string.action_remove_photo))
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
                                            text = stringResource(R.string.label_brightness_contrast),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.label_percent_value,
                                            (backgroundBrightness * 100f).roundToInt()
                                        ),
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
                            text = stringResource(R.string.label_font_size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = ShareLyricsTextSize.entries,
                                key = { it.name },
                                contentType = { "share_text_size" }
                            ) { textSize ->
                                val selected = selectedTextSize == textSize
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedTextSize = textSize },
                                    label = { Text(stringResource(textSize.labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cardHighlightAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = cardHighlightAccent
                                    ),
                                    modifier = Modifier.testTag("share_text_size_${textSize.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.label_typeface),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = ShareLyricsFont.entries,
                                key = { it.name },
                                contentType = { "share_lyrics_font" }
                            ) { font ->
                                val selected = selectedFont == font
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedFont = font },
                                    label = {
                                        Text(
                                            text = stringResource(font.labelRes),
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
                                label = { Text(stringResource(R.string.label_left)) },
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
                                label = { Text(stringResource(R.string.label_center)) },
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
                                    text = stringResource(R.string.label_show_watermark),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (lyricsOnlyMode) {
                                        stringResource(R.string.label_watermark_hidden_lyrics_only)
                                    } else {
                                        stringResource(R.string.label_watermark_shown)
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
                                text = stringResource(R.string.label_video_resolution),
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
                                                text = stringResource(resolution.labelRes),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.basicMarquee()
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
                                maxTrackMs = trimMaxTrackMs,
                                accentColor = cardHighlightAccent,
                                onRangeChange = { reqStart, reqEnd ->
                                    val (s, e) = LyricsShareClipCalculator.clampTrimRangeFromSlider(
                                        previousStartMs = manualStartMs,
                                        previousEndMs = manualEndMs,
                                        requestedStartMs = reqStart,
                                        requestedEndMs = reqEnd,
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
                                    text = stringResource(R.string.label_lyrics_language),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    items = ShareLyricsContentMode.entries,
                                    key = { it.name },
                                    contentType = { "share_content_mode" }
                                ) { mode ->
                                    val tag = when (mode) {
                                        ShareLyricsContentMode.ORIGINAL -> "share_lang_original"
                                        ShareLyricsContentMode.BILINGUAL -> "share_lang_bilingual"
                                        ShareLyricsContentMode.TRANSLATION_ONLY -> "share_lang_translation_only"
                                    }
                                    FilterChip(
                                        selected = contentMode == mode,
                                        onClick = { contentMode = mode },
                                        label = { Text(stringResource(mode.labelRes)) },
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
                                    text = stringResource(R.string.label_choose_verses),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(
                                        if (selectedCount == 1) R.string.label_selected_verse
                                        else R.string.label_selected_verses,
                                        selectedCount
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cardHighlightAccent
                                )
                            }
                            if (syncedWindow?.wasClampedToMaxDuration == true) {
                                Text(
                                    text = stringResource(R.string.label_auto_clip_limit),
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
                        val rawTimestampMs = line.timestampMs
                        if (rawTimestampMs != null && line.text.isNotBlank()) {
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
                                rawTimestampMs,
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
            }

                if (isWideLandscapeSheet) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            previewSection()
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        ControlsColumn(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    ControlsColumn(modifier = Modifier.fillMaxSize())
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
                                        text = savedToDeviceNotice ?: stringResource(
                                            R.string.label_export_ready_filename,
                                            exportState.fileName
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (savedToDeviceNotice != null) cardHighlightAccent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.basicMarquee()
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
                                    Text(stringResource(R.string.label_other), style = MaterialTheme.typography.labelSmall)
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
                                        text = if (isSavingToDevice) {
                                            stringResource(R.string.label_save_in_progress)
                                        } else {
                                            stringResource(R.string.action_save)
                                        },
                                        maxLines = 1,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.basicMarquee()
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
                                        text = stringResource(R.string.action_share),
                                        maxLines = 1,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.basicMarquee()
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
                                    softWrap = true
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
                                        stringResource(R.string.action_export_video)
                                    } else {
                                        stringResource(R.string.action_export_image)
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
                ?: stringResource(R.string.label_preparing_file)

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
                                if (selectedOrientation == ShareOrientation.LANDSCAPE) {
                                    stringResource(R.string.label_generating_video_landscape)
                                } else {
                                    stringResource(R.string.label_generating_video_portrait)
                                }
                            } else {
                                stringResource(R.string.label_generating_png_card)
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
                            text = stringResource(
                                R.string.label_percent_value,
                                (progress * 100f).roundToInt().coerceIn(0, 100)
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = cardHighlightAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = onCancelExport,
                            modifier = Modifier.testTag("share_cancel_export_button")
                        ) {
                            Text(stringResource(R.string.action_cancel))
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
    maxTrackMs: Long,
    accentColor: Color,
    onRangeChange: (Long, Long) -> Unit,
    onReset: () -> Unit
) {
    val modified = startMs != baseStartMs || endMs != baseEndMs
    val durationMs = (endMs - startMs).coerceAtLeast(1_000L)
    val safeMaxTrackMs = maxOf(maxTrackMs, endMs, 2_000L)
    val sliderValues = remember(startMs, endMs, safeMaxTrackMs) {
        startMs.coerceIn(0L, safeMaxTrackMs).toFloat()..endMs.coerceIn(0L, safeMaxTrackMs).toFloat()
    }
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        text = stringResource(R.string.label_manual_crop, formatDurationDecimal(durationMs)),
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
                        Text(stringResource(R.string.action_reset), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            RangeSlider(
                value = sliderValues,
                onValueChange = { range ->
                    onRangeChange(range.start.toLong(), range.endInclusive.toLong())
                },
                valueRange = 0f..safeMaxTrackMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = accentColor.copy(alpha = 0.2f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_trim_range_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_clip_start, formatDurationDecimal(startMs)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("share_trim_start_label")
                )
                Text(
                    text = stringResource(R.string.label_clip_end, formatDurationDecimal(endMs)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("share_trim_end_label")
                )
            }
        }
    }
}

@Composable
private fun ShareCardLivePreview(
    spec: LyricsShareClipSpec,
    accentColor: Color,
    backdropBaseColor: Color?,
    blurredBgBitmap: Bitmap?,
    customPhotoBitmap: Bitmap?,
    elapsedMsProvider: () -> Long,
    isStaticImage: Boolean
) {
    val isLandscape = spec.orientation == ShareOrientation.LANDSCAPE
    val isSplit = !spec.lyricsOnlyMode && (isLandscape || spec.template == ShareCardTemplate.LANDSCAPE_PLAYER)

    val cardModifier = if (isLandscape) {
        Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(16f / 9f)
    } else {
        Modifier
            .height(268.dp)
            .aspectRatio(9f / 16f)
    }
        .clip(RoundedCornerShape(18.dp))
        .border(
            width = 1.dp,
            color = accentColor.copy(alpha = 0.45f),
            shape = RoundedCornerShape(18.dp)
        )
        .testTag("share_live_preview_card")

    val fontFamily = remember(spec.fontChoice) { resolveComposeFontFamily(spec.fontChoice) }
    val previewAlign = if (spec.alignment == ShareLyricsAlignment.CENTER) TextAlign.Center else TextAlign.Start
    val previewHorizontalAlign = if (spec.alignment == ShareLyricsAlignment.CENTER) Alignment.CenterHorizontally else Alignment.Start
    val brightness = spec.backgroundBrightness.coerceIn(0.25f, 1.0f)

    // Match rememberLyricsAdaptivePalette colors cleanly
    val baseBackdrop = backdropBaseColor ?: lerp(Color(0xFF0C0E13), accentColor, 0.22f)
    val sheetTopGlow = lerp(baseBackdrop, accentColor, 0.24f)
    val sheetBottomBg = lerp(Color(0xFF080A0F), baseBackdrop, 0.55f)
    val brightAccentText = lerp(accentColor, Color.White, 0.28f)
    val hasCustomPhoto = customPhotoBitmap != null && !customPhotoBitmap.isRecycled

    Box(modifier = cardModifier) {
        // 1. Background style layer (isolated from 65ms timer recompositions)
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
                                Brush.verticalGradient(listOf(sheetTopGlow, baseBackdrop, sheetBottomBg))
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
                                        Color(0xFF171310),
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
                                    Color(ColorUtils.blendARGB(0xFF0B0D12.toInt(), accentColor.toArgb(), 0.26f))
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

        // 2. Solo letra mode
        if (spec.lyricsOnlyMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isLandscape) 20.dp else 14.dp, vertical = if (isLandscape) 14.dp else 20.dp),
                contentAlignment = Alignment.Center
            ) {
                PreviewLyricsBody(
                    spec = spec,
                    accentColor = accentColor,
                    brightAccentText = brightAccentText,
                    elapsedMsProvider = elapsedMsProvider,
                    isStaticImage = isStaticImage,
                    fontFamily = fontFamily,
                    textAlign = previewAlign,
                    horizontalAlignment = previewHorizontalAlign,
                    hasShadow = true,
                    isCompactSplit = isLandscape,
                    showUnsyncedArtwork = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
            return@Box
        }

        // 3. Horizontal Player Split layout (16:9 full-bleed split OR 9:16 split card)
        if (isSplit) {
            val splitContent: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isLandscape) 14.dp else 8.dp, vertical = if (isLandscape) 10.dp else 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 12.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left pane matching landscape_lyrics_split_layout
                    Column(
                        modifier = Modifier
                            .weight(0.40f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AudioAlbumArtThumbnail(
                            audioUri = spec.track.contentUri,
                            albumArtUri = spec.track.albumArtUri,
                            contentDescription = spec.track.title,
                            cornerRadius = 8.dp,
                            thumbnailSizePx = 192,
                            modifier = Modifier
                                .size(if (isLandscape) 68.dp else 44.dp)
                                .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 4.dp))
                        Text(
                            text = spec.track.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = if (isLandscape) 9.sp else 7.5.sp,
                                lineHeight = if (isLandscape) 10.5.sp else 9.sp
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            softWrap = true
                        )
                        Text(
                            text = spec.track.artist,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (isLandscape) 7.sp else 6.sp
                            ),
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.basicMarquee()
                        )
                        Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 4.dp))
                        PreviewFooterProgress(
                            spec = spec,
                            accentColor = accentColor,
                            elapsedMsProvider = elapsedMsProvider,
                            isStaticImage = isStaticImage,
                            compact = true
                        )
                    }

                    VerticalDivider(
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 6.dp)
                    )

                    // Right pane: SyncedLyricsList-faithful lyrics body
                    PreviewLyricsBody(
                        spec = spec,
                        accentColor = accentColor,
                        brightAccentText = brightAccentText,
                        elapsedMsProvider = elapsedMsProvider,
                        isStaticImage = isStaticImage,
                        fontFamily = fontFamily,
                        textAlign = previewAlign,
                        horizontalAlignment = previewHorizontalAlign,
                        hasShadow = hasCustomPhoto,
                        isCompactSplit = true,
                        showUnsyncedArtwork = false,
                        modifier = Modifier
                            .weight(0.60f)
                            .fillMaxHeight()
                    )
                }
            }

            if (isLandscape) {
                splitContent()
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xAA0E121B),
                        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.36f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .aspectRatio(1.42f)
                    ) {
                        splitContent()
                    }
                }
            }
            return@Box
        }

        // 4. Portrait LYRICS_MENU (faithful to LyricsBottomSheet)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (hasCustomPhoto || spec.style == ShareCardStyle.BLURRED_ARTWORK) {
                        Modifier
                            .padding(8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x940B0D14))
                    } else {
                        Modifier
                    }
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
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
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.track.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp, lineHeight = 10.5.sp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.basicMarquee()
                        )
                        Text(
                            text = spec.track.artist,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.basicMarquee()
                        )
                    }
                }

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                PreviewLyricsBody(
                    spec = spec,
                    accentColor = accentColor,
                    brightAccentText = brightAccentText,
                    elapsedMsProvider = elapsedMsProvider,
                    isStaticImage = isStaticImage,
                    fontFamily = fontFamily,
                    textAlign = previewAlign,
                    horizontalAlignment = previewHorizontalAlign,
                    hasShadow = hasCustomPhoto,
                    isCompactSplit = false,
                    showUnsyncedArtwork = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                PreviewFooterProgress(
                    spec = spec,
                    accentColor = accentColor,
                    elapsedMsProvider = elapsedMsProvider,
                    isStaticImage = isStaticImage,
                    compact = false
                )
            }
        }
    }
}

@Composable
private fun PreviewFooterProgress(
    spec: LyricsShareClipSpec,
    accentColor: Color,
    elapsedMsProvider: () -> Long,
    isStaticImage: Boolean,
    compact: Boolean
) {
    val elapsedMs = if (isStaticImage) 0L else elapsedMsProvider()
    val progress = if (isStaticImage) {
        0.55f
    } else {
        (elapsedMs.toFloat() / spec.clipDurationMs.toFloat()).coerceIn(0f, 1f)
    }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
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
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 5.5.sp else 6.5.sp),
                color = Color.White.copy(alpha = 0.65f)
            )
            if (spec.showWatermark) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                    modifier = Modifier.testTag("share_preview_watermark")
                ) {
                    Box(
                        modifier = Modifier
                            .size(3.5.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 5.8.sp else 6.8.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewLyricsBody(
    spec: LyricsShareClipSpec,
    accentColor: Color,
    brightAccentText: Color,
    elapsedMsProvider: () -> Long,
    isStaticImage: Boolean,
    fontFamily: FontFamily,
    textAlign: TextAlign,
    horizontalAlignment: Alignment.Horizontal,
    hasShadow: Boolean,
    isCompactSplit: Boolean,
    showUnsyncedArtwork: Boolean,
    modifier: Modifier = Modifier
) {
    val textShadow = if (hasShadow) {
        Shadow(color = Color.Black.copy(alpha = 0.65f), blurRadius = 6f)
    } else null
    val elapsedMs = if (isStaticImage) 0L else elapsedMsProvider()

    if (spec.isSyncedLyrics && spec.verses.isNotEmpty()) {
        val absoluteTimeMs = spec.startMs + elapsedMs
        val verseCount = spec.verses.size
        val mode = spec.contentMode
        val showTranslationLine = mode == ShareLyricsContentMode.BILINGUAL &&
            spec.verses.any { !it.secondaryText.isNullOrBlank() }

        fun primaryTextFor(verse: ShareLyricVerse): String {
            return if (mode == ShareLyricsContentMode.TRANSLATION_ONLY) {
                verse.secondaryText?.takeIf { it.isNotBlank() } ?: verse.text
            } else {
                verse.text
            }
        }

        val splitMultiplier = if (isCompactSplit) 0.90f else 1.0f

        if (isStaticImage) {
            BoxWithConstraints(modifier = modifier.clipToBounds()) {
                val totalCharCount = remember(spec.verses, mode, showTranslationLine) {
                    spec.verses.sumOf { v ->
                        primaryTextFor(v).length +
                            if (showTranslationLine) (v.secondaryText?.length ?: 0) else 0
                    }
                }
                val fit = remember(
                    verseCount,
                    totalCharCount,
                    maxHeight,
                    maxWidth,
                    showTranslationLine,
                    spec.textSize.multiplier,
                    isCompactSplit
                ) {
                    LyricsShareClipCalculator.computePreviewLyricsFit(
                        verseCount = verseCount,
                        totalCharCount = totalCharCount,
                        availableHeightDp = maxHeight.value,
                        availableWidthDp = maxWidth.value,
                        showTranslationLine = showTranslationLine,
                        textSizeMultiplier = spec.textSize.multiplier,
                        isCompactSplit = isCompactSplit,
                        isStaticImage = true
                    )
                }
                val scaledPrimarySp = fit.primaryFontSp.sp
                val scaledLineHeightSp = fit.lineHeightSp.sp
                val scaledSecondarySp = fit.secondaryFontSp.sp
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (fit.fitsWithoutScrolling) Modifier else Modifier.verticalScroll(scrollState)
                        )
                        .testTag("share_preview_static_lyrics_column"),
                    verticalArrangement = if (fit.fitsWithoutScrolling) Arrangement.Center else Arrangement.Top,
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
                            maxLines = fit.maxLinesPerVerse,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = fit.verticalPaddingDp.dp)
                        )
                        if (showTranslationLine && !verse.secondaryText.isNullOrBlank()) {
                            Text(
                                text = verse.secondaryText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = scaledSecondarySp,
                                    lineHeight = (scaledSecondarySp.value * 1.18f).sp,
                                    fontFamily = fontFamily,
                                    shadow = textShadow
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = brightAccentText,
                                textAlign = textAlign,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.fillMaxWidth().basicMarquee()
                            )
                        }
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

            val scrollBaseSp = (if (showTranslationLine) 8.2f else 9.3f) * spec.textSize.multiplier * splitMultiplier
            val scaledPrimarySp = scrollBaseSp.coerceIn(7.4f, 13.2f).sp
            val scaledLineHeightSp = (scaledPrimarySp.value * 1.22f).sp
            val scaledSecondarySp = (scaledPrimarySp.value * 0.74f).coerceAtLeast(5.8f).sp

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
                            top += (itemHeightsPx.getOrNull(i)?.takeIf { it > 0 } ?: 34).toFloat()
                        }
                        val h = (itemHeightsPx.getOrNull(idx)?.takeIf { it > 0 } ?: 34).toFloat()
                        return top + h / 2f
                    }

                    val y0 = centerYOf(floorIdx)
                    val y1 = centerYOf(ceilIdx)
                    val activeCenterY = y0 + (y1 - y0) * frac
                    (viewportHeightPx * 0.42f) - activeCenterY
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
                            translationY = if (viewportHeightPx <= 0 || spec.verses.isEmpty()) {
                                scrollOffsetPx
                            } else {
                                val safeCount = spec.verses.size
                                val floorIdx = animatedIndex.toInt().coerceIn(0, safeCount - 1)
                                val ceilIdx = (floorIdx + 1).coerceIn(0, safeCount - 1)
                                val frac = (animatedIndex - floorIdx).coerceIn(0f, 1f)
                                var top0 = 0f
                                for (i in 0 until floorIdx) {
                                    top0 += (itemHeightsPx.getOrNull(i)?.takeIf { it > 0 } ?: 34).toFloat()
                                }
                                val h0 = (itemHeightsPx.getOrNull(floorIdx)?.takeIf { it > 0 } ?: 34).toFloat()
                                val y0 = top0 + h0 / 2f
                                val y1 = if (ceilIdx == floorIdx) y0 else {
                                    top0 + h0 + (itemHeightsPx.getOrNull(ceilIdx)?.takeIf { it > 0 } ?: 34).toFloat() / 2f
                                }
                                (viewportHeightPx * 0.42f) - (y0 + (y1 - y0) * frac)
                            }
                        },
                    horizontalAlignment = horizontalAlignment
                ) {
                    spec.verses.forEachIndexed { idx, verse ->
                        val isCurrent = idx == activeIdx
                        val alpha by animateFloatAsState(
                            targetValue = if (isCurrent) 1f else 0.44f,
                            animationSpec = tween(durationMillis = 240),
                            label = "verse_alpha_$idx"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isCurrent) 1.0f else 0.94f,
                            animationSpec = tween(durationMillis = 240),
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
                                .padding(vertical = 3.5.dp)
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
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = alpha),
                                textAlign = textAlign,
                                softWrap = true,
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
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    color = brightAccentText.copy(alpha = if (isCurrent) 1f else 0.45f),
                                    textAlign = textAlign,
                                    softWrap = true,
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
            if (showUnsyncedArtwork) {
                AudioAlbumArtThumbnail(
                    audioUri = spec.track.contentUri,
                    albumArtUri = spec.track.albumArtUri,
                    contentDescription = spec.track.title,
                    cornerRadius = 10.dp,
                    thumbnailSizePx = 220,
                    modifier = Modifier.size(62.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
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
                        text = stringResource(R.string.label_clip_selector),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(
                            R.string.label_clip_start_end,
                            formatDuration(startMs),
                            formatDuration(startMs + durationMs)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.label_excerpt_position),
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
                    Text(stringResource(R.string.label_time_zero), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDuration(trackDurationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.label_clip_duration_max, formatDuration(durationMs)),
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
                    items(
                        items = durationOptions,
                        key = { (rawSec, _) -> rawSec },
                        contentType = { "unsynced_duration_chip" }
                    ) { (rawSec, clampedSec) ->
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
                        text = stringResource(R.string.label_show_lyrics_excerpt),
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
