@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import com.example.R
import com.example.model.AudioFormat
import com.example.model.AudioSettings
import com.example.model.AudioTrack
import com.example.model.LyricsData
import com.example.model.NowPlayingArtworkStyle
import com.example.model.NowPlayingGestures
import com.example.model.NowPlayingProgressStyle
import com.example.model.TransportButtonShape
import com.example.model.UiCornerStyle
import com.example.model.UiDesignPreset
import com.example.model.UiIconStyle
import com.example.model.VisualizerColorMode
import com.example.model.VisualizerDensity
import com.example.model.VisualizerPreferences
import com.example.model.VisualizerStyle
import com.example.playback.AudioOutputDeviceInfo
import com.example.playback.PlaybackPositionState
import com.example.playback.PlaybackShuffleMode
import com.example.playback.PlaybackUiState
import com.example.playback.rememberAudioOutputDeviceInfo
import com.example.ui.components.AudioAlbumArtThumbnail
import com.example.ui.components.NowPlayingTab
import com.example.ui.components.formatDuration
import com.example.ui.components.formatFileSize
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.ArtworkColorExtractor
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
    val uiCustomization = LocalUiCustomization.current
    val designPreset = uiCustomization.designPreset
    val iconStyle = uiCustomization.iconStyle
    val cornerStyle = uiCustomization.cornerStyle
    val artworkStyle = uiCustomization.artworkStyle
    val progressStyle = uiCustomization.progressStyle
    val transportShape = uiCustomization.transportButtonShape
    val gestures = uiCustomization.nowPlayingGestures
    val secondaryControls = uiCustomization.nowPlayingControls
    val customSliderTrackColor = remember(uiCustomization.sliderTrackArgb) {
        uiCustomization.sliderTrackArgb?.let { Color(it.toInt()) }
    }
    val outputDevice = rememberAudioOutputDeviceInfo()
    val track = playbackState.currentTrack
    val isLossless = track?.format == AudioFormat.FLAC || track?.format == AudioFormat.WAV
    val themeAccentColor = MaterialTheme.colorScheme.primary
    val baseAccent = if (isLossless) MaterialTheme.colorScheme.secondary else themeAccentColor

    val shouldExtractArtworkColors = audioSettings.dynamicArtworkColors ||
        designPreset == UiDesignPreset.LIQUID_GLASS ||
        designPreset == UiDesignPreset.STREAM_GREEN
    var dynamicColors by remember(
        track?.id,
        track?.albumId,
        track?.album,
        track?.albumArtUri,
        shouldExtractArtworkColors,
        baseAccent
    ) {
        mutableStateOf(
            if (track != null && shouldExtractArtworkColors) {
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
        shouldExtractArtworkColors,
        baseAccent
    ) {
        dynamicColors = if (track != null && shouldExtractArtworkColors) {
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

    val targetAccentColor = when (designPreset) {
        UiDesignPreset.STREAM_GREEN -> themeAccentColor
        UiDesignPreset.DARK_TUBE -> themeAccentColor
        UiDesignPreset.LIQUID_GLASS -> Color.White
        UiDesignPreset.DAVOO_ORIGINAL -> if (audioSettings.dynamicArtworkColors) {
            dynamicColors?.accentColor ?: baseAccent
        } else {
            baseAccent
        }
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccentColor,
        animationSpec = tween(durationMillis = 480),
        label = "now_playing_accent"
    )
    val screenBackground = MaterialTheme.colorScheme.background
    val isDarkThemeBg = screenBackground.luminance() < 0.45f || designPreset != UiDesignPreset.DAVOO_ORIGINAL
    val currentDynamicColors = dynamicColors

    val targetBackdropTop = when (designPreset) {
        UiDesignPreset.DARK_TUBE -> Color.Black
        UiDesignPreset.STREAM_GREEN -> {
            if (audioSettings.dynamicArtworkColors && currentDynamicColors != null) {
                lerp(Color(0xFF121212), currentDynamicColors.backdropBaseColor, 0.36f)
            } else {
                Color(0xFF121212)
            }
        }
        UiDesignPreset.LIQUID_GLASS -> {
            currentDynamicColors?.gradientTopColor ?: Color(0xFF34343A)
        }
        UiDesignPreset.DAVOO_ORIGINAL -> when {
            !audioSettings.dynamicArtworkColors || currentDynamicColors == null -> screenBackground
            isDarkThemeBg -> currentDynamicColors.backdropBaseColor
            else -> lerp(screenBackground, accentColor, 0.14f)
        }
    }
    val targetBackdropMid = when (designPreset) {
        UiDesignPreset.DARK_TUBE -> Color.Black
        UiDesignPreset.STREAM_GREEN -> Color(0xFF121212)
        UiDesignPreset.LIQUID_GLASS -> {
            currentDynamicColors?.gradientMidColor ?: Color(0xFF1E1E22)
        }
        UiDesignPreset.DAVOO_ORIGINAL -> lerp(targetBackdropTop, screenBackground, 0.55f)
    }
    val targetBackdropBottom = when (designPreset) {
        UiDesignPreset.DARK_TUBE -> Color.Black
        UiDesignPreset.STREAM_GREEN -> Color(0xFF121212)
        UiDesignPreset.LIQUID_GLASS -> currentDynamicColors?.gradientBottomColor ?: Color(0xFF0D0D10)
        UiDesignPreset.DAVOO_ORIGINAL -> screenBackground
    }

    val backdropTopState = animateColorAsState(
        targetValue = targetBackdropTop,
        animationSpec = tween(durationMillis = 520),
        label = "now_playing_backdrop_top"
    )
    val backdropMidState = animateColorAsState(
        targetValue = targetBackdropMid,
        animationSpec = tween(durationMillis = 520),
        label = "now_playing_backdrop_mid"
    )
    val backdropBottomState = animateColorAsState(
        targetValue = targetBackdropBottom,
        animationSpec = tween(durationMillis = 520),
        label = "now_playing_backdrop_bottom"
    )

    val primaryTextColor = if (designPreset == UiDesignPreset.DAVOO_ORIGINAL) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.White
    }
    val secondaryTextColor = if (designPreset == UiDesignPreset.DAVOO_ORIGINAL) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
    } else if (designPreset == UiDesignPreset.LIQUID_GLASS) {
        Color.White.copy(alpha = 0.78f)
    } else {
        Color(0xFFB3B3B3)
    }
    val mutedIconColor = if (designPreset == UiDesignPreset.DAVOO_ORIGINAL) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else if (designPreset == UiDesignPreset.LIQUID_GLASS) {
        Color.White.copy(alpha = 0.80f)
    } else {
        Color(0xFFB3B3B3)
    }

    var showMoreMenu by remember { mutableStateOf(false) }

    val openTab: (NowPlayingTab) -> Unit = { tab ->
        if (onOpenYtMusicTab != null) {
            onOpenYtMusicTab(tab)
        } else if (track != null) {
            when (tab) {
                NowPlayingTab.QUEUE -> onOpenQueue()
                NowPlayingTab.LYRICS -> onShowLyrics(track)
                NowPlayingTab.INFO -> onShowMetadata(track)
            }
        }
    }

    val openLyricsFromGesture: () -> Unit = {
        if (track != null) {
            openTab(NowPlayingTab.LYRICS)
        }
    }

    val density = LocalDensity.current
    var collapseDragY by remember { mutableFloatStateOf(0f) }
    val animatedCollapseDragY by animateFloatAsState(
        targetValue = collapseDragY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "now_playing_collapse_drag"
    )
    val collapseThresholdPx = with(density) { 120.dp.toPx() }
    val isDarkTubePreset = designPreset == UiDesignPreset.DARK_TUBE
    val dynamicGlassTintDark = remember(backdropBottomState.value, backdropMidState.value) {
        lerp(backdropMidState.value, Color.Black, 0.55f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedCollapseDragY.coerceAtLeast(0f)
            }
            .drawBehind {
                val top = backdropTopState.value
                val mid = backdropMidState.value
                val bottom = backdropBottomState.value
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to top,
                        0.52f to mid,
                        1.0f to bottom
                    )
                )
            }
            .statusBarsPadding()
            .then(if (isDarkTubePreset) Modifier else Modifier.navigationBarsPadding())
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
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.action_close),
                        tint = primaryTextColor
                    )
                }
                Text(
                    stringResource(R.string.empty_track_selection),
                    style = MaterialTheme.typography.titleMedium,
                    color = primaryTextColor
                )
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
            val isFullBleedArt = artworkStyle == NowPlayingArtworkStyle.FULL_BLEED
            val horizontalPad = when {
                availWidth < 360.dp -> 16.dp
                designPreset == UiDesignPreset.LIQUID_GLASS -> 24.dp
                designPreset == UiDesignPreset.STREAM_GREEN -> 22.dp
                else -> 18.dp
            }
            val maxContainerWidth = minOf(availWidth, 560.dp)
            val maxArtworkByWidth = if (isFullBleedArt) {
                maxContainerWidth
            } else {
                (maxContainerWidth - (horizontalPad * 2)).coerceAtLeast(120.dp)
            }

            val displayArtist = playbackState.metadata?.artist?.takeIf { it.isNotBlank() } ?: track.artist
            val displayAlbum = playbackState.metadata?.album?.takeIf { it.isNotBlank() } ?: track.album
            val albumLineReserve = if (displayAlbum.isNotBlank() && designPreset == UiDesignPreset.DAVOO_ORIGINAL) 28.dp else 0.dp
            val visualizerReserve = if (visualizerPreferences.enabled && !isTinyHeight && designPreset == UiDesignPreset.DAVOO_ORIGINAL) 34.dp else 0.dp
            val fixedChromeReserve = when (designPreset) {
                UiDesignPreset.DAVOO_ORIGINAL -> when {
                    isTinyHeight -> 372.dp + albumLineReserve + visualizerReserve
                    isUltraCompact -> 378.dp + albumLineReserve + visualizerReserve
                    else -> 386.dp + albumLineReserve + visualizerReserve
                }
                UiDesignPreset.STREAM_GREEN -> if (isUltraCompact) 328.dp else 348.dp
                UiDesignPreset.LIQUID_GLASS -> if (isUltraCompact) 338.dp else 366.dp
                UiDesignPreset.DARK_TUBE -> if (isUltraCompact) 368.dp else 396.dp
            }
            val minArtwork = when {
                isTinyHeight -> 72.dp
                isUltraCompact -> 124.dp
                else -> 188.dp
            }
            val maxArtworkByHeight = (availHeight - fixedChromeReserve).coerceAtLeast(minArtwork)
            val baseArtworkSize = minOf(maxArtworkByWidth, maxArtworkByHeight).coerceIn(minArtwork, 420.dp)
            val artworkSize = if (artworkStyle == NowPlayingArtworkStyle.COMPACT_ELEVATED) {
                (baseArtworkSize * 0.78f).coerceAtLeast(minArtwork * 0.85f)
            } else {
                baseArtworkSize
            }
            val sectionGap = when {
                isTinyHeight -> 4.dp
                isUltraCompact -> 6.dp
                isCompactHeight -> 8.dp
                else -> 12.dp
            }
            val artShadowColor = when (designPreset) {
                UiDesignPreset.LIQUID_GLASS -> Color.Black
                UiDesignPreset.DARK_TUBE -> Color.Black
                UiDesignPreset.STREAM_GREEN -> Color.Black
                UiDesignPreset.DAVOO_ORIGINAL -> accentColor
            }
            val scrollerPositionFlow = if (isCoveredByOverlay) null else livePositionFlow

            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = availHeight)
                    .padding(
                        horizontal = if (isFullBleedArt) 0.dp else horizontalPad,
                        vertical = if (isUltraCompact) 2.dp else 6.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Top Header Bar (preset-tuned styling, shared menu/collapse actions)
                val headerModifier = (if (isFullBleedArt) {
                    Modifier.padding(horizontal = horizontalPad)
                } else {
                    Modifier
                }).then(
                    if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                        Modifier.pointerInput(collapseThresholdPx) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (collapseDragY >= collapseThresholdPx) {
                                        onCollapse()
                                    }
                                    collapseDragY = 0f
                                },
                                onDragCancel = { collapseDragY = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    if (dragAmount > 0f || collapseDragY > 0f) {
                                        change.consume()
                                        collapseDragY = (collapseDragY + dragAmount).coerceAtLeast(0f)
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
                NowPlayingHeader(
                    designPreset = designPreset,
                    folderName = track.folderName,
                    iconStyle = iconStyle,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    outputDevice = outputDevice,
                    playbackState = playbackState,
                    isFavorite = track.isFavorite,
                    onToggleFavorite = { onToggleFavorite(track) },
                    showMoreMenu = showMoreMenu,
                    onShowMoreMenuChange = { showMoreMenu = it },
                    onCollapse = onCollapse,
                    onOpenQueue = onOpenQueue,
                    audioSettings = audioSettings,
                    onOpenEqualizer = onOpenEqualizer,
                    sleepTimerRemainingMs = sleepTimerRemainingMs,
                    stopAfterCurrentTrack = stopAfterCurrentTrack,
                    sleepTimerRemainingFlow = sleepTimerRemainingFlow,
                    stopAfterCurrentFlow = stopAfterCurrentFlow,
                    onOpenSleepTimer = onOpenSleepTimer,
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onEditTags = { onEditTags(track) },
                    onShowMetadata = { onShowMetadata(track) },
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    modifier = headerModifier
                )

                val bodyPaddingMod = if (isFullBleedArt) {
                    Modifier.padding(horizontal = horizontalPad)
                } else {
                    Modifier
                }

                when (designPreset) {
                    UiDesignPreset.DAVOO_ORIGINAL -> {
                        // Upper-Center: Hero Artwork + Optional Visualizer + Audiophile Badges
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isUltraCompact) 4.dp else 7.dp)
                        ) {
                            NowPlayingArtworkCard(
                                track = track,
                                artworkSize = artworkSize,
                                artworkStyle = artworkStyle,
                                cornerStyle = cornerStyle,
                                accentColor = accentColor,
                                shadowColor = artShadowColor,
                                isPlaying = playbackState.isPlaying,
                                isCoveredByOverlay = isCoveredByOverlay,
                                isCompactHeight = isCompactHeight,
                                gestures = gestures,
                                scaleOnPlay = false,
                                backdropBottomColor = backdropBottomState.value,
                                onSkipPrevious = onSkipPrevious,
                                onSkipNext = onSkipNext,
                                onOpenLyrics = openLyricsFromGesture
                            )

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
                                        .then(bodyPaddingMod)
                                        .testTag("now_playing_audio_visualizer")
                                )
                            }

                            NowPlayingAudiophileBadges(
                                track = track,
                                techSpecsLabel = playbackState.techSpecs?.formatBadge(track.format) ?: track.format.label,
                                outputDevice = outputDevice,
                                accentColor = accentColor,
                                isDarkThemeBg = isDarkThemeBg,
                                modifier = bodyPaddingMod
                            )
                        }

                        // Lower-Center: Title/Artist/Album + Favorite + Scrubber + Transport
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(bodyPaddingMod),
                            verticalArrangement = Arrangement.spacedBy(sectionGap * 0.65f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = if (isCompactHeight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor,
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
                                    Spacer(modifier = Modifier.height(if (isTinyHeight) 2.dp else 4.dp))
                                    NowPlayingArtistLink(
                                        artist = displayArtist,
                                        color = secondaryTextColor,
                                        showIcon = true,
                                        onOpenArtist = onOpenArtist
                                    )
                                    if (displayAlbum.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        NowPlayingAlbumLink(
                                            album = displayAlbum,
                                            color = secondaryTextColor,
                                            showIcon = true,
                                            onOpenAlbum = onOpenAlbum
                                        )
                                    }
                                }
                                if (secondaryControls.showFavorite) {
                                    NowPlayingFavoriteButton(
                                        isFavorite = track.isFavorite,
                                        iconStyle = iconStyle,
                                        activeColor = accentColor,
                                        inactiveColor = mutedIconColor,
                                        onClick = { onToggleFavorite(track) }
                                    )
                                }
                            }

                            NowPlayingScrubberSection(
                                fallbackPositionMs = playbackState.positionMs,
                                fallbackDurationMs = playbackState.durationMs,
                                livePositionFlow = scrollerPositionFlow,
                                accentColor = accentColor,
                                progressStyle = progressStyle,
                                customInactiveTrackColor = customSliderTrackColor,
                                timestampColor = mutedIconColor,
                                isPlaying = playbackState.isPlaying && !isCoveredByOverlay,
                                onSeekTo = onSeekTo
                            )

                            NowPlayingTransportRow(
                                playbackState = playbackState,
                                iconStyle = iconStyle,
                                transportShape = transportShape,
                                playContainerColor = accentColor,
                                playContentColor = ThemePalette.bestContrastingTextColor(accentColor),
                                iconTint = primaryTextColor,
                                activeTint = accentColor,
                                inactiveTint = mutedIconColor,
                                playSize = if (isUltraCompact) 54.dp else if (isCompactHeight) 58.dp else 64.dp,
                                skipIconSize = 32.dp,
                                showShuffle = secondaryControls.showShuffle,
                                showRepeat = secondaryControls.showRepeat,
                                showActiveDots = false,
                                cornerPillDp = cornerStyle.pillRadiusDp,
                                onSetShuffleMode = onSetShuffleMode,
                                onSkipPrevious = onSkipPrevious,
                                onSkipCategory = onSkipCategory,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                                onCycleRepeat = onCycleRepeat
                            )
                        }

                        if (secondaryControls.showBottomTabs) {
                            NowPlayingYtMusicBottomBar(
                                accentColor = accentColor,
                                compact = isTinyHeight,
                                cornerRadiusDp = cornerStyle.cardRadiusDp,
                                onSelectTab = openTab,
                                modifier = bodyPaddingMod
                            )
                        }
                    }

                    UiDesignPreset.STREAM_GREEN -> {
                        // Artwork centered with clean soft rounded corners and subtle depth
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isUltraCompact) 6.dp else 10.dp)
                        ) {
                            NowPlayingArtworkCard(
                                track = track,
                                artworkSize = artworkSize,
                                artworkStyle = artworkStyle,
                                cornerStyle = cornerStyle,
                                accentColor = accentColor,
                                shadowColor = artShadowColor,
                                isPlaying = playbackState.isPlaying,
                                isCoveredByOverlay = isCoveredByOverlay,
                                isCompactHeight = isCompactHeight,
                                gestures = gestures,
                                scaleOnPlay = false,
                                backdropBottomColor = backdropBottomState.value,
                                onSkipPrevious = onSkipPrevious,
                                onSkipNext = onSkipNext,
                                onOpenLyrics = openLyricsFromGesture
                            )
                        }

                        // Lower stack: Title/Artist + Green Heart | Scrubber | Big Solid Circle Play | Secondary Actions
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(bodyPaddingMod),
                            verticalArrangement = Arrangement.spacedBy(sectionGap * 0.85f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor,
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
                                    Spacer(modifier = Modifier.height(2.dp))
                                    NowPlayingArtistLink(
                                        artist = displayArtist,
                                        color = secondaryTextColor,
                                        showIcon = false,
                                        onOpenArtist = onOpenArtist
                                    )
                                }
                                if (secondaryControls.showFavorite) {
                                    NowPlayingFavoriteButton(
                                        isFavorite = track.isFavorite,
                                        iconStyle = iconStyle,
                                        activeColor = accentColor,
                                        inactiveColor = Color.White,
                                        onClick = { onToggleFavorite(track) }
                                    )
                                }
                            }

                            NowPlayingScrubberSection(
                                fallbackPositionMs = playbackState.positionMs,
                                fallbackDurationMs = playbackState.durationMs,
                                livePositionFlow = scrollerPositionFlow,
                                accentColor = Color(0xFF1DB954),
                                activeDotColor = Color(0xFF1DB954),
                                designPreset = designPreset,
                                progressStyle = progressStyle,
                                customInactiveTrackColor = customSliderTrackColor ?: Color.White.copy(alpha = 0.22f),
                                timestampColor = secondaryTextColor,
                                isPlaying = playbackState.isPlaying && !isCoveredByOverlay,
                                onSeekTo = onSeekTo
                            )

                            NowPlayingTransportRow(
                                playbackState = playbackState,
                                iconStyle = iconStyle,
                                transportShape = transportShape,
                                playContainerColor = accentColor,
                                playContentColor = ThemePalette.bestContrastingTextColor(accentColor),
                                iconTint = Color.White,
                                activeTint = accentColor,
                                inactiveTint = Color.White.copy(alpha = 0.85f),
                                playSize = if (isUltraCompact) 60.dp else 68.dp,
                                skipIconSize = 36.dp,
                                showShuffle = secondaryControls.showShuffle,
                                showRepeat = secondaryControls.showRepeat,
                                showActiveDots = true,
                                cornerPillDp = cornerStyle.pillRadiusDp,
                                onSetShuffleMode = onSetShuffleMode,
                                onSkipPrevious = onSkipPrevious,
                                onSkipCategory = onSkipCategory,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                                onCycleRepeat = onCycleRepeat
                            )

                            if (secondaryControls.showBottomTabs) {
                                NowPlayingStreamGreenBottomActions(
                                    outputDevice = outputDevice,
                                    accentColor = accentColor,
                                    lyricsPillColor = currentDynamicColors?.vibrantCardColor ?: Color(0xFF282828),
                                    compact = isTinyHeight,
                                    onSelectTab = openTab
                                )
                            }
                        }
                    }

                    UiDesignPreset.LIQUID_GLASS -> {
                        // Large squircle artwork with gentle scale-on-play and diffuse ambient shadow
                        NowPlayingArtworkCard(
                            track = track,
                            artworkSize = artworkSize,
                            artworkStyle = artworkStyle,
                            cornerStyle = cornerStyle,
                            accentColor = Color.White,
                            shadowColor = Color.Black,
                            isPlaying = playbackState.isPlaying,
                            isCoveredByOverlay = isCoveredByOverlay,
                            isCompactHeight = isCompactHeight,
                            gestures = gestures,
                            scaleOnPlay = true,
                            backdropBottomColor = backdropBottomState.value,
                            onSkipPrevious = onSkipPrevious,
                            onSkipNext = onSkipNext,
                            onOpenLyrics = openLyricsFromGesture
                        )

                        // Centered Title + Artist — Album | Thick Knobless Scrubber | Clean Unfilled Play
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(bodyPaddingMod),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(sectionGap)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = track.title,
                                    style = if (isCompactHeight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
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
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = displayArtist,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = secondaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable(enabled = onOpenArtist != null && displayArtist.isNotBlank()) {
                                                onOpenArtist?.invoke(displayArtist)
                                            }
                                            .testTag("now_playing_artist_link")
                                    )
                                    if (displayAlbum.isNotBlank()) {
                                        Text(
                                            text = " — ",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = secondaryTextColor.copy(alpha = 0.6f)
                                        )
                                        Text(
                                            text = displayAlbum,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = secondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(enabled = onOpenAlbum != null) {
                                                    onOpenAlbum?.invoke(displayAlbum)
                                                }
                                                .testTag("now_playing_album_link")
                                        )
                                    }
                                }
                            }

                            NowPlayingScrubberSection(
                                fallbackPositionMs = playbackState.positionMs,
                                fallbackDurationMs = playbackState.durationMs,
                                livePositionFlow = scrollerPositionFlow,
                                accentColor = Color.White,
                                designPreset = designPreset,
                                progressStyle = progressStyle,
                                customInactiveTrackColor = customSliderTrackColor ?: Color.White.copy(alpha = 0.24f),
                                timestampColor = Color.White.copy(alpha = 0.72f),
                                isPlaying = playbackState.isPlaying && !isCoveredByOverlay,
                                onSeekTo = onSeekTo
                            )

                            NowPlayingTransportRow(
                                playbackState = playbackState,
                                iconStyle = iconStyle,
                                transportShape = TransportButtonShape.PLAIN,
                                playContainerColor = Color.Transparent,
                                playContentColor = Color.White,
                                iconTint = Color.White,
                                activeTint = Color.White,
                                inactiveTint = Color.White.copy(alpha = 0.56f),
                                playSize = if (isUltraCompact) 60.dp else 66.dp,
                                skipIconSize = 38.dp,
                                useFastIcons = true,
                                showShuffle = secondaryControls.showShuffle,
                                showRepeat = secondaryControls.showRepeat,
                                showActiveDots = true,
                                cornerPillDp = cornerStyle.pillRadiusDp,
                                onSetShuffleMode = onSetShuffleMode,
                                onSkipPrevious = onSkipPrevious,
                                onSkipCategory = onSkipCategory,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                                onCycleRepeat = onCycleRepeat
                            )

                            NowPlayingVolumeSlider(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                            )
                        }

                        if (secondaryControls.showBottomTabs) {
                            NowPlayingLiquidGlassBottomBar(
                                tintColor = dynamicGlassTintDark,
                                compact = isTinyHeight,
                                onSelectTab = openTab,
                                modifier = bodyPaddingMod
                            )
                        }
                    }

                    UiDesignPreset.DARK_TUBE -> {
                        // Crisp square artwork centered on pure AMOLED black
                        NowPlayingArtworkCard(
                            track = track,
                            artworkSize = artworkSize,
                            artworkStyle = artworkStyle,
                            cornerStyle = cornerStyle,
                            accentColor = accentColor,
                            shadowColor = Color.Black,
                            isPlaying = playbackState.isPlaying,
                            isCoveredByOverlay = isCoveredByOverlay,
                            isCompactHeight = isCompactHeight,
                            gestures = gestures,
                            scaleOnPlay = false,
                            backdropBottomColor = Color.Black,
                            onSkipPrevious = onSkipPrevious,
                            onSkipNext = onSkipNext,
                            onOpenLyrics = openLyricsFromGesture
                        )

                        // Title + Artist·Album | Horizontal Action Pills | Rectangular Expanding Bar | High-contrast Controls
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(sectionGap * 0.85f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(bodyPaddingMod)
                            ) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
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
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = displayArtist,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = secondaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable(enabled = onOpenArtist != null && displayArtist.isNotBlank()) {
                                                onOpenArtist?.invoke(displayArtist)
                                            }
                                            .testTag("now_playing_artist_link")
                                    )
                                    if (displayAlbum.isNotBlank()) {
                                        Text(
                                            text = " · ",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = secondaryTextColor
                                        )
                                        Text(
                                            text = displayAlbum,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = secondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(enabled = onOpenAlbum != null) {
                                                    onOpenAlbum?.invoke(displayAlbum)
                                                }
                                                .testTag("now_playing_album_link")
                                        )
                                    }
                                }
                            }

                            NowPlayingDarkTubeActionPills(
                                track = track,
                                accentColor = accentColor,
                                showFavorite = secondaryControls.showFavorite,
                                onToggleFavorite = { onToggleFavorite(track) },
                                onOpenLyrics = { openTab(NowPlayingTab.LYRICS) },
                                onSaveToPlaylist = { onAddToPlaylist(track) },
                                onShare = onShareLyricsSnippet?.let { share -> { share(track) } },
                                onOpenInfo = { openTab(NowPlayingTab.INFO) },
                                horizontalPadding = if (isFullBleedArt) horizontalPad else 0.dp
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(bodyPaddingMod),
                                verticalArrangement = Arrangement.spacedBy(sectionGap * 0.7f)
                            ) {
                                NowPlayingScrubberSection(
                                    fallbackPositionMs = playbackState.positionMs,
                                    fallbackDurationMs = playbackState.durationMs,
                                    livePositionFlow = scrollerPositionFlow,
                                    accentColor = Color(0xFFFF0033),
                                    designPreset = designPreset,
                                    progressStyle = progressStyle,
                                    customInactiveTrackColor = customSliderTrackColor ?: Color.White.copy(alpha = 0.22f),
                                    timestampColor = secondaryTextColor,
                                    isPlaying = playbackState.isPlaying && !isCoveredByOverlay,
                                    onSeekTo = onSeekTo
                                )

                                NowPlayingTransportRow(
                                    playbackState = playbackState,
                                    iconStyle = iconStyle,
                                    transportShape = transportShape,
                                    playContainerColor = Color.White,
                                    playContentColor = ThemePalette.ensureMinimumContrast(
                                        desiredFg = accentColor,
                                        background = Color.White,
                                        minRatio = 3.0f
                                    ),
                                    iconTint = Color.White,
                                    activeTint = Color.White,
                                    inactiveTint = Color.White.copy(alpha = 0.72f),
                                    playSize = if (isUltraCompact) 60.dp else 68.dp,
                                    skipIconSize = 36.dp,
                                    showShuffle = secondaryControls.showShuffle,
                                    showRepeat = secondaryControls.showRepeat,
                                    showActiveDots = true,
                                    cornerPillDp = cornerStyle.pillRadiusDp,
                                    onSetShuffleMode = onSetShuffleMode,
                                    onSkipPrevious = onSkipPrevious,
                                    onSkipCategory = onSkipCategory,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onSkipNext = onSkipNext,
                                    onCycleRepeat = onCycleRepeat
                                )
                            }
                        }

                        if (secondaryControls.showBottomTabs) {
                            NowPlayingDarkTubePullUpQueue(
                                accentColor = Color(0xFFFF0033),
                                onOpenQueue = { openTab(NowPlayingTab.QUEUE) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Spacer(modifier = Modifier.navigationBarsPadding())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingHeader(
    designPreset: UiDesignPreset,
    folderName: String,
    iconStyle: UiIconStyle,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    outputDevice: AudioOutputDeviceInfo,
    playbackState: PlaybackUiState,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    showMoreMenu: Boolean,
    onShowMoreMenuChange: (Boolean) -> Unit,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    audioSettings: AudioSettings,
    onOpenEqualizer: () -> Unit,
    sleepTimerRemainingMs: Long?,
    stopAfterCurrentTrack: Boolean,
    sleepTimerRemainingFlow: StateFlow<Long?>?,
    stopAfterCurrentFlow: StateFlow<Boolean>?,
    onOpenSleepTimer: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onEditTags: () -> Unit,
    onShowMetadata: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquidGlass = designPreset == UiDesignPreset.LIQUID_GLASS
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLiquidGlass) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .liquidGlassSurface(
                        shape = CircleShape,
                        tintColor = Color(0xFF1C1C20),
                        baseAlpha = 0.26f,
                        topSheenAlpha = 0.24f,
                        borderTopAlpha = 0.45f
                    )
                    .clickable(enabled = onToggleFavorite != null) { onToggleFavorite?.invoke() }
                    .testTag("now_playing_favorite_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite
                    ),
                    tint = if (isFavorite) Color(0xFFFA243C) else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            IconButton(
                onClick = onCollapse,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_collapse_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.action_minimize_player),
                    tint = primaryTextColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (designPreset) {
                UiDesignPreset.DARK_TUBE -> {
                    Text(
                        text = stringResource(R.string.label_now_playing),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UiDesignPreset.LIQUID_GLASS -> {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onCollapse)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("now_playing_collapse_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.42f))
                        )
                    }
                }
                UiDesignPreset.STREAM_GREEN -> {
                    Text(
                        text = stringResource(R.string.label_playback_source),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = folderName.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UiDesignPreset.DAVOO_ORIGINAL -> {
                    Text(
                        text = stringResource(R.string.label_playback_source),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = folderName,
                        style = MaterialTheme.typography.labelLarge,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (designPreset == UiDesignPreset.DARK_TUBE) {
                val outputIcon = when {
                    outputDevice.isUsbDac -> Icons.Rounded.Usb
                    outputDevice.isBluetooth -> Icons.Rounded.BluetoothAudio
                    outputDevice.isWired -> Icons.Rounded.Headphones
                    else -> Icons.Rounded.Speaker
                }
                IconButton(
                    onClick = onShowMetadata,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_output_badge")
                ) {
                    Icon(
                        imageVector = outputIcon,
                        contentDescription = stringResource(R.string.action_active_audio_output),
                        tint = primaryTextColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { onShowMoreMenuChange(true) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_more_menu_button")
                ) {
                    Icon(
                        imageVector = UiIconProvider.moreVert(iconStyle),
                        contentDescription = stringResource(R.string.action_playback_options),
                        tint = primaryTextColor
                    )
                }

                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { onShowMoreMenuChange(false) },
                    modifier = Modifier.testTag("now_playing_more_dropdown")
                ) {
                    if (isLiquidGlass) {
                        DropdownMenuItem(
                            text = { Text(stringResource(playbackState.shuffleMode.labelRes)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = UiIconProvider.shuffle(iconStyle),
                                    contentDescription = null,
                                    tint = if (playbackState.shuffleEnabled) Color(0xFFFA243C) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                onShowMoreMenuChange(false)
                                onToggleShuffle()
                            },
                            modifier = Modifier.testTag("now_playing_menu_shuffle")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_repeat)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = UiIconProvider.repeat(
                                        iconStyle,
                                        repeatOne = playbackState.repeatMode == Player.REPEAT_MODE_ONE
                                    ),
                                    contentDescription = null,
                                    tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) Color(0xFFFA243C) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                onShowMoreMenuChange(false)
                                onCycleRepeat()
                            },
                            modifier = Modifier.testTag("now_playing_menu_repeat")
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.queue_title)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                        onClick = {
                            onShowMoreMenuChange(false)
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
                        leadingIcon = { Icon(Icons.Rounded.Equalizer, contentDescription = null) },
                        onClick = {
                            onShowMoreMenuChange(false)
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
                            onShowMoreMenuChange(false)
                            onOpenSleepTimer()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_save_to_playlist)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                        onClick = {
                            onShowMoreMenuChange(false)
                            onAddToPlaylist()
                        },
                        modifier = Modifier.testTag("now_playing_menu_add_playlist")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_edit_tags)) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            onShowMoreMenuChange(false)
                            onEditTags()
                        },
                        modifier = Modifier.testTag("now_playing_menu_edit_tags")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_technical_metadata)) },
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        onClick = {
                            onShowMoreMenuChange(false)
                            onShowMetadata()
                        },
                        modifier = Modifier.testTag("now_playing_menu_metadata")
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingArtworkCard(
    track: AudioTrack,
    artworkSize: Dp,
    artworkStyle: NowPlayingArtworkStyle,
    cornerStyle: UiCornerStyle,
    accentColor: Color,
    shadowColor: Color,
    isPlaying: Boolean,
    isCoveredByOverlay: Boolean,
    isCompactHeight: Boolean,
    gestures: NowPlayingGestures,
    scaleOnPlay: Boolean,
    backdropBottomColor: Color,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenLyrics: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var dragOffsetX by remember(track.id) { mutableFloatStateOf(0f) }
    var dragOffsetY by remember(track.id) { mutableFloatStateOf(0f) }
    val animatedDragX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(stiffness = 480f),
        label = "artwork_swipe_x"
    )
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(stiffness = 480f),
        label = "artwork_swipe_y"
    )
    val playScale by animateFloatAsState(
        targetValue = if (!scaleOnPlay || isPlaying) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "artwork_play_scale"
    )

    var vinylRotationDeg by remember(track.id) { mutableFloatStateOf(0f) }
    LaunchedEffect(track.id, artworkStyle, isPlaying, isCoveredByOverlay, lifecycleOwner) {
        if (artworkStyle == NowPlayingArtworkStyle.SPINNING_VINYL &&
            isPlaying &&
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
        NowPlayingArtworkStyle.SQUARE,
        NowPlayingArtworkStyle.FULL_BLEED -> 0.dp
        NowPlayingArtworkStyle.FRAMED_SQUARE -> 6.dp
        NowPlayingArtworkStyle.ROUNDED -> cornerStyle.cardRadiusDp.coerceAtLeast(10).dp
        NowPlayingArtworkStyle.COMPACT_ELEVATED -> 18.dp
        NowPlayingArtworkStyle.SQUIRCLE -> 28.dp
        NowPlayingArtworkStyle.FIXED_CIRCLE,
        NowPlayingArtworkStyle.SPINNING_VINYL -> artworkSize / 2
    }
    val artworkShape: Shape = when (artworkStyle) {
        NowPlayingArtworkStyle.SQUARE,
        NowPlayingArtworkStyle.FULL_BLEED -> RectangleShape
        NowPlayingArtworkStyle.FRAMED_SQUARE,
        NowPlayingArtworkStyle.ROUNDED,
        NowPlayingArtworkStyle.SQUIRCLE,
        NowPlayingArtworkStyle.COMPACT_ELEVATED -> RoundedCornerShape(artworkCornerDp)
        NowPlayingArtworkStyle.FIXED_CIRCLE,
        NowPlayingArtworkStyle.SPINNING_VINYL -> CircleShape
    }

    val shadowElevationDp = when (artworkStyle) {
        NowPlayingArtworkStyle.FULL_BLEED -> 0.dp
        NowPlayingArtworkStyle.COMPACT_ELEVATED -> 26.dp
        else -> if (isCompactHeight) 14.dp else 20.dp
    }

    val gestureModifier = if (gestures.swipeLeftRightTrack || gestures.swipeUpLyrics) {
        Modifier.pointerInput(track.id, gestures.swipeLeftRightTrack, gestures.swipeUpLyrics) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var totalX = 0f
                var totalY = 0f
                var lock = 0 // 0 = undecided, 1 = horizontal, 2 = vertical up, -1 = pass through (down)
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull() ?: break
                    if (!change.pressed) {
                        when (lock) {
                            1 -> {
                                if (totalX < -105f) {
                                    onSkipNext()
                                } else if (totalX > 105f) {
                                    onSkipPrevious()
                                }
                            }
                            2 -> {
                                if (totalY < -90f) {
                                    onOpenLyrics()
                                }
                            }
                        }
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                        break
                    }
                    val delta = change.positionChange()
                    totalX += delta.x
                    totalY += delta.y

                    if (lock == 0) {
                        val absX = abs(totalX)
                        val absY = abs(totalY)
                        if (absX > touchSlop || absY > touchSlop) {
                            lock = when {
                                absX >= absY && gestures.swipeLeftRightTrack -> 1
                                totalY < 0f && absY > absX && gestures.swipeUpLyrics -> 2
                                else -> -1 // Never intercept swipe-down to minimize or vertical scroll
                            }
                        }
                    }

                    when (lock) {
                        1 -> {
                            change.consume()
                            dragOffsetX = totalX.coerceIn(-180f, 180f)
                        }
                        2 -> {
                            change.consume()
                            dragOffsetY = totalY.coerceIn(-140f, 0f)
                        }
                        -1 -> {
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                            break
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .size(artworkSize)
            .then(gestureModifier)
            .testTag("now_playing_artwork"),
        contentAlignment = Alignment.Center
    ) {
        // Non-rotating GPU shadow layer so spinning vinyl doesn't recompute shadow outline every frame
        if (shadowElevationDp > 0.dp) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = animatedDragX * 0.42f
                        translationY = animatedDragY * 0.35f
                        scaleX = playScale
                        scaleY = playScale
                        shadowElevation = shadowElevationDp.toPx()
                        shape = artworkShape
                        ambientShadowColor = shadowColor
                        spotShadowColor = shadowColor
                        clip = false
                    }
            )
        }

        val innerTransformModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = animatedDragX * 0.42f
                translationY = animatedDragY * 0.35f
                scaleX = playScale
                scaleY = playScale
                rotationZ = if (artworkStyle == NowPlayingArtworkStyle.SPINNING_VINYL) {
                    vinylRotationDeg + (animatedDragX / 45f).coerceIn(-6f, 6f)
                } else {
                    (animatedDragX / 45f).coerceIn(-6f, 6f)
                }
                shape = artworkShape
                clip = true
            }

        Box(
            modifier = innerTransformModifier.then(
                when (artworkStyle) {
                    NowPlayingArtworkStyle.SPINNING_VINYL -> Modifier.border(
                        width = 4.dp,
                        color = Color(0xFF14151A).copy(alpha = 0.88f),
                        shape = CircleShape
                    )
                    NowPlayingArtworkStyle.FIXED_CIRCLE -> Modifier.border(
                        width = 1.5.dp,
                        color = accentColor.copy(alpha = 0.42f),
                        shape = CircleShape
                    )
                    NowPlayingArtworkStyle.FRAMED_SQUARE -> Modifier
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), artworkShape)
                        .padding(10.dp)
                    NowPlayingArtworkStyle.COMPACT_ELEVATED -> Modifier.border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.16f),
                        shape = artworkShape
                    )
                    else -> Modifier
                }
            ),
            contentAlignment = Alignment.Center
        ) {
            AudioAlbumArtThumbnail(
                audioUri = track.contentUri,
                albumArtUri = track.albumArtUri,
                contentDescription = track.album,
                cornerRadius = if (artworkStyle == NowPlayingArtworkStyle.FRAMED_SQUARE) 4.dp else artworkCornerDp,
                thumbnailSizePx = 720,
                modifier = Modifier.fillMaxSize()
            )
            if (artworkStyle == NowPlayingArtworkStyle.FULL_BLEED) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .align(Alignment.BottomCenter)
                        .drawBehind {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, backdropBottomColor)
                                )
                            )
                        }
                )
            }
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
    }
}

@Composable
private fun NowPlayingAudiophileBadges(
    track: AudioTrack,
    techSpecsLabel: String,
    outputDevice: AudioOutputDeviceInfo,
    accentColor: Color,
    isDarkThemeBg: Boolean,
    modifier: Modifier = Modifier
) {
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
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        val sizeText = formatFileSize(track.sizeBytes)
        val fullBadge = if (sizeText.isNotEmpty()) "$techSpecsLabel · $sizeText" else techSpecsLabel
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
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
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NowPlayingArtistLink(
    artist: String,
    color: Color,
    showIcon: Boolean,
    onOpenArtist: ((String) -> Unit)?
) {
    Row(
        modifier = Modifier
            .wrapContentWidth(Alignment.Start)
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = onOpenArtist != null && artist.isNotBlank()) {
                onOpenArtist?.invoke(artist)
            }
            .padding(vertical = 2.dp)
            .testTag("now_playing_artist_link"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = artist,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Normal,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (showIcon) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun NowPlayingAlbumLink(
    album: String,
    color: Color,
    showIcon: Boolean,
    onOpenAlbum: ((String) -> Unit)?
) {
    Row(
        modifier = Modifier
            .wrapContentWidth(Alignment.Start)
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = onOpenAlbum != null) {
                onOpenAlbum?.invoke(album)
            }
            .padding(vertical = 2.dp)
            .testTag("now_playing_album_link"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = album,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Normal,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (showIcon) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun NowPlayingFavoriteButton(
    isFavorite: Boolean,
    iconStyle: UiIconStyle,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("now_playing_favorite_button")
    ) {
        Icon(
            imageVector = UiIconProvider.favorite(iconStyle, isFavorite),
            contentDescription = stringResource(
                if (isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite
            ),
            tint = if (isFavorite) activeColor else inactiveColor,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun NowPlayingTransportRow(
    playbackState: PlaybackUiState,
    iconStyle: UiIconStyle,
    transportShape: TransportButtonShape,
    playContainerColor: Color,
    playContentColor: Color,
    iconTint: Color,
    activeTint: Color,
    inactiveTint: Color,
    playSize: Dp,
    skipIconSize: Dp,
    showShuffle: Boolean,
    showRepeat: Boolean,
    showActiveDots: Boolean,
    cornerPillDp: Int,
    useFastIcons: Boolean = false,
    onSetShuffleMode: (PlaybackShuffleMode) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipCategory: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    var shuffleMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showShuffle) {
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
                    tint = if (playbackState.shuffleEnabled) activeTint else inactiveTint,
                    modifier = Modifier.align(Alignment.Center)
                )
                if (showActiveDots && playbackState.shuffleEnabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(activeTint)
                    )
                }
                if (playbackState.shuffleMode != PlaybackShuffleMode.OFF &&
                    playbackState.shuffleMode != PlaybackShuffleMode.ALL
                ) {
                    Surface(
                        shape = CircleShape,
                        color = activeTint,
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
                                color = ThemePalette.bestContrastingTextColor(activeTint),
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
                                    tint = if (isSelected) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(mode.labelRes),
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) activeTint else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = activeTint,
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
                                    if (isSelected) mod.background(activeTint.copy(alpha = 0.12f)) else mod
                                }
                                .testTag("shuffle_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = onSkipPrevious,
                    onLongClick = { onSkipCategory(-1) }
                )
                .testTag("now_playing_prev_button")
        ) {
            Icon(
                imageVector = if (useFastIcons) Icons.Rounded.FastRewind else UiIconProvider.skipPrevious(iconStyle),
                contentDescription = stringResource(R.string.action_previous_track),
                tint = iconTint,
                modifier = Modifier
                    .size(skipIconSize)
                    .align(Alignment.Center)
            )
        }

        NowPlayingPlayPauseButton(
            isPlaying = playbackState.isPlaying,
            iconStyle = iconStyle,
            transportShape = transportShape,
            cornerPillDp = cornerPillDp,
            containerColor = playContainerColor,
            contentColor = playContentColor,
            plainTint = iconTint,
            size = playSize,
            onClick = onTogglePlayPause
        )

        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = onSkipNext,
                    onLongClick = { onSkipCategory(1) }
                )
                .testTag("now_playing_next_button")
        ) {
            Icon(
                imageVector = if (useFastIcons) Icons.Rounded.FastForward else UiIconProvider.skipNext(iconStyle),
                contentDescription = stringResource(R.string.action_next_track),
                tint = iconTint,
                modifier = Modifier
                    .size(skipIconSize)
                    .align(Alignment.Center)
            )
        }

        if (showRepeat) {
            val repeatActive = playbackState.repeatMode != Player.REPEAT_MODE_OFF
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCycleRepeat)
                    .testTag("now_playing_repeat_button")
            ) {
                Icon(
                    imageVector = UiIconProvider.repeat(
                        iconStyle,
                        repeatOne = playbackState.repeatMode == Player.REPEAT_MODE_ONE
                    ),
                    contentDescription = stringResource(R.string.action_repeat),
                    tint = if (repeatActive) activeTint else inactiveTint,
                    modifier = Modifier.align(Alignment.Center)
                )
                if (showActiveDots && repeatActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(activeTint)
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingPlayPauseButton(
    isPlaying: Boolean,
    iconStyle: UiIconStyle,
    transportShape: TransportButtonShape,
    cornerPillDp: Int,
    containerColor: Color,
    contentColor: Color,
    plainTint: Color,
    size: Dp,
    onClick: () -> Unit
) {
    val iconVector = if (isPlaying) UiIconProvider.pause(iconStyle) else UiIconProvider.play(iconStyle)
    val contentDesc = stringResource(if (isPlaying) R.string.action_pause else R.string.action_play)

    when (transportShape) {
        TransportButtonShape.PLAIN -> {
            IconButton(
                onClick = onClick,
                modifier = Modifier
                    .size(size)
                    .testTag("now_playing_play_pause_button")
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = contentDesc,
                    tint = plainTint,
                    modifier = Modifier.size(size * 0.72f)
                )
            }
        }

        TransportButtonShape.OUTLINED -> {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(2.dp, plainTint.copy(alpha = 0.88f)),
                modifier = Modifier
                    .size(size)
                    .testTag("now_playing_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = contentDesc,
                        tint = plainTint,
                        modifier = Modifier.size(size * 0.54f)
                    )
                }
            }
        }

        TransportButtonShape.SQUIRCLE -> {
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(cornerPillDp.coerceIn(14, 24).dp),
                color = containerColor,
                modifier = Modifier
                    .size(size)
                    .testTag("now_playing_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = contentDesc,
                        tint = contentColor,
                        modifier = Modifier.size(size * 0.54f)
                    )
                }
            }
        }

        TransportButtonShape.CIRCLE -> {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = containerColor,
                modifier = Modifier
                    .size(size)
                    .testTag("now_playing_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = contentDesc,
                        tint = contentColor,
                        modifier = Modifier.size(size * 0.54f)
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
    onSelectTab: (NowPlayingTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(cornerRadiusDp.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = modifier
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NowPlayingStreamGreenBottomActions(
    outputDevice: AudioOutputDeviceInfo,
    accentColor: Color,
    lyricsPillColor: Color,
    compact: Boolean,
    onSelectTab: (NowPlayingTab) -> Unit
) {
    val outputIcon = when {
        outputDevice.isUsbDac -> Icons.Rounded.Usb
        outputDevice.isBluetooth -> Icons.Rounded.BluetoothAudio
        outputDevice.isWired -> Icons.Rounded.Headphones
        else -> Icons.Rounded.Speaker
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = if (compact) 2.dp else 6.dp)
            .testTag("now_playing_yt_bottom_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onSelectTab(NowPlayingTab.INFO) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("now_playing_tab_bar_info")
        ) {
            Icon(
                imageVector = outputIcon,
                contentDescription = stringResource(R.string.action_active_audio_output),
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { onSelectTab(NowPlayingTab.LYRICS) },
                shape = RoundedCornerShape(100.dp),
                color = lyricsPillColor,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_lyrics_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_lyrics),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = { onSelectTab(NowPlayingTab.QUEUE) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_tab_bar_queue")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = stringResource(R.string.queue_title),
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun NowPlayingVolumeSlider(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVolume = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var currentVolume by remember(audioManager) {
        mutableIntStateOf(audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0)
    }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    DisposableEffect(context, audioManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                    currentVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: currentVolume
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val displayedFraction = dragFraction ?: (currentVolume.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = modifier.testTag("now_playing_volume_slider_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(18.dp)
        )
        CustomPresetSlider(
            value = displayedFraction,
            onValueChange = { fraction ->
                dragFraction = fraction
                val target = (fraction * maxVolume).toInt().coerceIn(0, maxVolume)
                if (target != currentVolume) {
                    currentVolume = target
                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                }
            },
            onValueChangeFinished = { dragFraction = null },
            idleHeight = 6.dp,
            activeHeight = 10.dp,
            activeColor = Color.White.copy(alpha = 0.92f),
            trackColor = Color.White.copy(alpha = 0.22f),
            cornerRadiusFraction = 0.5f,
            showThumb = false,
            modifier = Modifier
                .weight(1f)
                .testTag("now_playing_volume_slider")
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun NowPlayingLiquidGlassBottomBar(
    tintColor: Color,
    compact: Boolean,
    onSelectTab: (NowPlayingTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (compact) 0.dp else 4.dp, bottom = 4.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                tintColor = tintColor,
                baseAlpha = 0.34f,
                topSheenAlpha = 0.28f,
                borderTopAlpha = 0.55f
            )
            .testTag("now_playing_yt_bottom_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NowPlayingGlassTabItem(
                icon = Icons.Rounded.Lyrics,
                label = stringResource(R.string.label_lyrics),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_lyrics_button"),
                onClick = { onSelectTab(NowPlayingTab.LYRICS) }
            )
            NowPlayingGlassTabItem(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = stringResource(R.string.label_queue),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_tab_bar_queue"),
                onClick = { onSelectTab(NowPlayingTab.QUEUE) }
            )
            NowPlayingGlassTabItem(
                icon = Icons.Rounded.Info,
                label = stringResource(NowPlayingTab.INFO.labelRes),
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
private fun NowPlayingGlassTabItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NowPlayingDarkTubeActionPills(
    track: AudioTrack,
    accentColor: Color,
    showFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenLyrics: () -> Unit,
    onSaveToPlaylist: () -> Unit,
    onShare: (() -> Unit)?,
    onOpenInfo: () -> Unit,
    horizontalPadding: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showFavorite) {
            NowPlayingActionPill(
                icon = if (track.isFavorite) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                label = stringResource(R.string.label_like),
                active = track.isFavorite,
                accentColor = accentColor,
                modifier = Modifier.testTag("now_playing_favorite_button"),
                onClick = onToggleFavorite
            )
        }
        NowPlayingActionPill(
            icon = Icons.Rounded.Lyrics,
            label = stringResource(R.string.label_lyrics),
            active = false,
            accentColor = accentColor,
            modifier = Modifier.testTag("now_playing_lyrics_button"),
            onClick = onOpenLyrics
        )
        NowPlayingActionPill(
            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
            label = stringResource(R.string.label_save),
            active = false,
            accentColor = accentColor,
            onClick = onSaveToPlaylist
        )
        if (onShare != null) {
            NowPlayingActionPill(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.action_share),
                active = false,
                accentColor = accentColor,
                onClick = onShare
            )
        }
        NowPlayingActionPill(
            icon = Icons.Rounded.Info,
            label = stringResource(NowPlayingTab.INFO.labelRes),
            active = false,
            accentColor = accentColor,
            modifier = Modifier.testTag("now_playing_tab_bar_info"),
            onClick = onOpenInfo
        )
    }
}

@Composable
private fun NowPlayingActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(100.dp),
        color = if (active) accentColor.copy(alpha = 0.22f) else Color(0xFF1F1F1F),
        border = BorderStroke(
            0.75.dp,
            if (active) accentColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.08f)
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accentColor else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun NowPlayingDarkTubePullUpQueue(
    accentColor: Color,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnOpenQueue by rememberUpdatedState(onOpenQueue)
    val sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    Surface(
        onClick = onOpenQueue,
        shape = sheetShape,
        color = Color(0xFF141416),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var dragSum = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragSum = 0f },
                    onDragEnd = {
                        if (dragSum < -48f) {
                            latestOnOpenQueue()
                        }
                        dragSum = 0f
                    },
                    onDragCancel = { dragSum = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        if (dragAmount < 0f || dragSum < 0f) {
                            change.consume()
                            dragSum += dragAmount
                        }
                    }
                )
            }
            .minimumInteractiveComponentSize()
            .testTag("now_playing_tab_bar_queue")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .testTag("now_playing_yt_bottom_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_up_next_queue),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.queue_title),
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(22.dp)
                )
            }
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
        leadingIcon = { Icon(Icons.Rounded.Bedtime, contentDescription = null) },
        onClick = onClick,
        modifier = Modifier.testTag("now_playing_menu_timer")
    )
}

@Composable
fun CustomPresetSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
    idleHeight: Dp,
    activeHeight: Dp,
    activeColor: Color,
    trackColor: Color,
    cornerRadiusFraction: Float = 0.5f,
    showThumb: Boolean = false,
    thumbRadius: Dp = 5.dp,
    activeThumbRadius: Dp = 7.dp,
    showThumbOnlyWhenDragging: Boolean = false
) {
    var isDragging by remember { mutableStateOf(false) }
    val barHeight by animateDpAsState(if (isDragging) activeHeight else idleHeight, label = "barHeight")
    val currentThumbRadius by animateDpAsState(
        targetValue = when {
            !showThumb && !(showThumbOnlyWhenDragging && isDragging) -> 0.dp
            isDragging -> activeThumbRadius
            else -> thumbRadius
        },
        label = "thumbRadius"
    )
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDragging = true
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    latestOnChange((down.position.x / width).coerceIn(0f, 1f))
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        change.consume()
                        latestOnChange((change.position.x / width).coerceIn(0f, 1f))
                    }
                    isDragging = false
                    latestOnFinished()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val h = barHeight.toPx()
            val top = (size.height - h) / 2f
            val radius = h * cornerRadiusFraction
            val clamped = value.coerceIn(0f, 1f)
            val fillWidth = (size.width * clamped)
                .coerceAtLeast(if (clamped > 0.005f) radius * 2f else 0f)
                .coerceAtMost(size.width)

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, h),
                cornerRadius = CornerRadius(radius, radius)
            )
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, top),
                    size = Size(fillWidth, h),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
            val r = currentThumbRadius.toPx()
            if (r > 0.5f) {
                drawCircle(
                    color = activeColor,
                    radius = r,
                    center = Offset((size.width * clamped).coerceIn(r, (size.width - r).coerceAtLeast(r)), size.height / 2f)
                )
            }
        }
    }
}

@Composable
private fun NowPlayingScrubberSection(
    fallbackPositionMs: Long,
    fallbackDurationMs: Long,
    livePositionFlow: StateFlow<PlaybackPositionState>?,
    accentColor: Color,
    designPreset: UiDesignPreset = UiDesignPreset.DAVOO_ORIGINAL,
    progressStyle: NowPlayingProgressStyle = NowPlayingProgressStyle.LINE,
    customInactiveTrackColor: Color? = null,
    activeDotColor: Color = accentColor,
    timestampColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    isPlaying: Boolean = false,
    onSeekTo: (Long) -> Unit
) {
    val livePosState = livePositionFlow?.collectAsStateWithLifecycle()?.value
    val activePosMs = livePosState?.positionMs ?: fallbackPositionMs
    val activeDurMs = (livePosState?.durationMs?.takeIf { it > 0L } ?: fallbackDurationMs).coerceAtLeast(0L)
    val totalMs = activeDurMs.coerceAtLeast(1L)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isSliderDragged by interactionSource.collectIsDraggedAsState()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val isInteracting = isDragging || isPressed || isSliderDragged
    val currentFraction = if (isDragging) {
        dragFraction
    } else {
        (activePosMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    }
    val inactiveColor = customInactiveTrackColor ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    when (designPreset) {
        UiDesignPreset.LIQUID_GLASS -> {
            CustomPresetSlider(
                value = currentFraction,
                onValueChange = { fraction ->
                    isDragging = true
                    dragFraction = fraction
                },
                onValueChangeFinished = {
                    onSeekTo((dragFraction * totalMs).toLong())
                    isDragging = false
                },
                idleHeight = 7.dp,
                activeHeight = 11.dp,
                activeColor = Color.White,
                trackColor = Color.White.copy(alpha = 0.24f),
                cornerRadiusFraction = 0.5f,
                showThumb = false,
                modifier = Modifier.testTag("now_playing_slider")
            )
        }
        UiDesignPreset.STREAM_GREEN -> {
            CustomPresetSlider(
                value = currentFraction,
                onValueChange = { fraction ->
                    isDragging = true
                    dragFraction = fraction
                },
                onValueChangeFinished = {
                    onSeekTo((dragFraction * totalMs).toLong())
                    isDragging = false
                },
                idleHeight = 3.dp,
                activeHeight = 5.dp,
                activeColor = Color(0xFF1DB954),
                trackColor = Color.White.copy(alpha = 0.22f),
                cornerRadiusFraction = 0.5f,
                showThumb = true,
                thumbRadius = 5.dp,
                activeThumbRadius = 7.dp,
                modifier = Modifier.testTag("now_playing_slider")
            )
        }
        UiDesignPreset.DARK_TUBE -> {
            CustomPresetSlider(
                value = currentFraction,
                onValueChange = { fraction ->
                    isDragging = true
                    dragFraction = fraction
                },
                onValueChangeFinished = {
                    onSeekTo((dragFraction * totalMs).toLong())
                    isDragging = false
                },
                idleHeight = 3.dp,
                activeHeight = 6.dp,
                activeColor = Color(0xFFFF0033),
                trackColor = Color.White.copy(alpha = 0.22f),
                cornerRadiusFraction = 0f,
                showThumb = false,
                showThumbOnlyWhenDragging = true,
                activeThumbRadius = 5.dp,
                modifier = Modifier.testTag("now_playing_slider")
            )
        }
        UiDesignPreset.DAVOO_ORIGINAL -> when (progressStyle) {
        NowPlayingProgressStyle.LINE -> {
            Slider(
                value = currentFraction,
                onValueChange = { fraction ->
                    isDragging = true
                    dragFraction = fraction
                },
                onValueChangeFinished = {
                    onSeekTo((dragFraction * totalMs).toLong())
                    isDragging = false
                },
                interactionSource = interactionSource,
                colors = SliderDefaults.colors(
                    thumbColor = activeDotColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = inactiveColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .testTag("now_playing_slider")
            )
        }

        NowPlayingProgressStyle.THICK_NO_THUMB -> {
            val barHeight by animateDpAsState(
                targetValue = if (isInteracting) 14.dp else 7.dp,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "thick_progress_height"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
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
                            size = Size(activeW.coerceAtLeast(h.coerceAtMost(w)), h),
                            cornerRadius = radius
                        )
                    }
                }
                InvisibleSliderOverlay(
                    value = currentFraction,
                    interactionSource = interactionSource,
                    onValueChange = { fraction ->
                        isDragging = true
                        dragFraction = fraction
                    },
                    onValueChangeFinished = {
                        onSeekTo((dragFraction * totalMs).toLong())
                        isDragging = false
                    }
                )
            }
        }

        NowPlayingProgressStyle.RECTANGULAR_EXPAND -> {
            val barHeight by animateDpAsState(
                targetValue = if (isInteracting) 8.dp else 3.dp,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 460f),
                label = "rect_progress_height"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                ) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        color = inactiveColor,
                        topLeft = Offset.Zero,
                        size = Size(w, h)
                    )
                    val activeW = (w * currentFraction).coerceIn(0f, w)
                    if (activeW > 0f) {
                        drawRect(
                            color = accentColor,
                            topLeft = Offset.Zero,
                            size = Size(activeW, h)
                        )
                    }
                    if (isInteracting) {
                        drawCircle(
                            color = accentColor,
                            radius = (h * 0.85f).coerceAtLeast(5.dp.toPx()),
                            center = Offset(activeW.coerceIn(0f, w), h / 2f)
                        )
                    }
                }
                InvisibleSliderOverlay(
                    value = currentFraction,
                    interactionSource = interactionSource,
                    onValueChange = { fraction ->
                        isDragging = true
                        dragFraction = fraction
                    },
                    onValueChangeFinished = {
                        onSeekTo((dragFraction * totalMs).toLong())
                        isDragging = false
                    }
                )
            }
        }

        NowPlayingProgressStyle.THIN_MINIMAL -> {
            val barHeight by animateDpAsState(
                targetValue = if (isInteracting) 4.dp else 2.dp,
                animationSpec = tween(durationMillis = 160),
                label = "thin_progress_height"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                ) {
                    val w = size.width
                    val midY = size.height / 2f
                    val stroke = barHeight.toPx()
                    drawLine(
                        color = inactiveColor,
                        start = Offset(0f, midY),
                        end = Offset(w, midY),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    val activeW = (w * currentFraction).coerceIn(0f, w)
                    if (activeW > 0f) {
                        drawLine(
                            color = accentColor,
                            start = Offset(0f, midY),
                            end = Offset(activeW, midY),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(
                        color = activeDotColor,
                        radius = if (isInteracting) 5.5.dp.toPx() else 3.5.dp.toPx(),
                        center = Offset(activeW.coerceIn(0f, w), midY)
                    )
                }
                InvisibleSliderOverlay(
                    value = currentFraction,
                    interactionSource = interactionSource,
                    onValueChange = { fraction ->
                        isDragging = true
                        dragFraction = fraction
                    },
                    onValueChangeFinished = {
                        onSeekTo((dragFraction * totalMs).toLong())
                        isDragging = false
                    }
                )
            }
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
                        color = activeDotColor,
                        radius = h * 0.72f,
                        center = Offset(thumbCenterX, h / 2f)
                    )
                }
                InvisibleSliderOverlay(
                    value = currentFraction,
                    interactionSource = interactionSource,
                    onValueChange = { fraction ->
                        isDragging = true
                        dragFraction = fraction
                    },
                    onValueChangeFinished = {
                        onSeekTo((dragFraction * totalMs).toLong())
                        isDragging = false
                    }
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
                        color = activeDotColor,
                        radius = 6.dp.toPx(),
                        center = Offset(activeW.coerceIn(6.dp.toPx(), (w - 6.dp.toPx()).coerceAtLeast(6.dp.toPx())), midY)
                    )
                }
                InvisibleSliderOverlay(
                    value = currentFraction,
                    interactionSource = interactionSource,
                    onValueChange = { fraction ->
                        isDragging = true
                        dragFraction = fraction
                    },
                    onValueChangeFinished = {
                        onSeekTo((dragFraction * totalMs).toLong())
                        isDragging = false
                    }
                )
            }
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
            color = timestampColor
        )
        Text(
            text = formatDuration(activeDurMs),
            style = MaterialTheme.typography.labelMedium,
            color = timestampColor
        )
    }
}

@Composable
private fun InvisibleSliderOverlay(
    value: Float,
    interactionSource: MutableInteractionSource,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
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
