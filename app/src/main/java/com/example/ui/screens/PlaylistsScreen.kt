@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.PlaylistSummary
import com.example.model.SmartPlaylistType
import com.example.model.UiDesignPreset
import com.example.playback.PlaybackUiState
import com.example.ui.components.AudioAlbumArtThumbnail
import com.example.ui.components.CreateOrEditPlaylistDialog
import com.example.ui.components.FormatBadge
import com.example.ui.components.LazyColumnFastScroller
import com.example.ui.components.PlaylistMosaicCover
import com.example.ui.components.TrackRow
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalUiCustomization

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistSummary>,
    favoriteCount: Int = 0,
    recentCount: Int = 0,
    onCreatePlaylist: () -> Unit,
    onImportM3u: () -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
    onSmartPlaylistClick: (SmartPlaylistType) -> Unit = {},
    onPlaylistClick: (PlaylistSummary) -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val designPreset = LocalUiCustomization.current.designPreset
    val designTokens = LocalDesignTokens.current
    val cardCorner = designTokens.cardCornerDp.dp
    val artCorner = designTokens.artCornerDp.dp
    val headerVerticalPad = when (designPreset) {
        UiDesignPreset.LIQUID_GLASS -> 16.dp
        UiDesignPreset.DARK_TUBE -> 8.dp
        UiDesignPreset.STREAM_GREEN -> 10.dp
        UiDesignPreset.DAVOO_ORIGINAL -> 14.dp
    }
    val headerTitleStyle = when (designPreset) {
        UiDesignPreset.LIQUID_GLASS -> MaterialTheme.typography.headlineLarge
        UiDesignPreset.DARK_TUBE -> MaterialTheme.typography.headlineSmall
        else -> MaterialTheme.typography.headlineMedium
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("playlists_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = headerVerticalPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (designPreset != UiDesignPreset.DARK_TUBE) {
                        Text(
                            text = stringResource(R.string.label_playlist_curated),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(R.string.label_playlists_count, playlists.size),
                        style = headerTitleStyle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onImportM3u,
                        modifier = Modifier.testTag("import_m3u_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_import_m3u))
                    }
                    Surface(
                        onClick = onOpenGlobalSearch,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_search_button")
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.action_global_search),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 88.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(if (designTokens.denseRows) 10.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (designTokens.denseRows) 10.dp else 14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(
                    span = { GridItemSpan(maxLineSpan) },
                    key = "smart_playlists_section",
                    contentType = "section_header"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_smart_playlists),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val smartItems = listOf(
                                Triple(SmartPlaylistType.FAVORITES, favoriteCount, Icons.Rounded.Favorite),
                                Triple(SmartPlaylistType.RECENTLY_ADDED, recentCount, Icons.Rounded.AutoAwesome)
                            )
                            items(smartItems, key = { it.first.name }, contentType = { "smart_playlist" }) { (type, count, icon) ->
                                val tint = if (type == SmartPlaylistType.FAVORITES) {
                                    MaterialTheme.colorScheme.primary
                                } else MaterialTheme.colorScheme.secondary
                                Surface(
                                    onClick = { onSmartPlaylistClick(type) },
                                    shape = RoundedCornerShape(cardCorner),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, tint.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .width(168.dp)
                                        .testTag("smart_playlist_${type.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(icon, contentDescription = null, tint = tint)
                                        Text(
                                            text = stringResource(type.titleRes),
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.label_song_count_plain, count),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.label_custom_playlists),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (playlists.isEmpty()) {
                    item(
                        span = { GridItemSpan(maxLineSpan) },
                        key = "empty_custom_playlists",
                        contentType = "empty_state"
                    ) {
                        Surface(
                            shape = RoundedCornerShape(cardCorner),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(52.dp)
                                )
                                Text(
                                    text = stringResource(R.string.empty_playlists_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.empty_playlists_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onCreatePlaylist,
                                    modifier = Modifier.testTag("empty_create_playlist_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_create_playlist))
                                }
                            }
                        }
                    }
                } else {
                    items(playlists, key = { it.id }, contentType = { "playlist_card" }) { playlist ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(cardCorner))
                                .clickable { onPlaylistClick(playlist) }
                                .testTag("playlist_card_${playlist.id}"),
                            shape = RoundedCornerShape(cardCorner),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(modifier = Modifier.padding(if (designTokens.denseRows) 8.dp else 10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                ) {
                                    PlaylistMosaicCover(
                                        artworkUris = playlist.artworkUris,
                                        contentDescription = playlist.name,
                                        cornerRadius = artCorner,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (playlist.hasFlac) {
                                        FormatBadge(
                                            format = AudioFormat.FLAC,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(if (designTokens.denseRows) 8.dp else 10.dp))
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.label_playlist_track_duration,
                                        playlist.trackCount,
                                        formatDuration(playlist.totalDurationMs)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (playlists.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = onCreatePlaylist,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_create_playlist)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = bottomContentPadding.calculateBottomPadding() + 16.dp)
                    .testTag("fab_create_playlist")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartPlaylistDetailScreen(
    type: SmartPlaylistType,
    tracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onShuffleTracks: (List<AudioTrack>) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToOtherPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onShowLyrics: (AudioTrack) -> Unit,
    onEditTags: (AudioTrack) -> Unit,
    onShowMetadata: (AudioTrack) -> Unit,
    bottomContentPadding: PaddingValues,
    onDeleteTrack: ((AudioTrack) -> Unit)? = null
) {
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize().testTag("smart_playlist_detail_screen")) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(type.titleRes),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        repeatDelayMillis = 1500,
                        velocity = 30.dp
                    )
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "smart_hero") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(type.subtitleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                R.string.label_song_duration,
                                tracks.size,
                                formatDuration(tracks.sumOf { it.durationMs })
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onPlayTracks(tracks, 0) },
                                enabled = tracks.isNotEmpty(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_play))
                            }
                            OutlinedButton(
                                onClick = { onShuffleTracks(tracks) },
                                enabled = tracks.isNotEmpty(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_shuffle))
                            }
                        }
                    }
                }

                if (tracks.isEmpty()) {
                    item(key = "smart_empty") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.empty_smart_playlist),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(tracks, key = { _, t -> t.id }, contentType = { _, _ -> "track" }) { index, track ->
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        TrackRow(
                            track = track,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            onClick = { onPlayTracks(tracks, index) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToOtherPlaylist(track) },
                            onShowMetadata = { onShowMetadata(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowLyrics = { onShowLyrics(track) },
                            onEditTags = { onEditTags(track) },
                            onDeleteFromDevice = onDeleteTrack?.let { cb -> { cb(track) } }
                        )
                    }
                }
            }

            LazyColumnFastScroller(
                listState = listState,
                itemCount = tracks.size,
                headerItemCount = 1,
                bottomPadding = bottomContentPadding.calculateBottomPadding() + 12.dp,
                bubbleLabelForTrackIndex = { idx ->
                    tracks.getOrNull(idx)?.title?.firstOrNull()?.uppercaseChar()?.toString()
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistSummary?,
    allTracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onShuffleTracks: (List<AudioTrack>) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToOtherPlaylist: (AudioTrack) -> Unit,
    onAddSelectedTracks: (Long, String, List<AudioTrack>) -> Unit,
    onRemoveTrack: (Long, Long) -> Unit,
    onMoveTrack: (Long, Int, Int) -> Unit,
    onUpdatePlaylist: (Long, String, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onExportM3u: (PlaylistSummary) -> Unit = {},
    onToggleFavorite: (AudioTrack) -> Unit = {},
    onShowLyrics: (AudioTrack) -> Unit = {},
    onEditTags: (AudioTrack) -> Unit = {},
    bottomContentPadding: PaddingValues,
    onShowMetadata: (AudioTrack) -> Unit = {},
    onRemoveTracks: (Long, List<Long>) -> Unit = { pid, ids ->
        ids.forEach { onRemoveTrack(pid, it) }
    },
    onAddTracksToOtherPlaylist: (List<AudioTrack>) -> Unit = {},
    onDeleteTrack: ((AudioTrack) -> Unit)? = null
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddTracksSheet by remember { mutableStateOf(false) }
    var showBatchRemoveConfirm by remember { mutableStateOf(false) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }

    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedEntryIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var draggedEntryId by remember(playlist?.id) { mutableStateOf<Long?>(null) }
    var isSettlingDrop by remember(playlist?.id) { mutableStateOf(false) }
    var settlingEntryId by remember(playlist?.id) { mutableStateOf<Long?>(null) }
    var settlingStartOffsetY by remember(playlist?.id) { mutableFloatStateOf(0f) }
    var settlingToken by remember(playlist?.id) { mutableIntStateOf(0) }
    val settleOffsetAnimatable = remember(playlist?.id) { Animatable(0f) }

    val playlistTracks = playlist?.tracks.orEmpty()
    var workingTracks by remember(playlist?.id) { mutableStateOf(playlistTracks) }
    var listViewportCoords by remember(playlist?.id) { mutableStateOf<LayoutCoordinates?>(null) }
    var listViewportHeightPx by remember(playlist?.id) { mutableFloatStateOf(0f) }
    var trackedPointerDownYInViewport by remember(playlist?.id) { mutableFloatStateOf(-1f) }
    var trackedPointerYInViewport by remember(playlist?.id) { mutableFloatStateOf(-1f) }
    var draggedPointerYInViewport by remember(playlist?.id) { mutableFloatStateOf(-1f) }
    var lastFingerYInViewport by remember(playlist?.id) { mutableFloatStateOf(-1f) }
    var activeDragIndex by remember(playlist?.id) { mutableIntStateOf(-1) }
    var activeDragOffsetY by remember(playlist?.id) { mutableFloatStateOf(0f) }
    var autoScrollWakeup by remember(playlist?.id) { mutableStateOf<CancellableContinuation<Unit>?>(null) }

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val fallbackRowSizePx = with(density) { 70.dp.toPx() }
    val fallbackItemSpacingPx = with(density) { 8.dp.toPx() }
    val maxEdgeOvershootPx = with(density) { 20.dp.toPx() }
    val edgeZonePx = with(density) { 80.dp.toPx() }
    val maxAutoScrollPerFramePx = with(density) { 18.dp.toPx() }

    val finishDrag: () -> Unit = {
        val activeId = draggedEntryId
        if (activeId != null) {
            val leftoverOffset = activeDragOffsetY
            draggedPointerYInViewport = -1f
            lastFingerYInViewport = -1f
            activeDragIndex = -1
            activeDragOffsetY = 0f
            draggedEntryId = null
            isSettlingDrop = true
            settlingEntryId = activeId
            settlingStartOffsetY = leftoverOffset
            settlingToken += 1
        } else {
            draggedPointerYInViewport = -1f
            lastFingerYInViewport = -1f
        }
    }

    LaunchedEffect(settlingToken) {
        val targetId = settlingEntryId ?: return@LaunchedEffect
        val startOffset = settlingStartOffsetY
        if (startOffset != 0f) {
            settleOffsetAnimatable.snapTo(startOffset)
            settleOffsetAnimatable.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else {
            settleOffsetAnimatable.snapTo(0f)
        }
        if (settlingEntryId == targetId) {
            settlingEntryId = null
            settlingStartOffsetY = 0f
        }
    }

    LaunchedEffect(isSelectionMode) {
        if (!isSelectionMode && draggedEntryId != null) {
            finishDrag()
        }
    }

    LaunchedEffect(playlistTracks, draggedEntryId, isSettlingDrop) {
        if (draggedEntryId != null) return@LaunchedEffect
        if (isSettlingDrop) {
            val incomingIds = playlistTracks.mapIndexed { idx, t -> playlistEntryId(t, idx) }
            val workingIds = workingTracks.mapIndexed { idx, t -> playlistEntryId(t, idx) }
            if (incomingIds == workingIds || incomingIds.toSet() != workingIds.toSet()) {
                workingTracks = playlistTracks
                isSettlingDrop = false
            } else {
                delay(800L)
                workingTracks = playlistTracks
                isSettlingDrop = false
            }
        } else {
            workingTracks = playlistTracks
        }
    }

    val selectedTracks by remember(workingTracks, selectedEntryIds) {
        derivedStateOf {
            workingTracks.filterIndexed { index, track ->
                playlistEntryId(track, index) in selectedEntryIds
            }
        }
    }

    val moveTrackCallback = rememberUpdatedState(onMoveTrack)
    val currentPlaylistId = rememberUpdatedState(playlist?.id)
    val applyDragDisplacement: (Long, Float) -> Unit = { pid, deltaPx ->
        if (deltaPx != 0f && activeDragIndex >= 0 && workingTracks.size > 1) {
            activeDragOffsetY += deltaPx
            val headerCount = 1
            val visibleItems = listState.layoutInfo.visibleItemsInfo
            val measuredSpacing = visibleItems
                .zipWithNext()
                .firstOrNull { (a, b) -> b.index == a.index + 1 }
                ?.let { (a, b) -> (b.offset - (a.offset + a.size)).toFloat().coerceAtLeast(0f) }
                ?: fallbackItemSpacingPx
            val currentList = workingTracks.toMutableList()
            var currentIdx = activeDragIndex.coerceIn(0, currentList.lastIndex)
            val draggedSize = visibleItems
                .firstOrNull { it.index == headerCount + currentIdx }
                ?.size
                ?.toFloat()
                ?: fallbackRowSizePx

            while (currentIdx < currentList.lastIndex) {
                val nextSize = visibleItems
                    .firstOrNull { it.index == headerCount + currentIdx + 1 }
                    ?.size
                    ?.toFloat()
                    ?: draggedSize
                val swapStep = nextSize + measuredSpacing
                val swapThreshold = swapStep * 0.55f
                if (activeDragOffsetY > swapThreshold) {
                    val moved = currentList.removeAt(currentIdx)
                    currentList.add(currentIdx + 1, moved)
                    moveTrackCallback.value(pid, currentIdx, currentIdx + 1)
                    currentIdx += 1
                    activeDragOffsetY -= swapStep
                } else {
                    break
                }
            }

            while (currentIdx > 0) {
                val prevSize = visibleItems
                    .firstOrNull { it.index == headerCount + currentIdx - 1 }
                    ?.size
                    ?.toFloat()
                    ?: draggedSize
                val swapStep = prevSize + measuredSpacing
                val swapThreshold = swapStep * 0.55f
                if (activeDragOffsetY < -swapThreshold) {
                    val moved = currentList.removeAt(currentIdx)
                    currentList.add(currentIdx - 1, moved)
                    moveTrackCallback.value(pid, currentIdx, currentIdx - 1)
                    currentIdx -= 1
                    activeDragOffsetY += swapStep
                } else {
                    break
                }
            }

            if (currentIdx == 0 && activeDragOffsetY < -maxEdgeOvershootPx) {
                activeDragOffsetY = -maxEdgeOvershootPx
            } else if (currentIdx == currentList.lastIndex && activeDragOffsetY > maxEdgeOvershootPx) {
                activeDragOffsetY = maxEdgeOvershootPx
            }

            if (currentIdx != activeDragIndex) {
                workingTracks = currentList
                activeDragIndex = currentIdx
            }
        }
    }
    val currentApplyDrag = rememberUpdatedState(applyDragDisplacement)

    LaunchedEffect(playlist?.id) {
        val pid = playlist?.id ?: return@LaunchedEffect
        while (isActive) {
            if (draggedEntryId == null) {
                suspendCancellableCoroutine<Unit> { cont ->
                    autoScrollWakeup = cont
                    if (draggedEntryId != null && cont.isActive) {
                        autoScrollWakeup = null
                        cont.resume(Unit)
                    }
                }
            }
            val activeId = draggedEntryId ?: continue
            val startNs = withFrameNanos { it }
            var lastScrollNs = startNs
            var smoothedStepPx = 0f
            while (isActive && draggedEntryId == activeId) {
                val nowNs = withFrameNanos { it }
                val elapsedMs = (nowNs - startNs) / 1_000_000L
                val dtMs = ((nowNs - lastScrollNs) / 1_000_000f).coerceIn(8f, 32f)
                lastScrollNs = nowNs
                if (elapsedMs >= 70L) {
                    val pointerY = draggedPointerYInViewport
                    val targetScroll = if (pointerY >= 0f) {
                        computePlaylistDragAutoScrollDeltaPx(
                            pointerYInViewport = pointerY,
                            viewportHeightPx = listViewportHeightPx,
                            edgeZonePx = edgeZonePx,
                            maxStepPx = maxAutoScrollPerFramePx * (dtMs / 16f),
                            canScrollBackward = listState.canScrollBackward,
                            canScrollForward = listState.canScrollForward
                        )
                    } else 0f
                    smoothedStepPx = smoothPlaylistDragAutoScrollStepPx(
                        previousStepPx = smoothedStepPx,
                        targetStepPx = targetScroll,
                        dtMs = dtMs
                    )
                    if (smoothedStepPx != 0f && draggedEntryId == activeId && draggedPointerYInViewport >= 0f) {
                        val scrolled = listState.scrollBy(smoothedStepPx)
                        if (scrolled != 0f && draggedEntryId == activeId) {
                            currentApplyDrag.value(pid, scrolled)
                        } else {
                            smoothedStepPx = 0f
                        }
                    }
                } else {
                    smoothedStepPx = 0f
                }
            }
        }
    }

    LaunchedEffect(workingTracks) {
        if (isSelectionMode) {
            val validIds = workingTracks.mapIndexedTo(HashSet()) { index, track ->
                playlistEntryId(track, index)
            }
            val pruned = selectedEntryIds.intersect(validIds)
            if (pruned != selectedEntryIds) {
                selectedEntryIds = pruned
            }
            if (workingTracks.isEmpty()) {
                isSelectionMode = false
            }
        }
    }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedEntryIds = emptySet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("playlist_detail_screen")
    ) {
        TopAppBar(
            title = {
                Text(
                    text = playlist?.name ?: stringResource(R.string.label_playlist),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        repeatDelayMillis = 1500,
                        velocity = 30.dp
                    )
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            actions = {
                if (playlist != null) {
                    if (playlist.tracks.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                if (isSelectionMode) {
                                    isSelectionMode = false
                                    selectedEntryIds = emptySet()
                                } else {
                                    isSelectionMode = true
                                }
                            },
                            modifier = Modifier.testTag("playlist_select_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = stringResource(
                                    if (isSelectionMode) R.string.action_exit_multi_select
                                    else R.string.action_select_songs
                                ),
                                tint = if (isSelectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(
                        onClick = { overflowMenuExpanded = true },
                        modifier = Modifier.testTag("playlist_actions_menu_button")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.label_more_actions))
                    }
                    DropdownMenu(
                        expanded = overflowMenuExpanded,
                        onDismissRequest = { overflowMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_export_m3u)) },
                            leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                            enabled = playlist.tracks.isNotEmpty(),
                            onClick = {
                                overflowMenuExpanded = false
                                onExportM3u(playlist)
                            },
                            modifier = Modifier.testTag("export_m3u_button")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_edit_playlist)) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                overflowMenuExpanded = false
                                showEditDialog = true
                            },
                            modifier = Modifier.testTag("edit_playlist_button")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete_playlist)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                overflowMenuExpanded = false
                                showDeleteConfirm = true
                            },
                            modifier = Modifier.testTag("delete_playlist_button")
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        AnimatedVisibility(visible = isSelectionMode && playlist != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playlist_selection_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            isSelectionMode = false
                            selectedEntryIds = emptySet()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("playlist_selection_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close_selection))
                    }
                    Text(
                        text = stringResource(R.string.label_selected_tracks_short, selectedTracks.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    val allSelected by remember(playlistTracks) {
                        derivedStateOf {
                            playlistTracks.isNotEmpty() && selectedTracks.size == playlistTracks.size
                        }
                    }
                    IconButton(
                        onClick = {
                            selectedEntryIds = if (allSelected) {
                                emptySet()
                            } else {
                                playlistTracks.mapIndexedTo(HashSet()) { index, track ->
                                    playlistEntryId(track, index)
                                }
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("playlist_selection_select_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = stringResource(
                                if (allSelected) R.string.action_deselect_all else R.string.action_select_all
                            ),
                            tint = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                onAddTracksToOtherPlaylist(selectedTracks)
                            }
                        },
                        enabled = selectedTracks.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("playlist_selection_add_to_playlist_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = stringResource(R.string.label_add_selected_to_other_playlist),
                            tint = if (selectedTracks.isNotEmpty()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                showBatchRemoveConfirm = true
                            }
                        },
                        enabled = selectedTracks.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("playlist_selection_remove_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.label_remove_selected_from_playlist),
                            tint = if (selectedTracks.isNotEmpty()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }

        if (playlist == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.empty_playlist_detail), style = MaterialTheme.typography.bodyLarge)
            }
            return
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    listViewportCoords = coords
                    listViewportHeightPx = coords.size.height.toFloat()
                }
                .pointerInput(playlist.id) {
                    var trackedPointerId: PointerId? = null
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val activeId = draggedEntryId
                            val pid = currentPlaylistId.value
                            val changes = event.changes
                            val trackedChange = trackedPointerId?.let { id ->
                                changes.firstOrNull { it.id == id }
                            } ?: changes.firstOrNull { it.pressed }
                            if (trackedChange != null) {
                                if (trackedChange.pressed) {
                                    val newPointerTracked = trackedPointerId != trackedChange.id
                                    trackedPointerId = trackedChange.id
                                    val newY = trackedChange.position.y
                                    if (newPointerTracked || !trackedChange.previousPressed || trackedPointerDownYInViewport < 0f) {
                                        trackedPointerDownYInViewport = newY
                                    }
                                    trackedPointerYInViewport = newY
                                    if (activeId != null && pid != null) {
                                        draggedPointerYInViewport = newY
                                        if (lastFingerYInViewport >= 0f) {
                                            val deltaY = newY - lastFingerYInViewport
                                            lastFingerYInViewport = newY
                                            if (deltaY != 0f) {
                                                currentApplyDrag.value(pid, deltaY)
                                            }
                                        } else {
                                            lastFingerYInViewport = newY
                                        }
                                    }
                                } else if (trackedPointerId == trackedChange.id || changes.none { it.pressed }) {
                                    trackedPointerId = null
                                    trackedPointerDownYInViewport = -1f
                                    trackedPointerYInViewport = -1f
                                    if (activeId != null) {
                                        finishDrag()
                                    }
                                }
                            } else if (changes.none { it.pressed }) {
                                trackedPointerId = null
                                trackedPointerDownYInViewport = -1f
                                trackedPointerYInViewport = -1f
                                if (activeId != null) {
                                    finishDrag()
                                }
                            }
                        }
                    }
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("playlist_detail_lazy_column"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "playlist_hero") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlaylistMosaicCover(
                            artworkUris = playlist.artworkUris,
                            contentDescription = playlist.name,
                            cornerRadius = 22.dp,
                            modifier = Modifier.size(180.dp)
                        )
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                repeatDelayMillis = 1500,
                                velocity = 30.dp
                            )
                        )
                        if (playlist.description.isNotBlank()) {
                            Text(
                                text = playlist.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.label_playlist_track_duration,
                                playlist.trackCount,
                                formatDuration(playlist.totalDurationMs)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onPlayTracks(playlist.tracks, 0) },
                                enabled = playlist.tracks.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("playlist_play_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_play))
                            }
                            OutlinedButton(
                                onClick = { onShuffleTracks(playlist.tracks) },
                                enabled = playlist.tracks.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("playlist_shuffle_button")
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_shuffle))
                            }
                        }

                        OutlinedButton(
                            onClick = { showAddTracksSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("playlist_add_tracks_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_add_library_songs))
                        }
                    }
                }

                if (workingTracks.isEmpty()) {
                    item(key = "empty_playlist_tracks") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_playlist_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(R.string.empty_playlist_add_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        workingTracks,
                        key = { index, track -> track.playlistEntryId ?: "${track.id}_$index" },
                        contentType = { _, _ -> "track" }
                    ) { index, track ->
                        val entryId = playlistEntryId(track, index)
                        val pointerKey = track.playlistEntryId ?: track.id
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        val isSelected = entryId in selectedEntryIds
                        val isDragged = draggedEntryId == entryId
                        val currentIndexState = rememberUpdatedState(index)
                        var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        val draggedScale by animateFloatAsState(
                            targetValue = if (isDragged) 1.025f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "playlist_drag_scale_$entryId"
                        )
                        val draggedElevation by animateFloatAsState(
                            targetValue = if (isDragged) 10f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "playlist_drag_elevation_$entryId"
                        )
                        val isSettling = settlingEntryId == entryId
                        TrackRow(
                            track = track,
                            modifier = Modifier
                                .let { base ->
                                    if (!isDragged) {
                                        base.animateItem(
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    } else {
                                        base
                                    }
                                }
                                .graphicsLayer {
                                    translationY = when {
                                        draggedEntryId == entryId -> activeDragOffsetY
                                        settlingEntryId == entryId -> settleOffsetAnimatable.value
                                        else -> 0f
                                    }
                                    scaleX = draggedScale
                                    scaleY = draggedScale
                                    shadowElevation = draggedElevation.dp.toPx()
                                    shape = RoundedCornerShape(14.dp)
                                }
                                .zIndex(if (isDragged || isSettling) 1f else 0f),
                            compactPlaylistLayout = true,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedEntryIds = if (isSelected) {
                                        selectedEntryIds - entryId
                                    } else {
                                        selectedEntryIds + entryId
                                    }
                                } else {
                                    onPlayTracks(workingTracks, index)
                                }
                            },
                            onLongClick = {
                                isSelectionMode = true
                                selectedEntryIds = selectedEntryIds + entryId
                            },
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            isDragged = isDragged,
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToOtherPlaylist(track) },
                            onShowMetadata = { onShowMetadata(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowLyrics = { onShowLyrics(track) },
                            onEditTags = { onEditTags(track) },
                            onDeleteFromDevice = onDeleteTrack?.let { cb -> { cb(track) } },
                            selectionModeExtraContent = {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .onGloballyPositioned { handleCoords = it }
                                        .pointerInput(playlist.id, pointerKey) {
                                            detectDragGestures(
                                                onDragStart = { startOffset ->
                                                    val vpCoords = listViewportCoords
                                                    val hCoords = handleCoords
                                                    val initialY = trackedPointerDownYInViewport.takeIf { it >= 0f }
                                                        ?: if (vpCoords != null && vpCoords.isAttached && hCoords != null && hCoords.isAttached) {
                                                            vpCoords.localPositionOf(hCoords, startOffset).y
                                                        } else trackedPointerYInViewport
                                                    settlingEntryId = null
                                                    settlingStartOffsetY = 0f
                                                    activeDragOffsetY = 0f
                                                    activeDragIndex = currentIndexState.value
                                                    lastFingerYInViewport = initialY
                                                    draggedPointerYInViewport = initialY
                                                    draggedEntryId = entryId
                                                    autoScrollWakeup?.let { cont ->
                                                        autoScrollWakeup = null
                                                        if (cont.isActive) cont.resume(Unit)
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (draggedEntryId == entryId) {
                                                        finishDrag()
                                                    }
                                                },
                                                onDragCancel = {
                                                    if (draggedEntryId == entryId) {
                                                        finishDrag()
                                                    }
                                                }
                                            ) { change, _ ->
                                                change.consume()
                                                val curY = trackedPointerYInViewport
                                                if (curY >= 0f && draggedEntryId == entryId) {
                                                    draggedPointerYInViewport = curY
                                                    if (lastFingerYInViewport >= 0f) {
                                                        val deltaY = curY - lastFingerYInViewport
                                                        lastFingerYInViewport = curY
                                                        if (deltaY != 0f) {
                                                            currentApplyDrag.value(playlist.id, deltaY)
                                                        }
                                                    } else {
                                                        lastFingerYInViewport = curY
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("playlist_reorder_handle_$entryId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = stringResource(R.string.action_reorder)
                                    )
                                }
                            },
                            trailingExtraContent = {
                                IconButton(
                                    onClick = { onRemoveTrack(playlist.id, entryId) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RemoveCircleOutline,
                                        contentDescription = stringResource(R.string.action_remove_playlist),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }

            LazyColumnFastScroller(
                listState = listState,
                itemCount = workingTracks.size,
                headerItemCount = 1,
                bottomPadding = bottomContentPadding.calculateBottomPadding() + 12.dp,
                bubbleLabelForTrackIndex = { idx ->
                    workingTracks.getOrNull(idx)?.title?.firstOrNull()?.uppercaseChar()?.toString()
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }

    if (showEditDialog && playlist != null) {
        CreateOrEditPlaylistDialog(
            title = stringResource(R.string.action_edit_playlist),
            confirmLabel = stringResource(R.string.action_save),
            initialName = playlist.name,
            initialDescription = playlist.description,
            onDismiss = { showEditDialog = false },
            onConfirm = { newName, newDesc ->
                showEditDialog = false
                onUpdatePlaylist(playlist.id, newName, newDesc)
            }
        )
    }

    if (showDeleteConfirm && playlist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.label_playlist_name_delete, playlist.name)) },
            text = { Text(stringResource(R.string.dialog_playlist_delete_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePlaylist(playlist.id)
                        onBack()
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showBatchRemoveConfirm && playlist != null) {
        val count = selectedTracks.size
        AlertDialog(
            onDismissRequest = { showBatchRemoveConfirm = false },
            title = {
                Text(
                    stringResource(
                        if (count == 1) R.string.label_playlist_remove_count_one
                        else R.string.label_playlist_remove_count,
                        count
                    )
                )
            },
            text = {
                Text(stringResource(R.string.label_playlist_remove_details, playlist.name))
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsToRemove = selectedTracks.mapIndexed { index, track ->
                            playlistEntryId(track, index)
                        }
                        showBatchRemoveConfirm = false
                        isSelectionMode = false
                        selectedEntryIds = emptySet()
                        onRemoveTracks(playlist.id, idsToRemove)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_playlist_batch_remove_button")
                ) {
                    Text(stringResource(R.string.action_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchRemoveConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAddTracksSheet && playlist != null) {
        BatchAddTracksSheet(
            playlist = playlist,
            allTracks = allTracks,
            onDismiss = { showAddTracksSheet = false },
            onConfirm = { chosen ->
                showAddTracksSheet = false
                onAddSelectedTracks(playlist.id, playlist.name, chosen)
            }
        )
    }
}

private fun playlistEntryId(track: AudioTrack, index: Int): Long {
    return track.playlistEntryId ?: (Long.MIN_VALUE + index)
}

internal fun computePlaylistDragAutoScrollDeltaPx(
    pointerYInViewport: Float,
    viewportHeightPx: Float,
    edgeZonePx: Float,
    maxStepPx: Float,
    canScrollBackward: Boolean,
    canScrollForward: Boolean
): Float {
    if (!pointerYInViewport.isFinite() || viewportHeightPx <= 0f || edgeZonePx <= 0f || maxStepPx <= 0f) return 0f
    val clampedZone = edgeZonePx.coerceAtMost(viewportHeightPx * 0.25f)
    if (clampedZone <= 0f) return 0f
    return when {
        canScrollBackward && pointerYInViewport < clampedZone -> {
            val fraction = ((clampedZone - pointerYInViewport) / clampedZone).coerceIn(0f, 1f)
            val curved = 0.14f + 0.86f * (fraction * fraction)
            -maxStepPx * curved
        }
        canScrollForward && pointerYInViewport > (viewportHeightPx - clampedZone) -> {
            val fraction = ((pointerYInViewport - (viewportHeightPx - clampedZone)) / clampedZone).coerceIn(0f, 1f)
            val curved = 0.14f + 0.86f * (fraction * fraction)
            maxStepPx * curved
        }
        else -> 0f
    }
}

internal fun smoothPlaylistDragAutoScrollStepPx(
    previousStepPx: Float,
    targetStepPx: Float,
    dtMs: Float
): Float {
    if (!targetStepPx.isFinite() || targetStepPx == 0f) return 0f
    if (previousStepPx != 0f && (previousStepPx > 0f) != (targetStepPx > 0f)) {
        return 0f
    }
    if (!previousStepPx.isFinite() || previousStepPx == 0f) {
        return targetStepPx * 0.35f
    }
    val alpha = (dtMs.coerceIn(4f, 32f) / 48f).coerceIn(0.22f, 0.72f)
    return previousStepPx + (targetStepPx - previousStepPx) * alpha
}

@Composable
private fun BatchAddTracksSheet(
    playlist: PlaylistSummary,
    allTracks: List<AudioTrack>,
    onDismiss: () -> Unit,
    onConfirm: (List<AudioTrack>) -> Unit
) {
    val availableTracks = remember(allTracks) { allTracks }
    var searchQuery by remember { mutableStateOf("") }
    val filteredAvailable = remember(availableTracks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) availableTracks
        else availableTracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
    }
    val selectedTracks = remember { mutableStateListOf<AudioTrack>() }
    val sheetListState = rememberLazyListState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("batch_add_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.label_close_selector))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.action_add_songs), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(R.string.label_selected_tracks_count, selectedTracks.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (filteredAvailable.isNotEmpty()) {
                        val allFilteredSelected = filteredAvailable.all { cand ->
                            selectedTracks.any { it.id == cand.id }
                        }
                        TextButton(
                            onClick = {
                                if (allFilteredSelected) {
                                    val filteredIds = filteredAvailable.mapTo(HashSet()) { it.id }
                                    selectedTracks.removeAll { it.id in filteredIds }
                                } else {
                                    val currentIds = selectedTracks.mapTo(HashSet()) { it.id }
                                    filteredAvailable.forEach { cand ->
                                        if (cand.id !in currentIds) selectedTracks.add(cand)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("batch_add_select_all_button")
                        ) {
                            Text(
                                stringResource(
                                    if (allFilteredSelected) R.string.label_playlist_filter_clear
                                    else R.string.label_playlist_filter_all
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = { onConfirm(selectedTracks.toList()) },
                        enabled = selectedTracks.isNotEmpty(),
                        modifier = Modifier.testTag("confirm_batch_add_button")
                    ) {
                        Text(stringResource(R.string.action_add))
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                if (availableTracks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.placeholder_search_song_artist)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.action_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_add_search_input")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (availableTracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.empty_playlist_all_added),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (filteredAvailable.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.label_playlists_search_none, searchQuery),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        LazyColumn(
                            state = sheetListState,
                            contentPadding = PaddingValues(end = 20.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredAvailable, key = { it.id }, contentType = { "batch_track_pick" }) { track ->
                                val checked = selectedTracks.any { it.id == track.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (checked) selectedTracks.removeAll { it.id == track.id }
                                            else selectedTracks.add(track)
                                        }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked) {
                                                if (!checked) selectedTracks.add(track)
                                            } else {
                                                selectedTracks.removeAll { it.id == track.id }
                                            }
                                        }
                                    )
                                    AudioAlbumArtThumbnail(
                                        audioUri = track.contentUri,
                                        albumArtUri = track.albumArtUri,
                                        contentDescription = track.title,
                                        cornerRadius = 8.dp,
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            FormatBadge(format = track.format)
                                            Text(
                                                text = track.artist,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        LazyColumnFastScroller(
                            listState = sheetListState,
                            itemCount = filteredAvailable.size,
                            headerItemCount = 0,
                            topPadding = 2.dp,
                            bottomPadding = 4.dp,
                            bubbleLabelForTrackIndex = { idx ->
                                filteredAvailable.getOrNull(idx)?.title?.firstOrNull()?.uppercaseChar()?.toString()
                            },
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }
        }
    }
}
