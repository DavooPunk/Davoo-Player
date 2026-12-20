package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.model.AudioTrack
import com.example.model.FastScrollStyle
import com.example.model.SortOrder
import com.example.model.UiDesignPreset
import com.example.playback.PlaybackUiState
import com.example.ui.components.AudioAlbumArtThumbnail
import com.example.ui.components.LazyColumnFastScroller
import com.example.ui.components.alphabeticalFastScrollLabel
import com.example.ui.components.TrackGridCard
import com.example.ui.components.TrackRow
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.UiIconProvider
import com.example.ui.viewmodel.SonoraUiState

@Composable
fun LibraryScreen(
    uiState: SonoraUiState,
    playbackState: PlaybackUiState,
    onRequestPermission: () -> Unit,
    onImportFiles: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onSearchChange: (String) -> Unit = {},
    onSelectSortOrder: (SortOrder) -> Unit,
    onPlayTrack: (List<AudioTrack>, Int) -> Unit,
    onShuffleAll: (List<AudioTrack>) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit = {},
    onShowLyrics: (AudioTrack) -> Unit = {},
    onEditTags: (AudioTrack) -> Unit = {},
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onShowMetadata: (AudioTrack) -> Unit = {},
    onAddTracksToPlaylist: (List<AudioTrack>) -> Unit = {},
    onEnqueueTracks: (List<AudioTrack>) -> Unit = {},
    onDeleteTracks: (List<AudioTrack>) -> Unit = {},
    onBatchAutoTagTracks: (List<AudioTrack>) -> Unit = {},
    onBatchDownloadLyrics: (List<AudioTrack>) -> Unit = {},
    fastScrollStyle: FastScrollStyle = FastScrollStyle.SIMPLE
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Multi-selection & delete states
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedTrackIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var singleDeleteTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }

    val selectedTracks by remember(uiState.filteredTracks, selectedTrackIds) {
        derivedStateOf { uiState.filteredTracks.filter { it.id in selectedTrackIds } }
    }

    val currentTrackInFilteredIndex by remember(uiState.filteredTracks, playbackState.currentTrack?.id) {
        derivedStateOf {
            val currentId = playbackState.currentTrack?.id ?: return@derivedStateOf -1
            uiState.filteredTracks.indexOfFirst { it.id == currentId }
        }
    }

    LaunchedEffect(uiState.filteredTracks) {
        if (isSelectionMode) {
            val validIds = uiState.filteredTracks.mapTo(HashSet()) { it.id }
            val pruned = selectedTrackIds.intersect(validIds)
            if (pruned != selectedTrackIds) {
                selectedTrackIds = pruned
            }
            if (uiState.filteredTracks.isEmpty()) {
                isSelectionMode = false
            }
        }
    }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedTrackIds = emptySet()
    }

    val uiCustomization = LocalUiCustomization.current
    val designPreset = uiCustomization.designPreset
    val designTokens = LocalDesignTokens.current
    val libraryViewMode = uiCustomization.libraryViewMode
    val iconStyle = uiCustomization.iconStyle
    val cornerStyle = uiCustomization.cornerStyle
    val gridColumns = libraryViewMode.columns
    val isGridMode = designPreset == UiDesignPreset.DAVOO_ORIGINAL && libraryViewMode.isGrid
    val (trackRows, trackIndexById) = remember(uiState.filteredTracks, gridColumns, isGridMode) {
        if (isGridMode) {
            uiState.filteredTracks.chunked(gridColumns) to
                uiState.filteredTracks.withIndex().associate { (i, t) -> t.id to i }
        } else {
            emptyList<List<AudioTrack>>() to emptyMap()
        }
    }

    val showPresetChips = (designPreset == UiDesignPreset.STREAM_GREEN || designPreset == UiDesignPreset.DARK_TUBE) &&
        uiState.filteredTracks.isNotEmpty()
    val cardCorner = designTokens.cardCornerDp.dp
    val isPillChrome = designPreset == UiDesignPreset.DARK_TUBE
    val isStreamGreen = designPreset == UiDesignPreset.STREAM_GREEN
    val isLiquidGlass = designPreset == UiDesignPreset.LIQUID_GLASS
    val isDarkTube = designPreset == UiDesignPreset.DARK_TUBE

    val headerItemCount =
        (if (!uiState.hasAudioPermission) 1 else 0) +
        (if (showPresetChips) 1 else 0) +
        (if (uiState.filteredTracks.isNotEmpty()) 1 else 0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("library_screen")
    ) {
        AnimatedVisibility(visible = isSelectionMode) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_selection_bar")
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
                            selectedTrackIds = emptySet()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("selection_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close_selection))
                    }
                    Text(
                        text = stringResource(R.string.label_selected_items_short, selectedTracks.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    val allSelected = uiState.filteredTracks.isNotEmpty() &&
                        selectedTracks.size == uiState.filteredTracks.size
                    IconButton(
                        onClick = {
                            selectedTrackIds = if (allSelected) {
                                emptySet()
                            } else {
                                uiState.filteredTracks.mapTo(HashSet()) { it.id }
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("selection_select_all_button")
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
                                onAddTracksToPlaylist(selectedTracks)
                            }
                        },
                        enabled = selectedTracks.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("selection_add_to_playlist_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = stringResource(R.string.action_selected_add_playlist),
                            tint = if (selectedTracks.isNotEmpty()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                onEnqueueTracks(selectedTracks)
                                isSelectionMode = false
                                selectedTrackIds = emptySet()
                            }
                        },
                        enabled = selectedTracks.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("selection_enqueue_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = stringResource(R.string.action_selected_add_queue),
                            tint = if (selectedTracks.isNotEmpty()) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                showBatchDeleteConfirm = true
                            }
                        },
                        enabled = selectedTracks.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("selection_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_selected_delete),
                            tint = if (selectedTracks.isNotEmpty()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                    var batchMoreExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { batchMoreExpanded = true },
                            enabled = selectedTracks.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("selection_more_actions_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.action_batch_more),
                                tint = if (selectedTracks.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                        DropdownMenu(
                            expanded = batchMoreExpanded,
                            onDismissRequest = { batchMoreExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.label_auto_tag_deezer)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                                },
                                onClick = {
                                    batchMoreExpanded = false
                                    val chosen = selectedTracks
                                    if (chosen.isNotEmpty()) {
                                        isSelectionMode = false
                                        selectedTrackIds = emptySet()
                                        onBatchAutoTagTracks(chosen)
                                    }
                                },
                                modifier = Modifier.testTag("selection_batch_autotag_item")
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.label_download_lyrics_lrc)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Lyrics, contentDescription = null)
                                },
                                onClick = {
                                    batchMoreExpanded = false
                                    val chosen = selectedTracks
                                    if (chosen.isNotEmpty()) {
                                        isSelectionMode = false
                                        selectedTrackIds = emptySet()
                                        onBatchDownloadLyrics(chosen)
                                    }
                                },
                                modifier = Modifier.testTag("selection_batch_lyrics_item")
                            )
                        }
                    }
                }
            }
        }

        // Fixed Top Header with always-visible top-right Search & Settings buttons
        if (isLiquidGlass) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenGlobalSearch,
                        shape = CircleShape,
                        color = Color(0xFF1C1C1E),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_search_button")
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = UiIconProvider.search(iconStyle),
                                contentDescription = stringResource(R.string.action_global_search),
                                tint = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = Color(0xFF1C1C1E),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("library_settings_button")
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = UiIconProvider.settings(iconStyle),
                                contentDescription = stringResource(R.string.action_more_options),
                                tint = Color.White
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.nav_library),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            val headerVerticalPad = when (designPreset) {
                UiDesignPreset.DARK_TUBE -> 10.dp
                UiDesignPreset.STREAM_GREEN -> 10.dp
                else -> 12.dp
            }
            val headerTitleStyle = when (designPreset) {
                UiDesignPreset.DARK_TUBE -> MaterialTheme.typography.headlineSmall
                UiDesignPreset.STREAM_GREEN -> MaterialTheme.typography.headlineSmall
                else -> MaterialTheme.typography.headlineMedium
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = headerVerticalPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (designPreset == UiDesignPreset.DAVOO_ORIGINAL) {
                        Text(
                            text = stringResource(R.string.label_app_name_caps),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(R.string.label_artist_collection),
                        style = headerTitleStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (designPreset == UiDesignPreset.DAVOO_ORIGINAL || uiState.isScanning) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (uiState.isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.8.dp
                                )
                            }
                            Text(
                                text = if (uiState.isScanning) {
                                    stringResource(R.string.label_updating_library)
                                } else {
                                    val count = uiState.allTracks.size
                                    if (count == 1) {
                                        stringResource(R.string.label_one_song)
                                    } else {
                                        stringResource(R.string.label_many_songs, count)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isMinimalHeaderIcon = isStreamGreen || isDarkTube
                    if (isMinimalHeaderIcon) {
                        IconButton(
                            onClick = onOpenGlobalSearch,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("header_search_button")
                        ) {
                            Icon(
                                imageVector = UiIconProvider.search(iconStyle),
                                contentDescription = stringResource(R.string.action_global_search),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_settings_button")
                        ) {
                            Icon(
                                imageVector = UiIconProvider.settings(iconStyle),
                                contentDescription = stringResource(R.string.action_more_options),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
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
                                    imageVector = UiIconProvider.search(iconStyle),
                                    contentDescription = stringResource(R.string.action_global_search),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenSettings,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_settings_button")
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = UiIconProvider.settings(iconStyle),
                                    contentDescription = stringResource(R.string.action_more_options),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("library_lazy_column"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(if (designTokens.denseRows) 6.dp else 10.dp)
            ) {

                // Permission card if system audio permission is not yet granted
                if (!uiState.hasAudioPermission) {
                    item(key = "permission_card", contentType = "permission") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_permission_card"),
                            shape = RoundedCornerShape(cardCorner),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LibraryMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.permission_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.permission_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = onRequestPermission,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("grant_audio_permission_button")
                                    ) {
                                        Text(stringResource(R.string.permission_grant))
                                    }
                                    OutlinedButton(
                                        onClick = onImportFiles,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("import_files_fallback_button")
                                    ) {
                                        Text(stringResource(R.string.action_open_file))
                                    }
                                }
                            }
                        }
                    }
                }

                if (showPresetChips) {
                    item(key = "preset_sort_chips", contentType = "filter_chips") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("library_preset_filter_chips")
                        ) {
                            items(
                                items = SortOrder.entries,
                                key = { it.name },
                                contentType = { "sort_chip" }
                            ) { order ->
                                val isSelected = uiState.sortOrder == order
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectSortOrder(order) },
                                    label = {
                                        Text(
                                            text = stringResource(order.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = if (designPreset == UiDesignPreset.STREAM_GREEN) {
                                        FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            labelColor = MaterialTheme.colorScheme.onSurface,
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            labelColor = MaterialTheme.colorScheme.onSurface,
                                            selectedContainerColor = MaterialTheme.colorScheme.onSurface,
                                            selectedLabelColor = MaterialTheme.colorScheme.background
                                        )
                                    },
                                    border = null,
                                    modifier = Modifier.testTag("library_sort_chip_${order.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Preset-faithful Actions Strip (no redundant sort dropdown or quick-access grid on reference presets)
                if (uiState.filteredTracks.isNotEmpty()) {
                    item(key = "actions_strip", contentType = "actions") {
                        when (designPreset) {
                            UiDesignPreset.STREAM_GREEN -> {
                                val count = uiState.filteredTracks.size
                                val countLabel = if (count == 1) {
                                    stringResource(R.string.label_one_song)
                                } else {
                                    stringResource(R.string.label_many_songs, count)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = countLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(
                                            onClick = { onShuffleAll(uiState.filteredTracks) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("shuffle_all_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shuffle,
                                                contentDescription = stringResource(R.string.action_shuffle_all),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Surface(
                                            onClick = { onPlayTrack(uiState.filteredTracks, 0) },
                                            shape = CircleShape,
                                            color = Color(0xFF1DB954),
                                            modifier = Modifier
                                                .size(50.dp)
                                                .testTag("play_all_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = stringResource(R.string.action_play),
                                                    tint = Color.Black,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            UiDesignPreset.LIQUID_GLASS -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        onClick = { onPlayTrack(uiState.filteredTracks, 0) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF1C1C1E),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("play_all_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Color(0xFFFA243C),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.action_play),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFFA243C),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { onShuffleAll(uiState.filteredTracks) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF1C1C1E),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("shuffle_all_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shuffle,
                                                contentDescription = null,
                                                tint = Color(0xFFFA243C),
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.action_shuffle_all),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFFA243C),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            UiDesignPreset.DARK_TUBE -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        onClick = { onPlayTrack(uiState.filteredTracks, 0) },
                                        shape = RoundedCornerShape(100.dp),
                                        color = Color.White,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("play_all_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(21.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.action_play),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { onShuffleAll(uiState.filteredTracks) },
                                        shape = RoundedCornerShape(100.dp),
                                        color = Color(0xFF121212),
                                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("shuffle_all_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shuffle,
                                                contentDescription = null,
                                                tint = Color(0xFFFF0033),
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.action_shuffle_all),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            UiDesignPreset.DAVOO_ORIGINAL -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val actionShape = if (isPillChrome) RoundedCornerShape(100.dp) else ButtonDefaults.shape
                                        Button(
                                            onClick = { onPlayTrack(uiState.filteredTracks, 0) },
                                            shape = actionShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("play_all_button")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.action_play))
                                        }
                                        OutlinedButton(
                                            onClick = { onShuffleAll(uiState.filteredTracks) },
                                            shape = actionShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("shuffle_all_button")
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.action_shuffle_all))
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box {
                                            FilledTonalButton(
                                                onClick = { sortMenuExpanded = true },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("sort_order_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                                    contentDescription = stringResource(R.string.action_sort),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(uiState.sortOrder.labelRes),
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }

                                            DropdownMenu(
                                                expanded = sortMenuExpanded,
                                                onDismissRequest = { sortMenuExpanded = false }
                                            ) {
                                                SortOrder.entries.forEach { order ->
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(order.labelRes)) },
                                                        onClick = {
                                                            sortMenuExpanded = false
                                                            onSelectSortOrder(order)
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (currentTrackInFilteredIndex >= 0) {
                                                IconButton(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            val targetListIndex = if (isGridMode) {
                                                                headerItemCount + (currentTrackInFilteredIndex / gridColumns)
                                                            } else {
                                                                headerItemCount + currentTrackInFilteredIndex
                                                            }
                                                            listState.animateScrollToItem(targetListIndex)
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("library_scroll_to_current_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MyLocation,
                                                        contentDescription = stringResource(R.string.action_current_track),
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        isSelectionMode = false
                                                        selectedTrackIds = emptySet()
                                                    } else {
                                                        isSelectionMode = true
                                                        selectedTrackIds = emptySet()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("library_select_mode_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Checklist,
                                                    contentDescription = stringResource(R.string.action_multi_select),
                                                    tint = if (isSelectionMode) MaterialTheme.colorScheme.primary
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

                // Empty state or Unified Tracks list
                if (uiState.filteredTracks.isEmpty() && !uiState.isScanning) {
                    item(key = "empty_state", contentType = "empty") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .testTag("empty_library_state"),
                            shape = RoundedCornerShape(cardCorner),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_library),
                                    contentDescription = stringResource(R.string.empty_library_title),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Text(
                                    text = if (uiState.searchQuery.isNotBlank()) {
                                        stringResource(R.string.label_global_search_empty, uiState.searchQuery)
                                    }
                                    else stringResource(R.string.empty_library_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.empty_library_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                FilledTonalButton(
                                    onClick = onImportFiles,
                                    modifier = Modifier.testTag("empty_import_button")
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.action_import_audio))
                                }
                            }
                        }
                    }
                } else if (isGridMode) {
                    itemsIndexed(
                        items = trackRows,
                        key = { rowIdx, row -> uniqueCollectionKey("grid_row", row.first().id, rowIdx) },
                        contentType = { _, _ -> "audio_track_grid_row" }
                    ) { _, rowTracks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (colIdx in 0 until gridColumns) {
                                val track = rowTracks.getOrNull(colIdx)
                                if (track != null) {
                                    val flatIndex = trackIndexById[track.id] ?: 0
                                    val isCurrent = playbackState.currentTrack?.id == track.id
                                    val isSelected = track.id in selectedTrackIds
                                    TrackGridCard(
                                        track = track,
                                        columns = gridColumns,
                                        isCurrentTrack = isCurrent,
                                        isPlaying = isCurrent && playbackState.isPlaying,
                                        onClick = {
                                            if (isSelectionMode) {
                                                selectedTrackIds = if (isSelected) {
                                                    selectedTrackIds - track.id
                                                } else {
                                                    selectedTrackIds + track.id
                                                }
                                            } else {
                                                onPlayTrack(uiState.filteredTracks, flatIndex)
                                            }
                                        },
                                        onLongClick = {
                                            isSelectionMode = true
                                            selectedTrackIds = selectedTrackIds + track.id
                                        },
                                        onPlayNext = { onPlayNext(track) },
                                        onAddToQueue = { onAddToQueue(track) },
                                        onAddToPlaylist = { onAddToPlaylist(track) },
                                        onShowMetadata = { onShowMetadata(track) },
                                        onToggleFavorite = { onToggleFavorite(track) },
                                        onShowLyrics = { onShowLyrics(track) },
                                        onEditTags = { onEditTags(track) },
                                        onDeleteFromDevice = { singleDeleteTargetTrack = track },
                                        isSelectionMode = isSelectionMode,
                                        isSelected = isSelected,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = uiState.filteredTracks,
                        key = { index, track -> uniqueCollectionKey("lib_track", track.id, index) },
                        contentType = { _, _ -> "audio_track" }
                    ) { index, track ->
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        val isSelected = track.id in selectedTrackIds
                        TrackRow(
                            track = track,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            showBottomDivider = isLiquidGlass && index < uiState.filteredTracks.lastIndex,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedTrackIds = if (isSelected) {
                                        selectedTrackIds - track.id
                                    } else {
                                        selectedTrackIds + track.id
                                    }
                                } else {
                                    onPlayTrack(uiState.filteredTracks, index)
                                }
                            },
                            onLongClick = {
                                isSelectionMode = true
                                selectedTrackIds = selectedTrackIds + track.id
                            },
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onShowMetadata = { onShowMetadata(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowLyrics = { onShowLyrics(track) },
                            onEditTags = { onEditTags(track) },
                            onDeleteFromDevice = { singleDeleteTargetTrack = track }
                        )
                    }
                }
            }

            val fastScrollerCount = if (isGridMode) {
                (uiState.filteredTracks.size + gridColumns - 1) / gridColumns
            } else {
                uiState.filteredTracks.size
            }
            LazyColumnFastScroller(
                listState = listState,
                itemCount = fastScrollerCount,
                headerItemCount = headerItemCount,
                bottomPadding = bottomContentPadding.calculateBottomPadding() + 12.dp,
                bubbleLabelForTrackIndex = if (
                    fastScrollStyle == FastScrollStyle.ALPHABETICAL && uiState.sortOrder == SortOrder.TITLE
                ) {
                    { rowIdx ->
                        val targetIdx = if (isGridMode) rowIdx * gridColumns else rowIdx
                        alphabeticalFastScrollLabel(uiState.filteredTracks.getOrNull(targetIdx)?.title)
                    }
                } else null,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }

    if (showBatchDeleteConfirm) {
        val count = selectedTracks.size
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = {
                Text(
                    stringResource(
                        if (count == 1) R.string.label_song_count_delete_one else R.string.label_song_count_delete,
                        count
                    )
                )
            },
            text = {
                Text(
                    stringResource(R.string.message_confirm_delete_selected_tracks)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = selectedTracks.toList()
                        showBatchDeleteConfirm = false
                        isSelectionMode = false
                        selectedTrackIds = emptySet()
                        onDeleteTracks(toDelete)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_batch_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    singleDeleteTargetTrack?.let { target ->
        AlertDialog(
            onDismissRequest = { singleDeleteTargetTrack = null },
            title = { Text(stringResource(R.string.action_remove_from_device)) },
            text = {
                Text(
                    stringResource(R.string.label_confirm_delete_track, target.title)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        singleDeleteTargetTrack = null
                        onDeleteTracks(listOf(target))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_single_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { singleDeleteTargetTrack = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
