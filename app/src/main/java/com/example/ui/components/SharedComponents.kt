@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.components

import androidx.compose.ui.res.stringResource
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.DeviceMusicScanner
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.AudioTrackMetadata
import com.example.model.LibraryViewMode
import com.example.model.PlaylistSummary
import com.example.playback.PlaybackUiState
import androidx.compose.ui.graphics.StrokeCap
import com.example.model.BottomChromeStyle
import com.example.model.UiDesignPreset
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.UiIconProvider

fun Modifier.liquidGlassSurface(
    shape: Shape,
    tintColor: Color = Color(0xFF1C1C20),
    baseAlpha: Float = 0.84f,
    topSheenAlpha: Float = 0.24f,
    borderTopAlpha: Float = 0.52f
): Modifier = this
    .clip(shape)
    .background(tintColor.copy(alpha = baseAlpha))
    .background(
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = topSheenAlpha),
            0.35f to Color.White.copy(alpha = topSheenAlpha * 0.22f),
            0.72f to Color.Transparent,
            1.0f to Color.White.copy(alpha = topSheenAlpha * 0.18f)
        )
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = borderTopAlpha),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = borderTopAlpha * 0.55f)
            )
        ),
        shape = shape
    )

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format("%.1f MB", mb) else String.format("%d KB", bytes / 1024L)
}

@Composable
fun AlbumArtwork(
    artworkUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    AsyncImage(
        model = artworkUri,
        contentDescription = contentDescription,
        placeholder = painterResource(id = R.drawable.img_default_album_art),
        error = painterResource(id = R.drawable.img_default_album_art),
        fallback = painterResource(id = R.drawable.img_default_album_art),
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(cornerRadius))
    )
}

@Composable
fun PlaylistMosaicCover(
    artworkUris: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        when {
            artworkUris.size >= 4 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AlbumArtwork(
                            artworkUri = artworkUris[0],
                            contentDescription = contentDescription,
                            cornerRadius = 0.dp,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                        AlbumArtwork(
                            artworkUri = artworkUris[1],
                            contentDescription = contentDescription,
                            cornerRadius = 0.dp,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AlbumArtwork(
                            artworkUri = artworkUris[2],
                            contentDescription = contentDescription,
                            cornerRadius = 0.dp,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                        AlbumArtwork(
                            artworkUri = artworkUris[3],
                            contentDescription = contentDescription,
                            cornerRadius = 0.dp,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                    }
                }
            }
            artworkUris.isNotEmpty() -> {
                AlbumArtwork(
                    artworkUri = artworkUris.first(),
                    contentDescription = contentDescription,
                    cornerRadius = cornerRadius,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                AlbumArtwork(
                    artworkUri = null,
                    contentDescription = contentDescription,
                    cornerRadius = cornerRadius,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun FormatBadge(
    format: AudioFormat,
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val isLossless = format == AudioFormat.FLAC || format == AudioFormat.WAV
    val bgColor = if (accentColor != null) {
        androidx.compose.ui.graphics.lerp(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            accentColor,
            0.22f
        )
    } else if (isLossless) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val textColor = if (accentColor != null) {
        com.example.ui.theme.ThemePalette.ensureMinimumContrast(
            desiredFg = androidx.compose.ui.graphics.lerp(
                accentColor,
                MaterialTheme.colorScheme.onSurface,
                0.45f
            ),
            background = bgColor,
            minRatio = 4.5f
        )
    } else if (isLossless) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val borderColor = if (accentColor != null) {
        accentColor.copy(alpha = 0.45f)
    } else if (isLossless) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        border = BorderStroke(0.75.dp, borderColor)
    ) {
        Text(
            text = format.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val shouldAnimate = isPlaying && lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    val heightStates = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "eq")
        val bar1 = transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(420, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "b1"
        )
        val bar2 = transition.animateFloat(
            initialValue = 0.9f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(
                animation = tween(560, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "b2"
        )
        val bar3 = transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(360, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "b3"
        )
        listOf(bar1, bar2, bar3)
    } else {
        remember {
            listOf(
                mutableFloatStateOf(0.45f),
                mutableFloatStateOf(0.7f),
                mutableFloatStateOf(0.35f)
            )
        }
    }

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heightStates.forEach { fracState ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .graphicsLayer {
                        scaleY = fracState.value.coerceIn(0.15f, 1f)
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: AudioTrack,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier,
    onShowMetadata: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onShowLyrics: (() -> Unit)? = null,
    onEditTags: (() -> Unit)? = null,
    onDeleteFromDevice: (() -> Unit)? = null,
    trailingExtraContent: (@Composable () -> Unit)? = null,
    selectionModeExtraContent: (@Composable () -> Unit)? = null,
    compactPlaylistLayout: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    isDragged: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    showBottomDivider: Boolean = false
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    val rowTagId = track.playlistEntryId?.toString() ?: track.id

    val resolvedDurationMs = if (track.durationMs > 0L) {
        track.durationMs
    } else if (track.contentUri.isNotBlank()) {
        val extracted by produceState(
            initialValue = 0L,
            key1 = track.contentUri
        ) {
            val found = DeviceMusicScanner.extractDurationFromFile(
                context = context,
                uri = Uri.parse(track.contentUri)
            )
            if (found != null && found > 0L) {
                value = found
            }
        }
        extracted
    } else {
        0L
    }

    val rowBackground = when {
        isDragged -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
        isSelectionMode && isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        isCurrentTrack -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        else -> Color.Transparent
    }

    val uiCustomization = LocalUiCustomization.current
    val designTokens = LocalDesignTokens.current
    val cornerStyle = uiCustomization.cornerStyle
    val iconStyle = uiCustomization.iconStyle
    val metaVis = uiCustomization.libraryMetadata
    val designPreset = uiCustomization.designPreset
    val isMinimalistPreset = designPreset != UiDesignPreset.DAVOO_ORIGINAL
    val isLiquidGlass = designPreset == UiDesignPreset.LIQUID_GLASS
    val isDensePreset = designTokens.denseRows
    val isCompactMode = compactPlaylistLayout || uiCustomization.libraryViewMode == LibraryViewMode.COMPACT_LIST || isDensePreset
    val rowCornerShape = RoundedCornerShape(
        if (designPreset == UiDesignPreset.DAVOO_ORIGINAL) cornerStyle.controlRadiusDp.dp
        else designTokens.cardCornerDp.coerceAtMost(14).dp
    )
    val artCornerRadius = when (designPreset) {
        UiDesignPreset.DAVOO_ORIGINAL -> cornerStyle.smallRadiusDp.dp
        UiDesignPreset.LIQUID_GLASS -> 8.dp
        UiDesignPreset.STREAM_GREEN -> 6.dp
        UiDesignPreset.DARK_TUBE -> 4.dp
    }
    val artSize = if (isCompactMode && !compactPlaylistLayout) 46.dp else 50.dp
    val verticalPad = when {
        isLiquidGlass -> 8.dp
        isCompactMode && !compactPlaylistLayout -> 6.dp
        else -> 10.dp
    }

    Column(modifier = modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowCornerShape)
            .background(rowBackground)
            .let { base ->
                if (onLongClick != null) {
                    base.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    base.clickable(onClick = onClick)
                }
            }
            .testTag("track_row_$rowTagId")
            .padding(horizontal = if (isMinimalistPreset) 4.dp else 12.dp, vertical = verticalPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectionMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onClick() },
                modifier = Modifier
                    .padding(end = 6.dp)
                    .testTag("track_select_checkbox_$rowTagId")
            )
        }

        Box(modifier = Modifier.size(artSize)) {
            AudioAlbumArtThumbnail(
                audioUri = track.contentUri,
                albumArtUri = track.albumArtUri,
                contentDescription = track.album,
                cornerRadius = artCornerRadius,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("track_thumbnail_$rowTagId")
            )
            if (isCurrentTrack) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(artCornerRadius))
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqualizerBars(isPlaying = isPlaying)
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (isCompactMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (metaVis.showFormatBitrate) {
                        FormatBadge(format = track.format)
                    }
                    if (metaVis.showDuration) {
                        Text(
                            text = formatDuration(resolvedDurationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("track_duration_$rowTagId")
                        )
                    }
                }
                val compactSub = if (metaVis.showAlbum && track.album.isNotBlank()) {
                    "${track.artist} · ${track.album}"
                } else {
                    track.artist
                }
                Text(
                    text = compactSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (isCurrentTrack && isPlaying) {
                        Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 2000,
                            velocity = 28.dp
                        )
                    } else Modifier
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (metaVis.showFormatBitrate) {
                        FormatBadge(format = track.format)
                    }
                    val artistLine = if (metaVis.showAlbum && track.album.isNotBlank()) {
                        "${track.artist} · ${track.album}"
                    } else {
                        track.artist
                    }
                    Text(
                        text = artistLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (metaVis.showDuration) {
                        Text(
                            text = stringResource(R.string.label_duration_only, formatDuration(resolvedDurationMs)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("track_duration_$rowTagId")
                        )
                    }
                }
            }
        }

        if (isSelectionMode) {
            selectionModeExtraContent?.invoke()
        } else {
            trailingExtraContent?.invoke()

            if (onToggleFavorite != null && !isMinimalistPreset) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("track_fav_${track.id}")
                ) {
                    Icon(
                        imageVector = UiIconProvider.favorite(iconStyle, track.isFavorite),
                        contentDescription = stringResource(
                            if (track.isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite
                        ),
                        tint = if (track.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("track_menu_${track.id}")
                ) {
                    Icon(
                        imageVector = if (isLiquidGlass) Icons.Rounded.MoreHoriz else UiIconProvider.moreVert(iconStyle),
                        contentDescription = stringResource(R.string.label_song_options, track.title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

            if (menuExpanded) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (onToggleFavorite != null && isMinimalistPreset) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (track.isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = UiIconProvider.favorite(iconStyle, track.isFavorite),
                                contentDescription = null,
                                tint = if (track.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleFavorite()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_play_next)) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null)
                    },
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_add_to_queue)) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_add_to_playlist)) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToPlaylist()
                    }
                )
                if (onShowLyrics != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_view_lyrics)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Lyrics, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onShowLyrics()
                        }
                    )
                }
                if (onEditTags != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_edit_tags)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Edit, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onEditTags()
                        }
                    )
                }
                if (onShowMetadata != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_view_metadata)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Info, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onShowMetadata()
                        }
                    )
                }
                if (onDeleteFromDevice != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_remove_from_device),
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
                            menuExpanded = false
                            onDeleteFromDevice()
                        },
                        modifier = Modifier.testTag("track_delete_menu_${track.id}")
                    )
                }
            }
            }
        }
        }
    }
    if (showBottomDivider) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.padding(start = artSize + 16.dp)
        )
    }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
    onSkipPrevious: (() -> Unit)? = null
) {
    val track = playbackState.currentTrack ?: return
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    var swipeOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedSwipeX by animateFloatAsState(targetValue = swipeOffsetX, label = "mini_player_swipe")
    val currentOnSkipNext by rememberUpdatedState(onSkipNext)
    val currentOnSkipPrevious by rememberUpdatedState(onSkipPrevious)

    val uiCustomization = LocalUiCustomization.current
    val designTokens = LocalDesignTokens.current
    val cornerStyle = uiCustomization.cornerStyle
    val iconStyle = uiCustomization.iconStyle
    val chromeStyle = uiCustomization.bottomChromeStyle
    val isGlass = chromeStyle == BottomChromeStyle.LIQUID_GLASS_FLOATING ||
        uiCustomization.designPreset == UiDesignPreset.LIQUID_GLASS
    val isStreamGreen = uiCustomization.designPreset == UiDesignPreset.STREAM_GREEN
    val isDarkTube = uiCustomization.designPreset == UiDesignPreset.DARK_TUBE
    val isDocked = !isStreamGreen && (isDarkTube || chromeStyle == BottomChromeStyle.CLASSIC_DOCKED)
    val miniShape = RoundedCornerShape(
        when {
            isDocked -> 0.dp
            isGlass -> 24.dp
            isStreamGreen -> 10.dp
            else -> cornerStyle.cardRadiusDp.dp
        }
    )
    val customMiniBg = uiCustomization.miniPlayerBgArgb?.let { Color(it.toInt()) }
    val customTrackColor = uiCustomization.sliderTrackArgb?.let { Color(it.toInt()) }
    val miniBg = when {
        isGlass -> Color.Transparent
        isDarkTube -> Color(0xFF181818)
        isStreamGreen -> Color(0xFF242424)
        customMiniBg != null -> customMiniBg
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val miniBorder = when {
        isGlass || isDocked -> null
        isStreamGreen -> BorderStroke(0.6.dp, Color.White.copy(alpha = 0.09f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    }

    val barModifier = modifier
        .fillMaxWidth()
        .graphicsLayer { translationX = animatedSwipeX * 0.35f }
        .pointerInput(track.id) {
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
                        currentOnSkipNext()
                    } else if (totalDrag > 80f) {
                        currentOnSkipPrevious?.invoke()
                    }
                    swipeOffsetX = 0f
                },
                onDragCancel = { swipeOffsetX = 0f }
            )
        }
        .then(
            if (isGlass) {
                Modifier.liquidGlassSurface(
                    shape = miniShape,
                    tintColor = Color(0xFF1D1D22),
                    baseAlpha = 0.88f,
                    topSheenAlpha = 0.22f
                )
            } else {
                Modifier.clip(miniShape)
            }
        )
        .clickable(onClick = onOpenNowPlaying)
        .testTag("mini_player_bar")

    Surface(
        modifier = barModifier,
        shape = miniShape,
        color = miniBg,
        border = miniBorder,
        tonalElevation = if (isGlass || isDocked) 0.dp else 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = if (isStreamGreen) 7.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AudioAlbumArtThumbnail(
                    audioUri = track.contentUri,
                    albumArtUri = track.albumArtUri,
                    contentDescription = track.title,
                    cornerRadius = when {
                        isGlass -> 10.dp
                        isStreamGreen -> 6.dp
                        isDarkTube -> 4.dp
                        else -> cornerStyle.smallRadiusDp.dp
                    },
                    modifier = Modifier.size(if (isDarkTube) 40.dp else 44.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    if (!isStreamGreen && !isDarkTube && !isGlass) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .then(
                                        if (playbackState.isPlaying) {
                                            Modifier.basicMarquee(
                                                iterations = Int.MAX_VALUE,
                                                repeatDelayMillis = 2000,
                                                velocity = 28.dp
                                            )
                                        } else Modifier
                                    )
                            )
                            FormatBadge(format = track.format)
                        }
                    } else {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = track.artist,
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

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_play_pause")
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
                        tint = if (isGlass || isStreamGreen || isDarkTube) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = if (isGlass) Icons.Rounded.FastForward else UiIconProvider.skipNext(iconStyle),
                        contentDescription = stringResource(R.string.widget_next_desc),
                        tint = if (isGlass || isStreamGreen || isDarkTube) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (!isGlass) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isStreamGreen) 2.5.dp else if (isDarkTube) 2.dp else 2.5.dp),
                    color = when {
                        isStreamGreen -> Color(0xFF1DB954)
                        isDarkTube -> Color(0xFFFF0033)
                        track.format == AudioFormat.FLAC -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    },
                    trackColor = when {
                        isStreamGreen -> Color.White.copy(alpha = 0.16f)
                        isDarkTube -> Color.White.copy(alpha = 0.16f)
                        else -> customTrackColor ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    },
                    strokeCap = StrokeCap.Butt,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackGridCard(
    track: AudioTrack,
    columns: Int,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowMetadata: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShowLyrics: () -> Unit,
    onEditTags: () -> Unit,
    onDeleteFromDevice: () -> Unit,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val uiCustomization = LocalUiCustomization.current
    val designTokens = LocalDesignTokens.current
    val cornerStyle = uiCustomization.cornerStyle
    val iconStyle = uiCustomization.iconStyle
    val metaVis = uiCustomization.libraryMetadata
    val cardShape = RoundedCornerShape(
        if (uiCustomization.designPreset == UiDesignPreset.DAVOO_ORIGINAL) cornerStyle.controlRadiusDp.dp
        else designTokens.cardCornerDp.dp
    )
    val artCorner = if (uiCustomization.designPreset == UiDesignPreset.DAVOO_ORIGINAL) {
        cornerStyle.smallRadiusDp.dp
    } else {
        designTokens.artCornerDp.dp
    }
    var menuExpanded by remember { mutableStateOf(false) }
    val rowTagId = track.playlistEntryId?.toString() ?: track.id

    Surface(
        shape = cardShape,
        color = when {
            isSelectionMode && isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            isCurrentTrack -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isCurrentTrack || isSelected) 1.2.dp else 0.75.dp,
            color = if (isCurrentTrack || isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("track_row_$rowTagId")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (columns >= 4) 6.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                AudioAlbumArtThumbnail(
                    audioUri = track.contentUri,
                    albumArtUri = track.albumArtUri,
                    contentDescription = track.album,
                    cornerRadius = artCorner,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("track_thumbnail_$rowTagId")
                )
                if (isCurrentTrack) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(artCorner))
                            .background(Color.Black.copy(alpha = 0.52f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedEqualizerBars(isPlaying = isPlaying)
                    }
                }
                if (isSelectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onClick() },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .testTag("track_select_checkbox_$rowTagId")
                    )
                } else if (metaVis.showFormatBitrate && columns <= 3) {
                    FormatBadge(
                        format = track.format,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = if (columns >= 3) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildString {
                        append(track.artist)
                        if (metaVis.showAlbum && track.album.isNotBlank() && columns <= 2) {
                            append(" · ")
                            append(track.album)
                        }
                        if (metaVis.showDuration && track.durationMs > 0L) {
                            append(" · ")
                            append(formatDuration(track.durationMs))
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isSelectionMode) {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("track_menu_${track.id}")
                        ) {
                            Icon(
                                imageVector = UiIconProvider.moreVert(iconStyle),
                                contentDescription = stringResource(R.string.label_song_options, track.title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (track.isFavorite) R.string.label_favorite_remove
                                            else R.string.label_favorite_add
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(UiIconProvider.favorite(iconStyle, track.isFavorite), contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleFavorite()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_play_next)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onPlayNext()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_add_to_queue)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onAddToQueue()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_add_to_playlist)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onAddToPlaylist()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_view_lyrics)) },
                                leadingIcon = { Icon(Icons.Rounded.Lyrics, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onShowLyrics()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_edit_tags)) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEditTags()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_view_metadata)) },
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onShowMetadata()
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_remove_from_device), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteFromDevice()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateOrEditPlaylistDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    initialDescription: String = "",
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.label_playlist_name)) },
                    placeholder = { Text(stringResource(R.string.placeholder_playlist_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.label_playlist_description)) },
                    placeholder = { Text(stringResource(R.string.placeholder_playlist_description)) },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, description) },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_playlist_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun AddToPlaylistBottomSheet(
    track: AudioTrack,
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistSummary) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    BatchAddToPlaylistBottomSheet(
        tracks = listOf(track),
        playlists = playlists,
        onDismiss = onDismiss,
        onSelectPlaylist = onSelectPlaylist,
        onCreateNewPlaylist = onCreateNewPlaylist
    )
}

@Composable
fun BatchAddToPlaylistBottomSheet(
    tracks: List<AudioTrack>,
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistSummary) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    val selectedIds = remember(tracks) { tracks.map { it.id }.toHashSet() }
    val subtitle = if (tracks.size == 1) {
        val single = tracks.first()
        "${single.title} · ${single.format.label}"
    } else {
        "${tracks.size} canciones seleccionadas"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 480.dp)
                .heightIn(max = 560.dp)
                .testTag("add_to_playlist_sheet"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.action_add_to_playlist),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_add_to_playlist_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel_playlist_selection))
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onCreateNewPlaylist,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_create_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_playlists_new))
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (playlists.isEmpty()) {
                    Text(
                        text = stringResource(R.string.empty_custom_playlists),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(
                            items = playlists,
                            key = { it.id },
                            contentType = { "playlist_row" }
                        ) { playlist ->
                            val existingCount = playlist.tracks.count { it.id in selectedIds }
                            val statusLabel = when {
                                tracks.size == 1 && existingCount == 1 ->
                                    stringResource(R.string.label_playlist_tracks_already_added_one, playlist.trackCount)
                                existingCount > 0 ->
                                    stringResource(
                                        R.string.label_playlist_tracks_already_added,
                                        existingCount,
                                        playlist.trackCount
                                    )
                                else -> stringResource(R.string.label_songs_count, playlist.trackCount)
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectPlaylist(playlist) }
                                    .testTag("sheet_playlist_item_${playlist.id}"),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlaylistMosaicCover(
                                        artworkUris = playlist.artworkUris,
                                        contentDescription = playlist.name,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.size(46.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (existingCount > 0) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QueueBottomSheet(
    playbackState: PlaybackUiState,
    onDismiss: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onDismiss)

    val hasActiveIndex = playbackState.currentIndex in playbackState.queue.indices
    val queueOffset = if (hasActiveIndex) playbackState.currentIndex else 0
    val visibleCount = if (playbackState.queue.isEmpty()) 0 else (playbackState.queue.size - queueOffset).coerceAtLeast(0)
    val queueListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { queueListState.firstVisibleItemIndex > 0 }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .testTag("queue_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.queue_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    val subtitleText = when {
                        visibleCount == 0 -> stringResource(R.string.label_queue_empty)
                        hasActiveIndex -> {
                            val upcomingCount = (visibleCount - 1).coerceAtLeast(0)
                            if (upcomingCount == 0) stringResource(R.string.label_queue_now_last)
                            else if (upcomingCount == 1) stringResource(R.string.label_queue_now_next)
                            else stringResource(R.string.label_queue_now_upcoming, upcomingCount)
                        }
                        else -> if (visibleCount == 1) {
                            stringResource(R.string.label_queue_count_one)
                        } else {
                            stringResource(R.string.label_queue_count, visibleCount)
                        }
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(visible = showScrollToTop) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    queueListState.animateScrollToItem(0)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("queue_scroll_to_top_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerticalAlignTop,
                                contentDescription = stringResource(R.string.label_queue_back_to_top),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_queue_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close_queue))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            QueueLazyList(
                playbackState = playbackState,
                onSelectIndex = onSelectIndex,
                onRemoveIndex = onRemoveIndex,
                onMoveItem = onMoveItem,
                listState = queueListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
fun QueueLazyList(
    playbackState: PlaybackUiState,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(vertical = 6.dp),
    primaryTextColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    currentHighlightColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
    draggingCardColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    val hasActiveIndex = playbackState.currentIndex in playbackState.queue.indices
    val queueOffset = if (hasActiveIndex) playbackState.currentIndex else 0
    val visibleQueue = remember(playbackState.queue, queueOffset, hasActiveIndex) {
        if (playbackState.queue.isEmpty()) emptyList()
        else if (hasActiveIndex) playbackState.queue.subList(queueOffset, playbackState.queue.size).toList()
        else playbackState.queue
    }
    val visibleEntries = remember(visibleQueue) {
        val counts = HashMap<String, Int>(visibleQueue.size)
        visibleQueue.map { track ->
            val occ = (counts[track.id] ?: 0) + 1
            counts[track.id] = occ
            "${track.id}#$occ" to track
        }
    }

    val density = LocalDensity.current
    val defaultItemHeightPx = with(density) { 64.dp.toPx() }
    var measuredItemHeightPx by remember { mutableFloatStateOf(defaultItemHeightPx) }
    var draggedVisualIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val currentQueueOffset by rememberUpdatedState(queueOffset)
    val currentVisibleSize by rememberUpdatedState(visibleQueue.size)
    val currentHasActiveIndex by rememberUpdatedState(hasActiveIndex)
    val currentOnMoveItem by rememberUpdatedState(onMoveItem)

    if (visibleEntries.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.empty_queue),
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryTextColor
            )
        }
    } else {
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = modifier.testTag("queue_lazy_column")
        ) {
            itemsIndexed(
                items = visibleEntries,
                key = { _, entry -> entry.first },
                contentType = { _, _ -> "queue_track_row" }
            ) { visualIndex, entry ->
                val item = entry.second
                val isCurrent = hasActiveIndex && visualIndex == 0
                val actualIndex = queueOffset + visualIndex
                val isDragging = draggedVisualIndex == visualIndex
                val canReorder = !isCurrent && (if (hasActiveIndex) visibleQueue.size > 2 else visibleQueue.size > 1)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isCurrent -> currentHighlightColor
                        isDragging -> draggingCardColor
                        else -> Color.Transparent
                    },
                    border = if (isCurrent) {
                        BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                    } else if (isDragging) {
                        BorderStroke(1.dp, accentColor.copy(alpha = 0.7f))
                    } else null,
                    shadowElevation = if (isDragging) 6.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            val scale = if (isDragging) 1.02f else 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                measuredItemHeightPx = size.height.toFloat()
                            }
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectIndex(actualIndex) }
                        .then(
                            if (isCurrent) Modifier.testTag("queue_now_playing_item")
                            else Modifier.testTag("queue_item_${item.id}_$visualIndex")
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.width(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = stringResource(R.string.label_now_playing_caps),
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = "$visualIndex",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = secondaryTextColor
                                )
                            }
                        }
                        AudioAlbumArtThumbnail(
                            audioUri = item.contentUri,
                            albumArtUri = item.albumArtUri,
                            contentDescription = item.title,
                            cornerRadius = 8.dp,
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (isCurrent) {
                                Text(
                                    text = stringResource(R.string.label_now_playing_caps),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) accentColor else primaryTextColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FormatBadge(format = item.format)
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (!isCurrent) {
                            if (canReorder) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .pointerInput(entry.first) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    draggedVisualIndex = visualIndex
                                                    dragOffsetY = 0f
                                                },
                                                onDragEnd = {
                                                    draggedVisualIndex = null
                                                    dragOffsetY = 0f
                                                },
                                                onDragCancel = {
                                                    draggedVisualIndex = null
                                                    dragOffsetY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val activeVisual = draggedVisualIndex ?: return@detectDragGestures
                                                    dragOffsetY += dragAmount.y
                                                    val stepPx = measuredItemHeightPx.coerceAtLeast(48f)
                                                    val steps = (dragOffsetY / stepPx).toInt()
                                                    if (steps != 0) {
                                                        val minIdx = if (currentHasActiveIndex) 1 else 0
                                                        val maxIdx = (currentVisibleSize - 1).coerceAtLeast(minIdx)
                                                        val targetVisual = (activeVisual + steps).coerceIn(minIdx, maxIdx)
                                                        if (targetVisual != activeVisual) {
                                                            currentOnMoveItem(
                                                                currentQueueOffset + activeVisual,
                                                                currentQueueOffset + targetVisual
                                                            )
                                                            dragOffsetY -= (targetVisual - activeVisual) * stepPx
                                                            draggedVisualIndex = targetVisual
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        .testTag("queue_drag_handle_$visualIndex"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = stringResource(R.string.label_reorder_queue_item, item.title),
                                        tint = secondaryTextColor
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onRemoveIndex(actualIndex) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("queue_remove_button_$visualIndex")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_remove_queue),
                                    tint = secondaryTextColor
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
fun TrackMetadataBottomSheet(
    track: AudioTrack,
    metadata: AudioTrackMetadata?,
    isLoading: Boolean,
    onDismiss: () -> Unit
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
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AudioAlbumArtThumbnail(
                    audioUri = track.contentUri,
                    albumArtUri = track.albumArtUri,
                    contentDescription = track.album,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(64.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = metadata?.title ?: track.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 1500,
                            velocity = 30.dp
                        )
                    )
                    Text(
                        text = metadata?.artist ?: track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FormatBadge(format = track.format)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_metadata_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close_metadata))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("track_metadata_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoading && metadata == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                } else {
                    val resolvedTitle = metadata?.title ?: track.title
                    val resolvedArtist = metadata?.artist ?: track.artist
                    val resolvedAlbum = metadata?.album ?: track.album
                    val resolvedAlbumArtist = metadata?.albumArtist?.takeIf { it.isNotBlank() }
                        ?: track.albumArtist.takeIf { it.isNotBlank() }
                        ?: resolvedArtist
                    val resolvedGenre = metadata?.genre?.takeIf { it.isNotBlank() } ?: track.genre
                    val resolvedYear = (metadata?.year ?: track.year).takeIf { it > 0 }?.toString()
                    val resolvedTrackNum = (metadata?.trackNumber ?: track.trackNumber).takeIf { it > 0 }?.toString()
                    val resolvedDuration = formatDuration(metadata?.durationMs ?: track.durationMs)
                    val techBadge = metadata?.techSpecs?.formatBadge(track.format) ?: track.format.label
                    val sizeStr = formatFileSize(track.sizeBytes)

                    MetadataRow(label = stringResource(R.string.label_metadata_title), value = resolvedTitle)
                    MetadataRow(label = stringResource(R.string.label_metadata_artist), value = resolvedArtist)
                    MetadataRow(label = stringResource(R.string.label_metadata_album), value = resolvedAlbum)
                    MetadataRow(label = stringResource(R.string.label_metadata_album_artist), value = resolvedAlbumArtist)
                    if (resolvedGenre.isNotBlank()) {
                        MetadataRow(label = stringResource(R.string.label_metadata_genre), value = resolvedGenre)
                    }
                    if (resolvedYear != null) {
                        MetadataRow(label = stringResource(R.string.label_metadata_year), value = resolvedYear)
                    }
                    if (resolvedTrackNum != null) {
                        MetadataRow(label = stringResource(R.string.label_metadata_track_number), value = resolvedTrackNum)
                    }
                    MetadataRow(label = stringResource(R.string.label_metadata_duration), value = resolvedDuration)
                    MetadataRow(label = stringResource(R.string.label_metadata_quality_format), value = techBadge)
                    if (sizeStr.isNotEmpty()) {
                        MetadataRow(label = stringResource(R.string.label_metadata_size), value = sizeStr)
                    }
                    MetadataRow(label = stringResource(R.string.label_metadata_folder), value = track.folderName)
                    MetadataRow(
                        label = stringResource(R.string.label_metadata_embedded_artwork),
                        value = if (metadata?.hasEmbeddedArtwork == true || track.albumArtUri != null) {
                            stringResource(R.string.label_available)
                        } else stringResource(R.string.label_not_detected)
                    )
                    val outputDevice = com.example.playback.rememberAudioOutputDeviceInfo()
                    MetadataRow(
                        label = stringResource(R.string.label_metadata_active_output),
                        value = outputDevice.shortBadgeLabel
                    )
                    if (outputDevice.supportedSampleRatesHz.isNotEmpty()) {
                        val ratesSummary = outputDevice.supportedSampleRatesHz
                            .takeLast(4)
                            .joinToString(" / ") { hz ->
                                if (hz % 1000 == 0) "${hz / 1000} kHz" else "${hz / 1000.0} kHz"
                            }
                        MetadataRow(
                            label = stringResource(R.string.label_metadata_dac_frequencies),
                            value = ratesSummary
                        )
                    }
                    outputDevice.maxBitDepthLabel?.let { depth ->
                        MetadataRow(
                            label = stringResource(R.string.label_metadata_output_bit_depth),
                            value = depth
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = true,
            modifier = Modifier.weight(0.58f)
        )
    }
}
