package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.example.R
import com.example.model.AudioFormat
import com.example.model.BottomChromeStyle
import com.example.model.UiDesignPreset
import com.example.playback.PlaybackController
import com.example.playback.PlaybackPositionState
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.ThemePalette
import com.example.ui.theme.UiIconProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive

/**
 * Floating/docked bottom playback bar bound to a Media3 [Player].
 * Adapts to all 5 [BottomChromeStyle] options and the active [UiDesignPreset].
 * Reuses [livePositionFlow] when provided to eliminate duplicate polling loops.
 */
@Composable
fun Media3FloatingBottomBar(
    player: Player,
    modifier: Modifier = Modifier,
    accentOverride: Color? = null,
    livePositionFlow: StateFlow<PlaybackPositionState>? = null,
    onOpenNowPlaying: (() -> Unit)? = null,
    onSkipNext: (() -> Unit)? = null,
    onSkipPrevious: (() -> Unit)? = null
) {
    val noTrackSelectedLabel = stringResource(R.string.label_no_track_selected)
    var hasCurrentTrack by remember(player) { mutableStateOf(player.currentMediaItem != null) }
    var isPlaying by remember(player) { mutableStateOf(player.isPlaying || player.playWhenReady) }
    var durationMs by remember(player) { mutableLongStateOf(player.duration.coerceAtLeast(0L)) }
    var title by remember(player) { mutableStateOf("") }
    var artist by remember(player) { mutableStateOf("") }
    var album by remember(player) { mutableStateOf("") }
    var audioUri by remember(player) { mutableStateOf("") }
    var artworkUri by remember(player) { mutableStateOf<String?>(null) }
    var format by remember(player) { mutableStateOf<AudioFormat?>(null) }

    fun syncFromPlayer() {
        val currentItem = player.currentMediaItem
        hasCurrentTrack = currentItem != null
        isPlaying = player.isPlaying || player.playWhenReady
        durationMs = player.duration.coerceAtLeast(0L)

        val meta = currentItem?.mediaMetadata ?: player.mediaMetadata
        val extras = meta.extras
        title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: noTrackSelectedLabel
        artist = meta.artist?.toString().orEmpty()
        album = meta.albumTitle?.toString().orEmpty()
        audioUri = currentItem?.localConfiguration?.uri?.toString().orEmpty()
        artworkUri = meta.artworkUri?.toString()
        val formatName = extras?.getString(PlaybackController.EXTRA_FORMAT)
        val lowerUri = audioUri.lowercase()
        format = when {
            formatName != null -> AudioFormat.entries.firstOrNull { it.name == formatName }
            lowerUri.endsWith(".flac") -> AudioFormat.FLAC
            lowerUri.endsWith(".wav") -> AudioFormat.WAV
            lowerUri.endsWith(".m4a") || lowerUri.endsWith(".aac") || lowerUri.endsWith(".alac") -> AudioFormat.AAC
            lowerUri.endsWith(".ogg") || lowerUri.endsWith(".opus") -> AudioFormat.OGG
            lowerUri.endsWith(".mp3") -> AudioFormat.MP3
            else -> null
        }
    }

    DisposableEffect(player) {
        syncFromPlayer()
        val listener = object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                if (events.containsAny(
                        Player.EVENT_TIMELINE_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_MEDIA_METADATA_CHANGED,
                        Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_PLAY_WHEN_READY_CHANGED,
                        Player.EVENT_PLAYBACK_STATE_CHANGED
                    )
                ) {
                    syncFromPlayer()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncFromPlayer()
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                syncFromPlayer()
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing || pPlayWhenReady(player)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                isPlaying = player.isPlaying || playWhenReady
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    if (!hasCurrentTrack) return

    val uiCustomization = LocalUiCustomization.current
    val designTokens = LocalDesignTokens.current
    val chromeStyle = uiCustomization.bottomChromeStyle
    val designPreset = uiCustomization.designPreset
    val cornerStyle = uiCustomization.cornerStyle
    val iconStyle = uiCustomization.iconStyle

    val defaultAccent = if (format == AudioFormat.FLAC || format == AudioFormat.WAV) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val accentColor = accentOverride ?: defaultAccent
    val subtitle = remember(artist, album, chromeStyle, designPreset) {
        when {
            designPreset == UiDesignPreset.STREAM_GREEN ||
                designPreset == UiDesignPreset.LIQUID_GLASS ||
                designPreset == UiDesignPreset.DARK_TUBE ||
                chromeStyle == BottomChromeStyle.MINIMAL_ICONS ||
                chromeStyle == BottomChromeStyle.COMPACT -> artist
            else -> listOf(artist, album).filter { it.isNotBlank() }.joinToString(" · ")
        }
    }

    var swipeOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedSwipeX by animateFloatAsState(targetValue = swipeOffsetX, label = "floating_bar_swipe")
    val currentOnSkipNext by rememberUpdatedState(onSkipNext)
    val currentOnSkipPrevious by rememberUpdatedState(onSkipPrevious)

    val customMiniBg = uiCustomization.miniPlayerBgArgb?.let { Color(it.toInt()) }
    val customTrackColor = uiCustomization.sliderTrackArgb?.let { Color(it.toInt()) }

    val isGlass = chromeStyle == BottomChromeStyle.LIQUID_GLASS_FLOATING ||
        designPreset == UiDesignPreset.LIQUID_GLASS
    val isStreamGreen = designPreset == UiDesignPreset.STREAM_GREEN
    val isDarkTube = designPreset == UiDesignPreset.DARK_TUBE
    val isMinimal = chromeStyle == BottomChromeStyle.MINIMAL_ICONS
    val isCompact = chromeStyle == BottomChromeStyle.COMPACT
    val isDocked = !isStreamGreen && (chromeStyle == BottomChromeStyle.CLASSIC_DOCKED || isDarkTube)

    val barShape = when {
        isDarkTube || (!isStreamGreen && chromeStyle == BottomChromeStyle.CLASSIC_DOCKED) -> RectangleShape
        isGlass -> RoundedCornerShape(24.dp)
        chromeStyle == BottomChromeStyle.PILL_FLOATING || isStreamGreen -> RoundedCornerShape(
            if (isStreamGreen) 10.dp else cornerStyle.pillRadiusDp.dp
        )
        chromeStyle == BottomChromeStyle.MINIMAL_ICONS -> RoundedCornerShape(22.dp)
        chromeStyle == BottomChromeStyle.COMPACT -> RoundedCornerShape(10.dp)
        else -> RoundedCornerShape(16.dp)
    }

    val containerColor = when {
        isGlass -> Color.Transparent
        isDarkTube -> Color(0xFF181818)
        isStreamGreen -> Color(0xFF242424)
        customMiniBg != null -> customMiniBg
        isDocked -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderStroke = when {
        isGlass || isDocked -> null
        isStreamGreen -> BorderStroke(0.6.dp, Color.White.copy(alpha = 0.08f))
        else -> BorderStroke(0.8.dp, accentColor.copy(alpha = 0.30f))
    }

    val artSize = when {
        isMinimal -> 38.dp
        isCompact -> 40.dp
        else -> 44.dp
    }
    val artCorner = when {
        isGlass -> 10.dp
        isDarkTube -> 4.dp
        isStreamGreen -> 6.dp
        else -> cornerStyle.smallRadiusDp.dp
    }
    val verticalPad = when {
        isMinimal || isCompact -> 6.dp
        isStreamGreen -> 7.dp
        else -> 8.dp
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = animatedSwipeX * 0.35f }
            .pointerInput(player) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                        swipeOffsetX = totalDrag.coerceIn(-140f, 140f)
                    },
                    onDragEnd = {
                        if (totalDrag < -80f) {
                            currentOnSkipNext?.invoke() ?: run {
                                if (player.hasNextMediaItem()) player.seekToNextMediaItem()
                            }
                        } else if (totalDrag > 80f) {
                            currentOnSkipPrevious?.invoke() ?: run {
                                if (player.currentPosition > 3500L) player.seekTo(0L)
                                else if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
                                else player.seekTo(0L)
                            }
                        }
                        swipeOffsetX = 0f
                    },
                    onDragCancel = { swipeOffsetX = 0f }
                )
            }
            .then(
                if (isGlass) {
                    Modifier.liquidGlassSurface(
                        shape = barShape,
                        tintColor = Color(0xFF1D1D22),
                        baseAlpha = 0.88f,
                        topSheenAlpha = 0.22f
                    )
                } else {
                    Modifier.clip(barShape)
                }
            )
            .let { if (onOpenNowPlaying != null) it.clickable(onClick = onOpenNowPlaying) else it }
            .testTag("floating_bottom_bar"),
        shape = barShape,
        color = containerColor,
        border = borderStroke,
        tonalElevation = if (isGlass || isDocked) 0.dp else 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isDocked) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = verticalPad, bottom = verticalPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AudioAlbumArtThumbnail(
                    audioUri = audioUri.ifBlank { artworkUri.orEmpty() },
                    albumArtUri = artworkUri,
                    contentDescription = title,
                    cornerRadius = artCorner,
                    thumbnailSizePx = 144,
                    modifier = Modifier
                        .size(artSize)
                        .testTag("floating_bar_artwork")
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    if (!isMinimal && !isStreamGreen && !isDarkTube && !isGlass) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = title,
                                style = if (isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .then(
                                        if (isPlaying) {
                                            Modifier.basicMarquee(
                                                iterations = Int.MAX_VALUE,
                                                repeatDelayMillis = 2200,
                                                velocity = 28.dp
                                            )
                                        } else Modifier
                                    )
                            )
                            format?.let { currentFormat ->
                                FormatBadge(format = currentFormat)
                            }
                        }
                    } else {
                        Text(
                            text = title,
                            style = if (isMinimal || isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isMinimal && subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isGlass || isStreamGreen || isDarkTube) {
                                Color.White.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!isStreamGreen && !isMinimal && !isCompact && !isGlass) {
                    IconButton(
                        onClick = {
                            if (player.currentPosition > 3500L) {
                                player.seekTo(0L)
                            } else if (player.hasPreviousMediaItem()) {
                                player.seekToPreviousMediaItem()
                            } else {
                                player.seekTo(0L)
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("floating_bar_prev_button")
                    ) {
                        Icon(
                            imageVector = UiIconProvider.skipPrevious(iconStyle),
                            contentDescription = stringResource(R.string.action_previous_track),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (isStreamGreen || isGlass || isDarkTube || isMinimal || isCompact) {
                    IconButton(
                        onClick = {
                            if (player.isPlaying || player.playWhenReady) {
                                player.pause()
                                isPlaying = false
                            } else {
                                if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                                    player.prepare()
                                }
                                player.play()
                                isPlaying = true
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("floating_bar_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) UiIconProvider.pause(iconStyle) else UiIconProvider.play(iconStyle),
                            contentDescription = stringResource(
                                if (isPlaying) R.string.action_pause else R.string.action_play
                            ),
                            tint = if (isStreamGreen || isDarkTube || isGlass) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                accentColor
                            },
                            modifier = Modifier.size(if (isMinimal) 24.dp else 28.dp)
                        )
                    }
                } else {
                    FilledIconButton(
                        onClick = {
                            if (player.isPlaying || player.playWhenReady) {
                                player.pause()
                                isPlaying = false
                            } else {
                                if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                                    player.prepare()
                                }
                                player.play()
                                isPlaying = true
                            }
                        },
                        shape = UiIconProvider.transportButtonShape(uiCustomization.transportButtonShape)
                            .takeIf { uiCustomization.transportButtonShape != com.example.model.TransportButtonShape.PLAIN }
                            ?: CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = accentColor,
                            contentColor = ThemePalette.bestContrastingTextColor(accentColor)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag("floating_bar_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) UiIconProvider.pause(iconStyle) else UiIconProvider.play(iconStyle),
                            contentDescription = stringResource(
                                if (isPlaying) R.string.action_pause else R.string.action_play
                            )
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (player.hasNextMediaItem()) {
                            player.seekToNextMediaItem()
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("floating_bar_next_button")
                ) {
                    Icon(
                        imageVector = if (isGlass) Icons.Rounded.FastForward else UiIconProvider.skipNext(iconStyle),
                        contentDescription = stringResource(R.string.action_next_track),
                        tint = if (isGlass) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (!isGlass) {
                Media3BottomBarProgressIndicator(
                    player = player,
                    isPlaying = isPlaying,
                    fallbackDurationMs = durationMs,
                    accentColor = when {
                        isStreamGreen -> Color(0xFF1DB954)
                        isDarkTube -> Color(0xFFFF0033)
                        else -> accentColor
                    },
                    trackColorOverride = when {
                        isStreamGreen -> Color.White.copy(alpha = 0.16f)
                        isDarkTube -> Color.White.copy(alpha = 0.16f)
                        else -> customTrackColor
                    },
                    livePositionFlow = livePositionFlow,
                    heightDp = if (isStreamGreen) 2.5.dp else if (isDarkTube || isMinimal) 2.dp else 2.5.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun Media3BottomBarProgressIndicator(
    player: Player,
    isPlaying: Boolean,
    fallbackDurationMs: Long,
    accentColor: Color,
    trackColorOverride: Color? = null,
    livePositionFlow: StateFlow<PlaybackPositionState>? = null,
    heightDp: androidx.compose.ui.unit.Dp = 2.5.dp,
    modifier: Modifier = Modifier
) {
    val progress: Float = if (livePositionFlow != null) {
        val posState by livePositionFlow.collectAsStateWithLifecycle()
        val dur = posState.durationMs.takeIf { it > 0L } ?: fallbackDurationMs
        if (dur > 0L) (posState.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
    } else {
        var positionMs by remember(player) { mutableLongStateOf(player.currentPosition.coerceAtLeast(0L)) }
        var durationMs by remember(player, fallbackDurationMs) {
            mutableLongStateOf(player.duration.takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(0L))
        }
        val lifecycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(player, isPlaying, fallbackDurationMs, lifecycleOwner) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val initialDur = player.duration
            if (initialDur > 0L) durationMs = initialDur
            if (!isPlaying) return@LaunchedEffect
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(500L)
                    positionMs = player.currentPosition.coerceAtLeast(0L)
                    val pDur = player.duration
                    if (pDur > 0L) durationMs = pDur
                }
            }
        }
        if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    }

    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier.height(heightDp),
        color = accentColor,
        trackColor = trackColorOverride ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        strokeCap = StrokeCap.Butt,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
}

/**
 * Self-contained playback control bar bound directly to a Media3 [Player].
 * Reuses [livePositionFlow] when provided to avoid duplicate polling.
 */
@Composable
fun ExoPlayerControlBar(
    player: Player,
    modifier: Modifier = Modifier,
    seekIncrementMs: Long = 10_000L,
    livePositionFlow: StateFlow<PlaybackPositionState>? = null,
    onOpenNowPlaying: (() -> Unit)? = null
) {
    var isPlaying by remember(player) { mutableStateOf(player.isPlaying || player.playWhenReady) }
    var positionMs by remember(player) { mutableLongStateOf(player.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember(player) { mutableLongStateOf(player.duration.coerceAtLeast(0L)) }
    val noTrackLabel = stringResource(R.string.label_no_track)
    var title by remember(player) { mutableStateOf(player.mediaMetadata.title?.toString() ?: noTrackLabel) }
    var artist by remember(player) {
        mutableStateOf(player.mediaMetadata.artist?.toString().orEmpty())
    }
    var artworkUri by remember(player) {
        mutableStateOf(player.mediaMetadata.artworkUri?.toString())
    }

    fun syncPlayerSnapshot() {
        isPlaying = player.isPlaying || player.playWhenReady
        positionMs = player.currentPosition.coerceAtLeast(0L)
        durationMs = player.duration.coerceAtLeast(0L)
        title = player.mediaMetadata.title?.toString()
            ?: player.currentMediaItem?.mediaMetadata?.title?.toString()
            ?: noTrackLabel
        artist = player.mediaMetadata.artist?.toString()
            ?: player.currentMediaItem?.mediaMetadata?.artist?.toString()
            ?: ""
        artworkUri = (player.mediaMetadata.artworkUri
            ?: player.currentMediaItem?.mediaMetadata?.artworkUri)?.toString()
    }

    DisposableEffect(player) {
        syncPlayerSnapshot()
        val listener = object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                syncPlayerSnapshot()
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing || pPlayWhenReady(player)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                isPlaying = player.isPlaying || playWhenReady
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncPlayerSnapshot()
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    val resolvedPositionMs: Long
    val resolvedDurationMs: Long
    if (livePositionFlow != null) {
        val posState by livePositionFlow.collectAsStateWithLifecycle()
        resolvedPositionMs = posState.positionMs
        resolvedDurationMs = posState.durationMs.takeIf { it > 0L } ?: durationMs
    } else {
        val lifecycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(player, isPlaying, lifecycleOwner) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            if (!isPlaying) return@LaunchedEffect
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(350L)
                    positionMs = player.currentPosition.coerceAtLeast(0L)
                    durationMs = player.duration.coerceAtLeast(0L)
                }
            }
        }
        resolvedPositionMs = positionMs
        resolvedDurationMs = durationMs
    }

    PlaybackControlBar(
        title = title,
        artist = artist,
        artworkUri = artworkUri,
        format = null,
        isPlaying = isPlaying,
        positionMs = resolvedPositionMs,
        durationMs = resolvedDurationMs,
        onPlay = {
            if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                player.prepare()
            }
            player.play()
            isPlaying = true
        },
        onPause = {
            player.pause()
            isPlaying = false
        },
        onSeekTo = { targetMs ->
            val maxDur = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
            val clamped = targetMs.coerceIn(0L, maxDur)
            player.seekTo(clamped)
            positionMs = clamped
        },
        onSeekBackward = {
            val clamped = (player.currentPosition - seekIncrementMs).coerceAtLeast(0L)
            player.seekTo(clamped)
            positionMs = clamped
        },
        onSeekForward = {
            val maxDur = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
            val clamped = (player.currentPosition + seekIncrementMs).coerceIn(0L, maxDur)
            player.seekTo(clamped)
            positionMs = clamped
        },
        onSkipPrevious = {
            if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
            else player.seekTo(0L)
        },
        onSkipNext = {
            if (player.hasNextMediaItem()) player.seekToNextMediaItem()
        },
        onHeaderClick = onOpenNowPlaying,
        modifier = modifier
    )
}

private fun pPlayWhenReady(player: Player): Boolean = player.playWhenReady

/**
 * Audiophile transport control bar featuring Play, Pause, Seek Back (-10s), Seek Forward (+10s),
 * Previous/Next track buttons, and an interactive Seek Slider.
 */
@Composable
fun PlaybackControlBar(
    title: String,
    artist: String,
    artworkUri: String?,
    format: AudioFormat?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBackward: () -> Unit,
    onSeekForward: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
    onHeaderClick: (() -> Unit)? = null
) {
    val accentColor = if (format == AudioFormat.FLAC) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val safeDuration = durationMs.coerceAtLeast(1L)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val sliderFraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }

    val uiCustomization = LocalUiCustomization.current
    val customMiniBg = uiCustomization.miniPlayerBgArgb?.let { Color(it.toInt()) }
    val customTrackColor = uiCustomization.sliderTrackArgb?.let { Color(it.toInt()) }
    val cardShape = RoundedCornerShape(uiCustomization.cornerStyle.cardRadiusDp.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("playback_control_bar"),
        shape = cardShape,
        color = customMiniBg ?: MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .let { if (onHeaderClick != null) it.clickable(onClick = onHeaderClick) else it }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtwork(
                    artworkUri = artworkUri,
                    contentDescription = title,
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (format != null) {
                            FormatBadge(format = format)
                        }
                    }
                    if (artist.isNotBlank()) {
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = stringResource(
                        R.string.label_playback_position_duration,
                        formatDuration(if (isDragging) (dragFraction * safeDuration).toLong() else positionMs),
                        formatDuration(durationMs)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Slider(
                value = sliderFraction,
                onValueChange = { fraction ->
                    isDragging = true
                    dragFraction = fraction
                },
                onValueChangeFinished = {
                    onSeekTo((dragFraction * safeDuration).toLong())
                    isDragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = customTrackColor ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("control_bar_seek_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("control_bar_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.action_previous_track),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onSeekBackward,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("control_bar_seek_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = stringResource(R.string.action_rewind_ten),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                FilledIconButton(
                    onClick = onPlay,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (!isPlaying) accentColor else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (!isPlaying) ThemePalette.bestContrastingTextColor(accentColor) else accentColor
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("control_bar_play_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.action_play)
                    )
                }

                FilledIconButton(
                    onClick = onPause,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isPlaying) accentColor else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (isPlaying) ThemePalette.bestContrastingTextColor(accentColor) else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("control_bar_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.action_pause)
                    )
                }

                IconButton(
                    onClick = onSeekForward,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("control_bar_seek_forward_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = stringResource(R.string.action_forward_ten),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("control_bar_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.action_next_track),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
