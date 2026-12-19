@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import com.example.model.AudioFormat
import com.example.model.AudioSettings
import com.example.model.AudioTrack
import com.example.model.LyricsData
import com.example.model.NowPlayingArtworkStyle
import com.example.model.NowPlayingProgressStyle
import com.example.model.VisualizerColorMode
import com.example.model.VisualizerDensity
import com.example.model.VisualizerPreferences
import com.example.model.VisualizerStyle
import com.example.playback.PlaybackPositionState
import com.example.playback.PlaybackShuffleMode
import com.example.playback.PlaybackUiState
import com.example.playback.rememberAudioOutputDeviceInfo
import com.example.ui.components.AudioAlbumArtThumbnail
import com.example.ui.components.NowPlayingTab
import com.example.ui.components.formatDuration
import com.example.ui.components.formatFileSize
import com.example.ui.theme.ArtworkColorExtractor
import com.example.ui.theme.ArtworkDynamicColors
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.ThemePalette
import com.example.ui.theme.UiIconProvider
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val PlaybackShuffleMode.labelRes: Int
    get() = when (this) {
        PlaybackShuffleMode.OFF -> R.string.shuffle_mode_off
        PlaybackShuffleMode.ALL -> R.string.shuffle_mode_all
        PlaybackShuffleMode.SONGS -> R.string.shuffle_mode_songs
        PlaybackShuffleMode.CATEGORIES -> R.string.shuffle_mode_categories
        PlaybackShuffleMode.SONGS_AND_CATEGORIES -> R.string.shuffle_mode_songs_and_categories
    }

private val PlaybackShuffleMode.menuIcon
    get() = when (this) {
        PlaybackShuffleMode.OFF -> Icons.Rounded.Shuffle
        PlaybackShuffleMode.ALL -> Icons.Rounded.AllInclusive
        PlaybackShuffleMode.SONGS -> Icons.Rounded.MusicNote
        PlaybackShuffleMode.CATEGORIES -> Icons.Rounded.Album
        PlaybackShuffleMode.SONGS_AND_CATEGORIES -> Icons.Rounded.AutoAwesome
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    audioSettings: AudioSettings = AudioSettings(),
    sleepTimerRemainingMs: Long? = null,
    stopAfterCurrentTrack: Boolean = false,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBackward: () -> Unit = {},
    onSeekForward: () -> Unit = {},
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipCategory: (Int) -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onSetShuffleMode: (PlaybackShuffleMode) -> Unit = { onToggleShuffle() },
    onCycleRepeat: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    onShowLyrics: (AudioTrack) -> Unit = {},
    onEditTags: (AudioTrack) -> Unit = {},
    modifier: Modifier = Modifier,
    onShowMetadata: (AudioTrack) -> Unit = {},
    onOpenAlbum: ((String) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    livePositionFlow: StateFlow<PlaybackPositionState>? = null,
    sleepTimerRemainingFlow: StateFlow<Long?>? = null,
    stopAfterCurrentFlow: StateFlow<Boolean>? = null,
    currentTrackLyrics: LyricsData? = null,
    onQuickTranslateLyrics: (AudioTrack) -> Unit = { onShowLyrics(it) },
    onShareLyricsSnippet: ((AudioTrack) -> Unit)? = null,
    onOpenYtMusicTab: ((NowPlayingTab) -> Unit)? = null,
    isCoveredByOverlay: Boolean = false,
    visualizerPreferences: VisualizerPreferences = VisualizerPreferences()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiCustomization = LocalUiCustomization.current
    val iconStyle = uiCustomization.iconStyle
    val cornerStyle = uiCustomization.cornerStyle
    val artworkStyle = uiCustomization.artworkStyle
    val progressStyle = uiCustomization.progressStyle
    val secondaryControls = uiCustomization.nowPlayingControls
    var shuffleMenuExpanded by remember { mutableStateOf(false) }
    val customSliderTrackColor = remember(uiCustomization.sliderTrackArgb) {
        uiCustomization.sliderTrackArgb?.let { Color(it.toInt()) }
    }
    val outputDevice = rememberAudioOutputDeviceInfo()
    val track = playbackState.currentTrack
    val isLossless = track?.format == AudioFormat.FLAC || track?.format == AudioFormat.WAV
    val themeAccentColor = MaterialTheme.colorScheme.primary
    val baseAccent = if (isLossless) MaterialTheme.colorScheme.secondary else themeAccentColor

    var dynamicColors by remember(
        track?.id,
        track?.albumId,
        track?.album,
        track?.albumArtUri,
        audioSettings.dynamicArtworkColors,
        baseAccent
    ) {
        mutableStateOf(
            if (track != null && audioSettings.dynamicArtworkColors) {
                ArtworkColorExtractor.peekCachedDynamicColors(
                    audioUri = track.contentUri,
                    albumArtUri = track.albumArtUri,
                    fallbackColor = baseAccent,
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
        track?.id,
        track?.albumId,
        track?.album,
        track?.albumArtist,
        track?.artist,
        track?.albumArtUri,
        audioSettings.dynamicArtworkColors,
        baseAccent
    ) {
        dynamicColors = if (track != null && audioSettings.dynamicArtworkColors) {
            ArtworkColorExtractor.extractDynamicColors(
                context = context,
                audioUri = track.contentUri,
                albumArtUri = track.albumArtUri,
                fallbackColor = baseAccent,
                albumId = track.albumId,
                album = track.album,
                albumArtist = track.albumArtist,
                artist = track.artist
            )
        } else {
            null
        }
    }

    val accentColor by animateColorAsState(
        targetValue = if (audioSettings.dynamicArtworkColors) (dynamicColors?.accentColor ?: baseAccent) else baseAccent,
        animationSpec = tween(durationMillis = 550),
        label = "now_playing_accent"
    )
    val isDarkThemeBg = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val currentDynamicColors = dynamicColors
    val targetBackdrop = when {
        !audioSettings.dynamicArtworkColors || currentDynamicColors == null -> MaterialTheme.colorScheme.background
        isDarkThemeBg -> currentDynamicColors.backdropBaseColor
        else -> lerp(MaterialTheme.colorScheme.background, accentColor, 0.14f)
    }
    val backdropColorState = animateColorAsState(
        targetValue = targetBackdrop,
        animationSpec = tween(durationMillis = 550),
        label = "now_playing_backdrop"
    )

    var dragOffsetX by remember(track?.id) { mutableFloatStateOf(0f) }
    val animatedDragX by animateFloatAsState(targetValue = dragOffsetX, label = "artwork_swipe")
    var showMoreMenu by remember { mutableStateOf(false) }

    val screenBackground = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val backdropColor = backdropColorState.value
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            backdropColor,
                            lerp(backdropColor, screenBackground, 0.55f),
                            screenBackground
                        )
                    )
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("now_playing_screen")
    ) {
        if (track == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.action_close))
                }
                Text(stringResource(R.string.empty_track_selection), style = MaterialTheme.typography.titleMedium)
            }
            return
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val availWidth = maxWidth
            val availHeight = maxHeight
            val isTinyHeight = availHeight < 520.dp
            val isUltraCompact = availHeight < 580.dp
            val isCompactHeight = availHeight < 660.dp
            val horizontalPad = if (availWidth < 360.dp) 16.dp else 18.dp
            val maxContainerWidth = minOf(availWidth, 560.dp)
            val maxArtworkByWidth = (maxContainerWidth - (horizontalPad * 2)).coerceAtLeast(120.dp)

            val displayAlbumMeta = playbackState.metadata?.album?.takeIf { it.isNotBlank() } ?: track.album
            val albumLineReserve = if (displayAlbumMeta.isNotBlank()) 28.dp else 0.dp
            val visualizerReserve = if (visualizerPreferences.enabled && !isTinyHeight) 34.dp else 0.dp
            val fixedChromeReserve = when {
                isTinyHeight -> 372.dp + albumLineReserve + visualizerReserve
                isUltraCompact -> 378.dp + albumLineReserve + visualizerReserve
                else -> 386.dp + albumLineReserve + visualizerReserve
            }
            val minArtwork = when {
                isTinyHeight -> 56.dp
                isUltraCompact -> 112.dp
                else -> 176.dp
            }
            val maxArtworkByHeight = (availHeight - fixedChromeReserve).coerceAtLeast(minArtwork)
            val artworkSize = minOf(maxArtworkByWidth, maxArtworkByHeight).coerceIn(minArtwork, 420.dp)
            val sectionGap = when {
                isTinyHeight -> 2.dp
                isUltraCompact -> 4.dp
                isCompactHeight -> 6.dp
                else -> 10.dp
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = availHeight)
                    .padding(horizontal = horizontalPad, vertical = if (isUltraCompact) 2.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_collapse_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.action_minimize_player),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.label_playback_source),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = track.folderName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                repeatDelayMillis = 1500,
                                velocity = 30.dp
                            )
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("now_playing_more_menu_button")
                        ) {
                            Icon(
                                imageVector = UiIconProvider.moreVert(iconStyle),
                                contentDescription = stringResource(R.string.action_playback_options)
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier.testTag("now_playing_more_dropdown")
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.queue_title)) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenQueue()
                                },
                                modifier = Modifier.testTag("now_playing_menu_queue")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (audioSettings.eqEnabled) stringResource(
                                            R.string.label_equalizer_preset,
                                            stringResource(audioSettings.eqPreset.labelRes)
                                        )
                                        else stringResource(R.string.label_equalizer_and_dsp)
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Equalizer, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenEqualizer()
                                },
                                modifier = Modifier.testTag("now_playing_menu_eq")
                            )
                            NowPlayingTimerMenuItem(
                                fallbackRemainingMs = sleepTimerRemainingMs,
                                fallbackStopAfterCurrent = stopAfterCurrentTrack,
                                sleepTimerRemainingFlow = sleepTimerRemainingFlow,
                                stopAfterCurrentFlow = stopAfterCurrentFlow,
                                onClick = {
                                    showMoreMenu = false
                                    onOpenSleepTimer()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_save_to_playlist)) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onAddToPlaylist(track)
                                },
                                modifier = Modifier.testTag("now_playing_menu_add_playlist")
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_edit_tags)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Edit, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onEditTags(track)
                                },
                                modifier = Modifier.testTag("now_playing_menu_edit_tags")
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_technical_metadata)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Info, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onShowMetadata(track)
                                },
                                modifier = Modifier.testTag("now_playing_menu_metadata")
                            )
                        }
                    }
                }

                // 2. Upper-Center: Large 1:1 Hero Artwork + Audiophile Badges + Live Lyric Line
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isUltraCompact) 4.dp else 7.dp)
                ) {
                    var vinylRotationDeg by remember(track.id) { mutableFloatStateOf(0f) }
                    LaunchedEffect(
                        track.id,
                        artworkStyle,
                        playbackState.isPlaying,
                        isCoveredByOverlay,
                        lifecycleOwner
                    ) {
                        if (artworkStyle == NowPlayingArtworkStyle.SPINNING_VINYL &&
                            playbackState.isPlaying &&
                            !isCoveredByOverlay
                        ) {
                            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                                var lastNanos = 0L
                                while (true) {
                                    withFrameNanos { frameNanos ->
                                        if (lastNanos != 0L) {
                                            val dtSeconds = ((frameNanos - lastNanos) / 1_000_000_000f)
                                                .coerceIn(0f, 0.1f)
                                            vinylRotationDeg = (vinylRotationDeg + dtSeconds * 24f) % 360f
                                        }
                                        lastNanos = frameNanos
                                    }
                                }
                            }
                        }
                    }

                    val artworkCornerDp = when (artworkStyle) {
                        NowPlayingArtworkStyle.SQUARE -> 0.dp
                        NowPlayingArtworkStyle.ROUNDED -> cornerStyle.cardRadiusDp.coerceAtLeast(10).dp
                        NowPlayingArtworkStyle.SPINNING_VINYL -> artworkSize / 2
                    }
                    val artworkShape = when (artworkStyle) {
                        NowPlayingArtworkStyle.SQUARE -> RoundedCornerShape(0.dp)
                        NowPlayingArtworkStyle.ROUNDED -> RoundedCornerShape(artworkCornerDp)
                        NowPlayingArtworkStyle.SPINNING_VINYL -> CircleShape
                    }

                    Box(
                        modifier = Modifier
                            .size(artworkSize)
                            .graphicsLayer {
                                translationX = animatedDragX * 0.45f
                                rotationZ = if (artworkStyle == NowPlayingArtworkStyle.SPINNING_VINYL) {
                                    vinylRotationDeg + (animatedDragX / 45f).coerceIn(-6f, 6f)
                                } else {
                                    (animatedDragX / 45f).coerceIn(-6f, 6f)
                                }
                            }
                            .pointerInput(track.id) {
                                var totalDrag = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { totalDrag = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        totalDrag += dragAmount
                                        dragOffsetX = totalDrag.coerceIn(-180f, 180f)
                                    },
                                    onDragEnd = {
                                        if (totalDrag < -110f) {
                                            onSkipNext()
                                        } else if (totalDrag > 110f) {
                                            onSkipPrevious()
                                        }
                                        dragOffsetX = 0f
                                    },
                                    onDragCancel = { dragOffsetX = 0f }
                                )
                            }
                            .shadow(
                                elevation = if (isCompactHeight) 14.dp else 20.dp,
                                shape = artworkShape,
                                ambientColor = accentColor,
                                spotColor = accentColor
                            )
                            .clip(artworkShape)
                            .then(
                                if (artworkStyle == NowPlayingArtworkStyle.SPINNING_VINYL) {
                                    Modifier.border(
                                        width = 4.dp,
                                        color = Color(0xFF14151A).copy(alpha = 0.88f),
                                        shape = CircleShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("now_playing_artwork"),
                        contentAlignment = Alignment.Center
                    ) {
                        AudioAlbumArtThumbnail(
                            audioUri = track.contentUri,
                            albumArtUri = track.albumArtUri,
                            contentDescription = track.album,
                            cornerRadius = artworkCornerDp,
                            thumbnailSizePx = 720,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (artworkStyle == NowPlayingArtworkStyle.SPINNING_VINYL) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0E1015).copy(alpha = 0.92f))
                                    .border(2.dp, accentColor.copy(alpha = 0.72f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.background)
                                )
                            }
                        }
                    }

                    if (visualizerPreferences.enabled) {
                        val visualizerHeight = when {
                            isTinyHeight -> 18.dp
                            isUltraCompact -> (visualizerPreferences.density.heightDp * 0.56f).dp
                            else -> (visualizerPreferences.density.heightDp * 0.72f).dp
                        }
                        val visualizerColor = when (visualizerPreferences.colorMode) {
                            VisualizerColorMode.DYNAMIC_ARTWORK -> accentColor
                            VisualizerColorMode.THEME_ACCENT -> themeAccentColor
                        }
                        NowPlayingAudioVisualizer(
                            preferences = visualizerPreferences,
                            isPlaying = playbackState.isPlaying && !isCoveredByOverlay,
                            color = visualizerColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 320.dp)
                                .height(visualizerHeight)
                                .testTag("now_playing_audio_visualizer")
                        )
                    }

                    // Compact Audiophile Badges + Active Output Device (adaptable to accentColor)
                    val badgeContainerColor = lerp(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        accentColor,
                        if (isDarkThemeBg) 0.24f else 0.16f
                    )
                    val badgeTextColor = ThemePalette.ensureMinimumContrast(
                        desiredFg = if (isDarkThemeBg) lerp(accentColor, Color.White, 0.45f) else lerp(accentColor, Color.Black, 0.35f),
                        background = badgeContainerColor,
                        minRatio = 4.5f
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        val techLabel = playbackState.techSpecs?.formatBadge(track.format) ?: track.format.label
                        val sizeText = formatFileSize(track.sizeBytes)
                        val fullBadge = if (sizeText.isNotEmpty()) "$techLabel · $sizeText" else techLabel
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = badgeContainerColor,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.52f)),
                            modifier = Modifier.testTag("now_playing_tech_badge")
                        ) {
                            Text(
                                text = fullBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeTextColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp).basicMarquee()
                            )
                        }

                        val outputIcon = when {
                            outputDevice.isUsbDac -> Icons.Rounded.Usb
                            outputDevice.isBluetooth -> Icons.Rounded.BluetoothAudio
                            outputDevice.isWired -> Icons.Rounded.Headphones
                            else -> Icons.Rounded.Speaker
                        }
                        val isExternalOutput = outputDevice.isUsbDac || outputDevice.isExternal
                        val outputBgColor = lerp(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            accentColor,
                            if (isExternalOutput) 0.18f else 0.08f
                        )
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = outputBgColor,
                            border = BorderStroke(
                                0.75.dp,
                                accentColor.copy(alpha = if (isExternalOutput) 0.48f else 0.28f)
                            ),
                            modifier = Modifier.testTag("now_playing_output_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = outputIcon,
                                    contentDescription = stringResource(R.string.action_active_audio_output),
                                    tint = if (isExternalOutput) accentColor else badgeTextColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = outputDevice.shortBadgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isExternalOutput) badgeTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }

                }

                // 3. Lower-Center: Track Info, Artist/Album, Favorite, Scrubber & Transport Controls
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(sectionGap * 0.65f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            // Línea 1: Título de la canción
                            Text(
                                text = track.title,
                                style = if (isCompactHeight) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.headlineSmall
                                },
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 1500,
                                        velocity = 30.dp
                                    )
                            )

                            val displayArtist = playbackState.metadata?.artist?.takeIf { it.isNotBlank() } ?: track.artist
                            val displayAlbum = displayAlbumMeta
                            val metaColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)

                            // Línea 2: Artista (área táctil ajustada al texto + icono)
                            Spacer(modifier = Modifier.height(if (isTinyHeight) 2.dp else 4.dp))
                            Row(
                                modifier = Modifier
                                    .wrapContentWidth(Alignment.Start)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = onOpenArtist != null && displayArtist.isNotBlank()) {
                                        onOpenArtist?.invoke(displayArtist)
                                    }
                                    .padding(vertical = 2.dp)
                                    .testTag("now_playing_artist_link"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = displayArtist,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Normal,
                                    color = metaColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            repeatDelayMillis = 1500,
                                            velocity = 30.dp
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = metaColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Línea 3: Álbum sin año (mismo estilo, área táctil ajustada al texto + icono)
                            if (displayAlbum.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .wrapContentWidth(Alignment.Start)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = onOpenAlbum != null) {
                                            onOpenAlbum?.invoke(displayAlbum)
                                        }
                                        .padding(vertical = 2.dp)
                                        .testTag("now_playing_album_link"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = displayAlbum,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Normal,
                                        color = metaColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .basicMarquee(
                                                iterations = Int.MAX_VALUE,
                                                repeatDelayMillis = 1500,
                                                velocity = 30.dp
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Album,
                                        contentDescription = null,
                                        tint = metaColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (secondaryControls.showFavorite) {
                            IconButton(
                                onClick = { onToggleFavorite(track) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("now_playing_favorite_button")
                            ) {
                                Icon(
                                    imageVector = UiIconProvider.favorite(iconStyle, track.isFavorite),
                                    contentDescription = stringResource(
                                        if (track.isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite
                                    ),
                                    tint = if (track.isFavorite) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    NowPlayingScrubberSection(
                        fallbackPositionMs = playbackState.positionMs,
                        fallbackDurationMs = playbackState.durationMs,
                        livePositionFlow = if (isCoveredByOverlay) null else livePositionFlow,
                        accentColor = accentColor,
                        progressStyle = progressStyle,
                        customInactiveTrackColor = customSliderTrackColor,
                        isPlaying = playbackState.isPlaying && !isCoveredByOverlay,
                        onSeekTo = onSeekTo
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (secondaryControls.showShuffle) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = { shuffleMenuExpanded = true },
                                        onLongClick = { shuffleMenuExpanded = true }
                                    )
                                    .testTag("now_playing_shuffle_button")
                            ) {
                                Icon(
                                    imageVector = UiIconProvider.shuffle(iconStyle),
                                    contentDescription = stringResource(
                                        R.string.shuffle_mode_accessibility,
                                        stringResource(playbackState.shuffleMode.labelRes)
                                    ),
                                    tint = if (playbackState.shuffleEnabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                                if (playbackState.shuffleMode != PlaybackShuffleMode.OFF &&
                                    playbackState.shuffleMode != PlaybackShuffleMode.ALL
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accentColor,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.background.copy(alpha = 0.85f)),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 3.dp, bottom = 5.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = stringResource(playbackState.shuffleMode.badgeRes),
                                                fontSize = 8.5.sp,
                                                lineHeight = 9.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                color = ThemePalette.bestContrastingTextColor(accentColor),
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = shuffleMenuExpanded,
                                    onDismissRequest = { shuffleMenuExpanded = false },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    PlaybackShuffleMode.entries.forEach { mode ->
                                        val isSelected = playbackState.shuffleMode == mode
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = mode.menuIcon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            text = {
                                                Text(
                                                    text = stringResource(mode.labelRes),
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            trailingIcon = {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = accentColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            },
                                            onClick = {
                                                shuffleMenuExpanded = false
                                                onSetShuffleMode(mode)
                                            },
                                            modifier = Modifier
                                                .let { mod ->
                                                    if (isSelected) {
                                                        mod.background(accentColor.copy(alpha = 0.12f))
                                                    } else mod
                                                }
                                                .testTag("shuffle_mode_${mode.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = onSkipPrevious,
                                    onLongClick = { onSkipCategory(-1) }
                                )
                                .testTag("now_playing_prev_button")
                        ) {
                            Icon(
                                imageVector = UiIconProvider.skipPrevious(iconStyle),
                                contentDescription = stringResource(R.string.action_previous_track),
                                modifier = Modifier
                                    .size(32.dp)
                                    .align(Alignment.Center)
                            )
                        }

                        FilledIconButton(
                            onClick = onTogglePlayPause,
                            shape = RoundedCornerShape(cornerStyle.pillRadiusDp.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = accentColor,
                                contentColor = ThemePalette.bestContrastingTextColor(accentColor)
                            ),
                            modifier = Modifier
                                .size(if (isUltraCompact) 54.dp else if (isCompactHeight) 58.dp else 64.dp)
                                .testTag("now_playing_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) {
                                    UiIconProvider.pause(iconStyle)
                                } else {
                                    UiIconProvider.play(iconStyle)
                                },
                                contentDescription = stringResource(
                                    if (playbackState.isPlaying) R.string.action_pause else R.string.action_play
                                ),
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = onSkipNext,
                                    onLongClick = { onSkipCategory(1) }
                                )
                                .testTag("now_playing_next_button")
                        ) {
                            Icon(
                                imageVector = UiIconProvider.skipNext(iconStyle),
                                contentDescription = stringResource(R.string.action_next_track),
                                modifier = Modifier
                                    .size(32.dp)
                                    .align(Alignment.Center)
                            )
                        }

                        if (secondaryControls.showRepeat) {
                            IconButton(
                                onClick = onCycleRepeat,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("now_playing_repeat_button")
                            ) {
                                val repeatActive = playbackState.repeatMode != Player.REPEAT_MODE_OFF
                                Icon(
                                    imageVector = UiIconProvider.repeat(
                                        iconStyle,
                                        repeatOne = playbackState.repeatMode == Player.REPEAT_MODE_ONE
                                    ),
                                    contentDescription = stringResource(R.string.action_repeat),
                                    tint = if (repeatActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 4. Bottom-Docked YT Music-Inspired 3-Tab Bar (Cola, Letras, Info)
                if (secondaryControls.showBottomTabs) {
                    NowPlayingYtMusicBottomBar(
                        accentColor = accentColor,
                        compact = isTinyHeight,
                        cornerRadiusDp = cornerStyle.cardRadiusDp,
                        onSelectTab = { tab ->
                            if (onOpenYtMusicTab != null) {
                                onOpenYtMusicTab(tab)
                            } else {
                                when (tab) {
                                    NowPlayingTab.QUEUE -> onOpenQueue()
                                    NowPlayingTab.LYRICS -> onShowLyrics(track)
                                    NowPlayingTab.INFO -> onShowMetadata(track)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingYtMusicBottomBar(
    accentColor: Color,
    compact: Boolean = false,
    cornerRadiusDp: Int = 18,
    onSelectTab: (NowPlayingTab) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(cornerRadiusDp.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (compact) 0.dp else 4.dp)
            .testTag("now_playing_yt_bottom_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (compact) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NowPlayingYtTabButton(
                tab = NowPlayingTab.QUEUE,
                accentColor = accentColor,
                compact = compact,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_tab_bar_queue"),
                onClick = { onSelectTab(NowPlayingTab.QUEUE) }
            )
            NowPlayingYtTabButton(
                tab = NowPlayingTab.LYRICS,
                accentColor = accentColor,
                compact = compact,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_lyrics_button"),
                onClick = { onSelectTab(NowPlayingTab.LYRICS) }
            )
            NowPlayingYtTabButton(
                tab = NowPlayingTab.INFO,
                accentColor = accentColor,
                compact = compact,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_tab_bar_info"),
                onClick = { onSelectTab(NowPlayingTab.INFO) }
            )
        }
    }
}

@Composable
private fun NowPlayingYtTabButton(
    tab: NowPlayingTab,
    accentColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (compact) 10.dp else 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = stringResource(tab.labelRes),
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(tab.labelRes),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NowPlayingTimerMenuItem(
    fallbackRemainingMs: Long?,
    fallbackStopAfterCurrent: Boolean,
    sleepTimerRemainingFlow: StateFlow<Long?>?,
    stopAfterCurrentFlow: StateFlow<Boolean>?,
    onClick: () -> Unit
) {
    val liveRemainingMs = sleepTimerRemainingFlow?.collectAsStateWithLifecycle()?.value
    val liveStopAfter = stopAfterCurrentFlow?.collectAsStateWithLifecycle()?.value
    val remainingMs = if (sleepTimerRemainingFlow != null) liveRemainingMs else fallbackRemainingMs
    val stopAfterCurrentTrack = if (stopAfterCurrentFlow != null) (liveStopAfter == true) else fallbackStopAfterCurrent
    val timerLabel = when {
        stopAfterCurrentTrack -> stringResource(R.string.label_sleep_timer_end_of_track)
        remainingMs != null -> stringResource(
            R.string.label_sleep_timer_remaining,
            formatDuration(remainingMs)
        )
        else -> stringResource(R.string.label_sleep_timer)
    }
    DropdownMenuItem(
        text = { Text(timerLabel) },
        leadingIcon = {
            Icon(Icons.Rounded.Bedtime, contentDescription = null)
        },
        onClick = onClick,
        modifier = Modifier.testTag("now_playing_menu_timer")
    )
}

@Composable
private fun NowPlayingScrubberSection(
    fallbackPositionMs: Long,
    fallbackDurationMs: Long,
    livePositionFlow: StateFlow<PlaybackPositionState>?,
    accentColor: Color,
    progressStyle: NowPlayingProgressStyle = NowPlayingProgressStyle.LINE,
    customInactiveTrackColor: Color? = null,
    isPlaying: Boolean = false,
    onSeekTo: (Long) -> Unit
) {
    val livePosState = livePositionFlow?.collectAsStateWithLifecycle()?.value
    val activePosMs = livePosState?.positionMs ?: fallbackPositionMs
    val activeDurMs = (livePosState?.durationMs?.takeIf { it > 0L } ?: fallbackDurationMs).coerceAtLeast(0L)
    val totalMs = activeDurMs.coerceAtLeast(1L)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val currentFraction = if (isDragging) {
        dragFraction
    } else {
        (activePosMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    }
    val inactiveColor = customInactiveTrackColor ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    when (progressStyle) {
        NowPlayingProgressStyle.LINE -> {
            Slider(
                value = currentFraction,
                onValueChange = { fraction ->
                    isDragging = true
                    dragFraction = fraction
                },
                onValueChangeFinished = {
                    val seekTarget = (dragFraction * totalMs).toLong()
                    onSeekTo(seekTarget)
                    isDragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = inactiveColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .testTag("now_playing_slider")
            )
        }

        NowPlayingProgressStyle.PILL -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val radius = CornerRadius(h / 2f, h / 2f)
                    drawRoundRect(
                        color = inactiveColor,
                        topLeft = Offset.Zero,
                        size = Size(w, h),
                        cornerRadius = radius
                    )
                    val activeW = (w * currentFraction).coerceIn(0f, w)
                    if (activeW > 0f) {
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset.Zero,
                            size = Size(activeW.coerceAtLeast(h), h),
                            cornerRadius = radius
                        )
                    }
                    val thumbCenterX = activeW.coerceIn(h / 2f, (w - h / 2f).coerceAtLeast(h / 2f))
                    drawCircle(
                        color = accentColor,
                        radius = h * 0.72f,
                        center = Offset(thumbCenterX, h / 2f)
                    )
                }
                Slider(
                    value = currentFraction,
                    onValueChange = { fraction ->
                        isDragging = true
                        dragFraction = fraction
                    },
                    onValueChangeFinished = {
                        val seekTarget = (dragFraction * totalMs).toLong()
                        onSeekTo(seekTarget)
                        isDragging = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Transparent,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .testTag("now_playing_slider")
                )
            }
        }

        NowPlayingProgressStyle.ANIMATED_WAVE -> {
            val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
            val shouldAnimateWave = isPlaying && lifecycleState.isAtLeast(Lifecycle.State.STARTED)
            val wavePhase by if (shouldAnimateWave) {
                val transition = rememberInfiniteTransition(label = "progress_wave")
                transition.animateFloat(
                    initialValue = 0f,
                    targetValue = (2.0 * PI).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1800, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "progress_wave_phase"
                )
            } else {
                remember { mutableFloatStateOf(0f) }
            }
            val wavePath = remember { Path() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas
                    val midY = h / 2f
                    val activeW = (w * currentFraction).coerceIn(0f, w)
                    drawLine(
                        color = inactiveColor,
                        start = Offset(activeW, midY),
                        end = Offset(w, midY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    if (activeW > 1f) {
                        wavePath.rewind()
                        val amp = if (shouldAnimateWave) h * 0.28f else h * 0.14f
                        val steps = 48
                        for (s in 0..steps) {
                            val t = s.toFloat() / steps.toFloat()
                            val x = t * activeW
                            val envelope = sin(t * PI).toFloat().coerceIn(0.25f, 1f)
                            val y = midY + sin(x * 0.08f - wavePhase) * amp * envelope
                            if (s == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                        }
                        drawPath(
                            path = wavePath,
                            color = accentColor,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    drawCircle(
                        color = accentColor,
                        radius = 6.dp.toPx(),
                        center = Offset(activeW.coerceIn(6.dp.toPx(), (w - 6.dp.toPx()).coerceAtLeast(6.dp.toPx())), midY)
                    )
                }
                Slider(
                    value = currentFraction,
                    onValueChange = { fraction ->
                        isDragging = true
                        dragFraction = fraction
                    },
                    onValueChangeFinished = {
                        val seekTarget = (dragFraction * totalMs).toLong()
                        onSeekTo(seekTarget)
                        isDragging = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Transparent,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .testTag("now_playing_slider")
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val displayedPos = if (isDragging) (dragFraction * totalMs).toLong() else activePosMs
        Text(
            text = formatDuration(displayedPos),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = formatDuration(activeDurMs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal data class AnalogVuSegmentRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val isLit: Boolean,
    val isPeak: Boolean
)

internal fun computeAnalogVuSegments(
    width: Float,
    height: Float,
    density: VisualizerDensity,
    level: Float,
    peakLevel: Float
): List<AnalogVuSegmentRect> {
    if (width <= 0f || height <= 0f) return emptyList()
    val segmentCount = when (density) {
        VisualizerDensity.LOW -> 12
        VisualizerDensity.MEDIUM -> 18
        VisualizerDensity.HIGH -> 26
    }
    val gap = (width / (segmentCount * 3.0f)).coerceIn(2f, 6f)
    val segmentW = ((width - gap * (segmentCount - 1)) / segmentCount).coerceAtLeast(2f)
    val totalW = segmentCount * segmentW + (segmentCount - 1) * gap
    val startX = ((width - totalW) / 2f).coerceAtLeast(0f)

    // Strictly 1 horizontal row vertically centered inside the visualizer canvas
    val barH = (height * 0.44f).coerceIn(6f, height)
    val rowTop = ((height - barH) / 2f).coerceAtLeast(0f)

    val clampedLevel = level.coerceIn(0.05f, 1f)
    val litSegments = (clampedLevel * segmentCount).toInt().coerceIn(1, segmentCount)
    val clampedPeak = peakLevel.coerceIn(clampedLevel, 1f)
    val peakIndex = (clampedPeak * (segmentCount - 1)).toInt().coerceIn(0, segmentCount - 1)

    return List(segmentCount) { idx ->
        AnalogVuSegmentRect(
            left = startX + idx * (segmentW + gap),
            top = rowTop,
            width = segmentW,
            height = barH,
            isLit = idx < litSegments,
            isPeak = idx == peakIndex
        )
    }
}

@Composable
private fun NowPlayingAudioVisualizer(
    preferences: VisualizerPreferences,
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val shouldAnimate = isPlaying && lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    val phaseState = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "now_playing_visualizer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "visualizer_phase"
        )
    } else {
        remember { mutableFloatStateOf(0.85f) }
    }

    val wavePath = remember { Path() }
    val waveSubPath = remember { Path() }
    val barCount = preferences.density.barCount
    val activeAmp = if (shouldAnimate) 1f else 0.22f
    val secondaryColor = remember(color) { color.copy(alpha = 0.42f) }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val phase = phaseState.value.toDouble()
        val centerIdx = (barCount - 1) / 2.0

        when (preferences.style) {
            VisualizerStyle.BARS -> {
                val gap = (w / (barCount * 2.2f)).coerceIn(2f, 8f)
                val barW = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                val totalW = barCount * barW + (barCount - 1) * gap
                val startX = (w - totalW) / 2f
                val corner = CornerRadius(barW / 2f, barW / 2f)

                for (i in 0 until barCount) {
                    val distRatio = (abs(i - centerIdx) / centerIdx.coerceAtLeast(1.0)).toFloat()
                    val envelope = (1f - distRatio * 0.48f).coerceIn(0.32f, 1f)
                    val harmonic = if (shouldAnimate) {
                        0.50 + 0.30 * sin(phase * 2.0 + i * 0.55) + 0.20 * cos(phase * 3.0 - i * 0.85)
                    } else {
                        0.28 + 0.16 * sin(i * 0.7)
                    }
                    val level = (harmonic.toFloat() * envelope * activeAmp).coerceIn(0.14f, 1f)
                    val barH = (h * level).coerceAtLeast(4f)
                    val left = startX + i * (barW + gap)
                    val top = h - barH
                    drawRoundRect(
                        color = color.copy(alpha = (0.60f + 0.40f * level).coerceIn(0.35f, 1f)),
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = corner
                    )
                }
            }

            VisualizerStyle.SQUARES -> {
                val gap = (w / (barCount * 2.6f)).coerceIn(2f, 7f)
                val colW = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)
                val totalW = barCount * colW + (barCount - 1) * gap
                val startX = (w - totalW) / 2f
                val blockH = colW.coerceAtMost(h * 0.34f).coerceAtLeast(3f)
                val vGap = (blockH * 0.28f).coerceIn(1.5f, 4f)
                val maxRows = ((h + vGap) / (blockH + vGap)).toInt().coerceAtLeast(1)

                for (i in 0 until barCount) {
                    val distRatio = (abs(i - centerIdx) / centerIdx.coerceAtLeast(1.0)).toFloat()
                    val envelope = (1f - distRatio * 0.46f).coerceIn(0.34f, 1f)
                    val harmonic = if (shouldAnimate) {
                        0.52 + 0.30 * sin(phase * 2.0 + i * 0.55) + 0.18 * cos(phase * 3.0 - i * 0.85)
                    } else {
                        0.30 + 0.16 * sin(i * 0.7)
                    }
                    val level = (harmonic.toFloat() * envelope * activeAmp).coerceIn(0.16f, 1f)
                    val litRows = (level * maxRows).toInt().coerceIn(1, maxRows)
                    val left = startX + i * (colW + gap)
                    for (r in 0 until litRows) {
                        val blockTop = h - (r + 1) * blockH - r * vGap
                        if (blockTop < 0f) break
                        val rowAlpha = (0.58f + 0.42f * ((r + 1f) / maxRows)).coerceIn(0.40f, 1f)
                        drawRect(
                            color = color.copy(alpha = rowAlpha),
                            topLeft = Offset(left, blockTop),
                            size = Size(colW, blockH)
                        )
                    }
                }
            }

            VisualizerStyle.ANALOG_VU -> {
                val level = if (shouldAnimate) {
                    (0.56 + 0.28 * sin(phase * 2.0) + 0.16 * cos(phase * 3.0)).toFloat().coerceIn(0.14f, 1f)
                } else {
                    0.34f
                }
                val peakLevel = if (shouldAnimate) {
                    maxOf(level, (0.68 + 0.24 * sin(phase * 1.3 - 0.45)).toFloat()).coerceIn(level, 1f)
                } else {
                    0.46f
                }
                val segments = computeAnalogVuSegments(
                    width = w,
                    height = h,
                    density = preferences.density,
                    level = level,
                    peakLevel = peakLevel
                )
                val segCorner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                val segCount = segments.size.coerceAtLeast(1)
                segments.forEachIndexed { idx, seg ->
                    val segColor = when {
                        seg.isPeak && !seg.isLit -> color.copy(alpha = 0.95f)
                        seg.isLit -> {
                            val intensity = 0.68f + 0.32f * (idx.toFloat() / segCount.toFloat())
                            color.copy(alpha = intensity.coerceIn(0.65f, 1f))
                        }
                        else -> secondaryColor.copy(alpha = 0.28f)
                    }
                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(seg.left, seg.top),
                        size = Size(seg.width, seg.height),
                        cornerRadius = segCorner
                    )
                }
            }

            VisualizerStyle.MIRRORED -> {
                val gap = (w / (barCount * 2.2f)).coerceIn(2f, 8f)
                val barW = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                val totalW = barCount * barW + (barCount - 1) * gap
                val startX = (w - totalW) / 2f
                val midY = h / 2f

                for (i in 0 until barCount) {
                    val distRatio = (abs(i - centerIdx) / centerIdx.coerceAtLeast(1.0)).toFloat()
                    val envelope = (1f - distRatio * 0.48f).coerceIn(0.32f, 1f)
                    val harmonic = if (shouldAnimate) {
                        0.50 + 0.30 * sin(phase * 2.0 + i * 0.55) + 0.20 * cos(phase * 3.0 - i * 0.85)
                    } else {
                        0.28 + 0.16 * sin(i * 0.7)
                    }
                    val level = (harmonic.toFloat() * envelope * activeAmp).coerceIn(0.14f, 1f)
                    val halfHeight = (h * 0.44f * level).coerceAtLeast(2f)
                    val left = startX + i * (barW + gap)
                    drawRect(
                        color = color.copy(alpha = (0.60f + 0.40f * level).coerceIn(0.35f, 1f)),
                        topLeft = Offset(left, midY - halfHeight),
                        size = Size(barW, halfHeight)
                    )
                    drawRect(
                        color = secondaryColor.copy(alpha = (0.70f + 0.30f * level).coerceIn(0.35f, 1f)),
                        topLeft = Offset(left, midY),
                        size = Size(barW, halfHeight)
                    )
                }
                drawLine(
                    color = secondaryColor.copy(alpha = 0.55f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1.dp.toPx()
                )
            }

            VisualizerStyle.DOTS -> {
                val dotCount = barCount
                val spacing = w / (dotCount + 1)
                val baseRadius = when (preferences.density) {
                    VisualizerDensity.LOW -> (h / 9f).coerceIn(2.5f, 6.5f)
                    VisualizerDensity.MEDIUM -> (h / 10f).coerceIn(2f, 5.5f)
                    VisualizerDensity.HIGH -> (h / 11f).coerceIn(1.8f, 4.8f)
                }
                val midY = h / 2f

                for (i in 0 until dotCount) {
                    val wave = if (shouldAnimate) {
                        (0.5 + 0.5 * sin(phase * 2.0 + i * 0.72)).toFloat()
                    } else {
                        (0.35 + 0.25 * sin(i * 0.72)).toFloat()
                    }
                    val radius = (baseRadius * (0.55f + wave * 0.85f)).coerceAtMost(h * 0.30f)
                    val y = (midY + sin(phase + i * 0.62).toFloat() * h * 0.20f * wave * activeAmp)
                        .coerceIn(radius, (h - radius).coerceAtLeast(radius))
                    drawCircle(
                        color = color.copy(alpha = (0.55f + wave * 0.45f).coerceIn(0.35f, 1f)),
                        radius = radius,
                        center = Offset(spacing * (i + 1), y)
                    )
                }
            }

            VisualizerStyle.PILLS -> {
                val pillCount = (barCount * 0.75f).toInt().coerceIn(10, 28)
                val pillCenter = (pillCount - 1) / 2.0
                val gap = (w / (pillCount * 2.1f)).coerceIn(3f, 10f)
                val pillW = ((w - gap * (pillCount - 1)) / pillCount).coerceAtLeast(3f)
                val totalW = pillCount * pillW + (pillCount - 1) * gap
                val startX = (w - totalW) / 2f
                val corner = CornerRadius(pillW / 2f, pillW / 2f)
                val midY = h / 2f

                for (i in 0 until pillCount) {
                    val distRatio = (abs(i - pillCenter) / pillCenter.coerceAtLeast(1.0)).toFloat()
                    val envelope = (1f - distRatio * 0.50f).coerceIn(0.30f, 1f)
                    val harmonic = if (shouldAnimate) {
                        0.48 + 0.34 * sin(phase * 2.0 - i * 0.62) + 0.18 * cos(phase * 3.0 + i * 0.9)
                    } else {
                        0.24 + 0.14 * cos(i * 0.8)
                    }
                    val level = (harmonic.toFloat() * envelope * activeAmp).coerceIn(0.16f, 1f)
                    val pillH = (h * level).coerceAtLeast(pillW)
                    val left = startX + i * (pillW + gap)
                    val top = midY - pillH / 2f
                    drawRoundRect(
                        color = color.copy(alpha = (0.55f + 0.45f * level).coerceIn(0.35f, 1f)),
                        topLeft = Offset(left, top),
                        size = Size(pillW, pillH),
                        cornerRadius = corner
                    )
                }
            }

            VisualizerStyle.WAVE -> {
                wavePath.rewind()
                waveSubPath.rewind()
                val steps = when (preferences.density) {
                    VisualizerDensity.LOW -> 28
                    VisualizerDensity.MEDIUM -> 44
                    VisualizerDensity.HIGH -> 64
                }
                val primaryStroke = when (preferences.density) {
                    VisualizerDensity.LOW -> 1.8.dp.toPx()
                    VisualizerDensity.MEDIUM -> 2.4.dp.toPx()
                    VisualizerDensity.HIGH -> 3.0.dp.toPx()
                }
                val secondaryStroke = when (preferences.density) {
                    VisualizerDensity.LOW -> 1.3.dp.toPx()
                    VisualizerDensity.MEDIUM -> 1.8.dp.toPx()
                    VisualizerDensity.HIGH -> 2.3.dp.toPx()
                }
                val midY = h / 2f
                val maxAmpY = (h * 0.42f) * activeAmp
                for (s in 0..steps) {
                    val frac = s.toFloat() / steps.toFloat()
                    val x = frac * w
                    val edgeWindow = sin(frac * PI).toFloat().coerceIn(0f, 1f)
                    val yPrimary = if (shouldAnimate) {
                        midY + (sin(phase * 2.0 + frac * 10.0) * 0.65 + cos(phase * 3.0 - frac * 16.0) * 0.35).toFloat() * maxAmpY * edgeWindow
                    } else {
                        midY + sin(frac * 8.0).toFloat() * maxAmpY * 0.6f * edgeWindow
                    }
                    val ySecondary = if (shouldAnimate) {
                        midY - (sin(phase * 2.0 - frac * 9.0) * 0.6 + cos(phase * 1.0 + frac * 14.0) * 0.4).toFloat() * maxAmpY * 0.72f * edgeWindow
                    } else {
                        midY - sin(frac * 8.0).toFloat() * maxAmpY * 0.45f * edgeWindow
                    }
                    if (s == 0) {
                        wavePath.moveTo(x, yPrimary)
                        waveSubPath.moveTo(x, ySecondary)
                    } else {
                        wavePath.lineTo(x, yPrimary)
                        waveSubPath.lineTo(x, ySecondary)
                    }
                }
                drawPath(
                    path = waveSubPath,
                    color = secondaryColor,
                    style = Stroke(width = secondaryStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = wavePath,
                    color = color,
                    style = Stroke(width = primaryStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
