@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Home
import androidx.compose.runtime.Immutable
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.CollectionLayoutPreferences
import com.example.model.CollectionTab
import com.example.model.CollectionViewStyle
import com.example.model.ArtistAlbumSortOrder
import com.example.model.FastScrollStyle
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.UiDesignPreset
import com.example.playback.PlaybackCategory
import com.example.playback.PlaybackCategoryContext
import com.example.playback.PlaybackCategoryType
import com.example.playback.PlaybackUiState
import com.example.playback.createPlaybackCategoryContext
import com.example.playback.orderTracksByDiscAndTrack
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.viewmodel.ArtistInfoUiState
import com.example.ui.components.AudioAlbumArtThumbnail
import com.example.ui.components.FormatBadge
import com.example.ui.components.LazyColumnFastScroller
import com.example.ui.components.LazyGridFastScroller
import com.example.ui.components.alphabeticalFastScrollLabel
import com.example.ui.components.TrackRow
import com.example.ui.components.formatDuration
import com.example.ui.components.liquidGlassSurface
import coil.compose.AsyncImage

internal fun uniqueCollectionKey(prefix: String, primaryId: String, index: Int): String =
    "${prefix}_${primaryId}_$index"

private enum class DrilldownSource { ARTIST, GENRE, FOLDER }

@Immutable
private data class CollectionDrilldownKey(
    val source: DrilldownSource,
    val name: String
)

@Immutable
private data class CollectionDrilldown(
    val title: String,
    val subtitle: String,
    val tracks: List<AudioTrack>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumsScreen(
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup> = emptyList(),
    genres: List<GenreGroup> = emptyList(),
    folders: List<FolderGroup> = emptyList(),
    playbackState: PlaybackUiState = PlaybackUiState(),
    onAlbumClick: (AlbumGroup) -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit = { _, _ -> },
    onPlayTracksWithContext: (List<AudioTrack>, Int, PlaybackCategoryContext?) -> Unit = { tracks, index, _ ->
        onPlayTracks(tracks, index)
    },
    onShuffleTracks: (List<AudioTrack>) -> Unit = {},
    onShuffleTracksWithContext: (List<AudioTrack>, PlaybackCategoryContext?) -> Unit = { tracks, _ ->
        onShuffleTracks(tracks)
    },
    onPlayNext: (AudioTrack) -> Unit = {},
    onAddToQueue: (AudioTrack) -> Unit = {},
    onAddToPlaylist: (AudioTrack) -> Unit = {},
    onToggleFavorite: (AudioTrack) -> Unit = {},
    onShowLyrics: (AudioTrack) -> Unit = {},
    onEditTags: (AudioTrack) -> Unit = {},
    onShowMetadata: (AudioTrack) -> Unit = {},
    onEditAlbumMetadata: (AlbumGroup) -> Unit = {},
    onDeleteTrack: ((AudioTrack) -> Unit)? = null,
    onToggleFolderExclude: (folderName: String, currentlyExcluded: Boolean) -> Unit = { _, _ -> },
    onOpenGlobalSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    collectionLayout: CollectionLayoutPreferences = CollectionLayoutPreferences(),
    requestedArtistName: String? = null,
    onConsumeRequestedArtist: () -> Unit = {},
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    artistPhotos: Map<String, String> = emptyMap(),
    onArtistClick: ((ArtistGroup) -> Unit)? = null
) {
    var selectedTab by rememberSaveable { mutableStateOf(CollectionTab.ALBUMS) }
    var activeDrilldownKey by remember { mutableStateOf<CollectionDrilldownKey?>(null) }
    var currentFolderPath by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(requestedArtistName) {
        if (!requestedArtistName.isNullOrBlank()) {
            selectedTab = CollectionTab.ARTISTS
            activeDrilldownKey = CollectionDrilldownKey(
                source = DrilldownSource.ARTIST,
                name = requestedArtistName
            )
            onConsumeRequestedArtist()
        }
    }

    val activeDrilldown = activeDrilldownKey?.let { key ->
        when (key.source) {
            DrilldownSource.ARTIST -> artists.find { it.artistName == key.name }?.let { artist ->
                CollectionDrilldown(
                    title = artist.artistName,
                    subtitle = stringResource(
                        R.string.label_album_tracks_summary,
                        artist.albumCount,
                        artist.tracks.size,
                        formatDuration(artist.totalDurationMs)
                    ),
                    tracks = artist.tracks
                )
            }
            DrilldownSource.GENRE -> genres.find { it.genreName == key.name }?.let { genre ->
                CollectionDrilldown(
                    title = genre.genreName,
                    subtitle = stringResource(
                        R.string.label_genre_tracks_summary,
                        genre.tracks.size,
                        formatDuration(genre.totalDurationMs)
                    ),
                    tracks = genre.tracks
                )
            }
            DrilldownSource.FOLDER -> folders.find { it.folderName == key.name && !it.isExcluded }?.let { folder ->
                CollectionDrilldown(
                    title = folder.folderName,
                    subtitle = stringResource(
                        R.string.label_folder_tracks_summary,
                        folder.tracks.size,
                        formatDuration(folder.totalDurationMs)
                    ),
                    tracks = folder.tracks
                )
            }
        }
    }

    if (activeDrilldown != null) {
        BackHandler { activeDrilldownKey = null }
        val detail = activeDrilldown
        val drilldownCategories = when (activeDrilldownKey?.source) {
            DrilldownSource.ARTIST -> {
                val artistTracks = detail.tracks.mapTo(HashSet()) { it.id }
                albums.filter { album -> album.tracks.any { it.id in artistTracks } }
                    .map { album ->
                        PlaybackCategory(
                            id = "artist-album:${album.artist}:${album.albumName}",
                            title = album.albumName,
                            tracks = orderTracksByDiscAndTrack(album.tracks)
                        )
                    }
            }
            DrilldownSource.GENRE -> genres.map { genre ->
                PlaybackCategory("genre:${genre.genreName}", genre.genreName, genre.tracks)
            }
            DrilldownSource.FOLDER -> folders.filterNot { it.isExcluded }.map { folder ->
                PlaybackCategory("folder:${folder.folderName}", folder.folderName, folder.tracks)
            }
            null -> emptyList()
        }
        val drilldownCategoryType = when (activeDrilldownKey?.source) {
            DrilldownSource.ARTIST -> PlaybackCategoryType.ARTIST_ALBUM
            DrilldownSource.GENRE -> PlaybackCategoryType.GENRE
            DrilldownSource.FOLDER -> PlaybackCategoryType.FOLDER
            null -> PlaybackCategoryType.ALBUM
        }
        val drilldownTrackIds = detail.tracks.mapTo(HashSet()) { it.id }
        val drilldownContext = drilldownCategories.takeIf { it.isNotEmpty() }?.let { categories ->
            PlaybackCategoryContext(
                type = drilldownCategoryType,
                categories = categories,
                selectedCategoryId = categories.firstOrNull { category ->
                    category.tracks.any { it.id in drilldownTrackIds }
                }?.id ?: categories.first().id
            )
        }
        Column(modifier = modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Column {
                        Text(detail.title, maxLines = 1, softWrap = false, modifier = Modifier.basicMarquee())
                        Text(
                            text = detail.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { activeDrilldownKey = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_return_collection))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
            val drilldownListState = rememberLazyListState()
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = drilldownListState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "drilldown_actions", contentType = "actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPlayTracksWithContext(detail.tracks, 0, drilldownContext) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_play))
                            }
                            OutlinedButton(
                                onClick = { onShuffleTracksWithContext(detail.tracks, drilldownContext) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_shuffle))
                            }
                        }
                    }
                    itemsIndexed(
                        items = detail.tracks,
                        key = { index, t -> uniqueCollectionKey("drilldown_track", t.id, index) },
                        contentType = { _, _ -> "track" }
                    ) { index, track ->
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        TrackRow(
                            track = track,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            onClick = { onPlayTracksWithContext(detail.tracks, index, drilldownContext) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onShowMetadata = { onShowMetadata(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowLyrics = { onShowLyrics(track) },
                            onEditTags = { onEditTags(track) },
                            onDeleteFromDevice = onDeleteTrack?.let { cb -> { cb(track) } }
                        )
                    }
                }
                LazyColumnFastScroller(
                    listState = drilldownListState,
                    itemCount = detail.tracks.size,
                    headerItemCount = 1,
                    bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                    bubbleLabelForTrackIndex = null,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
        return
    }

    val designPreset = LocalUiCustomization.current.designPreset
    val designTokens = LocalDesignTokens.current
    val cardCorner = designTokens.cardCornerDp.dp
    val artCorner = designTokens.artCornerDp.dp
    val rowSpacing = if (designTokens.denseRows) 6.dp else 8.dp
    val isPillChrome = designPreset == UiDesignPreset.STREAM_GREEN ||
        designPreset == UiDesignPreset.DARK_TUBE ||
        designPreset == UiDesignPreset.LIQUID_GLASS
    val headerVerticalPad = when (designPreset) {
        UiDesignPreset.LIQUID_GLASS -> 16.dp
        UiDesignPreset.DARK_TUBE -> 8.dp
        UiDesignPreset.STREAM_GREEN -> 10.dp
        UiDesignPreset.DAVOO_ORIGINAL -> 12.dp
    }
    val headerTitleStyle = when (designPreset) {
        UiDesignPreset.LIQUID_GLASS -> MaterialTheme.typography.headlineLarge
        UiDesignPreset.DARK_TUBE -> MaterialTheme.typography.headlineSmall
        else -> MaterialTheme.typography.headlineMedium
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("albums_screen")
    ) {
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
                        text = stringResource(R.string.label_collection_header),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val count = when (selectedTab) {
                    CollectionTab.ALBUMS -> albums.size
                    CollectionTab.ARTISTS -> artists.size
                    CollectionTab.GENRES -> genres.size
                    CollectionTab.FOLDERS -> folders.size
                }
                Text(
                    text = stringResource(
                        R.string.label_collection_tab_count,
                        stringResource(selectedTab.labelRes),
                        count
                    ),
                    style = headerTitleStyle,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .liquidGlassSurface(
                                shape = CircleShape,
                                tintColor = Color(0xFF1C1C20),
                                baseAlpha = 0.72f,
                                topSheenAlpha = 0.26f
                            )
                            .clickable(onClick = onOpenGlobalSearch)
                            .testTag("header_search_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.action_global_search),
                            tint = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .liquidGlassSurface(
                                shape = CircleShape,
                                tintColor = Color(0xFF1C1C20),
                                baseAlpha = 0.72f,
                                topSheenAlpha = 0.26f
                            )
                            .clickable(onClick = onOpenSettings)
                            .testTag("albums_settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.action_more_options),
                            tint = Color.White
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
                                imageVector = Icons.Rounded.Search,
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
                            .testTag("albums_settings_button")
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.action_more_options),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(CollectionTab.entries, key = { it.name }, contentType = { "collection_tab" }) { tab ->
                val isSelected = selectedTab == tab
                if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(100.dp),
                                tintColor = if (isSelected) Color(0xFFFA243C) else Color(0xFF1C1C20),
                                baseAlpha = if (isSelected) 0.28f else 0.72f,
                                topSheenAlpha = if (isSelected) 0.28f else 0.22f,
                                borderTopAlpha = if (isSelected) 0.58f else 0.44f
                            )
                            .clickable { selectedTab = tab }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("collection_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) Color(0xFFFA243C) else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val chipColors = when (designPreset) {
                        UiDesignPreset.STREAM_GREEN -> FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                        UiDesignPreset.DARK_TUBE -> FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.onSurface,
                            selectedLabelColor = MaterialTheme.colorScheme.background
                        )
                        else -> FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        label = { Text(stringResource(tab.labelRes)) },
                        shape = if (isPillChrome) RoundedCornerShape(100.dp) else FilterChipDefaults.shape,
                        colors = chipColors,
                        border = if (isPillChrome) null else FilterChipDefaults.filterChipBorder(enabled = true, selected = isSelected),
                        modifier = Modifier.testTag("collection_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (selectedTab) {
            CollectionTab.ALBUMS -> {
                if (albums.isEmpty()) {
                    EmptyCollectionPlaceholder(
                        icon = Icons.Rounded.Album,
                        title = stringResource(R.string.empty_album_list),
                        subtitle = stringResource(R.string.empty_album_scan_hint)
                    )
                } else if (collectionLayout.viewStyle == CollectionViewStyle.LIST) {
                    val albumsListState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = albumsListState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(rowSpacing),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("albums_collection_list")
                        ) {
                        itemsIndexed(
                            items = albums,
                            key = { index, album ->
                                uniqueCollectionKey("album", "${album.albumId}_${album.albumName}", index)
                            },
                            contentType = { _, _ -> "album_list_row" }
                        ) { _, album ->
                            val albumRowShape = RoundedCornerShape(cardCorner)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                                            Modifier.liquidGlassSurface(
                                                shape = albumRowShape,
                                                tintColor = Color(0xFF1C1C20),
                                                baseAlpha = 0.72f,
                                                topSheenAlpha = 0.20f,
                                                borderTopAlpha = 0.36f
                                            )
                                        } else {
                                            Modifier.clip(albumRowShape)
                                        }
                                    )
                                    .clickable { onAlbumClick(album) }
                                    .testTag("album_card_${album.albumName}"),
                                shape = albumRowShape,
                                color = if (designPreset == UiDesignPreset.LIQUID_GLASS) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(if (designTokens.denseRows) 8.dp else 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val representativeTrack = album.tracks.firstOrNull()
                                    AudioAlbumArtThumbnail(
                                        audioUri = representativeTrack?.contentUri.orEmpty(),
                                        albumArtUri = album.albumArtUri,
                                        contentDescription = album.albumName,
                                        cornerRadius = artCorner,
                                        thumbnailSizePx = 220,
                                        modifier = Modifier.size(if (designTokens.denseRows) 52.dp else 54.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = album.albumName,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        val albumMetaParts = buildList {
                                            if (album.artist.isNotBlank()) add(album.artist)
                                            album.year?.let { add(it.toString()) }
                                            add(stringResource(R.string.label_track_count_plain, album.tracks.size))
                                        }
                                        Text(
                                            text = albumMetaParts.joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (album.hasFlac) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        FormatBadge(format = AudioFormat.FLAC)
                                    }
                                    AlbumOverflowMenu(onEdit = { onEditAlbumMetadata(album) })
                                }
                            }
                        }
                        }
                        LazyColumnFastScroller(
                            listState = albumsListState,
                            itemCount = albums.size,
                            bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                            bubbleLabelForTrackIndex = if (collectionLayout.fastScrollStyle == FastScrollStyle.ALPHABETICAL) {
                                { index -> alphabeticalFastScrollLabel(albums.getOrNull(index)?.albumName) }
                            } else null,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                } else {
                    val cols = collectionLayout.safeColumns
                    val isCircles = collectionLayout.viewStyle == CollectionViewStyle.CIRCLES
                    val gridSpacing = when (cols) {
                        4 -> 8.dp
                        3 -> 10.dp
                        else -> if (designTokens.denseRows) 10.dp else 12.dp
                    }
                    val cardPad = when (cols) {
                        4 -> 6.dp
                        3 -> 8.dp
                        else -> if (designTokens.denseRows) 8.dp else 10.dp
                    }
                    val resolvedCardRadius = if (cols >= 4) (designTokens.cardCornerDp - 4).coerceAtLeast(8).dp else cardCorner
                    val resolvedArtRadius = if (isCircles) 180.dp else if (cols >= 4) (designTokens.artCornerDp - 2).coerceAtLeast(4).dp else artCorner
                    val cardShape = RoundedCornerShape(resolvedCardRadius)
                    val artShape = if (isCircles) CircleShape else RoundedCornerShape(resolvedArtRadius)
                    val titleStyle = when {
                        cols >= 4 -> MaterialTheme.typography.labelMedium
                        cols == 3 -> MaterialTheme.typography.labelLarge
                        else -> MaterialTheme.typography.titleSmall
                    }
                    val metaStyle = if (cols >= 4) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall

                    val albumsGridState = rememberLazyGridState()
                    Box(modifier = Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        state = albumsGridState,
                        columns = GridCells.Fixed(cols),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                        verticalArrangement = Arrangement.spacedBy(gridSpacing + 2.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("albums_collection_grid")
                    ) {
                        gridItemsIndexed(
                            items = albums,
                            key = { index, album ->
                                uniqueCollectionKey("album_grid", "${album.albumId}_${album.albumName}", index)
                            },
                            contentType = { _, _ -> "album_card" }
                        ) { _, album ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                                            Modifier.liquidGlassSurface(
                                                shape = cardShape,
                                                tintColor = Color(0xFF1C1C20),
                                                baseAlpha = 0.72f,
                                                topSheenAlpha = 0.20f,
                                                borderTopAlpha = 0.36f
                                            )
                                        } else {
                                            Modifier.clip(cardShape)
                                        }
                                    )
                                    .clickable { onAlbumClick(album) }
                                    .testTag("album_card_${album.albumName}"),
                                shape = cardShape,
                                color = if (designPreset == UiDesignPreset.LIQUID_GLASS) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(
                                    modifier = Modifier.padding(cardPad),
                                    horizontalAlignment = if (isCircles) Alignment.CenterHorizontally else Alignment.Start
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                    ) {
                                        val representativeTrack = album.tracks.firstOrNull()
                                        AudioAlbumArtThumbnail(
                                            audioUri = representativeTrack?.contentUri.orEmpty(),
                                            albumArtUri = album.albumArtUri,
                                            contentDescription = album.albumName,
                                            cornerRadius = resolvedArtRadius,
                                            thumbnailSizePx = if (cols >= 3) 280 else 384,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(artShape)
                                        )
                                        if (album.hasFlac && cols <= 3) {
                                            FormatBadge(
                                                format = AudioFormat.FLAC,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(if (cols == 3) 5.dp else 8.dp)
                                            )
                                        }
                                        Box(modifier = Modifier.align(Alignment.TopStart)) {
                                            AlbumOverflowMenu(
                                                onEdit = { onEditAlbumMetadata(album) },
                                                overArtwork = true
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(if (cols >= 4) 6.dp else 10.dp))
                                    Text(
                                        text = album.albumName,
                                        style = titleStyle,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = if (isCircles) TextAlign.Center else TextAlign.Start,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    val albumMetaParts = if (cols >= 4) {
                                        listOf(stringResource(R.string.label_track_count_plain, album.tracks.size))
                                    } else {
                                        buildList {
                                            if (album.artist.isNotBlank()) add(album.artist)
                                            album.year?.let { add(it.toString()) }
                                            add(stringResource(R.string.label_track_count_plain, album.tracks.size))
                                        }
                                    }
                                    Text(
                                        text = albumMetaParts.joinToString(" · "),
                                        style = metaStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = if (isCircles) TextAlign.Center else TextAlign.Start,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    LazyGridFastScroller(
                        gridState = albumsGridState,
                        itemCount = albums.size,
                        bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                        bubbleLabelForTrackIndex = if (collectionLayout.fastScrollStyle == FastScrollStyle.ALPHABETICAL) {
                            { index -> alphabeticalFastScrollLabel(albums.getOrNull(index)?.albumName) }
                        } else null,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                    }
                }
            }

            CollectionTab.ARTISTS -> {
                if (artists.isEmpty()) {
                    EmptyCollectionPlaceholder(
                        icon = Icons.Rounded.Person,
                        title = stringResource(R.string.empty_artist_list),
                        subtitle = stringResource(R.string.empty_artist_hint)
                    )
                } else if (collectionLayout.viewStyle == CollectionViewStyle.LIST) {
                    val artistsListState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = artistsListState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(rowSpacing),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("artists_collection_list")
                        ) {
                            val artistListArtShape = if (designPreset == UiDesignPreset.DARK_TUBE) RoundedCornerShape(artCorner) else CircleShape
                            val artistListArtCorner = if (designPreset == UiDesignPreset.DARK_TUBE) artCorner else 26.dp
                            itemsIndexed(
                                items = artists,
                                key = { index, artist ->
                                    uniqueCollectionKey("artist", artist.artistName, index)
                                },
                                contentType = { _, _ -> "artist_row" }
                            ) { _, artist ->
                                val artistRowShape = RoundedCornerShape(cardCorner)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                                                Modifier.liquidGlassSurface(
                                                    shape = artistRowShape,
                                                    tintColor = Color(0xFF1C1C20),
                                                    baseAlpha = 0.72f,
                                                    topSheenAlpha = 0.20f,
                                                    borderTopAlpha = 0.36f
                                                )
                                            } else {
                                                Modifier.clip(artistRowShape)
                                            }
                                        )
                                        .clickable {
                                            if (onArtistClick != null) onArtistClick(artist)
                                            else activeDrilldownKey = CollectionDrilldownKey(
                                                source = DrilldownSource.ARTIST, name = artist.artistName
                                            )
                                        }
                                        .testTag("artist_row_${artist.artistName}"),
                                    shape = artistRowShape,
                                    color = if (designPreset == UiDesignPreset.LIQUID_GLASS) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(if (designTokens.denseRows) 8.dp else 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val rep = artist.tracks.firstOrNull()
                                        val cachedPhoto = artistPhotos[artist.artistName]
                                        var photoFailed by remember(cachedPhoto) { mutableStateOf(false) }
                                        if (cachedPhoto != null && !photoFailed) {
                                            AsyncImage(
                                                model = cachedPhoto,
                                                contentDescription = artist.artistName,
                                                contentScale = ContentScale.Crop,
                                                onError = { photoFailed = true },
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(artistListArtShape)
                                            )
                                        } else AudioAlbumArtThumbnail(
                                            audioUri = rep?.contentUri.orEmpty(),
                                            albumArtUri = artist.albumArtUri,
                                            contentDescription = artist.artistName,
                                            cornerRadius = artistListArtCorner,
                                            modifier = Modifier.size(52.dp).clip(artistListArtShape)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = artist.artistName,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.label_artist_albums_tracks_duration,
                                                    artist.albumCount,
                                                    artist.tracks.size,
                                                    formatDuration(artist.totalDurationMs)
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
                        LazyColumnFastScroller(
                            listState = artistsListState,
                            itemCount = artists.size,
                            bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                            bubbleLabelForTrackIndex = if (collectionLayout.fastScrollStyle == FastScrollStyle.ALPHABETICAL) {
                                { idx -> alphabeticalFastScrollLabel(artists.getOrNull(idx)?.artistName) }
                            } else null,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                } else {
                    val cols = collectionLayout.safeColumns
                    val isCircles = collectionLayout.viewStyle == CollectionViewStyle.CIRCLES || designTokens.artistCircular
                    val gridSpacing = when (cols) {
                        4 -> 8.dp
                        3 -> 10.dp
                        else -> if (designTokens.denseRows) 10.dp else 12.dp
                    }
                    val cardPad = when (cols) {
                        4 -> 6.dp
                        3 -> 8.dp
                        else -> if (designTokens.denseRows) 8.dp else 10.dp
                    }
                    val resolvedCardRadius = if (cols >= 4) (designTokens.cardCornerDp - 4).coerceAtLeast(8).dp else cardCorner
                    val resolvedArtRadius = if (isCircles) 180.dp else if (cols >= 4) (designTokens.artCornerDp - 2).coerceAtLeast(4).dp else artCorner
                    val cardShape = RoundedCornerShape(resolvedCardRadius)
                    val artShape = if (isCircles) CircleShape else RoundedCornerShape(resolvedArtRadius)
                    val titleStyle = when {
                        cols >= 4 -> MaterialTheme.typography.labelMedium
                        cols == 3 -> MaterialTheme.typography.labelLarge
                        else -> MaterialTheme.typography.titleSmall
                    }
                    val metaStyle = if (cols >= 4) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall

                    val artistsGridState = rememberLazyGridState()
                    Box(modifier = Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        state = artistsGridState,
                        columns = GridCells.Fixed(cols),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                        verticalArrangement = Arrangement.spacedBy(gridSpacing + 2.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("artists_collection_grid")
                    ) {
                        gridItemsIndexed(
                            items = artists,
                            key = { index, artist ->
                                uniqueCollectionKey("artist_grid", artist.artistName, index)
                            },
                            contentType = { _, _ -> "artist_card" }
                        ) { _, artist ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                                            Modifier.liquidGlassSurface(
                                                shape = cardShape,
                                                tintColor = Color(0xFF1C1C20),
                                                baseAlpha = 0.72f,
                                                topSheenAlpha = 0.20f,
                                                borderTopAlpha = 0.36f
                                            )
                                        } else {
                                            Modifier.clip(cardShape)
                                        }
                                    )
                                    .clickable {
                                        if (onArtistClick != null) onArtistClick(artist)
                                        else activeDrilldownKey = CollectionDrilldownKey(
                                            source = DrilldownSource.ARTIST, name = artist.artistName
                                        )
                                    }
                                    .testTag("artist_row_${artist.artistName}"),
                                shape = cardShape,
                                color = if (designPreset == UiDesignPreset.LIQUID_GLASS) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(
                                    modifier = Modifier.padding(cardPad),
                                    horizontalAlignment = if (isCircles) Alignment.CenterHorizontally else Alignment.Start
                                ) {
                                    val rep = artist.tracks.firstOrNull()
                                    val cachedPhoto = artistPhotos[artist.artistName]
                                    var photoFailed by remember(cachedPhoto) { mutableStateOf(false) }
                                    if (cachedPhoto != null && !photoFailed) {
                                        AsyncImage(
                                            model = cachedPhoto,
                                            contentDescription = artist.artistName,
                                            contentScale = ContentScale.Crop,
                                            onError = { photoFailed = true },
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(artShape)
                                        )
                                    } else AudioAlbumArtThumbnail(
                                        audioUri = rep?.contentUri.orEmpty(),
                                        albumArtUri = artist.albumArtUri,
                                        contentDescription = artist.artistName,
                                        cornerRadius = resolvedArtRadius,
                                        thumbnailSizePx = if (cols >= 3) 280 else 384,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(artShape)
                                    )
                                    Spacer(modifier = Modifier.height(if (cols >= 4) 6.dp else 10.dp))
                                    Text(
                                        text = artist.artistName,
                                        style = titleStyle,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = if (isCircles) TextAlign.Center else TextAlign.Start,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = if (cols >= 4) {
                                            stringResource(R.string.label_track_count_plain, artist.tracks.size)
                                        } else {
                                            stringResource(R.string.label_artist_album_count, artist.albumCount) +
                                                " · " + stringResource(R.string.label_track_count_plain, artist.tracks.size)
                                        },
                                        style = metaStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = if (isCircles) TextAlign.Center else TextAlign.Start,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            }
                        }
                    LazyGridFastScroller(
                        gridState = artistsGridState,
                        itemCount = artists.size,
                        bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                        bubbleLabelForTrackIndex = if (collectionLayout.fastScrollStyle == FastScrollStyle.ALPHABETICAL) {
                            { index -> alphabeticalFastScrollLabel(artists.getOrNull(index)?.artistName) }
                        } else null,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                    }
                }
            }

            CollectionTab.GENRES -> {
                if (genres.isEmpty()) {
                    EmptyCollectionPlaceholder(
                        icon = Icons.Rounded.Category,
                        title = stringResource(R.string.empty_genre_list),
                        subtitle = stringResource(R.string.empty_genre_hint)
                    )
                } else {
                    val genresListState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = genresListState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(rowSpacing),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = genres,
                            key = { index, genre ->
                                uniqueCollectionKey("genre", genre.genreName, index)
                            },
                            contentType = { _, _ -> "genre_row" }
                        ) { _, genre ->
                            val genreRowShape = RoundedCornerShape(cardCorner)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                                            Modifier.liquidGlassSurface(
                                                shape = genreRowShape,
                                                tintColor = Color(0xFF1C1C20),
                                                baseAlpha = 0.72f,
                                                topSheenAlpha = 0.20f,
                                                borderTopAlpha = 0.36f
                                            )
                                        } else {
                                            Modifier.clip(genreRowShape)
                                        }
                                    )
                                    .clickable {
                                        activeDrilldownKey = CollectionDrilldownKey(
                                            source = DrilldownSource.GENRE,
                                            name = genre.genreName
                                        )
                                    }
                                    .testTag("genre_row_${genre.genreName}"),
                                shape = genreRowShape,
                                color = if (designPreset == UiDesignPreset.LIQUID_GLASS) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(if (designTokens.denseRows) 10.dp else 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(artCorner),
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Category,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = genre.genreName,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.label_genre_song_count,
                                                genre.tracks.size,
                                                formatDuration(genre.totalDurationMs)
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
                    LazyColumnFastScroller(
                        listState = genresListState,
                        itemCount = genres.size,
                        bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                        bubbleLabelForTrackIndex = if (collectionLayout.fastScrollStyle == FastScrollStyle.ALPHABETICAL) {
                            { index -> alphabeticalFastScrollLabel(genres.getOrNull(index)?.genreName) }
                        } else null,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                    }
                }
            }

            CollectionTab.FOLDERS -> {
                if (folders.isEmpty()) {
                    EmptyCollectionPlaceholder(
                        icon = Icons.Rounded.Folder,
                        title = stringResource(R.string.empty_folder_list),
                        subtitle = stringResource(R.string.empty_folder_scan_hint)
                    )
                } else {
                    BackHandler(enabled = currentFolderPath.isNotEmpty()) {
                        currentFolderPath = currentFolderPath.dropLast(1)
                    }
                    val defaultFolderName = stringResource(R.string.label_music_folder)
                    val folderSnapshot = remember(folders, currentFolderPath, defaultFolderName) {
                        FolderBrowserTree.buildView(
                            folders,
                            currentFolderPath,
                            defaultFolderName
                        )
                    }
                    val folderCategories = folders.filterNot { it.isExcluded }.map { folder ->
                        PlaybackCategory("folder:${folder.folderName}", folder.folderName, folder.tracks)
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        if (currentFolderPath.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("folder_breadcrumbs_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = { currentFolderPath = emptyList() },
                                    shape = RoundedCornerShape(100.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.testTag("folder_breadcrumb_root")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Home,
                                            contentDescription = stringResource(R.string.action_root_folder),
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.label_root_folder),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                currentFolderPath.forEachIndexed { idx, segment ->
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val isLast = idx == currentFolderPath.lastIndex
                                    Surface(
                                        onClick = {
                                            if (!isLast) {
                                                currentFolderPath = currentFolderPath.take(idx + 1)
                                            }
                                        },
                                        shape = RoundedCornerShape(100.dp),
                                        color = if (isLast) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = Modifier.testTag("folder_breadcrumb_$idx")
                                    ) {
                                        Text(
                                            text = segment,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isLast) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (folderSnapshot.subfolders.isEmpty() && folderSnapshot.directTracks.isEmpty()) {
                            EmptyCollectionPlaceholder(
                                icon = Icons.Rounded.FolderOff,
                                title = stringResource(R.string.empty_folder),
                                subtitle = stringResource(R.string.empty_folder_hint)
                            )
                        } else {
                            val folderListState = rememberLazyListState()
                            val hasFolderActionHeader =
                                currentFolderPath.isNotEmpty() && folderSnapshot.subtreeTracks.isNotEmpty()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                            LazyColumn(
                                state = folderListState,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(rowSpacing),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("folders_browser_list")
                            ) {
                                if (hasFolderActionHeader) {
                                    item(key = "folder_subtree_actions", contentType = "actions") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    onPlayTracksWithContext(
                                                        folderSnapshot.subtreeTracks,
                                                        0,
                                                        createPlaybackCategoryContext(
                                                            PlaybackCategoryType.FOLDER,
                                                            folderCategories,
                                                            folderSnapshot.subtreeTracks
                                                        )
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("folder_play_all_button")
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    stringResource(
                                                        R.string.label_play_tracks_count,
                                                        folderSnapshot.subtreeTracks.size
                                                    )
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onShuffleTracksWithContext(
                                                        folderSnapshot.subtreeTracks,
                                                        createPlaybackCategoryContext(
                                                            PlaybackCategoryType.FOLDER,
                                                            folderCategories,
                                                            folderSnapshot.subtreeTracks
                                                        )
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("folder_shuffle_all_button")
                                            ) {
                                                Icon(Icons.Rounded.Shuffle, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(stringResource(R.string.action_shuffle))
                                            }
                                        }
                                    }
                                }

                                itemsIndexed(
                                    items = folderSnapshot.subfolders,
                                    key = { index, node ->
                                        uniqueCollectionKey("dir", node.nextPathSegments.joinToString("/"), index)
                                    },
                                    contentType = { _, _ -> "folder_row" }
                                ) { _, node ->
                                    val rowTag = node.directFolderGroupName ?: node.name
                                    val folderRowShape = RoundedCornerShape(cardCorner)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                                                    Modifier.liquidGlassSurface(
                                                        shape = folderRowShape,
                                                        tintColor = Color(0xFF1C1C20),
                                                        baseAlpha = 0.72f,
                                                        topSheenAlpha = 0.20f,
                                                        borderTopAlpha = 0.36f
                                                    )
                                                } else {
                                                    Modifier.clip(folderRowShape)
                                                }
                                            )
                                            .clickable(enabled = !node.isExcluded) {
                                                currentFolderPath = node.nextPathSegments
                                            }
                                            .testTag("folder_row_$rowTag"),
                                        shape = folderRowShape,
                                        color = if (designPreset == UiDesignPreset.LIQUID_GLASS) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(if (designTokens.denseRows) 10.dp else 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (node.isExcluded) Icons.Rounded.FolderOff else Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = if (node.isExcluded) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = node.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                val meta = buildList {
                                                    if (node.childFolderCount > 0) {
                                                        add(
                                                            stringResource(
                                                                if (node.childFolderCount == 1) R.string.label_subfolder_count_one
                                                                else R.string.label_subfolders_count,
                                                                node.childFolderCount
                                                            )
                                                        )
                                                    }
                                                    add(
                                                        stringResource(
                                                            if (node.totalTracks == 1) R.string.label_songs_count_one
                                                            else R.string.label_songs_count,
                                                            node.totalTracks
                                                        )
                                                    )
                                                    add(
                                                        if (node.isExcluded) stringResource(R.string.label_hidden)
                                                        else formatDuration(node.totalDurationMs)
                                                    )
                                                }.joinToString(" · ")
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (node.directFolderGroupName != null) {
                                                Switch(
                                                    checked = !node.isExcluded,
                                                    onCheckedChange = {
                                                        onToggleFolderExclude(node.directFolderGroupName, node.isExcluded)
                                                    }
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                    contentDescription = stringResource(R.string.action_open_subfolder),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                itemsIndexed(
                                    items = folderSnapshot.directTracks,
                                    key = { index, track -> uniqueCollectionKey("folder_track", track.id, index) },
                                    contentType = { _, _ -> "track" }
                                ) { index, track ->
                                    val isCurrent = playbackState.currentTrack?.id == track.id
                                    TrackRow(
                                        track = track,
                                        isCurrentTrack = isCurrent,
                                        isPlaying = isCurrent && playbackState.isPlaying,
                                        onClick = {
                                            onPlayTracksWithContext(
                                                folderSnapshot.directTracks,
                                                index,
                                                createPlaybackCategoryContext(
                                                    PlaybackCategoryType.FOLDER,
                                                    folderCategories,
                                                    folderSnapshot.directTracks
                                                )
                                            )
                                        },
                                        onPlayNext = { onPlayNext(track) },
                                        onAddToQueue = { onAddToQueue(track) },
                                        onAddToPlaylist = { onAddToPlaylist(track) },
                                        onShowMetadata = { onShowMetadata(track) },
                                        onToggleFavorite = { onToggleFavorite(track) },
                                        onShowLyrics = { onShowLyrics(track) },
                                        onEditTags = { onEditTags(track) },
                                        onDeleteFromDevice = onDeleteTrack?.let { cb -> { cb(track) } }
                                    )
                                }
                            }
                            LazyColumnFastScroller(
                                listState = folderListState,
                                itemCount = folderSnapshot.subfolders.size + folderSnapshot.directTracks.size,
                                headerItemCount = if (hasFolderActionHeader) 1 else 0,
                                bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                                bubbleLabelForTrackIndex = if (collectionLayout.fastScrollStyle == FastScrollStyle.ALPHABETICAL) {
                                    { index ->
                                        alphabeticalFastScrollLabel(
                                            folderSnapshot.subfolders.getOrNull(index)?.name
                                                ?: folderSnapshot.directTracks.getOrNull(index - folderSnapshot.subfolders.size)?.title
                                        )
                                    }
                                } else null,
                                modifier = Modifier.align(Alignment.CenterEnd)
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
private fun EmptyCollectionPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(56.dp)
            )
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    album: AlbumGroup?,
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    playbackContext: PlaybackCategoryContext? = null,
    onPlayTrack: (List<AudioTrack>, Int, PlaybackCategoryContext?) -> Unit,
    onShuffleAlbum: (List<AudioTrack>, PlaybackCategoryContext?) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    bottomContentPadding: PaddingValues,
    onToggleFavorite: (AudioTrack) -> Unit = {},
    onShowLyrics: (AudioTrack) -> Unit = {},
    onEditTags: (AudioTrack) -> Unit = {},
    onShowMetadata: (AudioTrack) -> Unit = {},
    onEditAlbumMetadata: (AlbumGroup) -> Unit = {},
    onDeleteTrack: ((AudioTrack) -> Unit)? = null
) {
    var albumMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    album?.albumName ?: stringResource(R.string.label_album),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.basicMarquee()
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("album_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            actions = {
                if (album != null) {
                    Box {
                        IconButton(
                            onClick = { albumMenuExpanded = true },
                            modifier = Modifier.testTag("album_detail_overflow")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.label_more_options))
                        }
                        DropdownMenu(
                            expanded = albumMenuExpanded,
                            onDismissRequest = { albumMenuExpanded = false },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = { Text(stringResource(R.string.menu_edit_album_metadata)) },
                                onClick = {
                                    albumMenuExpanded = false
                                    onEditAlbumMetadata(album)
                                }
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (album == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.empty_album_detail), style = MaterialTheme.typography.bodyLarge)
            }
            return
        }

        val albumListState = rememberLazyListState()
        val orderedAlbumTracks = remember(album.tracks) {
            album.tracks.sortedWith(
                compareBy<AudioTrack> { it.discNumber.coerceAtLeast(1) }
                    .thenBy { it.trackNumber.takeIf { n -> n > 0 } ?: Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() }
            )
        }
        val albumDiscGroups = remember(orderedAlbumTracks) {
            orderedAlbumTracks.groupBy { it.discNumber.coerceAtLeast(1) }.toSortedMap()
        }
        val isMultiDiscAlbum = albumDiscGroups.size > 1
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = albumListState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "album_hero") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val representativeTrack = orderedAlbumTracks.firstOrNull()
                        AudioAlbumArtThumbnail(
                            audioUri = representativeTrack?.contentUri.orEmpty(),
                            albumArtUri = album.albumArtUri,
                            contentDescription = album.albumName,
                            cornerRadius = 22.dp,
                            thumbnailSizePx = 512,
                            modifier = Modifier.size(190.dp)
                        )
                        Text(
                            text = album.albumName,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        val heroMeta = buildList {
                            if (album.artist.isNotBlank()) add(album.artist)
                            album.year?.let { add(it.toString()) }
                            album.genre?.let { add(it) }
                            add(stringResource(R.string.label_songs_count, album.tracks.size))
                            add(formatDuration(album.totalDurationMs))
                        }
                        Text(
                            text = heroMeta.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPlayTrack(orderedAlbumTracks, 0, playbackContext) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_play))
                            }
                            OutlinedButton(
                                onClick = { onShuffleAlbum(orderedAlbumTracks, playbackContext) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_shuffle))
                            }
                        }
                    }
                }

                var trackStartIndex = 0
                albumDiscGroups.forEach { (discNumber, tracks) ->
                    if (isMultiDiscAlbum) {
                        item(key = "album_disc_header_$discNumber", contentType = "disc_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Album,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_disc_number, discNumber),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                    val startIndex = trackStartIndex
                    itemsIndexed(
                        items = tracks,
                        key = { index, t -> uniqueCollectionKey("album_track_d$discNumber", t.id, index) },
                        contentType = { _, _ -> "track" }
                    ) { index, track ->
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        TrackRow(
                            track = track,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            onClick = { onPlayTrack(orderedAlbumTracks, startIndex + index, playbackContext) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onShowMetadata = { onShowMetadata(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowLyrics = { onShowLyrics(track) },
                            onEditTags = { onEditTags(track) },
                            onDeleteFromDevice = onDeleteTrack?.let { cb -> { cb(track) } }
                        )
                    }
                    trackStartIndex += tracks.size
                }
            }
            LazyColumnFastScroller(
                listState = albumListState,
                itemCount = orderedAlbumTracks.size,
                headerItemCount = 1,
                lazyIndexForTrackIndex = if (isMultiDiscAlbum) {
                    { trackIndex ->
                        val clamped = trackIndex.coerceIn(0, (orderedAlbumTracks.size - 1).coerceAtLeast(0))
                        val discsUpToTrack = orderedAlbumTracks
                            .take(clamped + 1)
                            .map { it.discNumber.coerceAtLeast(1) }
                            .distinct()
                            .size
                        1 + clamped + discsUpToTrack
                    }
                } else null,
                bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                bubbleLabelForTrackIndex = null,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(
    artist: ArtistGroup?,
    fallbackArtistName: String,
    artistAlbums: List<AlbumGroup>,
    artistInfoState: ArtistInfoUiState = ArtistInfoUiState(),
    fetchArtistInfoEnabled: Boolean = false,
    onLoadArtistInfo: (String) -> Unit = {},
    albumSortOrder: ArtistAlbumSortOrder = ArtistAlbumSortOrder.CHRONOLOGICAL,
    onAlbumSortOrderChange: (ArtistAlbumSortOrder) -> Unit = {},
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onPlayTrack: (List<AudioTrack>, Int) -> Unit = { _, _ -> },
    onPlayTrackWithContext: (List<AudioTrack>, Int, PlaybackCategoryContext?) -> Unit = { tracks, index, _ ->
        onPlayTrack(tracks, index)
    },
    onShuffleArtist: (List<AudioTrack>) -> Unit = {},
    onShuffleArtistWithContext: (List<AudioTrack>, PlaybackCategoryContext?) -> Unit = { tracks, _ ->
        onShuffleArtist(tracks)
    },
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    bottomContentPadding: PaddingValues,
    onToggleFavorite: (AudioTrack) -> Unit = {},
    onShowLyrics: (AudioTrack) -> Unit = {},
    onEditTags: (AudioTrack) -> Unit = {},
    onShowMetadata: (AudioTrack) -> Unit = {},
    onDeleteTrack: ((AudioTrack) -> Unit)? = null,
    onRetryArtistInfo: (String) -> Unit = {}
) {
    val displayTitle = artist?.artistName?.takeIf { it.isNotBlank() }
        ?: fallbackArtistName.ifBlank { stringResource(R.string.label_artist) }
    LaunchedEffect(displayTitle, fetchArtistInfoEnabled) {
        onLoadArtistInfo(displayTitle)
    }
    val sortedArtistAlbums = remember(artistAlbums, albumSortOrder) {
        when (albumSortOrder) {
            ArtistAlbumSortOrder.CHRONOLOGICAL -> artistAlbums.sortedWith(
                compareBy<AlbumGroup> { it.year ?: Int.MAX_VALUE }
                    .thenBy { it.albumName.lowercase() }
            )
            ArtistAlbumSortOrder.ALPHABETICAL -> artistAlbums.sortedBy { it.albumName.lowercase() }
            ArtistAlbumSortOrder.MOST_PLAYED -> {
                val hasPlayCounts = artistAlbums.any { album -> album.tracks.any { it.playCount > 0 } }
                if (hasPlayCounts) {
                    artistAlbums.sortedWith(
                        compareByDescending<AlbumGroup> { album -> album.tracks.sumOf { it.playCount } }
                            .thenByDescending { it.tracks.size }
                            .thenBy { it.albumName.lowercase() }
                    )
                } else {
                    artistAlbums.sortedWith(
                        compareByDescending<AlbumGroup> { it.tracks.size }
                            .thenBy { it.albumName.lowercase() }
                    )
                }
            }
        }
    }
    val artistPlaybackCategories = remember(sortedArtistAlbums) {
        sortedArtistAlbums.map { album ->
            PlaybackCategory(
                id = "artist-album:${album.artist}:${album.albumName}",
                title = album.albumName,
                tracks = orderTracksByDiscAndTrack(album.tracks)
            )
        }
    }
    var albumSortMenuExpanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("artist_detail_screen")
    ) {
        TopAppBar(
            title = { Text(displayTitle, maxLines = 1, softWrap = false, modifier = Modifier.basicMarquee()) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("artist_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (artist == null || artist.tracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.empty_artist_detail), style = MaterialTheme.typography.bodyLarge)
            }
            return
        }

        val matchingArtistInfo = artistInfoState.takeIf {
            it.artistName.equals(displayTitle, ignoreCase = true)
        } ?: ArtistInfoUiState()
        val artistBiography = matchingArtistInfo.info.biography
        val showArtistInfoItem = matchingArtistInfo.isLoading || !artistBiography.isNullOrBlank() ||
            (fetchArtistInfoEnabled && matchingArtistInfo.isLoaded)
        val topTracks = remember(artist.tracks) {
            artist.tracks.filter { it.playCount > 0 }
                .sortedWith(compareByDescending<AudioTrack> { it.playCount }.thenBy { it.title.lowercase() })
                .take(5)
        }
        var biographyExpanded by remember(displayTitle) { mutableStateOf(false) }
        val artistListState = rememberLazyListState()
        val hasAlbumsStrip = sortedArtistAlbums.isNotEmpty()
        val headerCount = 1 +
            (if (topTracks.isNotEmpty()) 1 else 0) +
            (if (showArtistInfoItem) 1 else 0) +
            (if (hasAlbumsStrip) 1 else 0)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = artistListState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("artist_detail_list")
            ) {
                item(key = "artist_hero") {
                    val heroGlowColor = MaterialTheme.colorScheme.primary
                    val heroRingColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    val heroSurfaceColor = MaterialTheme.colorScheme.background
                    var heroPhotoFailed by remember(matchingArtistInfo.info.photoUri) {
                        mutableStateOf(false)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            heroGlowColor.copy(alpha = 0.18f),
                                            heroGlowColor.copy(alpha = 0.05f),
                                            heroSurfaceColor.copy(alpha = 0f)
                                        ),
                                        center = androidx.compose.ui.geometry.Offset(size.width / 2f, 92.dp.toPx()),
                                        radius = (size.width * 0.56f).coerceAtLeast(180.dp.toPx())
                                    ),
                                    center = androidx.compose.ui.geometry.Offset(size.width / 2f, 92.dp.toPx()),
                                    radius = (size.width * 0.56f).coerceAtLeast(180.dp.toPx())
                                )
                            }
                            .padding(top = 6.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val representativeTrack = artist.tracks.firstOrNull()
                        Box(
                            modifier = Modifier
                                .size(174.dp)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = CircleShape,
                                    ambientColor = heroGlowColor.copy(alpha = 0.35f),
                                    spotColor = heroGlowColor.copy(alpha = 0.35f)
                                )
                                .clip(CircleShape)
                                .border(2.dp, heroRingColor, CircleShape)
                                .padding(3.dp)
                        ) {
                            if (!matchingArtistInfo.info.photoUri.isNullOrBlank() && !heroPhotoFailed) {
                                AsyncImage(
                                    model = matchingArtistInfo.info.photoUri,
                                    contentDescription = displayTitle,
                                    contentScale = ContentScale.Crop,
                                    onError = { heroPhotoFailed = true },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else if (artist.albumArtUri != null || representativeTrack != null) {
                                AudioAlbumArtThumbnail(
                                    audioUri = representativeTrack?.contentUri.orEmpty(),
                                    albumArtUri = artist.albumArtUri,
                                    contentDescription = displayTitle,
                                    cornerRadius = 90.dp,
                                    thumbnailSizePx = 512,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = displayTitle,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(64.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.label_album_summary,
                                    stringResource(R.string.label_artist_album_count, artist.albumCount),
                                    stringResource(R.string.label_track_count_plain, artist.tracks.size),
                                    formatDuration(artist.totalDurationMs)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onPlayTrackWithContext(
                                        artist.tracks,
                                        0,
                                        createPlaybackCategoryContext(
                                            PlaybackCategoryType.ARTIST_ALBUM,
                                            artistPlaybackCategories,
                                            artist.tracks
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_play),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    onShuffleArtistWithContext(
                                        artist.tracks,
                                        createPlaybackCategoryContext(
                                            PlaybackCategoryType.ARTIST_ALBUM,
                                            artistPlaybackCategories,
                                            artist.tracks
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_shuffle),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (topTracks.isNotEmpty()) {
                    item(key = "artist_top_tracks") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.artist_top_tracks),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                topTracks.forEachIndexed { rank, track ->
                                    val isTop = rank == 0
                                    Surface(
                                        onClick = {
                                            val index = artist.tracks.indexOfFirst { it.id == track.id }
                                            if (index >= 0) {
                                                onPlayTrackWithContext(
                                                    artist.tracks,
                                                    index,
                                                    createPlaybackCategoryContext(
                                                        PlaybackCategoryType.ARTIST_ALBUM,
                                                        artistPlaybackCategories,
                                                        artist.tracks
                                                    )
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isTop) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            Color.Transparent
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isTop) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = (rank + 1).toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isTop) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            AudioAlbumArtThumbnail(
                                                audioUri = track.contentUri,
                                                albumArtUri = track.albumArtUri,
                                                contentDescription = track.title,
                                                cornerRadius = 8.dp,
                                                thumbnailSizePx = 128,
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isTop) FontWeight.SemiBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (track.album.isNotBlank()) {
                                                    Text(
                                                        text = track.album,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = track.playCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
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

                if (showArtistInfoItem) {
                    item(key = "artist_online_biography") {
                        var hasBioOverflow by remember(artistBiography) { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.artist_biography),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (matchingArtistInfo.hasError && fetchArtistInfoEnabled && !matchingArtistInfo.isLoading) {
                                        TextButton(onClick = { onRetryArtistInfo(displayTitle) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.artist_info_retry))
                                        }
                                    }
                                }
                                when {
                                    matchingArtistInfo.isLoading -> Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = stringResource(R.string.artist_info_loading),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    !artistBiography.isNullOrBlank() -> {
                                        Text(
                                            text = artistBiography,
                                            style = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 21.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                            maxLines = if (biographyExpanded) Int.MAX_VALUE else 4,
                                            overflow = TextOverflow.Ellipsis,
                                            onTextLayout = { result ->
                                                if (!biographyExpanded) {
                                                    hasBioOverflow = result.hasVisualOverflow
                                                }
                                            }
                                        )
                                        if (hasBioOverflow || biographyExpanded) {
                                            TextButton(
                                                onClick = { biographyExpanded = !biographyExpanded },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.align(Alignment.End)
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        if (biographyExpanded) R.string.artist_read_less
                                                        else R.string.artist_read_more
                                                    ),
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    else -> Text(
                                        text = stringResource(R.string.artist_biography_unavailable),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (hasAlbumsStrip) {
                    item(key = "artist_albums_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.nav_albums),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Box {
                                    OutlinedButton(
                                        onClick = { albumSortMenuExpanded = true },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("artist_album_sort_button")
                                    ) {
                                        Text(
                                            text = stringResource(
                                                when (albumSortOrder) {
                                                    ArtistAlbumSortOrder.CHRONOLOGICAL -> R.string.settings_album_sort_chronological
                                                    ArtistAlbumSortOrder.ALPHABETICAL -> R.string.settings_album_sort_alphabetical
                                                    ArtistAlbumSortOrder.MOST_PLAYED -> R.string.settings_album_sort_most_played
                                                }
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                        Icon(
                                            Icons.Rounded.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = albumSortMenuExpanded,
                                        onDismissRequest = { albumSortMenuExpanded = false }
                                    ) {
                                        ArtistAlbumSortOrder.entries.forEach { order ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        stringResource(
                                                            when (order) {
                                                                ArtistAlbumSortOrder.CHRONOLOGICAL -> R.string.settings_album_sort_chronological
                                                                ArtistAlbumSortOrder.ALPHABETICAL -> R.string.settings_album_sort_alphabetical
                                                                ArtistAlbumSortOrder.MOST_PLAYED -> R.string.settings_album_sort_most_played
                                                            }
                                                        )
                                                    )
                                                },
                                                onClick = {
                                                    albumSortMenuExpanded = false
                                                    onAlbumSortOrderChange(order)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(
                                    items = sortedArtistAlbums,
                                    key = { index, album ->
                                        uniqueCollectionKey("artist_album", "${album.albumId}_${album.albumName}", index)
                                    },
                                    contentType = { _, _ -> "artist_album_card" }
                                ) { _, album ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier
                                            .width(128.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onAlbumClick(album) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AudioAlbumArtThumbnail(
                                                audioUri = album.tracks.firstOrNull()?.contentUri.orEmpty(),
                                                albumArtUri = album.albumArtUri,
                                                contentDescription = album.albumName,
                                                cornerRadius = 10.dp,
                                                thumbnailSizePx = 256,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                            )
                                            Text(
                                                text = album.albumName,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stringResource(R.string.label_track_count_plain, album.tracks.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = artist.tracks,
                    key = { index, t -> uniqueCollectionKey("artist_track", t.id, index) },
                    contentType = { _, _ -> "track" }
                ) { index, track ->
                    val isCurrent = playbackState.currentTrack?.id == track.id
                    TrackRow(
                        track = track,
                        isCurrentTrack = isCurrent,
                        isPlaying = isCurrent && playbackState.isPlaying,
                        onClick = {
                            onPlayTrackWithContext(
                                artist.tracks,
                                index,
                                createPlaybackCategoryContext(
                                    PlaybackCategoryType.ARTIST_ALBUM,
                                    artistPlaybackCategories,
                                    artist.tracks
                                )
                            )
                        },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onShowMetadata = { onShowMetadata(track) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onShowLyrics = { onShowLyrics(track) },
                        onEditTags = { onEditTags(track) },
                        onDeleteFromDevice = onDeleteTrack?.let { cb -> { cb(track) } }
                    )
                }
            }
            LazyColumnFastScroller(
                listState = artistListState,
                itemCount = artist.tracks.size,
                headerItemCount = headerCount,
                bottomPadding = bottomContentPadding.calculateBottomPadding() + 16.dp,
                bubbleLabelForTrackIndex = null,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

@Composable
private fun AlbumOverflowMenu(
    onEdit: () -> Unit,
    overArtwork: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("album_card_overflow")
        ) {
            if (overArtwork) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.46f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.label_more_options),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.label_more_options))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(14.dp)
        ) {
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = { Text(stringResource(R.string.menu_edit_album_metadata)) },
                onClick = {
                    expanded = false
                    onEdit()
                }
            )
        }
    }
}

@Immutable
data class FolderSubdirectoryNode(
    val name: String,
    val nextPathSegments: List<String>,
    val totalTracks: Int,
    val totalDurationMs: Long,
    val childFolderCount: Int,
    val directFolderGroupName: String?,
    val isExcluded: Boolean,
    val subtreeTracks: List<AudioTrack>
)

@Immutable
data class FolderBrowserSnapshot(
    val currentSegments: List<String>,
    val subfolders: List<FolderSubdirectoryNode>,
    val directTracks: List<AudioTrack>,
    val subtreeTracks: List<AudioTrack>
)

object FolderBrowserTree {
    private val emulatedRootRegex = Regex("^/(?:storage/emulated/\\d+|storage/self/primary|mnt/sdcard|sdcard)/+", RegexOption.IGNORE_CASE)
    private val genericStoragePrefixRegex = Regex("^/storage/+", RegexOption.IGNORE_CASE)

    fun normalizeSegments(track: AudioTrack, defaultFolderName: String): List<String> {
        val rawPath = track.filePath.trim().replace('\\', '/')
        if (rawPath.isNotEmpty() && rawPath.contains('/')) {
            val dirPath = rawPath.substringBeforeLast('/', "")
            val stripped = dirPath
                .replace(emulatedRootRegex, "")
                .replace(genericStoragePrefixRegex, "")
                .trim('/')
            val segments = stripped.split('/')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (segments.isNotEmpty()) return segments
        }
        return listOf(track.folderName.ifBlank { defaultFolderName })
    }

    fun buildView(
        folders: List<FolderGroup>,
        currentSegments: List<String>,
        defaultFolderName: String
    ): FolderBrowserSnapshot {
        val directTracks = ArrayList<AudioTrack>()
        val subtreeTracks = ArrayList<AudioTrack>()

        class MutableBucket {
            var totalTracks = 0
            var totalDurationMs = 0L
            val childSubdirs = LinkedHashSet<String>()
            val folderGroupNames = LinkedHashSet<String>()
            var allExcluded = true
            val playableTracks = ArrayList<AudioTrack>()
        }

        val buckets = LinkedHashMap<String, MutableBucket>()

        for (group in folders) {
            for (track in group.tracks) {
                val segments = normalizeSegments(track, defaultFolderName)
                if (segments.size < currentSegments.size) continue
                if (currentSegments.isNotEmpty() && segments.subList(0, currentSegments.size) != currentSegments) {
                    continue
                }

                if (segments.size == currentSegments.size) {
                    if (!group.isExcluded) {
                        directTracks.add(track)
                        subtreeTracks.add(track)
                    }
                } else {
                    val childName = segments[currentSegments.size]
                    val bucket = buckets.getOrPut(childName) { MutableBucket() }
                    bucket.totalTracks++
                    bucket.totalDurationMs += track.durationMs.coerceAtLeast(0L)
                    if (!group.isExcluded) {
                        bucket.allExcluded = false
                        bucket.playableTracks.add(track)
                        subtreeTracks.add(track)
                    }
                    if (segments.size > currentSegments.size + 1) {
                        bucket.childSubdirs.add(segments[currentSegments.size + 1])
                    } else {
                        bucket.folderGroupNames.add(group.folderName)
                    }
                }
            }
        }

        val subfolderNodes = buckets.entries
            .sortedBy { it.key.lowercase() }
            .map { (name, bucket) ->
                val directGroup = if (bucket.childSubdirs.isEmpty() && bucket.folderGroupNames.size == 1) {
                    bucket.folderGroupNames.first()
                } else null
                FolderSubdirectoryNode(
                    name = name,
                    nextPathSegments = currentSegments + name,
                    totalTracks = bucket.totalTracks,
                    totalDurationMs = bucket.totalDurationMs,
                    childFolderCount = bucket.childSubdirs.size,
                    directFolderGroupName = directGroup,
                    isExcluded = directGroup != null && bucket.allExcluded,
                    subtreeTracks = bucket.playableTracks
                )
            }

        return FolderBrowserSnapshot(
            currentSegments = currentSegments,
            subfolders = subfolderNodes,
            directTracks = directTracks,
            subtreeTracks = subtreeTracks
        )
    }
}
