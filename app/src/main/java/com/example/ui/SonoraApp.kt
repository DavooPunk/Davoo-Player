@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui

import android.Manifest
import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.BuildConfig
import com.example.R
import com.example.ai.LyricsTranslationUiState
import com.example.data.repository.LrcLibLyricsFetcher
import com.example.data.repository.PhysicalTagEditOutcome
import com.example.data.repository.TrackTagEditRequest
import com.example.data.repository.AudioTagWriter
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.AudioTrackMetadata
import com.example.model.ArtistGroup
import com.example.model.BottomChromeStyle
import com.example.model.LyricsData
import com.example.model.NavTabId
import com.example.model.PlaylistSummary
import com.example.playback.PlaybackCategory
import com.example.playback.PlaybackCategoryContext
import com.example.playback.PlaybackCategoryType
import com.example.playback.createPlaybackCategoryContext
import com.example.playback.orderTracksByDiscAndTrack
import com.example.model.SmartPlaylistType
import com.example.model.UiConfigImportResult
import com.example.model.UiCustomizationConfig
import com.example.model.UiDesignPreset
import com.example.share.ShareExportUiState
import com.example.ui.components.AppearanceCustomizationSheet
import com.example.ui.components.AlbumMetadataEdit
import com.example.ui.components.AlbumMetadataEditorDialog
import com.example.ui.components.AudioAlbumArtThumbnail
import com.example.ui.components.BatchAddToPlaylistBottomSheet
import com.example.ui.components.BatchAutoTagSheet
import com.example.ui.components.BatchLyricsSheet
import com.example.ui.components.CreateOrEditPlaylistDialog
import com.example.ui.components.CreditsBottomSheet
import com.example.ui.components.EqualizerAndDspSheet
import com.example.ui.components.FoldersExclusionSheet
import com.example.ui.components.LyricsBottomSheet
import com.example.ui.components.LyricsShareSheet
import com.example.ui.components.Media3FloatingBottomBar
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.NowPlayingTab
import com.example.ui.components.NowPlayingTabsOverlay
import com.example.ui.components.PlaylistMosaicCover
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.ReplayGainScanSheet
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.TagEditorBottomSheet
import com.example.ui.components.TrackMetadataBottomSheet
import com.example.ui.components.TrackRow
import com.example.ui.components.formatDuration
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.SmartPlaylistDetailScreen
import com.example.ui.theme.ArtworkColorExtractor
import com.example.ui.theme.DesignPresetVisualTokens
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.ThemePalette
import com.example.ui.theme.UiIconProvider
import com.example.ui.viewmodel.SonoraUiState
import com.example.ui.viewmodel.SonoraViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable
    data object Library : Route

    @Serializable
    data object Albums : Route

    @Serializable
    data object Playlists : Route

    @Serializable
    data object Statistics : Route

    @Serializable
    data class AlbumDetail(val albumName: String, val artistName: String? = null) : Route

    @Serializable
    data class ArtistDetail(val artistName: String) : Route

    @Serializable
    data class PlaylistDetail(val playlistId: Long) : Route

    @Serializable
    data class SmartPlaylistDetail(val typeName: String) : Route

    @Serializable
    data object NowPlaying : Route

    @Serializable
    data object Settings : Route
}

private data class TopDestination(
    val route: Route,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topDestinations = listOf(
    TopDestination(
        route = Route.Library,
        labelRes = R.string.nav_library,
        selectedIcon = Icons.Rounded.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic,
        testTag = "nav_library"
    ),
    TopDestination(
        route = Route.Albums,
        labelRes = R.string.nav_collection,
        selectedIcon = Icons.Rounded.Album,
        unselectedIcon = Icons.Outlined.Album,
        testTag = "nav_albums"
    ),
    TopDestination(
        route = Route.Playlists,
        labelRes = R.string.nav_playlists,
        selectedIcon = Icons.AutoMirrored.Rounded.QueueMusic,
        unselectedIcon = Icons.AutoMirrored.Outlined.QueueMusic,
        testTag = "nav_playlists"
    ),
    TopDestination(
        route = Route.Statistics,
        labelRes = R.string.nav_statistics,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_statistics"
    )
)

@Composable
fun SonoraApp(
    viewModel: SonoraViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val activePlayer by viewModel.mediaPlayer.collectAsStateWithLifecycle()
    val audioSettings by viewModel.audioSettings.collectAsStateWithLifecycle()
    val eqBands by viewModel.eqBands.collectAsStateWithLifecycle()
    val customEqProfiles by viewModel.customEqProfiles.collectAsStateWithLifecycle()
    val lyricsTranslationState by viewModel.lyricsTranslationState.collectAsStateWithLifecycle()
    val preferredTranslationEngine by viewModel.preferredTranslationEngine.collectAsStateWithLifecycle()
    val deepSeekApiKey by viewModel.deepSeekApiKey.collectAsStateWithLifecycle()
    val deepLApiKey by viewModel.deepLApiKey.collectAsStateWithLifecycle()
    val deepSeekTestState by viewModel.deepSeekConnectionTestState.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val playHistory by viewModel.playHistory.collectAsStateWithLifecycle()
    val shareExportState by viewModel.shareExportState.collectAsStateWithLifecycle()
    val isSavingShareClip by viewModel.isSavingShareClip.collectAsStateWithLifecycle()
    val savedShareClipNotice by viewModel.savedShareClipNotice.collectAsStateWithLifecycle()
    val batchAutoTagState by viewModel.batchAutoTagState.collectAsStateWithLifecycle()
    val pendingBatchWriteSender by viewModel.pendingBatchWriteSender.collectAsStateWithLifecycle()
    val batchLyricsState by viewModel.batchLyricsState.collectAsStateWithLifecycle()
    val downloadedLrcExportCount by viewModel.downloadedLrcExportCount.collectAsStateWithLifecycle()
    val replayGainScanState by viewModel.replayGainScanState.collectAsStateWithLifecycle()
    val appearancePreferences by viewModel.appearancePreferences.collectAsStateWithLifecycle()
    val uiCustomization by viewModel.uiCustomization.collectAsStateWithLifecycle()
    val visualizerPreferences by viewModel.visualizerPreferences.collectAsStateWithLifecycle()
    val landscapeLyricsEnabled by viewModel.landscapeLyricsEnabled.collectAsStateWithLifecycle()
    val collectionLayoutPreferences by viewModel.collectionLayoutPreferences.collectAsStateWithLifecycle()
    val fetchArtistInfoEnabled by viewModel.fetchArtistInfoEnabled.collectAsStateWithLifecycle()
    val artistInfoState by viewModel.artistInfoState.collectAsStateWithLifecycle()
    val artistPhotos by viewModel.artistPhotos.collectAsStateWithLifecycle()
    val artistInfoScan by viewModel.artistInfoScan.collectAsStateWithLifecycle()
    val artistSplitSettings by viewModel.artistSplitSettings.collectAsStateWithLifecycle()
    val autoScanInterval by viewModel.autoScanInterval.collectAsStateWithLifecycle()
    val lastLibraryScanAtMs by viewModel.lastLibraryScanAtMs.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.artists) {
        viewModel.loadCachedArtistPhotos(uiState.artists.map { it.artistName })
    }
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    var requestedSettingsTranslatorFocus by rememberSaveable { mutableStateOf(false) }
    val albumPlaybackCategories = remember(uiState.albums) {
        uiState.albums.map { album ->
            PlaybackCategory(
                id = if (album.albumId > 0L) {
                    "album:${album.albumId}:${album.albumName}"
                } else {
                    "album:${album.artist}:${album.albumName}"
                },
                title = album.albumName,
                tracks = orderTracksByDiscAndTrack(album.tracks)
            )
        }
    }

    val visibleNavDestinations = remember(uiCustomization.navTabs, uiCustomization.iconStyle) {
        uiCustomization.navTabs
            .filter { it.visible }
            .ifEmpty { UiCustomizationConfig.defaultNavTabs() }
            .map { tab ->
                val (route, labelRes, testTag) = when (tab.id) {
                    NavTabId.LIBRARY -> Triple(Route.Library, R.string.nav_library, "nav_library")
                    NavTabId.ALBUMS -> Triple(Route.Albums, R.string.nav_collection, "nav_albums")
                    NavTabId.PLAYLISTS -> Triple(Route.Playlists, R.string.nav_playlists, "nav_playlists")
                    NavTabId.STATISTICS -> Triple(Route.Statistics, R.string.nav_statistics, "nav_statistics")
                }
                TopDestination(
                    route = route,
                    labelRes = labelRes,
                    selectedIcon = UiIconProvider.navTabIcon(tab.id, uiCustomization.iconStyle, selected = true),
                    unselectedIcon = UiIconProvider.navTabIcon(tab.id, uiCustomization.iconStyle, selected = false),
                    testTag = testTag
                )
            }
    }

    val navController = rememberNavController()
    val safePopBackStack: () -> Unit = {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val trackSnapshotCache = remember { mutableMapOf<String, AudioTrack>() }
    val resolveTrackById: (String?) -> AudioTrack? = { trackId ->
        if (trackId.isNullOrBlank()) {
            null
        } else {
            trackSnapshotCache[trackId]
                ?: playbackState.currentTrack?.takeIf { it.id == trackId }
                ?: playbackState.queue.firstOrNull { it.id == trackId }
                ?: uiState.allTracks.firstOrNull { it.id == trackId }
                ?: uiState.favoriteTracks.firstOrNull { it.id == trackId }
                ?: uiState.recentTracks.firstOrNull { it.id == trackId }
        }
    }

    // Modal states (persisted via rememberSaveable across configuration changes)
    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var pendingTracksForNewPlaylist by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var tracksToAddToPlaylist by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var pendingMediaStoreDeleteTracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var pendingMediaStoreDeleteRequiresRetryAfterPerm by remember { mutableStateOf(false) }
    var pendingTagWriteRequest by remember { mutableStateOf<TrackTagEditRequest?>(null) }
    var albumMetadataEditor by remember { mutableStateOf<com.example.model.AlbumGroup?>(null) }
    var albumCoverUri by remember { mutableStateOf<String?>(null) }
    var albumMetadataSaving by remember { mutableStateOf(false) }
    var pendingAlbumMetadataEdit by remember {
        mutableStateOf<Pair<List<AudioTrack>, AlbumMetadataEdit>?>(null)
    }
    var singleTrackPendingDeleteConfirm by remember { mutableStateOf<AudioTrack?>(null) }
    var showQueueSheet by rememberSaveable { mutableStateOf(false) }
    var showEqualizerSheet by rememberSaveable { mutableStateOf(false) }
    var showSleepTimerSheet by rememberSaveable { mutableStateOf(false) }
    var showFoldersSheet by rememberSaveable { mutableStateOf(false) }
    var showCreditsSheet by rememberSaveable { mutableStateOf(false) }
    var showAppearanceSheet by rememberSaveable { mutableStateOf(false) }

    var metadataTargetTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    val metadataTargetTrack = resolveTrackById(metadataTargetTrackId)
    var loadedTrackMetadata by remember { mutableStateOf<AudioTrackMetadata?>(null) }
    var isLoadingMetadata by remember { mutableStateOf(false) }

    var lyricsTargetTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastLyricsTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    if (lyricsTargetTrackId != null) {
        lastLyricsTrackId = lyricsTargetTrackId
    }
    val lyricsTargetTrack = resolveTrackById(lyricsTargetTrackId)
    val lastLyricsTrack = resolveTrackById(lastLyricsTrackId)

    var activeNowPlayingTabName by rememberSaveable { mutableStateOf<String?>(null) }
    var lastNowPlayingTabName by rememberSaveable { mutableStateOf(NowPlayingTab.LYRICS.name) }
    val activeNowPlayingTab = activeNowPlayingTabName?.let { name ->
        NowPlayingTab.entries.firstOrNull { it.name == name }
    }
    val lastNowPlayingTab = NowPlayingTab.entries.firstOrNull { it.name == lastNowPlayingTabName }
        ?: NowPlayingTab.LYRICS
    LaunchedEffect(activeNowPlayingTabName) {
        activeNowPlayingTabName?.let { lastNowPlayingTabName = it }
    }
    var openLyricsTranslateOnStart by rememberSaveable { mutableStateOf(false) }

    val openLyricsForTrack: (AudioTrack, Boolean) -> Unit = { track, openTranslate ->
        trackSnapshotCache[track.id] = track
        openLyricsTranslateOnStart = openTranslate
        lyricsTargetTrackId = track.id
    }
    val openMetadataForTrack: (AudioTrack) -> Unit = { track ->
        trackSnapshotCache[track.id] = track
        metadataTargetTrackId = track.id
    }

    val effectiveLyricsTrack = lyricsTargetTrack
        ?: playbackState.currentTrack.takeIf { activeNowPlayingTab == NowPlayingTab.LYRICS }
    val initialCachedLyrics = remember(effectiveLyricsTrack?.id) {
        effectiveLyricsTrack?.id?.let { viewModel.peekSessionLyrics(it) }
    }
    var loadedLyrics by remember(effectiveLyricsTrack?.id) {
        mutableStateOf(initialCachedLyrics)
    }
    var isLoadingLyrics by remember(effectiveLyricsTrack?.id) {
        mutableStateOf(effectiveLyricsTrack != null && initialCachedLyrics == null)
    }
    var nowPlayingLiveLyrics by remember { mutableStateOf<LyricsData?>(null) }
    LaunchedEffect(playbackState.currentTrack?.id, loadedLyrics, activeNowPlayingTab) {
        val cur = playbackState.currentTrack
        nowPlayingLiveLyrics = when {
            cur == null -> null
            (lyricsTargetTrackId == cur.id || activeNowPlayingTab == NowPlayingTab.LYRICS) && loadedLyrics != null -> loadedLyrics
            else -> viewModel.loadLyricsPreview(cur)
        }
    }

    var shareSnippetTargetTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastShareSnippetTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    if (shareSnippetTargetTrackId != null) {
        lastShareSnippetTrackId = shareSnippetTargetTrackId
    }
    val shareSnippetTargetTrack = resolveTrackById(shareSnippetTargetTrackId)
    val lastShareSnippetTrack = resolveTrackById(lastShareSnippetTrackId)
    var shareSnippetLyrics by remember { mutableStateOf<LyricsData?>(null) }
    var shareSnippetTranslatedLyrics by remember { mutableStateOf<LyricsData?>(null) }
    var shareSnippetIncludeTranslation by rememberSaveable { mutableStateOf(false) }
    var shareSnippetInitialPosMs by rememberSaveable { mutableLongStateOf(0L) }
    var resumeMainAfterShare by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(shareSnippetTargetTrack?.id) {
        val target = shareSnippetTargetTrack ?: return@LaunchedEffect
        if (shareSnippetLyrics == null) {
            val cached = viewModel.peekSessionLyrics(target.id) ?: viewModel.loadLyrics(target)
            shareSnippetLyrics = cached
            if (shareSnippetTranslatedLyrics == null) {
                shareSnippetTranslatedLyrics = (viewModel.lyricsTranslationState.value as? LyricsTranslationUiState.Success)
                    ?.takeIf { it.trackId == target.id }
                    ?.translatedLyrics
            }
        }
    }

    val openShareSnippet: (
        track: AudioTrack,
        explicitLyrics: LyricsData?,
        explicitTranslated: LyricsData?,
        includeTranslation: Boolean,
        initialPosMs: Long
    ) -> Unit = { track, explicitLyrics, explicitTranslated, includeTranslation, initialPosMs ->
        trackSnapshotCache[track.id] = track
        val wasPlaying = viewModel.pauseMainForSharePreview()
        resumeMainAfterShare = wasPlaying
        shareSnippetInitialPosMs = initialPosMs.coerceAtLeast(0L)
        shareSnippetIncludeTranslation = includeTranslation
        viewModel.resetShareExportState()
        if (explicitLyrics != null) {
            shareSnippetLyrics = explicitLyrics
            shareSnippetTranslatedLyrics = explicitTranslated
            shareSnippetTargetTrackId = track.id
        } else {
            coroutineScope.launch {
                val fetchedLyrics = viewModel.loadLyrics(track)
                val resolvedTrans = (viewModel.lyricsTranslationState.value as? LyricsTranslationUiState.Success)
                    ?.takeIf { it.trackId == track.id }
                    ?.translatedLyrics
                shareSnippetLyrics = fetchedLyrics
                shareSnippetTranslatedLyrics = resolvedTrans
                shareSnippetTargetTrackId = track.id
            }
        }
    }

    var tagEditorTargetTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    val tagEditorTargetTrack = resolveTrackById(tagEditorTargetTrackId)
    var pickedCustomCoverUri by rememberSaveable { mutableStateOf<String?>(null) }
    val openTagEditorForTrack: (AudioTrack) -> Unit = { track ->
        trackSnapshotCache[track.id] = track
        pickedCustomCoverUri = null
        tagEditorTargetTrackId = track.id
    }

    var pendingExportPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
    var pendingExportLrcContent by remember { mutableStateOf<String?>(null) }
    var requestedNotificationPerm by rememberSaveable { mutableStateOf(false) }

    // Dynamic accent color for floating bottom bar
    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary
    val currentTrackForBar = playbackState.currentTrack
    val baseBarFallback = if (currentTrackForBar?.format == AudioFormat.FLAC || currentTrackForBar?.format == AudioFormat.WAV) {
        themeSecondary
    } else themePrimary
    val allowDynamicBarAccent = uiCustomization.designPreset == UiDesignPreset.DAVOO_ORIGINAL &&
        appearancePreferences.dynamicArtworkColors
    var dynamicBottomBarAccent by remember(
        currentTrackForBar?.id,
        currentTrackForBar?.albumId,
        currentTrackForBar?.album,
        currentTrackForBar?.albumArtUri,
        allowDynamicBarAccent,
        baseBarFallback
    ) {
        mutableStateOf(
            if (currentTrackForBar != null && allowDynamicBarAccent) {
                ArtworkColorExtractor.peekCachedDynamicColors(
                    audioUri = currentTrackForBar.contentUri,
                    albumArtUri = currentTrackForBar.albumArtUri,
                    fallbackColor = baseBarFallback,
                    albumId = currentTrackForBar.albumId,
                    album = currentTrackForBar.album,
                    albumArtist = currentTrackForBar.albumArtist,
                    artist = currentTrackForBar.artist
                )?.accentColor
            } else null
        )
    }
    LaunchedEffect(
        currentTrackForBar?.id,
        currentTrackForBar?.albumId,
        currentTrackForBar?.album,
        currentTrackForBar?.albumArtist,
        currentTrackForBar?.artist,
        currentTrackForBar?.albumArtUri,
        allowDynamicBarAccent,
        themePrimary,
        themeSecondary
    ) {
        val current = playbackState.currentTrack
        dynamicBottomBarAccent = if (current != null && allowDynamicBarAccent) {
            val base = if (current.format == AudioFormat.FLAC || current.format == AudioFormat.WAV) {
                themeSecondary
            } else themePrimary
            ArtworkColorExtractor.extractAccentColor(
                context = context,
                audioUri = current.contentUri,
                albumArtUri = current.albumArtUri,
                fallbackColor = base,
                albumId = current.albumId,
                album = current.album,
                albumArtist = current.albumArtist,
                artist = current.artist
            )
        } else null
    }

    // Permission & SAF file launchers
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioPerm = viewModel.requiredAudioPermission()
        viewModel.onPermissionResult(results[audioPerm] == true)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val importFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioFiles(uris)
        }
    }

    val openSdFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.addSdCardFolder(treeUri)
        }
    }

    val pickCoverImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            pickedCustomCoverUri = uri.toString()
        }
    }

    val pickAlbumCoverImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            albumCoverUri = uri.toString()
        }
    }

    val pickLrcFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = lyricsTargetTrack
            ?: playbackState.currentTrack.takeIf { activeNowPlayingTab == NowPlayingTab.LYRICS }
        if (uri != null && target != null) {
            coroutineScope.launch {
                isLoadingLyrics = true
                val saved = viewModel.loadAndSaveLyricsFromUri(target, uri)
                if (saved != null) {
                    loadedLyrics = saved
                }
                isLoadingLyrics = false
            }
        }
    }

    val importM3uLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPlaylistM3u(uri)
        }
    }

    val exportM3uLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        val targetPlaylist = pendingExportPlaylist
        pendingExportPlaylist = null
        if (uri != null && targetPlaylist != null) {
            viewModel.exportPlaylistM3u(targetPlaylist, uri)
        }
    }

    val exportLrcLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val content = pendingExportLrcContent
        pendingExportLrcContent = null
        if (uri != null && content != null) {
            viewModel.exportLyricsToUri(uri, content)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    val exportThemeJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportThemeJsonToUri(uri)
        }
    }

    val importThemeJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importThemeJsonFromUri(uri)
        }
    }

    val importAutoEqTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAutoEqProfileFromUri(uri)
        }
    }

    val deleteTracksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val targets = pendingMediaStoreDeleteTracks
        val needsRetry = pendingMediaStoreDeleteRequiresRetryAfterPerm
        pendingMediaStoreDeleteTracks = emptyList()
        pendingMediaStoreDeleteRequiresRetryAfterPerm = false
        if (result.resultCode == Activity.RESULT_OK) {
            if (needsRetry && targets.isNotEmpty()) {
                coroutineScope.launch {
                    val targetIds = targets.mapTo(HashSet()) { it.id }
                    if (playbackState.currentTrack?.id in targetIds) {
                        viewModel.removeTracksFromPlaybackQueue(targetIds)
                    }
                    val deletedNow = withContext(Dispatchers.IO) {
                        targets.filter { track ->
                            val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull() ?: return@filter false
                            runCatching { context.contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
                        }
                    }
                    if (deletedNow.isNotEmpty()) {
                        viewModel.onPhysicalTracksDeleted(
                            deletedNow,
                            if (deletedNow.size == 1) {
                                context.getString(R.string.label_song_deleted_device)
                            } else {
                                context.getString(R.string.label_many_songs_deleted_device, deletedNow.size)
                            }
                        )
                    } else {
                        viewModel.notifyMessage(context.getString(R.string.label_delete_tracks_failed))
                    }
                }
            } else if (targets.isNotEmpty()) {
                viewModel.onPhysicalTracksDeleted(
                    targets,
                    if (targets.size == 1) {
                        context.getString(R.string.label_song_deleted_device)
                    } else {
                        context.getString(R.string.label_many_songs_deleted_device, targets.size)
                    }
                )
            }
        } else {
            viewModel.notifyMessage(context.getString(R.string.label_delete_cancelled))
        }
    }

    val writeTagsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pendingReq = pendingTagWriteRequest
        pendingTagWriteRequest = null
        if (result.resultCode == Activity.RESULT_OK && pendingReq != null) {
            coroutineScope.launch {
                val outcome = viewModel.commitPhysicalTagEdit(pendingReq)
                if (outcome is PhysicalTagEditOutcome.NeedsWritePermission) {
                    viewModel.notifyMessage(context.getString(R.string.label_tag_write_permission_denied))
                }
            }
        } else if (pendingReq != null) {
            viewModel.notifyMessage(context.getString(R.string.label_tag_edit_cancelled))
        }
    }

    suspend fun persistAlbumMetadata(tracks: List<AudioTrack>, edit: AlbumMetadataEdit) {
        albumMetadataSaving = true
        var updatedCount = 0
        var failedCount = 0
        var permissionFailure = false
        for (track in tracks) {
            val request = TrackTagEditRequest(
                track = track,
                newFileNameBase = AudioTagWriter.splitFileName(track, context).baseName,
                title = track.title,
                artist = edit.artist,
                album = edit.albumName,
                albumArtist = edit.albumArtist,
                genre = edit.genre,
                year = edit.year,
                trackNumber = track.trackNumber,
                customArtworkUri = edit.coverUri
            )
            when (val outcome = viewModel.commitPhysicalTagEdit(request)) {
                is PhysicalTagEditOutcome.Success -> updatedCount++
                is PhysicalTagEditOutcome.Failure -> failedCount++
                is PhysicalTagEditOutcome.NeedsWritePermission -> {
                    permissionFailure = true
                    break
                }
            }
        }
        viewModel.refreshLibrary()
        if (permissionFailure) {
            viewModel.notifyMessage(context.getString(R.string.message_album_metadata_write_permission_required))
        } else if (failedCount == 0) {
            viewModel.notifyMessage(context.getString(R.string.message_album_metadata_updated, updatedCount))
        } else {
            viewModel.notifyMessage(
                context.getString(R.string.message_album_metadata_partial_failure, updatedCount, failedCount)
            )
        }
        albumMetadataSaving = false
        if (failedCount == 0 && !permissionFailure) {
            albumMetadataEditor = null
            albumCoverUri = null
        }
    }

    val albumWritePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pendingEdit = pendingAlbumMetadataEdit
        pendingAlbumMetadataEdit = null
        if (result.resultCode == Activity.RESULT_OK && pendingEdit != null) {
            coroutineScope.launch {
                persistAlbumMetadata(pendingEdit.first, pendingEdit.second)
            }
        } else if (pendingEdit != null) {
            viewModel.notifyMessage(context.getString(R.string.label_tag_edit_cancelled))
        }
    }

    val requestAlbumMetadataSave: (List<AudioTrack>, AlbumMetadataEdit) -> Unit = { tracks, edit ->
        val permissionSender = AudioTagWriter.createAlbumWritePermissionSender(context, tracks)
        if (permissionSender != null) {
            pendingAlbumMetadataEdit = tracks to edit
            val launched = runCatching {
                albumWritePermissionLauncher.launch(IntentSenderRequest.Builder(permissionSender).build())
            }.isSuccess
            if (!launched) {
                pendingAlbumMetadataEdit = null
                viewModel.notifyMessage(context.getString(R.string.label_write_permission_request_failed))
            }
        } else {
            coroutineScope.launch {
                persistAlbumMetadata(tracks, edit)
            }
        }
    }

    val handleBatchDeleteTracks: (List<AudioTrack>) -> Unit = { tracks ->
        val safTracks = tracks.filter { it.isSafImported }
        val sdTreeTracks = tracks.filter { it.isDocumentTreeTrack }
        val mediaStoreTracks = tracks.filterNot { it.isSafImported || it.isDocumentTreeTrack }

        if (safTracks.isNotEmpty() || sdTreeTracks.isNotEmpty()) {
            coroutineScope.launch {
                val releaseIds = (safTracks + sdTreeTracks).mapTo(HashSet()) { it.id }
                if (playbackState.currentTrack?.id in releaseIds) {
                    viewModel.removeTracksFromPlaybackQueue(releaseIds)
                }

                val physicallyDeletedSaf = mutableListOf<AudioTrack>()
                val removeOnlySaf = mutableListOf<AudioTrack>()
                val deletedSd = mutableListOf<AudioTrack>()

                withContext(Dispatchers.IO) {
                    for (safTrack in safTracks) {
                        val uri = runCatching { Uri.parse(safTrack.contentUri) }.getOrNull()
                        val deleted = if (uri != null) {
                            runCatching {
                                android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri)
                            }.getOrElse {
                                runCatching { context.contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
                            }
                        } else false
                        if (deleted) physicallyDeletedSaf += safTrack else removeOnlySaf += safTrack
                    }
                    for (sdTrack in sdTreeTracks) {
                        val uri = runCatching { Uri.parse(sdTrack.contentUri) }.getOrNull()
                        val deleted = if (uri != null) {
                            runCatching {
                                android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri)
                            }.getOrDefault(false)
                        } else false
                        if (deleted) deletedSd += sdTrack
                    }
                }

                val totalDeleted = physicallyDeletedSaf + deletedSd
                if (totalDeleted.isNotEmpty()) {
                    val msg = if (mediaStoreTracks.isEmpty() && removeOnlySaf.isEmpty()) {
                        if (deletedSd.isNotEmpty() && physicallyDeletedSaf.isEmpty()) {
                            if (deletedSd.size == 1) context.getString(R.string.message_track_deleted_sd)
                            else context.getString(R.string.message_tracks_deleted_sd, deletedSd.size)
                        } else {
                            if (totalDeleted.size == 1) context.getString(R.string.message_track_deleted)
                            else context.getString(R.string.message_tracks_deleted, totalDeleted.size)
                        }
                    } else null
                    viewModel.onPhysicalTracksDeleted(totalDeleted, msg)
                }

                if (removeOnlySaf.isNotEmpty()) {
                    viewModel.removeImportedTracks(removeOnlySaf, showFeedback = false)
                    if (totalDeleted.isEmpty() && mediaStoreTracks.isEmpty()) {
                        viewModel.notifyMessage(context.getString(R.string.label_removed_without_physical_delete))
                    }
                } else if (sdTreeTracks.isNotEmpty() && deletedSd.isEmpty() && physicallyDeletedSaf.isEmpty() && mediaStoreTracks.isEmpty()) {
                    viewModel.notifyMessage(context.getString(R.string.label_sd_card_read_only))
                }
            }
        }

        if (mediaStoreTracks.isNotEmpty()) {
            val validPairs = mediaStoreTracks.mapNotNull { track ->
                runCatching { Uri.parse(track.contentUri) }.getOrNull()?.let { uri -> track to uri }
            }
            if (validPairs.isNotEmpty()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val launched = runCatching {
                        val pendingIntent = MediaStore.createDeleteRequest(
                            context.contentResolver,
                            validPairs.map { it.second }
                        )
                        pendingMediaStoreDeleteTracks = validPairs.map { it.first }
                        pendingMediaStoreDeleteRequiresRetryAfterPerm = false
                        deleteTracksLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                    }.isSuccess
                    if (!launched) {
                        pendingMediaStoreDeleteTracks = emptyList()
                        pendingMediaStoreDeleteRequiresRetryAfterPerm = false
                        viewModel.notifyMessage(context.getString(R.string.label_system_delete_dialog_failed))
                    }
                } else {
                    coroutineScope.launch {
                        val msIds = validPairs.mapTo(HashSet()) { it.first.id }
                        if (playbackState.currentTrack?.id in msIds) {
                            viewModel.removeTracksFromPlaybackQueue(msIds)
                        }
                        val deletedNow = mutableListOf<AudioTrack>()
                        val remainingForPerm = mutableListOf<AudioTrack>()
                        var recoverableSender: android.content.IntentSender? = null
                        withContext(Dispatchers.IO) {
                            for ((track, uri) in validPairs) {
                                try {
                                    if (context.contentResolver.delete(uri, null, null) > 0) {
                                        deletedNow += track
                                    }
                                } catch (e: SecurityException) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                        e is RecoverableSecurityException
                                    ) {
                                        remainingForPerm += track
                                        if (recoverableSender == null) {
                                            recoverableSender = e.userAction.actionIntent.intentSender
                                        }
                                    }
                                } catch (_: Throwable) {
                                    // Skip invalid or unmounted volume URIs safely
                                }
                            }
                        }
                        if (deletedNow.isNotEmpty()) {
                            viewModel.onPhysicalTracksDeleted(
                                deletedNow,
                                message = if (recoverableSender == null) {
                                    if (deletedNow.size == 1) context.getString(R.string.message_track_deleted)
                                    else context.getString(R.string.message_tracks_deleted, deletedNow.size)
                                } else null
                            )
                        }
                        val sender = recoverableSender
                        if (sender != null && remainingForPerm.isNotEmpty()) {
                            pendingMediaStoreDeleteTracks = remainingForPerm
                            pendingMediaStoreDeleteRequiresRetryAfterPerm = true
                            deleteTracksLauncher.launch(IntentSenderRequest.Builder(sender).build())
                        } else if (deletedNow.isEmpty() && safTracks.isEmpty() && sdTreeTracks.isEmpty()) {
                            viewModel.notifyMessage(context.getString(R.string.label_delete_tracks_failed))
                        }
                    }
                }
            }
        }
    }

    val launchPermissionRequest = {
        val perms = buildList {
            add(viewModel.requiredAudioPermission())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        audioPermissionLauncher.launch(perms)
    }

    val ensureNotificationPermissionForPlayback = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !requestedNotificationPerm &&
            !viewModel.hasNotificationPermission()
        ) {
            requestedNotificationPerm = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val launchSafImport = {
        importFilesLauncher.launch(
            arrayOf("audio/mpeg", "audio/flac", "audio/x-flac", "audio/wav", "audio/mp4", "audio/ogg", "audio/*")
        )
    }

    val effectiveMetadataTrack = metadataTargetTrack
        ?: playbackState.currentTrack.takeIf { activeNowPlayingTab == NowPlayingTab.INFO }
    LaunchedEffect(effectiveMetadataTrack?.id) {
        val target = effectiveMetadataTrack
        if (target == null) {
            if (metadataTargetTrackId == null && activeNowPlayingTab != NowPlayingTab.INFO) {
                loadedTrackMetadata = null
                isLoadingMetadata = false
            }
        } else {
            isLoadingMetadata = true
            loadedTrackMetadata = viewModel.loadTrackMetadata(target)
            isLoadingMetadata = false
        }
    }

    LaunchedEffect(effectiveLyricsTrack?.id, lyricsTargetTrackId, activeNowPlayingTabName) {
        val target = effectiveLyricsTrack
        if (target == null) {
            if (lyricsTargetTrackId == null && activeNowPlayingTab != NowPlayingTab.LYRICS) {
                viewModel.syncLyricsTranslationForTrack(null)
                loadedLyrics = null
                isLoadingLyrics = false
            }
        } else {
            viewModel.syncLyricsTranslationForTrack(target.id)
            val cached = viewModel.peekSessionLyrics(target.id)
            if (cached != null) {
                loadedLyrics = cached
                isLoadingLyrics = false
                val refreshed = viewModel.loadLyrics(target)
                if (refreshed != null || loadedLyrics == null) {
                    loadedLyrics = refreshed
                }
            } else {
                isLoadingLyrics = true
                loadedLyrics = viewModel.loadLyrics(target)
                isLoadingLyrics = false
            }
        }
    }

    // Snackbar messages from ViewModel or Playback
    val activeMessage = uiState.snackbarMessage ?: playbackState.playbackError
    LaunchedEffect(activeMessage) {
        if (activeMessage != null) {
            snackbarHostState.showSnackbar(activeMessage)
            viewModel.consumeSnackbar()
        }
    }

    val batchWriteTagsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.resumeBatchAutoTagAfterPermission(result.resultCode == Activity.RESULT_OK)
    }

    val exportBatchLrcFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.exportDownloadedLrcToTreeUri(treeUri)
        }
    }

    LaunchedEffect(pendingBatchWriteSender) {
        val sender = pendingBatchWriteSender ?: return@LaunchedEffect
        val launched = runCatching {
            batchWriteTagsLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }.isSuccess
        if (!launched) {
            viewModel.resumeBatchAutoTagAfterPermission(false)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isNowPlaying = currentDestination?.hasRoute<Route.NowPlaying>() == true
    val isSettings = currentDestination?.hasRoute<Route.Settings>() == true
    val isMainTab = currentDestination?.hasRoute<Route.Library>() == true ||
        currentDestination?.hasRoute<Route.Albums>() == true ||
        currentDestination?.hasRoute<Route.Playlists>() == true ||
        currentDestination?.hasRoute<Route.Statistics>() == true

    LaunchedEffect(isNowPlaying, currentDestination, playbackState.currentTrack?.id, playbackState.queue.size) {
        if (currentDestination != null &&
            (!isNowPlaying || (playbackState.currentTrack == null && playbackState.queue.isEmpty()))
        ) {
            activeNowPlayingTabName = null
        }
    }

    BackHandler(enabled = uiState.isGlobalSearchOpen && isMainTab) {
        viewModel.closeGlobalSearch()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp
        val bottomChromeStyle = uiCustomization.bottomChromeStyle
        val designPreset = uiCustomization.designPreset
        val designTokens = LocalDesignTokens.current
        val isFloatingChrome = bottomChromeStyle == BottomChromeStyle.LIQUID_GLASS_FLOATING ||
            bottomChromeStyle == BottomChromeStyle.PILL_FLOATING
        val hasCurrentTrack by remember { derivedStateOf { playbackState.currentTrack != null } }
        val showBottomNav = !isWideScreen && !isSettings
        val showFloatingOverlay = !isNowPlaying && isFloatingChrome
        val navBarInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val floatingBottomPadding = if (showFloatingOverlay) {
            val navChromeHeight = if (showBottomNav) {
                when (bottomChromeStyle) {
                    BottomChromeStyle.LIQUID_GLASS_FLOATING -> 76.dp
                    BottomChromeStyle.PILL_FLOATING -> 74.dp
                    else -> 0.dp
                }
            } else {
                0.dp
            }
            val miniPlayerHeight = if (hasCurrentTrack) 78.dp else 0.dp
            navBarInsetBottom + navChromeHeight + miniPlayerHeight + 8.dp
        } else {
            0.dp
        }
        val bottomContentPadding = remember(floatingBottomPadding) {
            PaddingValues(bottom = floatingBottomPadding)
        }
        val openNowPlaying: () -> Unit = remember(navController) {
            {
                navController.navigate(Route.NowPlaying) {
                    launchSingleTop = true
                }
            }
        }
        val onNavigateDestination: (TopDestination) -> Unit = remember(navController, viewModel) {
            { dest ->
                viewModel.closeGlobalSearch()
                navController.navigate(dest.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen && !isNowPlaying) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    visibleNavDestinations.forEach { dest ->
                        val selected = isTopDestinationSelected(currentDestination, dest.route)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onNavigateDestination(dest) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(dest.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = if (isNowPlaying) WindowInsets(0, 0, 0, 0) else WindowInsets.statusBars,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = if (showFloatingOverlay) {
                            Modifier.padding(bottom = floatingBottomPadding)
                        } else {
                            Modifier
                        }
                    )
                },
                bottomBar = {
                    if (!isNowPlaying && !isFloatingChrome) {
                        SonoraBottomChrome(
                            bottomChromeStyle = bottomChromeStyle,
                            designPreset = designPreset,
                            designTokens = designTokens,
                            showBottomNav = showBottomNav,
                            isWideScreen = isWideScreen,
                            isSettings = isSettings,
                            hasCurrentTrack = hasCurrentTrack,
                            activePlayer = activePlayer,
                            playbackState = playbackState,
                            livePositionFlow = viewModel.playbackPosition,
                            accentOverride = dynamicBottomBarAccent,
                            visibleNavDestinations = visibleNavDestinations,
                            currentDestination = currentDestination,
                            onOpenNowPlaying = openNowPlaying,
                            onSkipNext = viewModel::skipNext,
                            onSkipPrevious = viewModel::skipPrevious,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onNavigateDestination = onNavigateDestination
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = innerPadding.calculateTopPadding(),
                            bottom = innerPadding.calculateBottomPadding()
                        ),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Route.Library,
                        modifier = Modifier
                            .fillMaxSize()
                            .let {
                                if (!isNowPlaying) it.widthIn(max = 960.dp) else it
                            }
                    ) {
                        composable<Route.Library> {
                            LibraryScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                onRequestPermission = launchPermissionRequest,
                                onImportFiles = launchSafImport,
                                onOpenSettings = {
                                    viewModel.closeGlobalSearch()
                                    navController.navigate(Route.Settings) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenGlobalSearch = viewModel::openGlobalSearch,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectSortOrder = viewModel::selectSortOrder,
                                onPlayTrack = { tracks, index ->
                                    ensureNotificationPermissionForPlayback()
                                    viewModel.playTracks(tracks, index, shuffle = false)
                                },
                                onShuffleAll = { tracks ->
                                    ensureNotificationPermissionForPlayback()
                                    val randomStart = tracks.indices.randomOrNull() ?: 0
                                    viewModel.playTracks(tracks, randomStart, shuffle = true)
                                },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::enqueueTrack,
                                onAddToPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowLyrics = { track -> openLyricsForTrack(track, false) },
                                onEditTags = openTagEditorForTrack,
                                bottomContentPadding = bottomContentPadding,
                                onShowMetadata = openMetadataForTrack,
                                onAddTracksToPlaylist = { tracks -> tracksToAddToPlaylist = tracks },
                                onEnqueueTracks = viewModel::enqueueTracks,
                                onDeleteTracks = handleBatchDeleteTracks,
                                onBatchAutoTagTracks = { tracks ->
                                    viewModel.openBatchAutoTag(tracks, onlyMissingByDefault = false)
                                },
                                onBatchDownloadLyrics = viewModel::openBatchLyrics,
                                fastScrollStyle = collectionLayoutPreferences.fastScrollStyle
                            )
                        }

                        composable<Route.Settings> {
                            val isSleepTimerActive by remember(viewModel) {
                                combine(
                                    viewModel.sleepTimerRemainingMs,
                                    viewModel.stopAfterCurrentTrack
                                ) { rem, stopAfter -> rem != null || stopAfter }.distinctUntilChanged()
                            }.collectAsStateWithLifecycle(initialValue = false)
                            SettingsScreen(
                                totalTracksCount = uiState.allTracks.size,
                                isScanning = uiState.isScanning,
                                excludedFoldersCount = uiState.excludedFolders.size,
                                sdCardFoldersCount = uiState.sdCardFolders.size,
                                audioSettings = audioSettings,
                                isSleepTimerActive = isSleepTimerActive,
                                preferredTranslationEngine = preferredTranslationEngine,
                                onBack = safePopBackStack,
                                onRefreshLibrary = { viewModel.refreshLibrary(reuseCachedMetadata = false) },
                                onImportFiles = launchSafImport,
                                onOpenFoldersManager = { showFoldersSheet = true },
                                onAddSdCardFolder = { openSdFolderLauncher.launch(null) },
                                onOpenEqualizer = { showEqualizerSheet = true },
                                onOpenSleepTimer = { showSleepTimerSheet = true },
                                onUpdateAudioSettings = { viewModel.updateAudioSettings(it, immediate = true) },
                                onSelectTranslationEngine = viewModel::setPreferredTranslationEngine,
                                onOpenAboutAndLegal = { showCreditsSheet = true },
                                bottomContentPadding = bottomContentPadding,
                                appearancePreferences = appearancePreferences,
                                onSelectThemeMode = { mode -> viewModel.setThemeMode(mode, systemDark) },
                                onOpenAppearanceCustomization = { showAppearanceSheet = true },
                                onToggleDynamicArtworkColors = viewModel::toggleDynamicArtworkColors,
                                isBackupBusy = isBackupBusy,
                                onExportBackup = { exportBackupLauncher.launch(viewModel.suggestBackupFileName()) },
                                onImportBackup = {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                autoCheckUpdatesEnabled = updateUiState.autoCheckEnabled,
                                isCheckingUpdates = updateUiState.isChecking,
                                updateStatusSubtitle = updateUiState.lastStatusMessage,
                                githubRepoConfigured = updateUiState.githubRepoUrl.isNotBlank(),
                                enableGithubUpdater = BuildConfig.ENABLE_GITHUB_UPDATER,
                                onCheckUpdatesNow = { viewModel.checkForUpdates(manual = true) },
                                onToggleAutoCheckUpdates = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !viewModel.hasNotificationPermission()) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.setAutoUpdateCheckEnabled(enabled)
                                },
                                onConfigureGithubRepo = viewModel::requestConfigureGithubRepo,
                                onOpenBatchAutoTag = {
                                    viewModel.openBatchAutoTag(uiState.allTracks, onlyMissingByDefault = true)
                                },
                                onOpenBatchLyrics = {
                                    viewModel.openBatchLyrics(uiState.allTracks)
                                },
                                replayGainCachedCount = replayGainScanState.cachedTracksCount,
                                onOpenReplayGainScanner = viewModel::openReplayGainScanner,
                                deepSeekApiKey = deepSeekApiKey,
                                deepLApiKey = deepLApiKey,
                                fetchArtistInfoEnabled = fetchArtistInfoEnabled,
                                onToggleFetchArtistInfo = viewModel::setFetchArtistInfoEnabled,
                                artistInfoScan = artistInfoScan,
                                onStartArtistInfoScan = viewModel::startArtistInfoScan,
                                onCancelArtistInfoScan = viewModel::cancelArtistInfoScan,
                                artistSplitSettings = artistSplitSettings,
                                onUpdateArtistSplitSettings = viewModel::updateArtistSplitSettings,
                                onAddArtistSplitException = viewModel::addArtistSplitException,
                                onRemoveArtistSplitException = viewModel::removeArtistSplitException,
                                autoScanInterval = autoScanInterval,
                                lastLibraryScanAtMs = lastLibraryScanAtMs,
                                onSelectAutoScanInterval = viewModel::setAutoScanInterval,
                                onSaveDeepLApiKey = viewModel::saveDeepLApiKey,
                                deepSeekTestState = deepSeekTestState,
                                onSaveDeepSeekApiKey = viewModel::saveDeepSeekApiKey,
                                onTestDeepSeekConnection = viewModel::testDeepSeekConnection,
                                focusTranslatorSection = requestedSettingsTranslatorFocus,
                                onConsumedTranslatorFocus = { requestedSettingsTranslatorFocus = false },
                                visualizerPreferences = visualizerPreferences,
                                onUpdateVisualizerPreferences = viewModel::updateVisualizerPreferences,
                                landscapeLyricsEnabled = landscapeLyricsEnabled,
                                onToggleLandscapeLyrics = viewModel::setLandscapeLyricsEnabled,
                                collectionLayoutPreferences = collectionLayoutPreferences,
                                onUpdateCollectionLayoutPreferences = viewModel::updateCollectionLayoutPreferences,
                                selectedDesignPreset = uiCustomization.designPreset,
                                onSelectDesignPreset = { preset ->
                                    viewModel.updateUiCustomization(preset.applyTo(uiCustomization))
                                }
                            )
                        }

                        composable<Route.Albums> {
                            AlbumsScreen(
                                albums = uiState.albums,
                                artists = uiState.artists,
                                artistPhotos = artistPhotos,
                                onArtistClick = { artist -> navController.navigate(Route.ArtistDetail(artist.artistName)) },
                                genres = uiState.genres,
                                folders = uiState.folders,
                                playbackState = playbackState,
                                onAlbumClick = { album ->
                                    navController.navigate(Route.AlbumDetail(album.albumName))
                                },
                                onPlayTracksWithContext = { tracks, index, categoryContext ->
                                    ensureNotificationPermissionForPlayback()
                                    viewModel.playTracks(
                                        tracks,
                                        index,
                                        shuffle = false,
                                        categoryContext = categoryContext
                                    )
                                },
                                onShuffleTracksWithContext = { tracks, categoryContext ->
                                    ensureNotificationPermissionForPlayback()
                                    val randomStart = tracks.indices.randomOrNull() ?: 0
                                    viewModel.playTracks(
                                        tracks,
                                        randomStart,
                                        shuffle = true,
                                        categoryContext = categoryContext
                                    )
                                },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::enqueueTrack,
                                onAddToPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowLyrics = { track -> openLyricsForTrack(track, false) },
                                onEditTags = openTagEditorForTrack,
                                onShowMetadata = openMetadataForTrack,
                                onEditAlbumMetadata = { album ->
                                    albumCoverUri = null
                                    albumMetadataEditor = album
                                },
                                onDeleteTrack = { track -> singleTrackPendingDeleteConfirm = track },
                                onToggleFolderExclude = viewModel::toggleFolderExclusion,
                                onOpenGlobalSearch = viewModel::openGlobalSearch,
                                onOpenSettings = {
                                    viewModel.closeGlobalSearch()
                                    navController.navigate(Route.Settings) {
                                        launchSingleTop = true
                                    }
                                },
                                collectionLayout = collectionLayoutPreferences,
                                bottomContentPadding = bottomContentPadding
                            )
                        }

                        composable<Route.AlbumDetail> { entry ->
                            val detail = entry.toRoute<Route.AlbumDetail>()
                            val artistTrackIds = uiState.artists.firstOrNull {
                                it.artistName.equals(detail.artistName, ignoreCase = true)
                            }?.tracks?.mapTo(HashSet()) { it.id }.orEmpty()
                            val albumCandidates = uiState.albums.filter { it.albumName == detail.albumName }
                            val album = if (detail.artistName.isNullOrBlank()) {
                                albumCandidates.firstOrNull()
                            } else {
                                albumCandidates.firstOrNull { candidate ->
                                    candidate.artist.equals(detail.artistName, ignoreCase = true) ||
                                        candidate.tracks.any { track ->
                                            track.id in artistTrackIds ||
                                            track.artist.equals(detail.artistName, ignoreCase = true) ||
                                                track.albumArtist.equals(detail.artistName, ignoreCase = true)
                                        }
                                } ?: albumCandidates.firstOrNull()
                            }
                            val albumScope = if (detail.artistName.isNullOrBlank()) {
                                albumPlaybackCategories
                            } else {
                                albumPlaybackCategories.filter { category ->
                                    category.tracks.any { track ->
                                        track.id in artistTrackIds ||
                                        track.artist.equals(detail.artistName, ignoreCase = true) ||
                                            track.albumArtist.equals(detail.artistName, ignoreCase = true)
                                    }
                                }
                            }
                            val albumContext = album?.let { selectedAlbum ->
                                createPlaybackCategoryContext(
                                    type = if (detail.artistName.isNullOrBlank()) PlaybackCategoryType.ALBUM
                                    else PlaybackCategoryType.ARTIST_ALBUM,
                                    categories = albumScope,
                                    selectedTracks = selectedAlbum.tracks,
                                    preferredCategoryId = if (selectedAlbum.albumId > 0L) {
                                        "album:${selectedAlbum.albumId}:${selectedAlbum.albumName}"
                                    } else {
                                        "album:${selectedAlbum.artist}:${selectedAlbum.albumName}"
                                    }
                                )
                            }
                            AlbumDetailScreen(
                                album = album,
                                playbackState = playbackState,
                                onBack = safePopBackStack,
                                playbackContext = albumContext,
                                onPlayTrack = { tracks, index, categoryContext ->
                                    ensureNotificationPermissionForPlayback()
                                    viewModel.playTracks(
                                        tracks,
                                        index,
                                        shuffle = false,
                                        categoryContext = categoryContext
                                    )
                                },
                                onShuffleAlbum = { tracks, categoryContext ->
                                    ensureNotificationPermissionForPlayback()
                                    val randomStart = tracks.indices.randomOrNull() ?: 0
                                    viewModel.playTracks(
                                        tracks,
                                        randomStart,
                                        shuffle = true,
                                        categoryContext = categoryContext
                                    )
                                },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::enqueueTrack,
                                onAddToPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                                bottomContentPadding = bottomContentPadding,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowLyrics = { track -> openLyricsForTrack(track, false) },
                                onEditTags = openTagEditorForTrack,
                                onShowMetadata = openMetadataForTrack,
                                onEditAlbumMetadata = { editedAlbum ->
                                    albumCoverUri = null
                                    albumMetadataEditor = editedAlbum
                                },
                                onDeleteTrack = { track -> singleTrackPendingDeleteConfirm = track }
                            )
                        }

                        composable<Route.ArtistDetail> { entry ->
                            val detail = entry.toRoute<Route.ArtistDetail>()
                            val normalizedName = detail.artistName.trim()
                            val matchedArtist = remember(uiState.artists, uiState.allTracks, normalizedName) {
                                uiState.artists.find { it.artistName == detail.artistName }
                                    ?: uiState.artists.find { it.artistName.trim().equals(normalizedName, ignoreCase = true) }
                                    ?: run {
                                        val fallbackTracks = uiState.allTracks.filter { track ->
                                            track.artist.trim().equals(normalizedName, ignoreCase = true) ||
                                                track.albumArtist.trim().equals(normalizedName, ignoreCase = true)
                                        }
                                        if (fallbackTracks.isNotEmpty()) {
                                            ArtistGroup(
                                                artistName = detail.artistName,
                                                albumCount = fallbackTracks.map { it.album.trim() }.filter { it.isNotEmpty() }.distinct().size,
                                                tracks = fallbackTracks,
                                                albumArtUri = fallbackTracks.firstNotNullOfOrNull { it.albumArtUri },
                                                totalDurationMs = fallbackTracks.sumOf { it.durationMs.coerceAtLeast(0L) }
                                            )
                                        } else {
                                            null
                                        }
                                    }
                            }
                            val artistAlbums = remember(uiState.albums, matchedArtist, normalizedName) {
                                val trackAlbumNames = matchedArtist?.tracks
                                    ?.map { it.album.trim().lowercase() }
                                    ?.filter { it.isNotEmpty() }
                                    ?.toSet()
                                    ?: emptySet()
                                uiState.albums.filter { album ->
                                    album.artist.trim().equals(normalizedName, ignoreCase = true) ||
                                        album.albumName.trim().lowercase() in trackAlbumNames
                                }
                            }
                            ArtistDetailScreen(
                                artist = matchedArtist,
                                fallbackArtistName = detail.artistName,
                                artistAlbums = artistAlbums,
                                artistInfoState = artistInfoState,
                                fetchArtistInfoEnabled = fetchArtistInfoEnabled,
                                onLoadArtistInfo = { viewModel.loadArtistInfo(it) },
                                onRetryArtistInfo = { viewModel.loadArtistInfo(it, forceRefresh = true) },
                                albumSortOrder = collectionLayoutPreferences.artistAlbumSortOrder,
                                onAlbumSortOrderChange = { order ->
                                    viewModel.updateCollectionLayoutPreferences(
                                        collectionLayoutPreferences.copy(artistAlbumSortOrder = order)
                                    )
                                },
                                playbackState = playbackState,
                                onBack = safePopBackStack,
                                onAlbumClick = { album ->
                                    navController.navigate(Route.AlbumDetail(album.albumName, normalizedName))
                                },
                                onPlayTrackWithContext = { tracks, index, categoryContext ->
                                    ensureNotificationPermissionForPlayback()
                                    viewModel.playTracks(
                                        tracks,
                                        index,
                                        shuffle = false,
                                        categoryContext = categoryContext
                                    )
                                },
                                onShuffleArtistWithContext = { tracks, categoryContext ->
                                    ensureNotificationPermissionForPlayback()
                                    val randomStart = tracks.indices.randomOrNull() ?: 0
                                    viewModel.playTracks(
                                        tracks,
                                        randomStart,
                                        shuffle = true,
                                        categoryContext = categoryContext
                                    )
                                },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::enqueueTrack,
                                onAddToPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                                bottomContentPadding = bottomContentPadding,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowLyrics = { track -> openLyricsForTrack(track, false) },
                                onEditTags = openTagEditorForTrack,
                                onShowMetadata = openMetadataForTrack,
                                onDeleteTrack = { track -> singleTrackPendingDeleteConfirm = track }
                            )
                        }

                        composable<Route.Playlists> {
                            PlaylistsScreen(
                                playlists = uiState.playlists,
                                favoriteCount = uiState.favoriteTracks.size,
                                recentCount = uiState.recentTracks.size,
                                onCreatePlaylist = {
                                    pendingTracksForNewPlaylist = emptyList()
                                    showCreatePlaylistDialog = true
                                },
                                onImportM3u = {
                                    importM3uLauncher.launch(
                                        arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/vnd.apple.mpegurl", "*/*")
                                    )
                                },
                                onOpenGlobalSearch = viewModel::openGlobalSearch,
                                onSmartPlaylistClick = { smartType ->
                                    navController.navigate(Route.SmartPlaylistDetail(smartType.name))
                                },
                                onPlaylistClick = { playlist ->
                                    navController.navigate(Route.PlaylistDetail(playlist.id))
                                },
                                bottomContentPadding = bottomContentPadding
                            )
                        }

                        composable<Route.SmartPlaylistDetail> { entry ->
                            val detail = entry.toRoute<Route.SmartPlaylistDetail>()
                            val type = SmartPlaylistType.entries.firstOrNull { it.name == detail.typeName }
                                ?: SmartPlaylistType.FAVORITES
                            val tracks = when (type) {
                                SmartPlaylistType.FAVORITES -> uiState.favoriteTracks
                                SmartPlaylistType.RECENTLY_ADDED -> uiState.recentTracks
                            }
                            val smartPlaylistContext = createPlaybackCategoryContext(
                                type = PlaybackCategoryType.PLAYLIST,
                                categories = listOf(
                                    PlaybackCategory("smart:${type.name}", context.getString(type.titleRes), tracks)
                                ),
                                selectedTracks = tracks,
                                preferredCategoryId = "smart:${type.name}"
                            )
                            SmartPlaylistDetailScreen(
                                type = type,
                                tracks = tracks,
                                playbackState = playbackState,
                                onBack = safePopBackStack,
                                onPlayTracks = { list, index ->
                                    ensureNotificationPermissionForPlayback()
                                    viewModel.playTracks(
                                        list,
                                        index,
                                        shuffle = false,
                                        categoryContext = smartPlaylistContext
                                    )
                                },
                                onShuffleTracks = { list ->
                                    ensureNotificationPermissionForPlayback()
                                    val randomStart = list.indices.randomOrNull() ?: 0
                                    viewModel.playTracks(
                                        list,
                                        randomStart,
                                        shuffle = true,
                                        categoryContext = smartPlaylistContext
                                    )
                                },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::enqueueTrack,
                                onAddToOtherPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowLyrics = { track -> openLyricsForTrack(track, false) },
                                onEditTags = openTagEditorForTrack,
                                onShowMetadata = openMetadataForTrack,
                                bottomContentPadding = bottomContentPadding,
                                onDeleteTrack = { track -> singleTrackPendingDeleteConfirm = track }
                            )
                        }

                        composable<Route.PlaylistDetail> { entry ->
                            val detail = entry.toRoute<Route.PlaylistDetail>()
                            val playlist = uiState.playlists.find { it.id == detail.playlistId }
                            val playlistCategories = remember(uiState.playlists) {
                                uiState.playlists.map { item ->
                                    PlaybackCategory(
                                        id = "playlist:${item.id}",
                                        title = item.name,
                                        tracks = item.tracks
                                    )
                                }
                            }
                            val playlistContext = playlist?.let { selectedPlaylist ->
                                createPlaybackCategoryContext(
                                    type = PlaybackCategoryType.PLAYLIST,
                                    categories = playlistCategories,
                                    selectedTracks = selectedPlaylist.tracks,
                                    preferredCategoryId = "playlist:${selectedPlaylist.id}"
                                )
                            }
                            PlaylistDetailScreen(
                                playlist = playlist,
                                allTracks = uiState.allTracks,
                                playbackState = playbackState,
                                onBack = safePopBackStack,
                                onPlayTracks = { tracks, index ->
                                    ensureNotificationPermissionForPlayback()
                                    viewModel.playTracks(
                                        tracks,
                                        index,
                                        shuffle = false,
                                        categoryContext = playlistContext
                                    )
                                },
                                onShuffleTracks = { tracks ->
                                    ensureNotificationPermissionForPlayback()
                                    val randomStart = tracks.indices.randomOrNull() ?: 0
                                    viewModel.playTracks(
                                        tracks,
                                        randomStart,
                                        shuffle = true,
                                        categoryContext = playlistContext
                                    )
                                },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::enqueueTrack,
                                onAddToOtherPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                                onAddSelectedTracks = viewModel::addTracksToPlaylist,
                                onRemoveTrack = viewModel::removeTrackFromPlaylist,
                                onMoveTrack = viewModel::moveTrackInPlaylist,
                                onUpdatePlaylist = viewModel::updatePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onExportM3u = { target ->
                                    pendingExportPlaylist = target
                                    val safeFileName = target.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                    exportM3uLauncher.launch("$safeFileName.m3u")
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowLyrics = { track -> openLyricsForTrack(track, false) },
                                onEditTags = openTagEditorForTrack,
                                bottomContentPadding = bottomContentPadding,
                                onShowMetadata = openMetadataForTrack,
                                onRemoveTracks = viewModel::removeTracksFromPlaylist,
                                onAddTracksToOtherPlaylist = { tracks -> tracksToAddToPlaylist = tracks },
                                onDeleteTrack = { track -> singleTrackPendingDeleteConfirm = track }
                            )
                        }

                        composable<Route.Statistics> {
                            StatisticsScreen(
                                allTracks = uiState.allTracks,
                                favoriteTracks = uiState.favoriteTracks,
                                playHistory = playHistory,
                                playbackState = playbackState,
                                onPlayTracks = { tracks, index ->
                                    ensureNotificationPermissionForPlayback()
                                    viewModel.playTracks(tracks, index, shuffle = false)
                                },
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::enqueueTrack,
                                onAddToPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowLyrics = { track -> openLyricsForTrack(track, false) },
                                onEditTags = openTagEditorForTrack,
                                onShowMetadata = openMetadataForTrack,
                                onClearHistory = viewModel::clearPlayHistory,
                                bottomContentPadding = bottomContentPadding
                            )
                        }

                        composable<Route.NowPlaying> {
                            NowPlayingScreen(
                                playbackState = playbackState,
                                audioSettings = audioSettings,
                                onCollapse = safePopBackStack,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSeekTo = viewModel::seekTo,
                                onSeekBackward = { viewModel.seekBackward() },
                                onSeekForward = { viewModel.seekForward() },
                                onSkipPrevious = viewModel::skipPrevious,
                                onSkipNext = viewModel::skipNext,
                                onSkipCategory = viewModel::skipCategory,
                                onSetShuffleMode = viewModel::setShuffleMode,
                                onCycleRepeat = viewModel::cycleRepeatMode,
                                onOpenQueue = { showQueueSheet = true },
                                onAddToPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenEqualizer = { showEqualizerSheet = true },
                                onOpenSleepTimer = { showSleepTimerSheet = true },
                                onShowLyrics = { track -> openLyricsForTrack(track, false) },
                                onEditTags = openTagEditorForTrack,
                                onShowMetadata = openMetadataForTrack,
                                onOpenAlbum = { albumName ->
                                    safePopBackStack()
                                    val artistName = if (
                                        playbackState.activeCategoryType == PlaybackCategoryType.ARTIST_ALBUM
                                    ) {
                                        playbackState.currentTrack?.let { track ->
                                            track.albumArtist.takeIf(String::isNotBlank) ?: track.artist
                                        }
                                    } else null
                                    navController.navigate(Route.AlbumDetail(albumName, artistName))
                                },
                                onOpenArtist = { artistName ->
                                    safePopBackStack()
                                    navController.navigate(Route.ArtistDetail(artistName))
                                },
                                livePositionFlow = viewModel.playbackPosition,
                                sleepTimerRemainingFlow = viewModel.sleepTimerRemainingMs,
                                stopAfterCurrentFlow = viewModel.stopAfterCurrentTrack,
                                currentTrackLyrics = nowPlayingLiveLyrics,
                                onQuickTranslateLyrics = { track -> openLyricsForTrack(track, true) },
                                onShareLyricsSnippet = { track ->
                                    openShareSnippet(
                                        track,
                                        nowPlayingLiveLyrics,
                                        null,
                                        false,
                                        viewModel.playbackPosition.value.positionMs
                                    )
                                },
                                onOpenYtMusicTab = { tab ->
                                    openLyricsTranslateOnStart = false
                                    activeNowPlayingTabName = tab.name
                                },
                                isCoveredByOverlay = activeNowPlayingTab != null ||
                                    lyricsTargetTrackId != null ||
                                    showQueueSheet ||
                                    showEqualizerSheet ||
                                    showAppearanceSheet ||
                                    tagEditorTargetTrackId != null ||
                                    metadataTargetTrackId != null ||
                                    shareSnippetTargetTrackId != null,
                                visualizerPreferences = visualizerPreferences
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isGlobalSearchOpen && isMainTab,
                        enter = fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                            slideInVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { -it / 6 },
                        exit = fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                            slideOutVertically(animationSpec = tween(180, easing = FastOutSlowInEasing)) { -it / 6 },
                        modifier = Modifier
                            .fillMaxSize()
                            .let { if (!isNowPlaying) it.widthIn(max = 960.dp) else it }
                    ) {
                        GlobalSearchOverlay(
                            uiState = uiState,
                            currentTrackId = playbackState.currentTrack?.id,
                            isPlaying = playbackState.isPlaying,
                            bottomContentPadding = bottomContentPadding,
                            onQueryChange = viewModel::onSearchQueryChange,
                            onClose = viewModel::closeGlobalSearch,
                            onPlayTrack = { tracks, index ->
                                ensureNotificationPermissionForPlayback()
                                viewModel.playTracks(tracks, index, shuffle = false)
                            },
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::enqueueTrack,
                            onAddToPlaylist = { track -> tracksToAddToPlaylist = listOf(track) },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onShowLyrics = { track -> openLyricsForTrack(track, false) },
                            onEditTags = openTagEditorForTrack,
                            onShowMetadata = openMetadataForTrack,
                            onOpenAlbum = { albumName ->
                                viewModel.closeGlobalSearch()
                                navController.navigate(Route.AlbumDetail(albumName))
                            },
                            onOpenArtist = { artistName ->
                                viewModel.closeGlobalSearch()
                                navController.navigate(Route.ArtistDetail(artistName))
                            },
                            onOpenPlaylist = { playlistId ->
                                viewModel.closeGlobalSearch()
                                navController.navigate(Route.PlaylistDetail(playlistId))
                            },
                            onDeleteTrack = { track -> singleTrackPendingDeleteConfirm = track }
                        )
                    }

                    if (showFloatingOverlay) {
                        SonoraBottomChrome(
                            bottomChromeStyle = bottomChromeStyle,
                            designPreset = designPreset,
                            designTokens = designTokens,
                            showBottomNav = showBottomNav,
                            isWideScreen = isWideScreen,
                            isSettings = isSettings,
                            hasCurrentTrack = hasCurrentTrack,
                            activePlayer = activePlayer,
                            playbackState = playbackState,
                            livePositionFlow = viewModel.playbackPosition,
                            accentOverride = dynamicBottomBarAccent,
                            visibleNavDestinations = visibleNavDestinations,
                            currentDestination = currentDestination,
                            onOpenNowPlaying = openNowPlaying,
                            onSkipNext = viewModel::skipNext,
                            onSkipPrevious = viewModel::skipPrevious,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onNavigateDestination = onNavigateDestination,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        // YT Music-style 3-tab full-screen overlay (Cola, Letras, Info) anchored to Now Playing
        AnimatedVisibility(
            visible = activeNowPlayingTab != null && playbackState.currentTrack != null && isNowPlaying,
            enter = slideInVertically(animationSpec = tween(260, easing = FastOutSlowInEasing)) { it } +
                fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(animationSpec = tween(240, easing = FastOutSlowInEasing)) { it } +
                fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize()
        ) {
            val target = playbackState.currentTrack
            if (target != null) {
                val translatedForTarget = (lyricsTranslationState as? LyricsTranslationUiState.Success)
                    ?.takeIf { it.trackId == target.id }
                    ?.translatedLyrics
                NowPlayingTabsOverlay(
                    track = target,
                    activeTab = activeNowPlayingTab ?: lastNowPlayingTab,
                    onSelectTab = { activeNowPlayingTabName = it.name },
                    onCollapse = { activeNowPlayingTabName = null },
                    playbackState = playbackState,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSelectQueueIndex = viewModel::skipToQueueIndex,
                    onRemoveQueueIndex = viewModel::removeFromQueue,
                    onMoveQueueItem = viewModel::moveQueueItem,
                    lyrics = loadedLyrics,
                    isLoadingLyrics = isLoadingLyrics,
                    onSeekTo = viewModel::seekTo,
                    onPickLrcFile = {
                        pickLrcFileLauncher.launch(arrayOf("text/plain", "application/octet-stream", "*/*"))
                    },
                    metadata = loadedTrackMetadata,
                    isLoadingMetadata = isLoadingMetadata,
                    dynamicArtworkColorsEnabled = audioSettings.dynamicArtworkColors,
                    dynamicAccentColor = dynamicBottomBarAccent,
                    onClearSavedLyrics = {
                        coroutineScope.launch {
                            isLoadingLyrics = true
                            loadedLyrics = viewModel.clearSavedLyrics(target)
                            isLoadingLyrics = false
                        }
                    },
                    onSearchOnlineLyrics = { customQuery ->
                        viewModel.searchOnlineLyrics(target, customQuery)
                    },
                    onSaveOnlineLyrics = { candidate ->
                        isLoadingLyrics = true
                        val saved = viewModel.saveDownloadedLyrics(target, candidate)
                        if (saved != null) {
                            loadedLyrics = saved
                        }
                        isLoadingLyrics = false
                    },
                    onOpenLyricsify = { query ->
                        val url = LrcLibLyricsFetcher.buildLyricsifySearchUrl(query)
                        val opened = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.isSuccess
                        if (!opened) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.label_no_browser_lyricsify))
                            }
                        }
                    },
                    translationState = lyricsTranslationState,
                    selectedEngine = preferredTranslationEngine,
                    onSelectEngine = viewModel::setPreferredTranslationEngine,
                    onTranslateLyrics = { lyricsData, targetLanguage, engine ->
                        viewModel.translateLyrics(target, lyricsData, targetLanguage, engine)
                    },
                    onSaveManualTranslation = { lyricsData, pastedText, targetLanguage ->
                        viewModel.saveManualLyricsTranslation(target, lyricsData, pastedText, targetLanguage)
                    },
                    onClearSavedTranslation = {
                        viewModel.clearSavedLyricsTranslation(target)
                    },
                    onOpenHumanTranslationSite = { url, siteName ->
                        val opened = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.isSuccess
                        if (!opened) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.label_no_browser_site, siteName))
                            }
                        }
                    },
                    onAdjustOffset = { deltaMs ->
                        val current = loadedLyrics ?: return@NowPlayingTabsOverlay
                        coroutineScope.launch {
                            loadedLyrics = viewModel.adjustLyricsOffset(target, current, deltaMs)
                        }
                    },
                    onResetOffset = {
                        val current = loadedLyrics ?: return@NowPlayingTabsOverlay
                        coroutineScope.launch {
                            loadedLyrics = viewModel.resetLyricsOffset(target, current)
                        }
                    },
                    onExportSaveLrc = { includeTrans ->
                        val current = loadedLyrics ?: return@NowPlayingTabsOverlay
                        pendingExportLrcContent = viewModel.buildExportableLrcContent(
                            track = target,
                            lyrics = current,
                            translatedLyrics = translatedForTarget,
                            includeTranslation = includeTrans
                        )
                        exportLrcLauncher.launch(viewModel.suggestLrcFileName(target))
                    },
                    onExportShareLrc = { includeTrans ->
                        val current = loadedLyrics ?: return@NowPlayingTabsOverlay
                        val content = viewModel.buildExportableLrcContent(
                            track = target,
                            lyrics = current,
                            translatedLyrics = translatedForTarget,
                            includeTranslation = includeTrans
                        )
                        coroutineScope.launch {
                            val shareUri = viewModel.createShareableLrcUri(target, content)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                if (shareUri != null) {
                                    type = "application/octet-stream"
                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                } else {
                                    type = "text/plain"
                                }
                                putExtra(Intent.EXTRA_SUBJECT, "${target.artist} - ${target.title}.lrc")
                                putExtra(Intent.EXTRA_TEXT, content)
                            }
                            val opened = runCatching {
                                context.startActivity(
                                    Intent.createChooser(shareIntent, context.getString(R.string.action_share_lrc_file))
                                )
                            }.isSuccess
                            if (!opened) {
                                snackbarHostState.showSnackbar(context.getString(R.string.label_no_lrc_share_app))
                            }
                        }
                    },
                    livePositionFlow = viewModel.playbackPosition,
                    onShareSnippet = { includeTrans ->
                        openShareSnippet(
                            target,
                            loadedLyrics,
                            translatedForTarget,
                            includeTrans,
                            viewModel.playbackPosition.value.positionMs
                        )
                    },
                    hasDeepSeekApiKey = deepSeekApiKey.isNotBlank(),
                    onOpenTranslatorSettings = {
                        openLyricsTranslateOnStart = false
                        activeNowPlayingTabName = null
                        viewModel.resetLyricsTranslation()
                        safePopBackStack()
                        requestedSettingsTranslatorFocus = true
                        navController.navigate(Route.Settings) {
                            launchSingleTop = true
                        }
                    },
                    openTranslateMenuOnStart = openLyricsTranslateOnStart,
                    onEditTags = openTagEditorForTrack,
                    onOpenAlbum = { albumName ->
                        activeNowPlayingTabName = null
                        safePopBackStack()
                        val artistName = if (
                            playbackState.activeCategoryType == PlaybackCategoryType.ARTIST_ALBUM
                        ) {
                            target.albumArtist.takeIf(String::isNotBlank) ?: target.artist
                        } else null
                        navController.navigate(Route.AlbumDetail(albumName, artistName))
                    },
                    onOpenArtist = { artistName ->
                        activeNowPlayingTabName = null
                        safePopBackStack()
                        navController.navigate(Route.ArtistDetail(artistName))
                    },
                    onLoadRawLyrics = { viewModel.loadRawLyricsForEditor(target) },
                    onSaveEditedLyrics = { raw ->
                        val saved = viewModel.saveEditedLyrics(target, raw)
                        if (saved != null) {
                            loadedLyrics = saved
                        }
                    },
                    onForceReloadLyrics = {
                        isLoadingLyrics = true
                        loadedLyrics = viewModel.forceReloadLyrics(target)
                        isLoadingLyrics = false
                    },
                    landscapeLyricsEnabled = landscapeLyricsEnabled
                )
            }
        }

        // Full-screen Immersive Synced & Embedded Lyrics overlay (Spotify style)
        AnimatedVisibility(
            visible = lyricsTargetTrack != null,
            enter = slideInVertically(animationSpec = tween(280, easing = FastOutSlowInEasing)) { it } +
                fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(animationSpec = tween(260, easing = FastOutSlowInEasing)) { it } +
                fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize()
        ) {
            val target = lyricsTargetTrack ?: lastLyricsTrack
            if (target != null) {
                val isCurrentTrack = playbackState.currentTrack?.id == target.id
                val translatedForTarget = (lyricsTranslationState as? LyricsTranslationUiState.Success)
                    ?.takeIf { it.trackId == target.id }
                    ?.translatedLyrics
                LyricsBottomSheet(
                    track = target,
                    lyrics = loadedLyrics,
                    isLoading = isLoadingLyrics,
                    positionMs = if (isCurrentTrack) playbackState.positionMs else 0L,
                    onSeekTo = { targetMs ->
                        if (isCurrentTrack) {
                            viewModel.seekTo(targetMs)
                        }
                    },
                    onPickLrcFile = {
                        pickLrcFileLauncher.launch(arrayOf("text/plain", "application/octet-stream", "*/*"))
                    },
                    onDismiss = {
                        openLyricsTranslateOnStart = false
                        lyricsTargetTrackId = null
                        viewModel.resetLyricsTranslation()
                    },
                    onClearSavedLyrics = {
                        coroutineScope.launch {
                            isLoadingLyrics = true
                            loadedLyrics = viewModel.clearSavedLyrics(target)
                            isLoadingLyrics = false
                        }
                    },
                    onSearchOnlineLyrics = { customQuery ->
                        viewModel.searchOnlineLyrics(target, customQuery)
                    },
                    onSaveOnlineLyrics = { candidate ->
                        isLoadingLyrics = true
                        val saved = viewModel.saveDownloadedLyrics(target, candidate)
                        if (saved != null) {
                            loadedLyrics = saved
                        }
                        isLoadingLyrics = false
                    },
                    onOpenLyricsify = { query ->
                        val url = LrcLibLyricsFetcher.buildLyricsifySearchUrl(query)
                        val opened = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.isSuccess
                        if (!opened) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.label_no_browser_lyricsify))
                            }
                        }
                    },
                    translationState = lyricsTranslationState,
                    selectedEngine = preferredTranslationEngine,
                    onSelectEngine = viewModel::setPreferredTranslationEngine,
                    onTranslateLyrics = { lyricsData, targetLanguage, engine ->
                        viewModel.translateLyrics(target, lyricsData, targetLanguage, engine)
                    },
                    onSaveManualTranslation = { lyricsData, pastedText, targetLanguage ->
                        viewModel.saveManualLyricsTranslation(target, lyricsData, pastedText, targetLanguage)
                    },
                    onClearSavedTranslation = {
                        viewModel.clearSavedLyricsTranslation(target)
                    },
                    onOpenHumanTranslationSite = { url, siteName ->
                        val opened = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.isSuccess
                        if (!opened) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.label_no_browser_site, siteName))
                            }
                        }
                    },
                    durationMs = if (isCurrentTrack && playbackState.durationMs > 0L) {
                        playbackState.durationMs
                    } else {
                        target.durationMs
                    },
                    isPlaying = isCurrentTrack && playbackState.isPlaying,
                    onTogglePlayPause = if (isCurrentTrack) {
                        viewModel::togglePlayPause
                    } else null,
                    dynamicArtworkColorsEnabled = audioSettings.dynamicArtworkColors,
                    dynamicAccentColor = if (isCurrentTrack) dynamicBottomBarAccent else null,
                    onAdjustOffset = { deltaMs ->
                        val current = loadedLyrics ?: return@LyricsBottomSheet
                        coroutineScope.launch {
                            loadedLyrics = viewModel.adjustLyricsOffset(target, current, deltaMs)
                        }
                    },
                    onResetOffset = {
                        val current = loadedLyrics ?: return@LyricsBottomSheet
                        coroutineScope.launch {
                            loadedLyrics = viewModel.resetLyricsOffset(target, current)
                        }
                    },
                    onExportSaveLrc = { includeTrans ->
                        val current = loadedLyrics ?: return@LyricsBottomSheet
                        pendingExportLrcContent = viewModel.buildExportableLrcContent(
                            track = target,
                            lyrics = current,
                            translatedLyrics = translatedForTarget,
                            includeTranslation = includeTrans
                        )
                        exportLrcLauncher.launch(viewModel.suggestLrcFileName(target))
                    },
                    onExportShareLrc = { includeTrans ->
                        val current = loadedLyrics ?: return@LyricsBottomSheet
                        val content = viewModel.buildExportableLrcContent(
                            track = target,
                            lyrics = current,
                            translatedLyrics = translatedForTarget,
                            includeTranslation = includeTrans
                        )
                        coroutineScope.launch {
                            val shareUri = viewModel.createShareableLrcUri(target, content)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                if (shareUri != null) {
                                    type = "application/octet-stream"
                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                } else {
                                    type = "text/plain"
                                }
                                putExtra(Intent.EXTRA_SUBJECT, "${target.artist} - ${target.title}.lrc")
                                putExtra(Intent.EXTRA_TEXT, content)
                            }
                            val opened = runCatching {
                                context.startActivity(
                                    Intent.createChooser(shareIntent, context.getString(R.string.action_share_lrc_file))
                                )
                            }.isSuccess
                            if (!opened) {
                                snackbarHostState.showSnackbar(context.getString(R.string.label_no_lrc_share_app))
                            }
                        }
                    },
                    livePositionFlow = if (isCurrentTrack) viewModel.playbackPosition else null,
                    onShareSnippet = { includeTrans ->
                        val initialPos = if (isCurrentTrack) {
                            viewModel.playbackPosition.value.positionMs
                        } else {
                            0L
                        }
                        openShareSnippet(
                            target,
                            loadedLyrics,
                            translatedForTarget,
                            includeTrans,
                            initialPos
                        )
                    },
                    hasDeepSeekApiKey = deepSeekApiKey.isNotBlank(),
                    onOpenTranslatorSettings = {
                        openLyricsTranslateOnStart = false
                        lyricsTargetTrackId = null
                        viewModel.resetLyricsTranslation()
                        requestedSettingsTranslatorFocus = true
                        navController.navigate(Route.Settings) {
                            launchSingleTop = true
                        }
                    },
                    openTranslateMenuOnStart = openLyricsTranslateOnStart,
                    onLoadRawLyrics = { viewModel.loadRawLyricsForEditor(target) },
                    onSaveEditedLyrics = { raw ->
                        val saved = viewModel.saveEditedLyrics(target, raw)
                        if (saved != null) {
                            loadedLyrics = saved
                        }
                    },
                    onForceReloadLyrics = {
                        isLoadingLyrics = true
                        loadedLyrics = viewModel.forceReloadLyrics(target)
                        isLoadingLyrics = false
                    },
                    landscapeLyricsEnabled = landscapeLyricsEnabled
                )
            }
        }

        // Fixed full-screen Queue overlay
        if (showQueueSheet) {
            QueueBottomSheet(
                playbackState = playbackState,
                onDismiss = { showQueueSheet = false },
                onSelectIndex = viewModel::skipToQueueIndex,
                onRemoveIndex = viewModel::removeFromQueue,
                onMoveItem = viewModel::moveQueueItem
            )
        }

        // Fixed full-screen Track & Album Metadata overlay
        metadataTargetTrack?.let { target ->
            TrackMetadataBottomSheet(
                track = target,
                metadata = loadedTrackMetadata,
                isLoading = isLoadingMetadata,
                onDismiss = { metadataTargetTrackId = null }
            )
        }

        // Fixed full-screen Equalizer & DSP Audio Settings overlay
        if (showEqualizerSheet) {
            EqualizerAndDspSheet(
                settings = audioSettings,
                bands = eqBands,
                onUpdateSettings = { viewModel.updateAudioSettings(it, immediate = true) },
                onUpdateSettingsThrottled = { updated, immediate ->
                    viewModel.updateAudioSettings(updated, immediate = immediate)
                },
                customProfiles = customEqProfiles,
                onSaveCustomProfile = viewModel::saveCustomEqProfile,
                onRenameCustomProfile = viewModel::renameCustomEqProfile,
                onDeleteCustomProfile = viewModel::deleteCustomEqProfile,
                onDismiss = { showEqualizerSheet = false },
                onImportAutoEqTxt = {
                    importAutoEqTxtLauncher.launch(arrayOf("text/plain", "application/octet-stream", "*/*"))
                }
            )
        }

        // Fixed full-screen Folders & SD Card Manager overlay
        if (showFoldersSheet) {
            FoldersExclusionSheet(
                folders = uiState.folders,
                onToggleExclude = viewModel::toggleFolderExclusion,
                onDismiss = { showFoldersSheet = false },
                sdCardFolders = uiState.sdCardFolders,
                removingSdFolders = uiState.removingSdFolderUris,
                onAddSdCardFolder = { openSdFolderLauncher.launch(null) },
                onRemoveSdCardFolder = viewModel::removeSdCardFolder
            )
        }

        // Fixed full-screen About & Credits overlay
        if (showCreditsSheet) {
            CreditsBottomSheet(
                onDismiss = { showCreditsSheet = false }
            )
        }

        // Full-screen Appearance & Total Personalization Studio overlay
        if (showAppearanceSheet) {
            AppearanceCustomizationSheet(
                appearance = appearancePreferences,
                onUpdateAppearance = viewModel::updateAppearancePreferences,
                onSelectPreset = { preset -> viewModel.selectThemePreset(preset, systemDark) },
                onResetToDefaults = viewModel::resetAppearanceToDefaults,
                onDismiss = { showAppearanceSheet = false },
                uiCustomization = uiCustomization,
                onUpdateUiCustomization = viewModel::updateUiCustomization,
                onSelectUiThemeMode = { mode -> viewModel.setUiThemeMode(mode, systemDark) },
                onExportThemeJson = { exportThemeJsonLauncher.launch(viewModel.suggestThemeFileName()) },
                onImportThemeJsonFile = {
                    importThemeJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onImportThemeJsonText = viewModel::importThemeJsonText
            )
        }

        // In-app Tag, Filename & Cover Editor overlay (uses zero-permission Photo Picker)
        tagEditorTargetTrack?.let { target ->
            TagEditorBottomSheet(
                track = target,
                pickedArtworkUri = pickedCustomCoverUri,
                onPickCoverImage = {
                    pickCoverImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearCustomCover = { pickedCustomCoverUri = null },
                onSave = { fileNameBase, title, artist, album, albumArtist, genre, year, trackNum, artworkUri ->
                    val request = TrackTagEditRequest(
                        track = target,
                        newFileNameBase = fileNameBase,
                        title = title,
                        artist = artist,
                        album = album,
                        albumArtist = albumArtist,
                        genre = genre,
                        year = year,
                        trackNumber = trackNum,
                        customArtworkUri = artworkUri
                    )
                    coroutineScope.launch {
                        val outcome = viewModel.commitPhysicalTagEdit(request)
                        if (outcome is PhysicalTagEditOutcome.NeedsWritePermission) {
                            pendingTagWriteRequest = request
                            val launched = runCatching {
                                writeTagsLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                            }.isSuccess
                            if (!launched) {
                                pendingTagWriteRequest = null
                                viewModel.notifyMessage(context.getString(R.string.label_write_permission_request_failed))
                            }
                        }
                    }
                },
                onDismiss = {
                    tagEditorTargetTrackId = null
                    pickedCustomCoverUri = null
                },
                onSearchDeezerTags = viewModel::searchDeezerTagSuggestions,
                onResolveDeezerTagSuggestion = viewModel::resolveDeezerTagSuggestion,
                onApplyDeezerArtworkUri = { localUri ->
                    if (!localUri.isNullOrBlank()) {
                        pickedCustomCoverUri = localUri
                    }
                }
            )
        }

        albumMetadataEditor?.let { album ->
            AlbumMetadataEditorDialog(
                album = album,
                pickedCoverUri = albumCoverUri,
                isSaving = albumMetadataSaving,
                onChooseCover = {
                    pickAlbumCoverImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onDismiss = {
                    albumMetadataEditor = null
                    albumCoverUri = null
                },
                onSave = { edit ->
                    requestAlbumMetadataSave(album.tracks, edit)
                }
            )
        }

        if (batchAutoTagState.isVisible) {
            BatchAutoTagSheet(
                uiState = batchAutoTagState,
                onToggleOnlyMissing = viewModel::setBatchAutoTagOnlyMissing,
                onToggleOverwriteArtwork = viewModel::setBatchAutoTagOverwriteArtwork,
                onStart = viewModel::startBatchAutoTag,
                onCancel = viewModel::cancelBatchAutoTag,
                onDismiss = viewModel::dismissBatchAutoTag
            )
        }

        if (batchLyricsState.isVisible) {
            BatchLyricsSheet(
                uiState = batchLyricsState,
                hasDownloadedExportableLyrics = downloadedLrcExportCount > 0,
                onToggleSyncedOnly = viewModel::setBatchLyricsSyncedOnly,
                onToggleOverwrite = viewModel::setBatchLyricsOverwrite,
                onStart = viewModel::startBatchLyrics,
                onCancel = viewModel::cancelBatchLyrics,
                onExportToFolder = { exportBatchLrcFolderLauncher.launch(null) },
                onDismiss = viewModel::dismissBatchLyrics
            )
        }

        if (replayGainScanState.isVisible) {
            ReplayGainScanSheet(
                uiState = replayGainScanState,
                onToggleOnlyMissing = viewModel::setReplayGainScanOnlyMissing,
                onStart = viewModel::startReplayGainScan,
                onCancel = viewModel::cancelReplayGainScan,
                onDismiss = viewModel::dismissReplayGainScan
            )
        }

        // Native 9:16 Video (.mp4) & Image (.png) Lyrics / Snippet Share overlay
        AnimatedVisibility(
            visible = shareSnippetTargetTrack != null,
            enter = slideInVertically(animationSpec = tween(260, easing = FastOutSlowInEasing)) { it } +
                fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(animationSpec = tween(240, easing = FastOutSlowInEasing)) { it } +
                fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize()
        ) {
            val target = shareSnippetTargetTrack ?: lastShareSnippetTrack
            if (target != null) {
                val isCurrentTrack = playbackState.currentTrack?.id == target.id
                val configuration = androidx.compose.ui.platform.LocalConfiguration.current
                val preferLandscapeShare = landscapeLyricsEnabled &&
                    configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                LyricsShareSheet(
                    track = target,
                    lyrics = shareSnippetLyrics,
                    translatedLyrics = shareSnippetTranslatedLyrics,
                    initialPositionMs = shareSnippetInitialPosMs,
                    initialIncludeTranslation = shareSnippetIncludeTranslation,
                    dynamicArtworkColorsEnabled = audioSettings.dynamicArtworkColors,
                    dynamicAccentColor = if (isCurrentTrack) dynamicBottomBarAccent else null,
                    exportState = shareExportState,
                    onStartExport = viewModel::startLyricsShareExport,
                    onCancelExport = viewModel::cancelLyricsShareExport,
                    onExportReady = { ready ->
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = ready.mimeType
                            putExtra(Intent.EXTRA_STREAM, ready.uri)
                            putExtra(Intent.EXTRA_SUBJECT, "${target.artist} - ${target.title}")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                context.getString(R.string.label_shared_from_app, target.title, target.artist)
                            )
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val opened = runCatching {
                            context.startActivity(
                                Intent.createChooser(shareIntent, context.getString(R.string.action_share_snippet))
                            )
                        }.isSuccess
                        if (!opened) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.label_no_file_share_app))
                            }
                        }
                    },
                    onDismiss = {
                        val shouldResume = resumeMainAfterShare
                        resumeMainAfterShare = false
                        shareSnippetTargetTrackId = null
                        shareSnippetLyrics = null
                        shareSnippetTranslatedLyrics = null
                        viewModel.cancelLyricsShareExport()
                        viewModel.restoreMainAfterSharePreview(shouldResume)
                    },
                    isSavingToDevice = isSavingShareClip,
                    savedToDeviceNotice = savedShareClipNotice,
                    onSaveToDevice = viewModel::saveShareClipToDevice,
                    onResetExport = viewModel::resetShareExportState,
                    initialOrientation = if (preferLandscapeShare) {
                        com.example.share.ShareOrientation.LANDSCAPE
                    } else {
                        com.example.share.ShareOrientation.PORTRAIT
                    },
                    initialTemplate = if (preferLandscapeShare) {
                        com.example.share.ShareCardTemplate.LANDSCAPE_PLAYER
                    } else {
                        com.example.share.ShareCardTemplate.LYRICS_MENU
                    }
                )
            }
        }
    }

    // Create playlist dialog
    if (showCreatePlaylistDialog) {
        CreateOrEditPlaylistDialog(
            title = stringResource(R.string.dialog_new_playlist_title),
            confirmLabel = stringResource(R.string.action_create),
            onDismiss = {
                showCreatePlaylistDialog = false
                pendingTracksForNewPlaylist = emptyList()
            },
            onConfirm = { name, description ->
                val initialTracks = pendingTracksForNewPlaylist
                showCreatePlaylistDialog = false
                pendingTracksForNewPlaylist = emptyList()
                viewModel.createPlaylistWithTracks(name, description, initialTracks)
            }
        )
    }

    // Add single or multiple tracks to playlist dialog
    if (tracksToAddToPlaylist.isNotEmpty()) {
        val batch = tracksToAddToPlaylist
        BatchAddToPlaylistBottomSheet(
            tracks = batch,
            playlists = uiState.playlists,
            onDismiss = { tracksToAddToPlaylist = emptyList() },
            onSelectPlaylist = { playlist ->
                tracksToAddToPlaylist = emptyList()
                viewModel.addTracksToPlaylist(playlist.id, playlist.name, batch)
            },
            onCreateNewPlaylist = {
                pendingTracksForNewPlaylist = batch
                tracksToAddToPlaylist = emptyList()
                showCreatePlaylistDialog = true
            }
        )
    }

    // Sleep Timer dialog
    if (showSleepTimerSheet) {
        val remainingMs by viewModel.sleepTimerRemainingMs.collectAsStateWithLifecycle()
        val stopAfterCurrent by viewModel.stopAfterCurrentTrack.collectAsStateWithLifecycle()
        SleepTimerSheet(
            remainingMs = remainingMs,
            stopAfterCurrentTrack = stopAfterCurrent,
            onSelectMinutes = { mins -> viewModel.startSleepTimer(mins, afterCurrentTrack = false) },
            onSelectAfterTrack = { viewModel.startSleepTimer(null, afterCurrentTrack = true) },
            onCancelTimer = viewModel::cancelSleepTimer,
            onDismiss = { showSleepTimerSheet = false }
        )
    }

    // Physical single-track delete confirmation dialog for collection, playlist, & global search views
    singleTrackPendingDeleteConfirm?.let { target ->
        AlertDialog(
            onDismissRequest = { singleTrackPendingDeleteConfirm = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.dialog_delete_device_title)) },
            text = {
                Text(
                    stringResource(R.string.label_delete_device_confirmation, target.title)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        singleTrackPendingDeleteConfirm = null
                        handleBatchDeleteTracks(listOf(target))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_global_single_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { singleTrackPendingDeleteConfirm = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Optional GitHub Repository Configuration Dialog for update checks
    if (BuildConfig.ENABLE_GITHUB_UPDATER && updateUiState.promptConfigureRepo) {
        var repoDraft by remember(updateUiState.githubRepoUrl) {
            mutableStateOf(updateUiState.githubRepoUrl)
        }
        AlertDialog(
            onDismissRequest = viewModel::dismissConfigureGithubRepo,
            icon = {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            },
            title = { Text(stringResource(R.string.dialog_github_repo)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dialog_github_prompt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = repoDraft,
                        onValueChange = { repoDraft = it },
                        label = { Text(stringResource(R.string.dialog_github_repo_link)) },
                        placeholder = { Text(stringResource(R.string.placeholder_github_url)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_repo_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.saveGithubRepoAndCheck(repoDraft, checkNow = true) },
                    enabled = repoDraft.isNotBlank(),
                    modifier = Modifier.testTag("save_github_repo_button")
                ) {
                    Text(stringResource(R.string.dialog_github_save))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissConfigureGithubRepo) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            modifier = Modifier.testTag("github_repo_dialog")
        )
    }

    // In-app Update Available Notice (opens GitHub directly in external browser)
    if (BuildConfig.ENABLE_GITHUB_UPDATER) updateUiState.availableUpdate?.let { updateInfo ->
        AlertDialog(
            onDismissRequest = viewModel::dismissAvailableUpdate,
            icon = {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            title = { Text(stringResource(R.string.label_update_available, updateInfo.latestVersion)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dialog_update_notice, updateInfo.latestVersion),
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (updateInfo.releaseNotes.isNotBlank()) {
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissAvailableUpdate()
                        val opened = runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.releaseUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }.isSuccess
                        if (!opened) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.label_no_browser_github))
                            }
                        }
                    },
                    modifier = Modifier.testTag("open_github_update_button")
                ) {
                    Text(stringResource(R.string.action_update))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissAvailableUpdate) {
                    Text(stringResource(R.string.action_later))
                }
            },
            modifier = Modifier.testTag("app_update_available_dialog")
        )
    }

}

@Composable
fun GlobalSearchOverlay(
    uiState: SonoraUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomContentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onPlayTrack: (List<AudioTrack>, Int) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onShowLyrics: (AudioTrack) -> Unit,
    onEditTags: (AudioTrack) -> Unit,
    onShowMetadata: (AudioTrack) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onDeleteTrack: (AudioTrack) -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var localQuery by remember { mutableStateOf(uiState.searchQuery) }

    LaunchedEffect(uiState.isGlobalSearchOpen) {
        if (!uiState.isGlobalSearchOpen) {
            localQuery = ""
        } else {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("global_search_container")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = localQuery,
                    onValueChange = { newValue ->
                        localQuery = newValue
                        onQueryChange(newValue)
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.label_search_all),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.basicMarquee()
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingIcon = {
                        if (localQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    localQuery = ""
                                    onQueryChange("")
                                },
                                modifier = Modifier.testTag("global_search_clear_button")
                            ) {
                                Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.action_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { focusManager.clearFocus() }
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("global_search_input")
                )

                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("global_search_close_button")
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close_search)
                        )
                    }
                }
            }

            val trimmed = localQuery.trim()
            val appliedTrimmed = uiState.searchQuery.trim()
            val isDebouncePending = trimmed.isNotEmpty() && trimmed != appliedTrimmed
            val hasResults = uiState.globalMatchingTracks.isNotEmpty() ||
                uiState.globalMatchingAlbums.isNotEmpty() ||
                uiState.globalMatchingArtists.isNotEmpty() ||
                uiState.globalMatchingPlaylists.isNotEmpty()

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("global_search_results_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (trimmed.isEmpty()) {
                    item(key = "global_search_hint") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_global_search_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(
                                        R.string.label_global_search_input_counts,
                                        uiState.allTracks.size,
                                        uiState.albums.size,
                                        uiState.artists.size,
                                        uiState.playlists.size
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (!hasResults && isDebouncePending) {
                    item(key = "global_search_pending") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_search_loading_state")
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.label_searching_track, trimmed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (!hasResults) {
                    item(key = "global_search_empty") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_search_empty_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_no_search_match, trimmed),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(R.string.label_search_try_again),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    if (uiState.globalMatchingAlbums.isNotEmpty()) {
                        item(key = "section_albums") {
                            Text(
                                text = stringResource(R.string.label_global_albums, uiState.globalMatchingAlbums.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        itemsIndexed(
                            items = uiState.globalMatchingAlbums.take(12),
                            key = { index, album ->
                                com.example.ui.screens.uniqueCollectionKey(
                                    "search_album",
                                    "${album.albumId}_${album.albumName}",
                                    index
                                )
                            },
                            contentType = { _, _ -> "search_album" }
                        ) { _, album ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenAlbum(album.albumName) }
                                    .testTag("global_search_album_${album.albumName}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AudioAlbumArtThumbnail(
                                        audioUri = album.tracks.firstOrNull()?.contentUri.orEmpty(),
                                        albumArtUri = album.albumArtUri,
                                        contentDescription = album.albumName,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = album.albumName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.label_global_search_album_row,
                                                album.artist.ifBlank { stringResource(R.string.label_album) },
                                                album.tracks.size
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

                    if (uiState.globalMatchingArtists.isNotEmpty()) {
                        item(key = "section_artists", contentType = "search_header") {
                            Text(
                                text = stringResource(R.string.label_global_artists, uiState.globalMatchingArtists.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        itemsIndexed(
                            items = uiState.globalMatchingArtists.take(10),
                            key = { index, artist ->
                                com.example.ui.screens.uniqueCollectionKey(
                                    "search_artist",
                                    artist.artistName,
                                    index
                                )
                            },
                            contentType = { _, _ -> "search_artist" }
                        ) { _, artist ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenArtist(artist.artistName) }
                                    .testTag("global_search_artist_${artist.artistName}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artist.artistName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.label_global_search_artist_row,
                                                artist.albumCount,
                                                artist.tracks.size
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.globalMatchingPlaylists.isNotEmpty()) {
                        item(key = "section_playlists", contentType = "search_header") {
                            Text(
                                text = stringResource(R.string.label_global_playlists, uiState.globalMatchingPlaylists.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        itemsIndexed(
                            items = uiState.globalMatchingPlaylists.take(10),
                            key = { index, playlist ->
                                com.example.ui.screens.uniqueCollectionKey(
                                    "search_playlist",
                                    playlist.id.toString(),
                                    index
                                )
                            },
                            contentType = { _, _ -> "search_playlist" }
                        ) { _, playlist ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenPlaylist(playlist.id) }
                                    .testTag("global_search_playlist_${playlist.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlaylistMosaicCover(
                                        artworkUris = playlist.artworkUris,
                                        contentDescription = playlist.name,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.label_global_search_playlist_row,
                                                playlist.trackCount,
                                                formatDuration(playlist.totalDurationMs)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.globalMatchingTracks.isNotEmpty()) {
                        item(key = "section_tracks", contentType = "search_header") {
                            Text(
                                text = stringResource(R.string.label_global_songs, uiState.globalMatchingTracks.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        itemsIndexed(
                            items = uiState.globalMatchingTracks,
                            key = { index, track ->
                                com.example.ui.screens.uniqueCollectionKey(
                                    "search_track",
                                    track.id,
                                    index
                                )
                            },
                            contentType = { _, _ -> "audio_track" }
                        ) { idx, track ->
                            val isCurrent = currentTrackId == track.id
                            TrackRow(
                                track = track,
                                isCurrentTrack = isCurrent,
                                isPlaying = isCurrent && isPlaying,
                                onClick = {
                                    onPlayTrack(uiState.globalMatchingTracks, idx)
                                },
                                onPlayNext = { onPlayNext(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onShowMetadata = { onShowMetadata(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onShowLyrics = { onShowLyrics(track) },
                                onEditTags = { onEditTags(track) },
                                onDeleteFromDevice = { onDeleteTrack(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isTopDestinationSelected(currentDestination: NavDestination?, route: Route): Boolean {
    return when (route) {
        Route.Library -> currentDestination?.hasRoute<Route.Library>() == true
        Route.Albums -> currentDestination?.hasRoute<Route.Albums>() == true ||
            currentDestination?.hasRoute<Route.AlbumDetail>() == true ||
            currentDestination?.hasRoute<Route.ArtistDetail>() == true
        Route.Playlists -> currentDestination?.hasRoute<Route.Playlists>() == true ||
            currentDestination?.hasRoute<Route.PlaylistDetail>() == true ||
            currentDestination?.hasRoute<Route.SmartPlaylistDetail>() == true
        Route.Statistics -> currentDestination?.hasRoute<Route.Statistics>() == true
        else -> false
    }
}

@Composable
private fun SonoraBottomChrome(
    bottomChromeStyle: BottomChromeStyle,
    designPreset: UiDesignPreset,
    designTokens: DesignPresetVisualTokens,
    showBottomNav: Boolean,
    isWideScreen: Boolean,
    isSettings: Boolean,
    hasCurrentTrack: Boolean,
    activePlayer: androidx.media3.common.Player?,
    playbackState: com.example.playback.PlaybackUiState,
    livePositionFlow: kotlinx.coroutines.flow.StateFlow<com.example.playback.PlaybackPositionState>,
    accentOverride: Color?,
    visibleNavDestinations: List<TopDestination>,
    currentDestination: NavDestination?,
    onOpenNowPlaying: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNavigateDestination: (TopDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val isFloating = bottomChromeStyle == BottomChromeStyle.LIQUID_GLASS_FLOATING ||
        bottomChromeStyle == BottomChromeStyle.PILL_FLOATING
    val isGlass = bottomChromeStyle == BottomChromeStyle.LIQUID_GLASS_FLOATING
    val isStreamGreen = designPreset == UiDesignPreset.STREAM_GREEN
    val isDarkTube = designPreset == UiDesignPreset.DARK_TUBE
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (isGlass) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.35f to Color.Black.copy(alpha = 0.68f),
                            0.75f to Color.Black.copy(alpha = 0.92f),
                            1.0f to Color.Black
                        )
                    )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    when {
                        isStreamGreen && bottomChromeStyle == BottomChromeStyle.CLASSIC_DOCKED ->
                            Modifier.background(Color(0xFF121212))
                        isDarkTube -> Modifier.background(Color.Black)
                        else -> Modifier
                    }
                )
                .let { base ->
                    if (isFloating || isWideScreen || isSettings || isStreamGreen || isDarkTube) {
                        base.navigationBarsPadding()
                    } else base
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = hasCurrentTrack,
                enter = slideInVertically(
                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                ) { it } + fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing)),
                exit = slideOutVertically(
                    animationSpec = tween(200, easing = FastOutSlowInEasing)
                ) { it } + fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))
            ) {
                val miniPlayerPadding = when {
                    isDarkTube -> Modifier.padding(0.dp)
                    isGlass -> Modifier.padding(horizontal = 14.dp, vertical = 0.dp)
                    isStreamGreen -> Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    isFloating -> Modifier.padding(horizontal = 14.dp, vertical = 0.dp)
                    bottomChromeStyle == BottomChromeStyle.CLASSIC_DOCKED -> Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    else -> Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                }
                if (activePlayer != null) {
                    Media3FloatingBottomBar(
                        player = activePlayer,
                        accentOverride = accentOverride,
                        livePositionFlow = livePositionFlow,
                        onOpenNowPlaying = onOpenNowPlaying,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .then(miniPlayerPadding)
                    )
                } else if (playbackState.currentTrack != null) {
                    MiniPlayerBar(
                        playbackState = playbackState,
                        onOpenNowPlaying = onOpenNowPlaying,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .then(miniPlayerPadding)
                    )
                }
            }

            if (isFloating) {
                Spacer(
                    modifier = Modifier.height(
                        when {
                            !hasCurrentTrack -> 0.dp
                            isGlass -> 8.dp
                            else -> 6.dp
                        }
                    )
                )
            }

            if (showBottomNav) {
                when (bottomChromeStyle) {
                    BottomChromeStyle.LIQUID_GLASS_FLOATING -> {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(24.dp),
                                    tintColor = Color(0xFF1D1D22),
                                    baseAlpha = 0.88f,
                                    topSheenAlpha = 0.22f
                                )
                                .testTag("floating_glass_nav_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                visibleNavDestinations.forEach { dest ->
                                    val selected = isTopDestinationSelected(currentDestination, dest.route)
                                    val contentColor = if (selected) {
                                        Color(0xFFFA243C)
                                    } else {
                                        Color.White.copy(alpha = 0.72f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 50.dp)
                                            .then(
                                                if (selected) {
                                                    Modifier.liquidGlassSurface(
                                                        shape = RoundedCornerShape(20.dp),
                                                        tintColor = Color.White,
                                                        baseAlpha = 0.14f,
                                                        topSheenAlpha = 0.28f,
                                                        borderTopAlpha = 0.45f
                                                    )
                                                } else {
                                                    Modifier.clip(RoundedCornerShape(20.dp))
                                                }
                                            )
                                            .clickable { onNavigateDestination(dest) }
                                            .testTag(dest.testTag),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                                tint = contentColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = contentColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                BottomChromeStyle.PILL_FLOATING -> {
                    val pillSurface = if (isStreamGreen) {
                        Color(0xFF121212).copy(alpha = 0.96f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
                    }
                    val pillBorder = if (isStreamGreen) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                    }
                    Surface(
                        shape = RoundedCornerShape(if (isStreamGreen) 26.dp else 28.dp),
                        color = pillSurface,
                        border = BorderStroke(0.75.dp, pillBorder),
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
                            .testTag("floating_pill_nav_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            visibleNavDestinations.forEach { dest ->
                                val selected = isTopDestinationSelected(currentDestination, dest.route)
                                val indicatorColor = if (selected) {
                                    if (designPreset == UiDesignPreset.STREAM_GREEN) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                } else {
                                    Color.Transparent
                                }
                                val contentColor = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    onClick = { onNavigateDestination(dest) },
                                    shape = RoundedCornerShape(22.dp),
                                    color = indicatorColor,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 50.dp)
                                        .testTag(dest.testTag)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                            tint = contentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = contentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                BottomChromeStyle.MINIMAL_ICONS -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("minimal_icons_nav_bar")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                visibleNavDestinations.forEach { dest ->
                                    val selected = isTopDestinationSelected(currentDestination, dest.route)
                                    Surface(
                                        onClick = { onNavigateDestination(dest) },
                                        shape = CircleShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        } else {
                                            Color.Transparent
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 52.dp)
                                            .testTag(dest.testTag)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(24.dp)
                                            )
                                            if (selected) {
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 16.dp, height = 3.dp)
                                                        .clip(RoundedCornerShape(100.dp))
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                BottomChromeStyle.COMPACT -> {
                    val barColor = if (designPreset == UiDesignPreset.DARK_TUBE) {
                        MaterialTheme.colorScheme.background
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                    Surface(
                        color = barColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compact_nav_bar")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                visibleNavDestinations.forEach { dest ->
                                    val selected = isTopDestinationSelected(currentDestination, dest.route)
                                    val activeColor = if (isDarkTube) {
                                        Color(0xFFFF0033)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                    val tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    Surface(
                                        onClick = { onNavigateDestination(dest) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 52.dp)
                                            .testTag(dest.testTag)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                                tint = tint,
                                                modifier = Modifier.size(21.dp)
                                            )
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = tint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                BottomChromeStyle.CLASSIC_DOCKED -> {
                    val dockedBg = if (isStreamGreen) Color(0xFF121212) else MaterialTheme.colorScheme.surface
                    val selectedTint = if (isStreamGreen) Color(0xFF1DB954) else MaterialTheme.colorScheme.primary
                    val unselectedTint = if (isStreamGreen) Color(0xFFB3B3B3) else MaterialTheme.colorScheme.onSurfaceVariant
                    val indicatorTint = if (isStreamGreen) Color.Transparent else MaterialTheme.colorScheme.primaryContainer
                    NavigationBar(
                        containerColor = dockedBg,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        visibleNavDestinations.forEach { dest ->
                            val selected = isTopDestinationSelected(currentDestination, dest.route)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigateDestination(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = selectedTint,
                                    selectedTextColor = selectedTint,
                                    unselectedIconColor = unselectedTint,
                                    unselectedTextColor = unselectedTint,
                                    indicatorColor = indicatorTint
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        } else if (isFloating && hasCurrentTrack) {
            Spacer(modifier = Modifier.height(10.dp))
        }
        }
    }
}

