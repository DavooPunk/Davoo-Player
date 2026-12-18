package com.example.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.example.BuildConfig
import com.example.ai.DeepSeekLyricsTranslator
import com.example.ai.DeepSeekTestUiState
import com.example.ai.LyricsTranslationCoordinator
import com.example.ai.LyricsTranslationLanguage
import com.example.ai.LyricsTranslationUiState
import com.example.ai.TranslationEngine
import com.example.data.local.PlaybackPreferencesStore
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.SonoraBackupManager
import com.example.data.local.SonoraDatabase
import com.example.data.local.UiCustomizationStore
import com.example.data.remote.MusicApiService
import com.example.data.repository.AppUpdateChecker
import com.example.data.repository.AppUpdateInfo
import com.example.data.repository.AudioTagParsers
import com.example.data.repository.AudioTagWriter
import com.example.data.repository.DeviceMusicScanner
import com.example.data.repository.LibraryEnrichmentCoordinator
import com.example.data.repository.MusicRepository
import com.example.data.repository.OnlineLyricsCandidate
import com.example.data.repository.PhysicalTagEditOutcome
import com.example.data.repository.TrackTagEditRequest
import com.example.data.repository.UpdateCheckResult
import com.example.playback.AppUpdateNotifier
import com.example.model.AlbumGroup
import com.example.model.AppThemeMode
import com.example.model.AppearancePreferences
import com.example.model.ArtistGroup
import com.example.model.ArtistSplitSettings
import com.example.model.ArtistSplitter
import com.example.model.AudioFormat
import com.example.model.AudioSettings
import com.example.model.AudioTrack
import com.example.model.AudioTrackMetadata
import com.example.model.BatchAutoTagUiState
import com.example.model.BatchLyricsUiState
import com.example.model.CollectionLayoutPreferences
import com.example.model.DeezerTagSuggestion
import com.example.model.VisualizerPreferences
import com.example.model.DeezerTrackEnrichment
import com.example.model.EqBandInfo
import com.example.model.EqPreset
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.HeadphoneEqProfile
import com.example.model.LibraryFilter
import com.example.model.LyricsData
import com.example.model.PlaylistSummary
import com.example.model.ReplayGainScanUiState
import com.example.model.SdCardFolder
import com.example.model.SortOrder
import com.example.model.ThemePreset
import com.example.model.UiConfigImportResult
import com.example.model.UiCustomizationConfig
import com.example.model.UiCustomizationJson
import com.example.model.UiThemeMode
import com.example.playback.PlaybackController
import com.example.playback.ReplayGainScanner
import com.example.playback.PlaybackPositionState
import com.example.playback.PlaybackUiState
import com.example.share.LyricsShareClipSpec
import com.example.share.LyricsVideoExporter
import com.example.share.ShareExportUiState
import com.example.ui.theme.ThemePalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class SonoraUiState(
    val allTracks: List<AudioTrack> = emptyList(),
    val filteredTracks: List<AudioTrack> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val genres: List<GenreGroup> = emptyList(),
    val folders: List<FolderGroup> = emptyList(),
    val excludedFolders: Set<String> = emptySet(),
    val sdCardFolders: List<SdCardFolder> = emptyList(),
    val removingSdFolderUris: Map<String, String> = emptyMap(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val favoriteTracks: List<AudioTrack> = emptyList(),
    val recentTracks: List<AudioTrack> = emptyList(),
    val mostPlayedTracks: List<AudioTrack> = emptyList(),
    val historyTracks: List<AudioTrack> = emptyList(),
    val flacCount: Int = 0,
    val mp3Count: Int = 0,
    val otherCount: Int = 0,
    val searchQuery: String = "",
    val isGlobalSearchOpen: Boolean = false,
    val globalMatchingTracks: List<AudioTrack> = emptyList(),
    val globalMatchingAlbums: List<AlbumGroup> = emptyList(),
    val globalMatchingArtists: List<ArtistGroup> = emptyList(),
    val globalMatchingPlaylists: List<PlaylistSummary> = emptyList(),
    val selectedFilter: LibraryFilter = LibraryFilter.ALL,
    val sortOrder: SortOrder = SortOrder.RECENT,
    val isScanning: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val snackbarMessage: String? = null
)

@Immutable
data class AppUpdateUiState(
    val autoCheckEnabled: Boolean = true,
    val githubRepoUrl: String = AppUpdateChecker.DEFAULT_GITHUB_REPO_URL,
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val lastStatusMessage: String? = null,
    val promptConfigureRepo: Boolean = false
)

class SonoraViewModel(application: Application) : AndroidViewModel(application) {

    @Suppress("unused")
    private val httpClientsInitialized = com.example.data.remote.SharedHttpClients.init(application)
    private val database = SonoraDatabase.getInstance(application)
    private val scanner = DeviceMusicScanner(application)
    private val repository = MusicRepository(
        context = application,
        scanner = scanner,
        playlistDao = database.playlistDao(),
        importedTrackDao = database.importedTrackDao(),
        trackStatsDao = database.trackStatsDao(),
        trackTagOverrideDao = database.trackTagOverrideDao(),
        excludedFolderDao = database.excludedFolderDao(),
        trackLyricsDao = database.trackLyricsDao(),
        trackLyricsTranslationDao = database.trackLyricsTranslationDao()
    )
    private val preferencesStore = PlaybackPreferencesStore(application)
    private val uiCustomizationStore = UiCustomizationStore(application)
    private val backupManager = SonoraBackupManager(application, database, preferencesStore)
    private val musicApiService = MusicApiService()
    private val playbackController = PlaybackController(
        context = application,
        repository = repository,
        scope = viewModelScope
    )
    private val enrichmentCoordinator = LibraryEnrichmentCoordinator(
        context = application,
        musicApiService = musicApiService,
        repository = repository,
        scope = viewModelScope,
        onRefreshTracks = { updated -> playbackController.refreshTrackReferences(updated) },
        onSnackbar = { msg -> snackbarFlow.value = msg }
    )

    private val rawSearchQueryFlow = MutableStateFlow("")
    private val debouncedSearchQueryFlow = MutableStateFlow("")
    private val globalSearchOpenFlow = MutableStateFlow(false)
    private val removingSdFoldersFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    private val filterFlow = MutableStateFlow(LibraryFilter.ALL)
    private val sortOrderFlow = MutableStateFlow(preferencesStore.loadLibrarySortOrder())
    private val permissionFlow = MutableStateFlow(checkAudioPermission())
    private val snackbarFlow = MutableStateFlow<String?>(null)

    private val _replayGainScanState = MutableStateFlow(
        ReplayGainScanUiState(cachedTracksCount = repository.getComputedReplayGainCount())
    )
    val replayGainScanState: StateFlow<ReplayGainScanUiState> = _replayGainScanState.asStateFlow()
    private var replayGainScanJob: kotlinx.coroutines.Job? = null

    val playbackState: StateFlow<PlaybackUiState> = playbackController.uiState
    val playbackPosition: StateFlow<PlaybackPositionState> = playbackController.positionState
    val playHistory: StateFlow<List<PlayHistoryEntity>> = repository.playHistoryFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val mediaPlayer: StateFlow<Player?> = playbackController.playerFlow
    val audioSettings: StateFlow<AudioSettings> = playbackController.audioSettings
    val eqBands: StateFlow<List<EqBandInfo>> = playbackController.eqBands
    val sleepTimerRemainingMs: StateFlow<Long?> = playbackController.sleepTimerRemainingMs
    val stopAfterCurrentTrack: StateFlow<Boolean> = playbackController.stopAfterCurrentTrack

    private val _appearancePreferences = MutableStateFlow(preferencesStore.loadAppearancePreferences())
    val appearancePreferences: StateFlow<AppearancePreferences> = _appearancePreferences.asStateFlow()

    private val _uiCustomization = MutableStateFlow(
        UiCustomizationConfig.fromAppearancePreferences(_appearancePreferences.value)
    )
    val uiCustomization: StateFlow<UiCustomizationConfig> = _uiCustomization.asStateFlow()

    private val artistSplitSettingsFlow = MutableStateFlow(preferencesStore.loadArtistSplitSettings())
    val artistSplitSettings: StateFlow<ArtistSplitSettings> = artistSplitSettingsFlow.asStateFlow()

    private val _visualizerPreferences = MutableStateFlow(preferencesStore.loadVisualizerPreferences())
    val visualizerPreferences: StateFlow<VisualizerPreferences> = _visualizerPreferences.asStateFlow()

    private val _landscapeLyricsEnabled = MutableStateFlow(preferencesStore.loadLandscapeLyricsEnabled())
    val landscapeLyricsEnabled: StateFlow<Boolean> = _landscapeLyricsEnabled.asStateFlow()

    private val _collectionLayoutPreferences = MutableStateFlow(preferencesStore.loadCollectionLayoutPreferences())
    val collectionLayoutPreferences: StateFlow<CollectionLayoutPreferences> = _collectionLayoutPreferences.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _preferredTranslationEngine = MutableStateFlow(preferencesStore.loadTranslationEngine())
    val preferredTranslationEngine: StateFlow<TranslationEngine> = _preferredTranslationEngine

    private val _deepSeekApiKey = MutableStateFlow(preferencesStore.loadDeepSeekApiKey())
    val deepSeekApiKey: StateFlow<String> = _deepSeekApiKey.asStateFlow()

    private val _deepSeekConnectionTestState = MutableStateFlow<DeepSeekTestUiState>(DeepSeekTestUiState.Idle)
    val deepSeekConnectionTestState: StateFlow<DeepSeekTestUiState> = _deepSeekConnectionTestState.asStateFlow()
    private var deepSeekTestJob: Job? = null

    private val _customEqProfiles = MutableStateFlow(preferencesStore.loadCustomEqProfiles())
    val customEqProfiles: StateFlow<List<HeadphoneEqProfile>> = _customEqProfiles.asStateFlow()

    private val updateChecker = AppUpdateChecker()
    private val _updateUiState = MutableStateFlow(
        AppUpdateUiState(
            autoCheckEnabled = preferencesStore.isAutoUpdateCheckEnabled(),
            githubRepoUrl = preferencesStore.loadGithubRepoUrl(AppUpdateChecker.DEFAULT_GITHUB_REPO_URL)
                .ifBlank { AppUpdateChecker.DEFAULT_GITHUB_REPO_URL }
        )
    )
    val updateUiState: StateFlow<AppUpdateUiState> = _updateUiState.asStateFlow()
    private var lastUpdateCheckAttemptMs: Long = 0L
    private var dismissedUpdateVersionInSession: String? = null

    private val playlistReorderChannel = Channel<Triple<Long, Int, Int>>(Channel.UNLIMITED)
    private val sessionLyricsCache = object : LinkedHashMap<String, LyricsData>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LyricsData>?): Boolean {
            return size > 24
        }
    }
    private var lastSyncedLyricsTrackId: String? = null

    private val deepSeekTranslator = DeepSeekLyricsTranslator(
        apiKeyProvider = { preferencesStore.loadDeepSeekApiKey() }
    )

    private val lyricsTranslationCoordinator = LyricsTranslationCoordinator(
        scope = viewModelScope,
        deepSeekTranslator = deepSeekTranslator,
        onPersistTranslation = { trackId, language, translated ->
            repository.saveLyricsTranslation(trackId, language, translated)
        }
    )
    val lyricsTranslationState: StateFlow<LyricsTranslationUiState> = lyricsTranslationCoordinator.state

    private val _shareExportState = MutableStateFlow<ShareExportUiState>(ShareExportUiState.Idle)
    val shareExportState: StateFlow<ShareExportUiState> = _shareExportState.asStateFlow()
    private val _isSavingShareClip = MutableStateFlow(false)
    val isSavingShareClip: StateFlow<Boolean> = _isSavingShareClip.asStateFlow()
    private val _savedShareClipNotice = MutableStateFlow<String?>(null)
    val savedShareClipNotice: StateFlow<String?> = _savedShareClipNotice.asStateFlow()
    private var shareExportJob: Job? = null

    val batchAutoTagState: StateFlow<BatchAutoTagUiState> = enrichmentCoordinator.batchAutoTagState
    val pendingBatchWriteSender: StateFlow<IntentSender?> = enrichmentCoordinator.pendingBatchWriteSender
    val batchLyricsState: StateFlow<BatchLyricsUiState> = enrichmentCoordinator.batchLyricsState
    val downloadedLrcExportCount: StateFlow<Int> = enrichmentCoordinator.downloadedLrcExportCount

    private data class QueryParams(
        val search: String,
        val isGlobalSearchOpen: Boolean,
        val filter: LibraryFilter,
        val sort: SortOrder,
        val isScanning: Boolean,
        val hasPermission: Boolean,
        val snackbar: String?,
        val removingSdFolders: Map<String, String>
    )

    private data class CollectionBundle(
        val visibleTracks: List<AudioTrack>,
        val unfilteredTracks: List<AudioTrack>,
        val excludedFolders: Set<String>,
        val playlists: List<PlaylistSummary>,
        val sdCardFolders: List<SdCardFolder>
    )

    private data class DerivedCollections(
        val allTracks: List<AudioTrack>,
        val albums: List<AlbumGroup>,
        val artists: List<ArtistGroup>,
        val genres: List<GenreGroup>,
        val folders: List<FolderGroup>,
        val excludedFolders: Set<String>,
        val sdCardFolders: List<SdCardFolder>,
        val playlists: List<PlaylistSummary>,
        val favoriteTracks: List<AudioTrack>,
        val recentTracks: List<AudioTrack>,
        val mostPlayedTracks: List<AudioTrack>,
        val historyTracks: List<AudioTrack>,
        val flacCount: Int,
        val mp3Count: Int,
        val otherCount: Int
    )

    private data class GlobalSearchResults(
        val appliedQuery: String = "",
        val matchingTracks: List<AudioTrack> = emptyList(),
        val matchingAlbums: List<AlbumGroup> = emptyList(),
        val matchingArtists: List<ArtistGroup> = emptyList(),
        val matchingPlaylists: List<PlaylistSummary> = emptyList()
    )

    private val globalSearchResultsFlow = MutableStateFlow(GlobalSearchResults())

    private val queryParamsFlow = combine(
        combine(debouncedSearchQueryFlow, globalSearchOpenFlow, filterFlow, sortOrderFlow) { search, open, filter, sort ->
            SearchFilterTriple(search, open, filter, sort)
        },
        combine(repository.isScanning, permissionFlow, snackbarFlow, removingSdFoldersFlow) { scanning, hasPerm, snack, removingSd ->
            StatusBundle(scanning, hasPerm, snack, removingSd)
        }
    ) { first, second ->
        QueryParams(
            search = first.search,
            isGlobalSearchOpen = first.isGlobalSearchOpen,
            filter = first.filter,
            sort = first.sort,
            isScanning = second.isScanning,
            hasPermission = second.hasPermission,
            snackbar = second.snackbar,
            removingSdFolders = second.removingSdFolders
        )
    }

    private data class SearchFilterTriple(
        val search: String,
        val isGlobalSearchOpen: Boolean,
        val filter: LibraryFilter,
        val sort: SortOrder
    )

    private data class StatusBundle(
        val isScanning: Boolean,
        val hasPermission: Boolean,
        val snackbar: String?,
        val removingSdFolders: Map<String, String>
    )

    private val collectionBundleFlow = combine(
        combine(
            repository.allTracksFlow,
            repository.unfilteredTracksFlow,
            repository.excludedFoldersFlow,
            repository.playlistsFlow,
            repository.sdCardFoldersFlow
        ) { visible, unfiltered, excluded, playlists, sdFolders ->
            CollectionBundle(visible, unfiltered, excluded, playlists, sdFolders)
        },
        removingSdFoldersFlow
    ) { bundle, removingMap ->
        if (removingMap.isEmpty()) {
            bundle
        } else {
            val removingUris = removingMap.keys
            val removingNames = removingMap.values.toHashSet()
            val filterOut: (AudioTrack) -> Boolean = { track ->
                track.sourceTreeUri in removingUris ||
                    removingUris.any { uri -> track.contentUri.startsWith(uri) } ||
                    (track.isDocumentTreeTrack && track.folderName in removingNames)
            }
            bundle.copy(
                visibleTracks = bundle.visibleTracks.filterNot(filterOut),
                unfilteredTracks = bundle.unfilteredTracks.filterNot(filterOut),
                sdCardFolders = bundle.sdCardFolders.filterNot { it.treeUri in removingUris }
            )
        }
    }

    private val derivedCollectionsFlow = combine(
        collectionBundleFlow,
        artistSplitSettingsFlow
    ) { bundle, splitSettings ->
        val tracks = bundle.visibleTracks
        val flacCount = tracks.count { it.format == AudioFormat.FLAC }
        val mp3Count = tracks.count { it.format == AudioFormat.MP3 }
        val otherCount = tracks.count {
            it.format == AudioFormat.WAV || it.format == AudioFormat.AAC || it.format == AudioFormat.OGG
        }

        val albums = tracks
            .groupBy { it.album }
            .map { (albumName, albumTracks) ->
                val sortedAlbumTracks = albumTracks.sortedWith(
                    compareBy<AudioTrack> { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                        .thenBy { it.title.lowercase() }
                )
                AlbumGroup(
                    albumName = albumName,
                    artist = albumTracks.firstNotNullOfOrNull { it.albumArtist.takeIf(String::isNotBlank) }
                        ?: albumTracks.firstOrNull()?.artist.orEmpty(),
                    albumArtUri = albumTracks.firstNotNullOfOrNull { it.albumArtUri },
                    tracks = sortedAlbumTracks,
                    totalDurationMs = albumTracks.sumOf { it.durationMs },
                    hasFlac = albumTracks.any { it.format == AudioFormat.FLAC },
                    year = albumTracks.firstNotNullOfOrNull { it.year.takeIf { y -> y > 0 } },
                    genre = albumTracks.firstNotNullOfOrNull { it.genre.takeIf(String::isNotBlank) }
                )
            }
            .sortedBy { it.albumName.lowercase() }

        val artistBuckets = LinkedHashMap<String, MutableList<AudioTrack>>()
        val artistDisplayNames = LinkedHashMap<String, String>()
        tracks.forEach { track ->
            val resolvedArtists = ArtistSplitter.splitArtists(
                rawArtist = track.artist.ifBlank { "Artista desconocido" },
                settings = splitSettings
            )
            resolvedArtists.forEach { artistName ->
                val normalizedKey = artistName.lowercase()
                if (!artistDisplayNames.containsKey(normalizedKey)) {
                    artistDisplayNames[normalizedKey] = artistName
                }
                val list = artistBuckets.getOrPut(normalizedKey) { mutableListOf() }
                if (list.none { it.id == track.id }) {
                    list.add(track)
                }
            }
        }
        val artists = artistBuckets
            .map { (key, artistTracks) ->
                val sorted = artistTracks.sortedWith(
                    compareBy<AudioTrack> { it.album.lowercase() }
                        .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                        .thenBy { it.title.lowercase() }
                )
                ArtistGroup(
                    artistName = artistDisplayNames[key] ?: key,
                    albumCount = artistTracks.map { it.album }.distinct().size,
                    tracks = sorted,
                    albumArtUri = artistTracks.firstNotNullOfOrNull { it.albumArtUri },
                    totalDurationMs = artistTracks.sumOf { it.durationMs }
                )
            }
            .sortedBy { it.artistName.lowercase() }

        val genres = tracks
            .groupBy { it.genre.ifBlank { "Sin género" } }
            .map { (genreName, genreTracks) ->
                GenreGroup(
                    genreName = genreName,
                    tracks = genreTracks.sortedBy { it.title.lowercase() },
                    totalDurationMs = genreTracks.sumOf { it.durationMs }
                )
            }
            .sortedBy { it.genreName.lowercase() }

        val folders = bundle.unfilteredTracks
            .groupBy { it.folderName.ifBlank { "Música" } }
            .map { (folderName, folderTracks) ->
                FolderGroup(
                    folderName = folderName,
                    tracks = folderTracks.sortedBy { it.title.lowercase() },
                    totalDurationMs = folderTracks.sumOf { it.durationMs },
                    isExcluded = folderName in bundle.excludedFolders
                )
            }
            .sortedBy { it.folderName.lowercase() }

        val favoriteTracks = tracks.filter { it.isFavorite }.sortedBy { it.title.lowercase() }
        val recentTracks = tracks.sortedByDescending { it.dateAddedSec }.take(30)
        val mostPlayedTracks = tracks.filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .take(30)
        val historyTracks = tracks.filter { it.lastPlayedAt > 0L }
            .sortedByDescending { it.lastPlayedAt }
            .take(30)

        DerivedCollections(
            allTracks = tracks,
            albums = albums,
            artists = artists,
            genres = genres,
            folders = folders,
            excludedFolders = bundle.excludedFolders,
            sdCardFolders = bundle.sdCardFolders,
            playlists = bundle.playlists,
            favoriteTracks = favoriteTracks,
            recentTracks = recentTracks,
            mostPlayedTracks = mostPlayedTracks,
            historyTracks = historyTracks,
            flacCount = flacCount,
            mp3Count = mp3Count,
            otherCount = otherCount
        )
    }.flowOn(Dispatchers.Default)
        .onEach { derived ->
            playbackController.refreshTrackReferences(
                derived.playlists.flatMap { it.tracks } + derived.allTracks
            )
        }
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            replay = 1
        )

    private val filteredTracksFlow = combine(
        derivedCollectionsFlow,
        debouncedSearchQueryFlow,
        filterFlow,
        sortOrderFlow
    ) { derived, search, filter, sort ->
        val query = search.trim()
        derived.allTracks
            .asSequence()
            .filter { track ->
                when (filter) {
                    LibraryFilter.ALL -> true
                    LibraryFilter.FLAC -> track.format == AudioFormat.FLAC
                    LibraryFilter.MP3 -> track.format == AudioFormat.MP3
                    LibraryFilter.OTHER -> track.format == AudioFormat.WAV ||
                        track.format == AudioFormat.AAC ||
                        track.format == AudioFormat.OGG
                }
            }
            .filter { track ->
                if (query.isEmpty()) true
                else {
                    track.title.contains(query, ignoreCase = true) ||
                        track.artist.contains(query, ignoreCase = true) ||
                        track.album.contains(query, ignoreCase = true) ||
                        track.folderName.contains(query, ignoreCase = true) ||
                        track.genre.contains(query, ignoreCase = true)
                }
            }
            .let { seq ->
                when (sort) {
                    SortOrder.RECENT -> seq.sortedByDescending { it.dateAddedSec }
                    SortOrder.TITLE -> seq.sortedBy { it.title.lowercase() }
                    SortOrder.ARTIST -> seq.sortedBy { it.artist.lowercase() }
                    SortOrder.DURATION -> seq.sortedByDescending { it.durationMs }
                    SortOrder.MOST_PLAYED -> seq.sortedByDescending { it.playCount }
                }
            }
            .toList()
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<SonoraUiState> = combine(
        derivedCollectionsFlow,
        filteredTracksFlow,
        globalSearchResultsFlow,
        queryParamsFlow
    ) { derived, filtered, globalResults, params ->
        SonoraUiState(
            allTracks = derived.allTracks,
            filteredTracks = filtered,
            albums = derived.albums,
            artists = derived.artists,
            genres = derived.genres,
            folders = derived.folders,
            excludedFolders = derived.excludedFolders,
            sdCardFolders = derived.sdCardFolders,
            removingSdFolderUris = params.removingSdFolders,
            playlists = derived.playlists,
            favoriteTracks = derived.favoriteTracks,
            recentTracks = derived.recentTracks,
            mostPlayedTracks = derived.mostPlayedTracks,
            historyTracks = derived.historyTracks,
            flacCount = derived.flacCount,
            mp3Count = derived.mp3Count,
            otherCount = derived.otherCount,
            searchQuery = globalResults.appliedQuery,
            isGlobalSearchOpen = params.isGlobalSearchOpen,
            globalMatchingTracks = globalResults.matchingTracks,
            globalMatchingAlbums = globalResults.matchingAlbums,
            globalMatchingArtists = globalResults.matchingArtists,
            globalMatchingPlaylists = globalResults.matchingPlaylists,
            selectedFilter = params.filter,
            sortOrder = params.sort,
            isScanning = params.isScanning,
            hasAudioPermission = params.hasPermission,
            snackbarMessage = params.snackbar
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SonoraUiState(hasAudioPermission = permissionFlow.value)
    )

    init {
        viewModelScope.launch {
            if (uiCustomizationStore.hasStoredConfig()) {
                val stored = uiCustomizationStore.readOnce().sanitized()
                _uiCustomization.value = stored
                val syncedAppearance = stored.toAppearancePreferences()
                if (_appearancePreferences.value != syncedAppearance) {
                    _appearancePreferences.value = syncedAppearance
                    preferencesStore.saveAppearancePreferences(syncedAppearance)
                }
                if (playbackController.audioSettings.value.dynamicArtworkColors != stored.dynamicArtworkColors) {
                    playbackController.updateAudioSettings(
                        playbackController.audioSettings.value.copy(dynamicArtworkColors = stored.dynamicArtworkColors),
                        immediate = true
                    )
                }
            } else {
                uiCustomizationStore.save(_uiCustomization.value)
            }
        }
        startDebouncedGlobalSearchPipeline()
        startPlaylistReorderWorker()
        playbackController.connect()
        observeLibraryReadyForSessionRestore()
        observeTrackChangesToCancelTranslation()
        refreshLibrary()
        if (BuildConfig.ENABLE_GITHUB_UPDATER) {
            viewModelScope.launch {
                delay(2_000L)
                maybeRunPeriodicUpdateCheck()
                while (true) {
                    delay(AppUpdateChecker.PERIODIC_INTERVAL_MS)
                    maybeRunPeriodicUpdateCheck()
                }
            }
        }
    }

    private fun startPlaylistReorderWorker() {
        viewModelScope.launch(Dispatchers.IO) {
            for ((playlistId, fromIndex, toIndex) in playlistReorderChannel) {
                runCatching {
                    repository.moveTrackInPlaylist(playlistId, fromIndex, toIndex)
                }
            }
        }
    }

    private fun observeTrackChangesToCancelTranslation() {
        viewModelScope.launch {
            playbackState
                .map { it.currentTrack?.id }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    if (lyricsTranslationCoordinator.state.value is LyricsTranslationUiState.Loading) {
                        lyricsTranslationCoordinator.reset()
                    }
                }
        }
    }

    private fun observeLibraryReadyForSessionRestore() {
        viewModelScope.launch {
            combine(derivedCollectionsFlow, repository.isScanning) { derived, scanning ->
                derived.allTracks to scanning
            }.collectLatest { (tracks, scanning) ->
                if (!scanning && tracks.isNotEmpty()) {
                    playbackController.restoreSavedSessionOnLibraryReady(tracks)
                }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun startDebouncedGlobalSearchPipeline() {
        viewModelScope.launch {
            rawSearchQueryFlow
                .debounce { query -> if (query.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
                .distinctUntilChanged()
                .combine(derivedCollectionsFlow) { query, derived -> query to derived }
                .collectLatest { (query, derived) ->
                    val results = if (query.isBlank()) {
                        GlobalSearchResults(appliedQuery = query.trim())
                    } else {
                        withContext(Dispatchers.Default) {
                            computeGlobalSearchResults(query, derived)
                        }
                    }
                    debouncedSearchQueryFlow.value = query
                    globalSearchResultsFlow.value = results
                }
        }
    }

    private fun computeGlobalSearchResults(
        rawQuery: String,
        derived: DerivedCollections
    ): GlobalSearchResults {
        val query = rawQuery.trim()
        if (query.isEmpty()) return GlobalSearchResults(appliedQuery = "")

        val matchingTracks = derived.allTracks
            .asSequence()
            .filter { track ->
                track.title.contains(query, ignoreCase = true) ||
                    track.artist.contains(query, ignoreCase = true) ||
                    track.album.contains(query, ignoreCase = true) ||
                    track.folderName.contains(query, ignoreCase = true) ||
                    track.genre.contains(query, ignoreCase = true)
            }
            .take(40)
            .toList()

        val matchingAlbums = derived.albums.filter { album ->
            album.albumName.contains(query, ignoreCase = true) ||
                album.artist.contains(query, ignoreCase = true)
        }

        val matchingArtists = derived.artists.filter { artist ->
            artist.artistName.contains(query, ignoreCase = true)
        }

        val matchingPlaylists = derived.playlists.filter { playlist ->
            playlist.name.contains(query, ignoreCase = true) ||
                playlist.description.contains(query, ignoreCase = true)
        }

        return GlobalSearchResults(
            appliedQuery = query,
            matchingTracks = matchingTracks,
            matchingAlbums = matchingAlbums,
            matchingArtists = matchingArtists,
            matchingPlaylists = matchingPlaylists
        )
    }

    override fun onCleared() {
        shareExportJob?.cancel()
        deepSeekTestJob?.cancel()
        lyricsTranslationCoordinator.reset()
        playbackController.release()
        super.onCleared()
    }

    fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun onPermissionResult(granted: Boolean) {
        permissionFlow.value = granted || checkAudioPermission()
        if (permissionFlow.value) {
            refreshLibrary()
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            permissionFlow.value = checkAudioPermission()
            repository.refreshMediaStoreLibrary(includeMediaStore = permissionFlow.value)
        }
    }

    fun addSdCardFolder(treeUri: Uri) {
        viewModelScope.launch {
            val added = repository.addSdCardFolder(treeUri)
            snackbarFlow.value = if (added != null) {
                "Carpeta «${added.displayName}» vinculada (${added.trackCount} pistas)"
            } else {
                "No se pudo vincular la carpeta seleccionada"
            }
        }
    }

    fun removeSdCardFolder(treeUri: String) {
        val displayName = uiState.value.sdCardFolders
            .firstOrNull { it.treeUri == treeUri }
            ?.displayName
            ?: "Carpeta SD"
        // Optimistic immediate UI update without blocking the rest of the app
        removingSdFoldersFlow.value = removingSdFoldersFlow.value + (treeUri to displayName)
        viewModelScope.launch {
            try {
                repository.removeSdCardFolder(treeUri)
                snackbarFlow.value = "Carpeta «$displayName» quitada"
            } finally {
                removingSdFoldersFlow.value = removingSdFoldersFlow.value - treeUri
            }
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repository.importAudioFiles(uris)
            snackbarFlow.value = if (count > 0) {
                if (count == 1) "Se importó 1 canción a tu biblioteca"
                else "Se importaron $count canciones a tu biblioteca"
            } else {
                "Solo se admiten formatos de audio compatibles (MP3, FLAC, WAV, AAC, OGG)"
            }
        }
    }

    fun openGlobalSearch() {
        globalSearchOpenFlow.value = true
    }

    fun closeGlobalSearch() {
        globalSearchOpenFlow.value = false
        rawSearchQueryFlow.value = ""
        debouncedSearchQueryFlow.value = ""
        globalSearchResultsFlow.value = GlobalSearchResults()
    }

    fun toggleGlobalSearch() {
        if (globalSearchOpenFlow.value) closeGlobalSearch() else openGlobalSearch()
    }

    fun onSearchQueryChange(query: String) {
        rawSearchQueryFlow.value = query
    }

    fun updateSearchQuery(query: String) {
        onSearchQueryChange(query)
    }

    companion object {
        internal const val SEARCH_DEBOUNCE_MS = 150L
    }

    fun selectFilter(filter: LibraryFilter) {
        filterFlow.value = filter
    }

    fun selectSortOrder(order: SortOrder) {
        sortOrderFlow.value = order
        preferencesStore.saveLibrarySortOrder(order)
    }

    fun consumeSnackbar() {
        snackbarFlow.value = null
        playbackController.clearError()
    }

    // Playback actions
    fun playTracks(tracks: List<AudioTrack>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        playbackController.playTracks(tracks, startIndex, shuffle)
    }

    fun playNext(track: AudioTrack) {
        playbackController.playNext(track)
        snackbarFlow.value = "«${track.title}» sonará a continuación"
    }

    fun enqueueTrack(track: AudioTrack) {
        playbackController.enqueueTrack(track)
        snackbarFlow.value = "«${track.title}» agregada a la cola"
    }

    fun enqueueTracks(tracks: List<AudioTrack>) {
        if (tracks.isEmpty()) return
        playbackController.enqueueTracks(tracks)
        snackbarFlow.value = if (tracks.size == 1) {
            "«${tracks.first().title}» agregada a la cola"
        } else {
            "${tracks.size} canciones agregadas a la cola"
        }
    }

    fun play() = playbackController.play()
    fun pause() = playbackController.pause()
    fun togglePlayPause() = playbackController.togglePlayPause()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun seekBackward(deltaMs: Long = 10_000L) = playbackController.seekBackward(deltaMs)
    fun seekForward(deltaMs: Long = 10_000L) = playbackController.seekForward(deltaMs)
    fun skipNext() = playbackController.skipNext()
    fun skipPrevious() = playbackController.skipPrevious()
    fun skipToQueueIndex(index: Int) = playbackController.skipToQueueIndex(index)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playbackController.moveQueueItem(fromIndex, toIndex)
    fun removeTracksFromPlaybackQueue(trackIds: Set<String>) = playbackController.removeTracksFromQueue(trackIds)
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun setUiForeground(inForeground: Boolean) {
        playbackController.setUiForeground(inForeground)
        if (inForeground) {
            viewModelScope.launch {
                delay(750L)
                maybeRunPeriodicUpdateCheck()
            }
        }
    }

    // DSP, EQ, Appearance & Backup
    fun updateAudioSettings(newSettings: AudioSettings, immediate: Boolean = true) {
        playbackController.updateAudioSettings(newSettings, immediate = immediate)
        if (_appearancePreferences.value.dynamicArtworkColors != newSettings.dynamicArtworkColors) {
            val synced = _appearancePreferences.value.copy(dynamicArtworkColors = newSettings.dynamicArtworkColors)
            _appearancePreferences.value = synced
            preferencesStore.saveAppearancePreferences(synced)
        }
        if (_uiCustomization.value.dynamicArtworkColors != newSettings.dynamicArtworkColors) {
            val nextUi = _uiCustomization.value.copy(dynamicArtworkColors = newSettings.dynamicArtworkColors).sanitized()
            _uiCustomization.value = nextUi
            viewModelScope.launch { uiCustomizationStore.save(nextUi) }
        }
    }

    fun updateAppearancePreferences(updated: AppearancePreferences) {
        _appearancePreferences.value = updated
        preferencesStore.saveAppearancePreferences(updated)
        val nextUi = _uiCustomization.value.mergedWithAppearance(updated)
        _uiCustomization.value = nextUi
        viewModelScope.launch { uiCustomizationStore.save(nextUi) }
        if (playbackController.audioSettings.value.dynamicArtworkColors != updated.dynamicArtworkColors) {
            playbackController.updateAudioSettings(
                playbackController.audioSettings.value.copy(dynamicArtworkColors = updated.dynamicArtworkColors),
                immediate = true
            )
        }
    }

    fun updateUiCustomization(updated: UiCustomizationConfig) {
        val clean = updated.sanitized()
        _uiCustomization.value = clean
        val syncedAppearance = clean.toAppearancePreferences()
        _appearancePreferences.value = syncedAppearance
        preferencesStore.saveAppearancePreferences(syncedAppearance)
        viewModelScope.launch {
            uiCustomizationStore.save(clean)
        }
        if (playbackController.audioSettings.value.dynamicArtworkColors != clean.dynamicArtworkColors) {
            playbackController.updateAudioSettings(
                playbackController.audioSettings.value.copy(dynamicArtworkColors = clean.dynamicArtworkColors),
                immediate = true
            )
        }
    }

    fun setUiThemeMode(mode: UiThemeMode, isSystemDarkNow: Boolean) {
        val current = _uiCustomization.value
        val targetDark = ThemePalette.resolveDarkFlag(mode, isSystemDarkNow)
        val nextColors = if (current.preset == ThemePreset.CUSTOM) {
            ThemePalette.adaptCustomSurfacesToMode(current.customColors, targetDark)
        } else {
            current.customColors
        }
        updateUiCustomization(
            current.copy(
                themeMode = mode,
                customColors = nextColors
            )
        )
    }

    fun setThemeMode(mode: AppThemeMode, isSystemDarkNow: Boolean) {
        setUiThemeMode(UiThemeMode.fromLegacy(mode), isSystemDarkNow)
    }

    fun selectThemePreset(preset: ThemePreset, isSystemDarkNow: Boolean) {
        val current = _uiCustomization.value
        val isDark = ThemePalette.resolveDarkFlag(current.themeMode, isSystemDarkNow)
        val nextColors = if (preset == ThemePreset.CUSTOM && current.preset != ThemePreset.CUSTOM) {
            ThemePalette.seedCustomColorsFromPreset(current.preset, isDark)
        } else {
            current.customColors
        }
        updateUiCustomization(
            current.copy(
                preset = preset,
                customColors = nextColors
            )
        )
    }

    fun toggleDynamicArtworkColors(enabled: Boolean) {
        val current = _uiCustomization.value
        updateUiCustomization(current.copy(dynamicArtworkColors = enabled))
    }

    fun resetAppearanceToDefaults() {
        updateUiCustomization(UiCustomizationConfig())
        snackbarFlow.value = "Personalización restablecida a los valores predeterminados"
    }

    fun suggestThemeFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "davoo_tema_$stamp.json"
    }

    fun exportThemeJsonString(): String = UiCustomizationJson.exportJson(_uiCustomization.value)

    fun exportThemeJsonToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val serialized = exportThemeJsonString()
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("No se pudo abrir el archivo de destino")
                    out.use { stream ->
                        stream.write(serialized.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                }
            }
            result.onSuccess {
                snackbarFlow.value = "Tema exportado en formato JSON"
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "No se pudo exportar el tema"
            }
        }
    }

    fun importThemeJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            val rawResult = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado")
                }
            }
            rawResult.onSuccess { raw ->
                when (val imported = UiCustomizationJson.importJson(raw)) {
                    is UiConfigImportResult.Success -> {
                        updateUiCustomization(imported.config)
                        snackbarFlow.value = if (imported.warnings.isEmpty()) {
                            "Tema JSON importado y aplicado"
                        } else {
                            "Tema importado (${imported.warnings.size} ajustes normalizados)"
                        }
                    }
                    is UiConfigImportResult.Error -> {
                        snackbarFlow.value = imported.reason
                    }
                }
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "No se pudo leer el archivo de tema"
            }
        }
    }

    fun importThemeJsonText(rawJson: String): UiConfigImportResult {
        val result = UiCustomizationJson.importJson(rawJson)
        if (result is UiConfigImportResult.Success) {
            updateUiCustomization(result.config)
            snackbarFlow.value = if (result.warnings.isEmpty()) {
                "Tema JSON importado y aplicado"
            } else {
                "Tema importado (${result.warnings.size} ajustes normalizados)"
            }
        } else if (result is UiConfigImportResult.Error) {
            snackbarFlow.value = result.reason
        }
        return result
    }

    fun suggestBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "davoo_player_respaldo_$stamp.json"
    }

    fun exportBackupToUri(uri: Uri) {
        if (_isBackupBusy.value) return
        _isBackupBusy.value = true
        viewModelScope.launch {
            try {
                backupManager.exportToUri(uri).onSuccess { payload ->
                    snackbarFlow.value =
                        "Respaldo exportado (${payload.playlists.size} listas y ajustes)"
                }.onFailure { err ->
                    snackbarFlow.value = err.message ?: "No se pudo exportar la copia de seguridad"
                }
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        if (_isBackupBusy.value) return
        _isBackupBusy.value = true
        viewModelScope.launch {
            try {
                backupManager.importFromUri(uri).onSuccess { restored ->
                    val mergedUi = _uiCustomization.value.mergedWithAppearance(restored.appearance)
                    _appearancePreferences.value = restored.appearance
                    _uiCustomization.value = mergedUi
                    uiCustomizationStore.save(mergedUi)
                    playbackController.updateAudioSettings(restored.audioSettings, immediate = true)
                    sortOrderFlow.value = preferencesStore.loadLibrarySortOrder()
                    artistSplitSettingsFlow.value = restored.artistSplitSettings
                    _visualizerPreferences.value = restored.visualizerPreferences
                    _landscapeLyricsEnabled.value = restored.landscapeLyricsEnabled
                    _collectionLayoutPreferences.value = restored.collectionLayoutPreferences
                    _customEqProfiles.value = restored.customEqProfiles
                    _preferredTranslationEngine.value = restored.preferredTranslationEngine
                    _updateUiState.update { cur ->
                        cur.copy(
                            autoCheckEnabled = restored.autoUpdateCheckEnabled,
                            githubRepoUrl = restored.githubRepoUrl.ifBlank { AppUpdateChecker.DEFAULT_GITHUB_REPO_URL }
                        )
                    }
                    snackbarFlow.value =
                        "Respaldo restaurado (${restored.playlistsRestored} listas, tema y ajustes)"
                }.onFailure { err ->
                    snackbarFlow.value = err.message ?: "Archivo de respaldo inválido o dañado"
                }
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun saveCustomEqProfile(name: String, settings: AudioSettings) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val profile = HeadphoneEqProfile(
            id = "custom_${System.currentTimeMillis()}",
            brand = "Personal",
            model = trimmed,
            formFactor = "Perfil guardado",
            preampDb = settings.preampDb.coerceIn(-12f, 12f),
            bandGainsMb = EqPreset.normalizeToTenBands(settings.bandGainsMb),
            isCustom = true
        )
        _customEqProfiles.value = preferencesStore.saveCustomEqProfile(profile)
        updateAudioSettings(
            settings.copy(
                eqEnabled = true,
                eqPreset = EqPreset.CUSTOM,
                activeProfileId = profile.id,
                activeProfileName = profile.fullName
            ),
            immediate = true
        )
        snackbarFlow.value = "Perfil «$trimmed» guardado"
    }

    fun deleteCustomEqProfile(profileId: String) {
        _customEqProfiles.value = preferencesStore.deleteCustomEqProfile(profileId)
        val current = audioSettings.value
        if (current.activeProfileId == profileId) {
            updateAudioSettings(
                current.copy(activeProfileId = null, activeProfileName = null),
                immediate = true
            )
        }
        snackbarFlow.value = "Perfil personalizado eliminado"
    }

    fun renameCustomEqProfile(profileId: String, newName: String) {
        val cleanName = com.example.model.EqualizerProCalculator.normalizeCustomProfileName(newName)
        if (cleanName.isEmpty()) return
        val updatedList = preferencesStore.renameCustomEqProfile(profileId, cleanName)
        _customEqProfiles.value = updatedList
        val renamedProfile = updatedList.firstOrNull { it.id == profileId }
        val current = audioSettings.value
        if (renamedProfile != null && current.activeProfileId == profileId) {
            updateAudioSettings(
                current.copy(activeProfileName = renamedProfile.fullName),
                immediate = true
            )
        }
        snackbarFlow.value = "Perfil renombrado a «$cleanName»"
    }

    fun importAutoEqProfileFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val appContext = getApplication<Application>()
                    val rawName = runCatching {
                        appContext.contentResolver.query(
                            uri,
                            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        }
                    }.getOrNull() ?: uri.lastPathSegment
                    val rawText = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("No se pudo leer el archivo seleccionado")
                    com.example.model.AutoEqGraphicEqParser.parseGraphicEqTxt(rawText, rawName)
                        ?: error("El archivo no tiene formato AutoEq GraphicEQ válido")
                }
            }
            result.onSuccess { profile ->
                _customEqProfiles.value = preferencesStore.saveCustomEqProfile(profile)
                val current = audioSettings.value
                updateAudioSettings(
                    current.copy(
                        eqEnabled = true,
                        eqPreset = EqPreset.CUSTOM,
                        preampDb = profile.preampDb,
                        bandGainsMb = EqPreset.normalizeToTenBands(profile.bandGainsMb),
                        activeProfileId = profile.id,
                        activeProfileName = profile.fullName
                    ),
                    immediate = true
                )
                snackbarFlow.value = "Perfil AutoEq «${profile.model}» importado y activado"
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "No se pudo importar el archivo AutoEq"
            }
        }
    }

    fun startSleepTimer(minutes: Int?, afterCurrentTrack: Boolean) {
        playbackController.startSleepTimer(minutes, afterCurrentTrack)
        snackbarFlow.value = if (afterCurrentTrack) {
            "La música se detendrá al terminar esta canción"
        } else if (minutes != null) {
            "Temporizador configurado a $minutes min"
        } else null
    }

    fun cancelSleepTimer() {
        playbackController.cancelSleepTimer()
        snackbarFlow.value = "Temporizador cancelado"
    }

    // Favorites, Tags, Lyrics & Folder Exclusion
    fun toggleFavorite(track: AudioTrack) {
        val targetFavorite = !track.isFavorite
        playbackController.setTrackFavorite(track.id, targetFavorite)
        viewModelScope.launch {
            val isNowFav = repository.setFavorite(track.id, targetFavorite)
            snackbarFlow.value = if (isNowFav) {
                "«${track.title}» añadida a Favoritas"
            } else {
                "«${track.title}» quitada de Favoritas"
            }
        }
    }

    fun clearPlayHistory() {
        viewModelScope.launch {
            repository.clearPlayHistory()
            snackbarFlow.value = "Historial de reproducciones borrado"
        }
    }

    fun saveTrackTagOverride(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        albumArtist: String,
        genre: String,
        year: Int,
        trackNumber: Int,
        customArtworkUri: String?
    ) {
        viewModelScope.launch {
            repository.saveTrackTagOverride(
                trackId = trackId,
                title = title,
                artist = artist,
                album = album,
                albumArtist = albumArtist,
                genre = genre,
                year = year,
                trackNumber = trackNumber,
                customArtworkUri = customArtworkUri
            )
            snackbarFlow.value = "Etiquetas actualizadas en tu biblioteca"
        }
    }

    suspend fun commitPhysicalTagEdit(request: TrackTagEditRequest): PhysicalTagEditOutcome {
        val outcome = AudioTagWriter.writeTagsAndRename(getApplication(), request)
        when (outcome) {
            is PhysicalTagEditOutcome.Success -> {
                repository.applyEditedTrackInLibrary(request.track, outcome.updatedTrack)
                playbackController.refreshTrackReferences(listOf(outcome.updatedTrack))
                snackbarFlow.value = when {
                    outcome.renamedFile && outcome.physicalTagsWritten ->
                        "Archivo renombrado y etiquetas guardadas"
                    outcome.renamedFile ->
                        "Archivo renombrado y actualizado en tu biblioteca"
                    outcome.physicalTagsWritten ->
                        "Etiquetas guardadas en el archivo"
                    else ->
                        "Etiquetas actualizadas en tu biblioteca"
                }
            }
            is PhysicalTagEditOutcome.Failure -> {
                snackbarFlow.value = outcome.reason
            }
            is PhysicalTagEditOutcome.NeedsWritePermission -> Unit
        }
        return outcome
    }

    fun onPhysicalTracksDeleted(tracks: List<AudioTrack>, message: String? = null) {
        if (tracks.isEmpty()) return
        val ids = tracks.mapTo(HashSet()) { it.id }
        playbackController.removeTracksFromQueue(ids)
        viewModelScope.launch {
            repository.cleanupDeletedTracks(tracks)
            if (!message.isNullOrBlank()) {
                snackbarFlow.value = message
            }
        }
    }

    fun toggleFolderExclusion(folderName: String, currentlyExcluded: Boolean) {
        viewModelScope.launch {
            if (currentlyExcluded) {
                repository.includeFolder(folderName)
                snackbarFlow.value = "Carpeta «$folderName» incluida en la biblioteca"
            } else {
                repository.excludeFolder(folderName)
                snackbarFlow.value = "Carpeta «$folderName» ocultada de la biblioteca"
            }
        }
    }

    fun peekSessionLyrics(trackId: String): LyricsData? = synchronized(sessionLyricsCache) {
        sessionLyricsCache[trackId]
    }

    private fun cacheSessionLyrics(trackId: String, lyrics: LyricsData?) {
        synchronized(sessionLyricsCache) {
            if (lyrics != null) {
                sessionLyricsCache[trackId] = lyrics
            } else {
                sessionLyricsCache.remove(trackId)
            }
        }
    }

    suspend fun loadLyrics(track: AudioTrack): LyricsData? {
        val loaded = repository.loadLyrics(track)
        cacheSessionLyrics(track.id, loaded)
        if (loaded != null && !loaded.hasEmbeddedTranslation) {
            val savedTranslation = repository.loadSavedLyricsTranslation(track.id, loaded)
            if (savedTranslation != null) {
                lyricsTranslationCoordinator.restoreSavedTranslation(
                    trackId = track.id,
                    originalLyrics = loaded,
                    language = savedTranslation.language,
                    translatedLyrics = savedTranslation.translatedLyrics
                )
            }
        }
        return loaded
    }

    suspend fun loadLyricsPreview(track: AudioTrack): LyricsData? {
        val loaded = repository.loadLyrics(track)
        if (loaded != null) {
            cacheSessionLyrics(track.id, loaded)
        }
        return loaded
    }

    fun syncLyricsTranslationForTrack(trackId: String?) {
        val currentState = lyricsTranslationCoordinator.state.value
        val previousTrackId = lastSyncedLyricsTrackId
        lastSyncedLyricsTrackId = trackId
        if (trackId == null) {
            lyricsTranslationCoordinator.reset()
            return
        }
        val matchesSuccessTrack = currentState is LyricsTranslationUiState.Success && currentState.trackId == trackId
        if (!matchesSuccessTrack && previousTrackId != null && previousTrackId != trackId) {
            lyricsTranslationCoordinator.reset()
        }
    }

    fun resetLyricsTranslation() {
        lastSyncedLyricsTrackId = null
        lyricsTranslationCoordinator.reset()
    }

    fun setPreferredTranslationEngine(engine: TranslationEngine) {
        _preferredTranslationEngine.value = engine
        preferencesStore.saveTranslationEngine(engine)
    }

    fun saveDeepSeekApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        preferencesStore.saveDeepSeekApiKey(trimmed)
        _deepSeekApiKey.value = trimmed
        _deepSeekConnectionTestState.value = DeepSeekTestUiState.Idle
        snackbarFlow.value = if (trimmed.isNotEmpty()) {
            "API Key de DeepSeek guardada en este dispositivo"
        } else {
            "API Key de DeepSeek eliminada"
        }
    }

    fun testDeepSeekConnection(apiKeyDraft: String) {
        val trimmed = apiKeyDraft.trim()
        deepSeekTestJob?.cancel()
        deepSeekTestJob = viewModelScope.launch {
            _deepSeekConnectionTestState.value = DeepSeekTestUiState.Testing
            val result = deepSeekTranslator.testConnection(trimmed)
            result.onSuccess { msg ->
                if (trimmed.isNotEmpty()) {
                    preferencesStore.saveDeepSeekApiKey(trimmed)
                    _deepSeekApiKey.value = trimmed
                }
                _deepSeekConnectionTestState.value = DeepSeekTestUiState.Success(msg)
            }.onFailure { err ->
                _deepSeekConnectionTestState.value = DeepSeekTestUiState.Error(
                    err.message ?: "No se pudo verificar la conexión con DeepSeek."
                )
            }
        }
    }

    fun translateLyrics(
        track: AudioTrack,
        lyrics: LyricsData,
        targetLanguage: LyricsTranslationLanguage,
        engine: TranslationEngine = _preferredTranslationEngine.value,
        forceRefresh: Boolean = true
    ) {
        if (engine != _preferredTranslationEngine.value) {
            setPreferredTranslationEngine(engine)
        }
        lyricsTranslationCoordinator.translate(
            trackId = track.id,
            trackTitle = track.title,
            trackArtist = track.artist,
            lyrics = lyrics,
            targetLanguage = targetLanguage,
            engine = engine,
            forceRefresh = forceRefresh
        )
    }

    fun saveManualLyricsTranslation(
        track: AudioTrack,
        originalLyrics: LyricsData,
        rawPastedText: String,
        targetLanguage: LyricsTranslationLanguage
    ) {
        viewModelScope.launch {
            val aligned = repository.saveManualLyricsTranslation(
                trackId = track.id,
                originalLyrics = originalLyrics,
                rawPastedText = rawPastedText,
                language = targetLanguage
            )
            if (aligned != null) {
                lyricsTranslationCoordinator.restoreSavedTranslation(
                    trackId = track.id,
                    originalLyrics = originalLyrics,
                    language = targetLanguage,
                    translatedLyrics = aligned
                )
                snackbarFlow.value = "Traducción guardada sin conexión para «${track.title}»"
            } else {
                snackbarFlow.value = "Pega al menos una línea de traducción válida"
            }
        }
    }

    fun clearSavedLyricsTranslation(track: AudioTrack) {
        viewModelScope.launch {
            repository.clearSavedLyricsTranslation(track.id)
            lyricsTranslationCoordinator.invalidateTrack(track.id)
            snackbarFlow.value = "Traducción guardada eliminada"
        }
    }

    suspend fun loadAndSaveLyricsFromUri(track: AudioTrack, uri: Uri): LyricsData? {
        val result = repository.loadAndSaveLyricsFromUri(track.id, uri)
        if (result != null) {
            cacheSessionLyrics(track.id, result)
            lyricsTranslationCoordinator.invalidateTrack(track.id)
        }
        snackbarFlow.value = if (result != null) {
            "Letra .lrc guardada para «${track.title}»"
        } else {
            "No se encontró letra válida en el archivo .lrc"
        }
        return result
    }

    suspend fun clearSavedLyrics(track: AudioTrack): LyricsData? {
        val fallback = repository.clearSavedLyrics(track)
        cacheSessionLyrics(track.id, fallback)
        lyricsTranslationCoordinator.invalidateTrack(track.id)
        snackbarFlow.value = "Letra guardada eliminada"
        return fallback
    }

    suspend fun loadRawLyricsForEditor(track: AudioTrack): String {
        return repository.loadRawLyricsText(track)
    }

    suspend fun saveEditedLyrics(track: AudioTrack, rawContent: String): LyricsData? {
        val outcome = repository.saveEditedLyrics(track, rawContent)
        if (outcome.lyrics != null && outcome.savedToRoom) {
            cacheSessionLyrics(track.id, outcome.lyrics)
            lyricsTranslationCoordinator.invalidateTrack(track.id)
            snackbarFlow.value = when {
                outcome.savedSidecarFile && !outcome.sidecarFileName.isNullOrBlank() ->
                    "Letra guardada en la app y en «${outcome.sidecarFileName}»"
                outcome.scopedStorageBlocked ->
                    "Letra guardada en la app (Android restringe escritura .lrc en esa carpeta; usa Exportar .lrc si la necesitas fuera)"
                else ->
                    "Letra guardada correctamente para «${track.title}»"
            }
        } else {
            snackbarFlow.value = "Agrega al menos una línea válida antes de guardar"
        }
        return outcome.lyrics
    }

    fun updateArtistSplitSettings(settings: ArtistSplitSettings) {
        artistSplitSettingsFlow.value = settings
        preferencesStore.saveArtistSplitSettings(settings)
    }

    fun addArtistSplitException(rawName: String) {
        val cleaned = rawName.trim()
        if (cleaned.isEmpty()) return
        val current = artistSplitSettingsFlow.value
        val alreadyBuiltIn = ArtistSplitter.BUILT_IN_EXCEPTIONS.any { it.equals(cleaned, ignoreCase = true) }
        val alreadyCustom = current.customExceptions.any { it.equals(cleaned, ignoreCase = true) }
        if (alreadyBuiltIn || alreadyCustom) {
            snackbarFlow.value = "«$cleaned» ya está en la lista blanca"
            return
        }
        val updated = current.copy(customExceptions = current.customExceptions + cleaned)
        updateArtistSplitSettings(updated)
        snackbarFlow.value = "«$cleaned» añadido a excepciones de artistas"
    }

    fun removeArtistSplitException(name: String) {
        val current = artistSplitSettingsFlow.value
        val updated = current.copy(
            customExceptions = current.customExceptions.filterNot { it.equals(name, ignoreCase = true) }
        )
        updateArtistSplitSettings(updated)
    }

    fun updateVisualizerPreferences(preferences: VisualizerPreferences) {
        _visualizerPreferences.value = preferences
        preferencesStore.saveVisualizerPreferences(preferences)
    }

    fun setLandscapeLyricsEnabled(enabled: Boolean) {
        _landscapeLyricsEnabled.value = enabled
        preferencesStore.saveLandscapeLyricsEnabled(enabled)
    }

    fun updateCollectionLayoutPreferences(preferences: CollectionLayoutPreferences) {
        val sanitized = preferences.copy(columnsPerRow = preferences.safeColumns)
        _collectionLayoutPreferences.value = sanitized
        preferencesStore.saveCollectionLayoutPreferences(sanitized)
    }

    suspend fun searchOnlineLyrics(
        track: AudioTrack,
        customQuery: String? = null
    ): Result<List<OnlineLyricsCandidate>> = repository.searchOnlineLyrics(track, customQuery)

    suspend fun saveDownloadedLyrics(
        track: AudioTrack,
        candidate: OnlineLyricsCandidate
    ): LyricsData? {
        val saved = repository.saveDownloadedLyrics(track.id, candidate)
        if (saved != null) {
            cacheSessionLyrics(track.id, saved)
            lyricsTranslationCoordinator.invalidateTrack(track.id)
            snackbarFlow.value = "Letra guardada sin conexión para «${track.title}»"
        } else {
            snackbarFlow.value = "No se pudo procesar la letra seleccionada"
        }
        return saved
    }

    suspend fun forceReloadLyrics(track: AudioTrack): LyricsData? {
        lyricsTranslationCoordinator.invalidateTrack(track.id)
        val outcome = repository.forceReloadLyrics(track)
        if (outcome.lyrics != null) {
            cacheSessionLyrics(track.id, outcome.lyrics)
        }
        snackbarFlow.value = when {
            outcome.lyrics != null && outcome.providerLabel != null ->
                "Letra descargada desde ${outcome.providerLabel} para «${track.title}»"
            outcome.networkError != null ->
                "No se pudo conectar para recargar la letra"
            else ->
                "No se encontró letra en línea para «${track.title}»"
        }
        return outcome.lyrics
    }

    suspend fun adjustLyricsOffset(
        track: AudioTrack,
        currentLyrics: LyricsData,
        deltaMs: Long
    ): LyricsData {
        val nextOffset = (currentLyrics.offsetMs + deltaMs).coerceIn(-60_000L, 60_000L)
        val saved = repository.saveLyricsOffset(track, currentLyrics, nextOffset)
        cacheSessionLyrics(track.id, saved)
        return saved
    }

    suspend fun resetLyricsOffset(
        track: AudioTrack,
        currentLyrics: LyricsData
    ): LyricsData {
        val saved = repository.saveLyricsOffset(track, currentLyrics, 0L)
        cacheSessionLyrics(track.id, saved)
        return saved
    }

    fun buildExportableLrcContent(
        track: AudioTrack,
        lyrics: LyricsData,
        translatedLyrics: LyricsData?,
        includeTranslation: Boolean
    ): String {
        return AudioTagParsers.exportLyricsToLrc(
            trackTitle = track.title,
            trackArtist = track.artist,
            trackAlbum = track.album,
            lyrics = lyrics,
            translatedLyrics = translatedLyrics,
            includeTranslation = includeTranslation
        )
    }

    fun suggestLrcFileName(track: AudioTrack): String {
        return AudioTagParsers.buildSafeLrcFileName(track.artist, track.title)
    }

    fun exportLyricsToUri(uri: Uri, lrcContent: String) {
        viewModelScope.launch {
            val ok = repository.exportLyricsLrcToUri(uri, lrcContent)
            snackbarFlow.value = if (ok) {
                "Archivo .lrc exportado correctamente"
            } else {
                "No se pudo guardar el archivo .lrc"
            }
        }
    }

    suspend fun createShareableLrcUri(track: AudioTrack, lrcContent: String): Uri? {
        val fileName = AudioTagParsers.buildSafeLrcFileName(track.artist, track.title)
        return repository.createShareableLrcUri(fileName, lrcContent)
    }

    fun pauseMainForSharePreview(): Boolean {
        val wasPlaying = playbackController.uiState.value.isPlaying
        if (wasPlaying) {
            playbackController.pause()
        }
        return wasPlaying
    }

    fun restoreMainAfterSharePreview(wasPlayingBeforePreview: Boolean) {
        if (wasPlayingBeforePreview && !playbackController.uiState.value.isPlaying) {
            playbackController.play()
        }
    }

    fun startLyricsShareExport(spec: LyricsShareClipSpec) {
        shareExportJob?.cancel()
        _savedShareClipNotice.value = null
        _shareExportState.value = ShareExportUiState.Preparing
        shareExportJob = viewModelScope.launch {
            try {
                val ready = LyricsVideoExporter.exportClip(
                    context = getApplication(),
                    spec = spec,
                    onProgress = { progress, stageLabel ->
                        _shareExportState.value = ShareExportUiState.Exporting(
                            progress = progress,
                            stageLabel = stageLabel
                        )
                    }
                )
                _shareExportState.value = ready
            } catch (_: CancellationException) {
                _shareExportState.value = ShareExportUiState.Idle
            } catch (err: Throwable) {
                _shareExportState.value = ShareExportUiState.Error(
                    err.message?.takeIf { it.isNotBlank() }
                        ?: "No se pudo generar el clip para compartir"
                )
            }
        }
    }

    fun saveShareClipToDevice(ready: ShareExportUiState.Ready) {
        if (_isSavingShareClip.value) return
        _isSavingShareClip.value = true
        viewModelScope.launch {
            try {
                LyricsVideoExporter.saveClipToPublicStorage(getApplication(), ready)
                    .onSuccess { savedLabel ->
                        _savedShareClipNotice.value = "Guardado en $savedLabel"
                        snackbarFlow.value = "Guardado en $savedLabel"
                    }
                    .onFailure { err ->
                        snackbarFlow.value = err.message ?: "No se pudo guardar el clip en el dispositivo"
                    }
            } finally {
                _isSavingShareClip.value = false
            }
        }
    }

    fun cancelLyricsShareExport() {
        shareExportJob?.cancel()
        shareExportJob = null
        _isSavingShareClip.value = false
        _savedShareClipNotice.value = null
        LyricsVideoExporter.cleanupSharedClipsCache(getApplication())
        _shareExportState.value = ShareExportUiState.Idle
    }

    fun resetShareExportState() {
        _isSavingShareClip.value = false
        _savedShareClipNotice.value = null
        _shareExportState.value = ShareExportUiState.Idle
    }

    // Playlist actions + M3U Import / Export
    fun createPlaylist(name: String, description: String = "", initialTrack: AudioTrack? = null) {
        createPlaylistWithTracks(
            name = name,
            description = description,
            initialTracks = listOfNotNull(initialTrack)
        )
    }

    fun createPlaylistWithTracks(
        name: String,
        description: String = "",
        initialTracks: List<AudioTrack> = emptyList()
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(trimmed, description)
            if (initialTracks.isNotEmpty()) {
                val added = repository.addTracksToPlaylist(id, initialTracks)
                snackbarFlow.value = if (added == 1) {
                    "Lista «$trimmed» creada con «${initialTracks.first().title}»"
                } else {
                    "Lista «$trimmed» creada con $added canciones"
                }
            } else {
                snackbarFlow.value = "Lista «$trimmed» creada"
            }
        }
    }

    fun updatePlaylist(playlistId: Long, name: String, description: String) {
        viewModelScope.launch {
            repository.updatePlaylist(playlistId, name, description)
            snackbarFlow.value = "Lista actualizada"
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            snackbarFlow.value = "Lista eliminada"
        }
    }

    fun addTracksToPlaylist(playlistId: Long, playlistName: String, tracks: List<AudioTrack>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val added = repository.addTracksToPlaylist(playlistId, tracks)
            snackbarFlow.value = if (added == 1) {
                "1 canción agregada a «$playlistName»"
            } else {
                "$added canciones agregadas a «$playlistName»"
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, entryId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, entryId)
            snackbarFlow.value = "Canción quitada de la lista"
        }
    }

    fun removeTracksFromPlaylist(playlistId: Long, entryIds: List<Long>) {
        if (entryIds.isEmpty()) return
        viewModelScope.launch {
            val removed = repository.removeTracksFromPlaylist(playlistId, entryIds)
            snackbarFlow.value = if (removed == 1) {
                "1 canción quitada de la lista"
            } else {
                "$removed canciones quitadas de la lista"
            }
        }
    }

    fun removeImportedTracks(tracks: List<AudioTrack>, showFeedback: Boolean = true) {
        val uris = tracks.filter { it.isSafImported }.map { it.contentUri }
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repository.removeImportedTracksByUris(uris)
            if (showFeedback && count > 0) {
                snackbarFlow.value = if (count == 1) {
                    "1 canción quitada de tu biblioteca"
                } else {
                    "$count canciones quitadas de tu biblioteca"
                }
            }
        }
    }

    fun notifyMessage(message: String) {
        snackbarFlow.value = message
    }

    fun moveTrackInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex || fromIndex < 0 || toIndex < 0) return
        playlistReorderChannel.trySend(Triple(playlistId, fromIndex, toIndex))
    }

    fun exportPlaylistM3u(playlist: PlaylistSummary, uri: Uri) {
        viewModelScope.launch {
            val ok = repository.exportPlaylistM3uToUri(playlist, uri)
            snackbarFlow.value = if (ok) {
                "Lista «${playlist.name}» exportada en formato .m3u"
            } else {
                "No se pudo exportar la lista"
            }
        }
    }

    fun importPlaylistM3u(uri: Uri) {
        viewModelScope.launch {
            val (name, count) = repository.importPlaylistFromM3u(uri)
            snackbarFlow.value = if (count > 0) {
                "Lista «$name» importada con $count canciones"
            } else {
                "No se encontraron coincidencias en tu biblioteca para «$name»"
            }
        }
    }

    suspend fun loadTrackMetadata(track: AudioTrack): AudioTrackMetadata {
        return repository.extractTrackMetadata(track)
    }

    // Optional GitHub update checker
    fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        if (!BuildConfig.ENABLE_GITHUB_UPDATER) return
        preferencesStore.setAutoUpdateCheckEnabled(enabled)
        _updateUiState.value = _updateUiState.value.copy(autoCheckEnabled = enabled)
        if (enabled && _updateUiState.value.githubRepoUrl.isNotBlank()) {
            maybeRunPeriodicUpdateCheck(forceImmediate = true)
        }
    }

    fun requestConfigureGithubRepo() {
        if (!BuildConfig.ENABLE_GITHUB_UPDATER) return
        _updateUiState.value = _updateUiState.value.copy(promptConfigureRepo = true)
    }

    fun dismissConfigureGithubRepo() {
        _updateUiState.value = _updateUiState.value.copy(promptConfigureRepo = false)
    }

    fun dismissAvailableUpdate() {
        val currentVersion = _updateUiState.value.availableUpdate?.latestVersion
        if (!currentVersion.isNullOrBlank()) {
            dismissedUpdateVersionInSession = currentVersion
        }
        _updateUiState.value = _updateUiState.value.copy(availableUpdate = null)
    }

    fun saveGithubRepoAndCheck(rawUrl: String, checkNow: Boolean = true) {
        if (!BuildConfig.ENABLE_GITHUB_UPDATER) return
        val normalized = AppUpdateChecker.normalizeRepoUrl(rawUrl)
        if (normalized.isEmpty()) {
            snackbarFlow.value = "Ingresa un enlace válido de GitHub (ej. ${AppUpdateChecker.DEFAULT_GITHUB_REPO_URL})"
            return
        }
        preferencesStore.saveGithubRepoUrl(normalized)
        _updateUiState.value = _updateUiState.value.copy(
            githubRepoUrl = normalized,
            promptConfigureRepo = false
        )
        if (checkNow) {
            checkForUpdates(manual = true)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (!BuildConfig.ENABLE_GITHUB_UPDATER) return
        val current = _updateUiState.value
        if (current.isChecking) return
        val repoUrl = AppUpdateChecker.normalizeRepoUrl(
            current.githubRepoUrl.ifBlank { AppUpdateChecker.DEFAULT_GITHUB_REPO_URL }
        )
        if (repoUrl.isEmpty()) {
            if (manual) {
                _updateUiState.value = current.copy(promptConfigureRepo = true)
            }
            return
        }

        lastUpdateCheckAttemptMs = System.currentTimeMillis()
        _updateUiState.value = current.copy(isChecking = true)
        viewModelScope.launch {
            val result = updateChecker.checkForUpdate(repoUrl, BuildConfig.VERSION_NAME)
            val evaluated = UpdateCheckRules.evaluateAutomaticOrManualUpdateResult(
                result = result,
                manual = manual,
                lastNotifiedVersion = preferencesStore.loadLastNotifiedUpdateVersion().orEmpty(),
                dismissedInSession = dismissedUpdateVersionInSession
            )
            if (evaluated.persistSuccessfulCheckTimestamp) {
                preferencesStore.saveLastUpdateCheckTimestampMs(System.currentTimeMillis())
            }
            if (evaluated.shouldNotify && result is UpdateCheckResult.UpdateAvailable) {
                val posted = AppUpdateNotifier.notifyUpdateAvailable(getApplication(), result.info)
                if (posted) {
                    preferencesStore.saveLastNotifiedUpdateVersion(result.info.latestVersion)
                }
            }
            _updateUiState.value = _updateUiState.value.copy(
                isChecking = false,
                availableUpdate = evaluated.dialogUpdate ?: _updateUiState.value.availableUpdate.takeIf {
                    result is UpdateCheckResult.UpdateAvailable && !evaluated.clearAvailableUpdate
                },
                lastStatusMessage = evaluated.statusMessage ?: _updateUiState.value.lastStatusMessage,
                promptConfigureRepo = if (evaluated.promptConfigureRepo) true else _updateUiState.value.promptConfigureRepo
            )
            if (evaluated.clearAvailableUpdate) {
                _updateUiState.update { it.copy(availableUpdate = null) }
            }
            if (manual && !evaluated.manualSnackbar.isNullOrBlank()) {
                snackbarFlow.value = evaluated.manualSnackbar
            }
        }
    }

    private fun maybeRunPeriodicUpdateCheck(forceImmediate: Boolean = false) {
        if (!BuildConfig.ENABLE_GITHUB_UPDATER) return
        val state = _updateUiState.value
        if (!state.autoCheckEnabled || state.isChecking) return
        val repoUrl = AppUpdateChecker.normalizeRepoUrl(
            state.githubRepoUrl.ifBlank { AppUpdateChecker.DEFAULT_GITHUB_REPO_URL }
        )
        if (repoUrl.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        val lastSuccessfulCheck = preferencesStore.loadLastUpdateCheckTimestampMs()
        if (UpdateCheckRules.shouldTriggerAutomaticUpdateCheck(
                autoCheckEnabled = state.autoCheckEnabled,
                isChecking = state.isChecking,
                repoConfigured = repoUrl.isNotEmpty(),
                nowMs = nowMs,
                lastSuccessfulCheckMs = lastSuccessfulCheck,
                lastAttemptInSessionMs = lastUpdateCheckAttemptMs,
                forceImmediate = forceImmediate
            )
        ) {
            checkForUpdates(manual = false)
        }
    }

    internal data class UpdateEvaluationDecision(
        val persistSuccessfulCheckTimestamp: Boolean,
        val shouldNotify: Boolean,
        val dialogUpdate: AppUpdateInfo?,
        val clearAvailableUpdate: Boolean,
        val statusMessage: String?,
        val manualSnackbar: String?,
        val promptConfigureRepo: Boolean = false
    )

    internal object UpdateCheckRules {
        const val ERROR_RETRY_COOLDOWN_MS = 30_000L

        fun shouldTriggerAutomaticUpdateCheck(
            autoCheckEnabled: Boolean,
            isChecking: Boolean,
            repoConfigured: Boolean,
            nowMs: Long,
            lastSuccessfulCheckMs: Long,
            lastAttemptInSessionMs: Long,
            forceImmediate: Boolean
        ): Boolean {
            if (!autoCheckEnabled || isChecking || !repoConfigured) return false
            if (!forceImmediate && lastAttemptInSessionMs > 0L &&
                (nowMs - lastAttemptInSessionMs) < ERROR_RETRY_COOLDOWN_MS
            ) {
                return false
            }
            if (forceImmediate || lastSuccessfulCheckMs <= 0L) return true
            return (nowMs - lastSuccessfulCheckMs) >= AppUpdateChecker.PERIODIC_INTERVAL_MS
        }

        fun evaluateAutomaticOrManualUpdateResult(
            result: UpdateCheckResult,
            manual: Boolean,
            lastNotifiedVersion: String,
            dismissedInSession: String?
        ): UpdateEvaluationDecision {
            return when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val info = result.info
                    val shouldShowDialog = manual || dismissedInSession != info.latestVersion
                    UpdateEvaluationDecision(
                        persistSuccessfulCheckTimestamp = true,
                        shouldNotify = manual || lastNotifiedVersion != info.latestVersion,
                        dialogUpdate = if (shouldShowDialog) info else null,
                        clearAvailableUpdate = false,
                        statusMessage = "Nueva versión v${info.latestVersion} disponible",
                        manualSnackbar = null
                    )
                }
                is UpdateCheckResult.UpToDate -> {
                    val msg = "Tienes la última versión (v${result.currentVersion})"
                    UpdateEvaluationDecision(
                        persistSuccessfulCheckTimestamp = true,
                        shouldNotify = false,
                        dialogUpdate = null,
                        clearAvailableUpdate = true,
                        statusMessage = msg,
                        manualSnackbar = if (manual) msg else null
                    )
                }
                UpdateCheckResult.RepoNotConfigured -> {
                    UpdateEvaluationDecision(
                        persistSuccessfulCheckTimestamp = false,
                        shouldNotify = false,
                        dialogUpdate = null,
                        clearAvailableUpdate = false,
                        statusMessage = null,
                        manualSnackbar = null,
                        promptConfigureRepo = manual
                    )
                }
                is UpdateCheckResult.Error -> {
                    UpdateEvaluationDecision(
                        persistSuccessfulCheckTimestamp = false,
                        shouldNotify = false,
                        dialogUpdate = null,
                        clearAvailableUpdate = false,
                        statusMessage = result.message,
                        manualSnackbar = if (manual) result.message else null
                    )
                }
            }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    suspend fun searchDeezerTagSuggestions(
        track: AudioTrack,
        customQuery: String? = null
    ): Result<List<DeezerTagSuggestion>> = enrichmentCoordinator.searchDeezerTagSuggestions(track, customQuery)

    suspend fun resolveDeezerTagSuggestion(
        suggestion: DeezerTagSuggestion
    ): Pair<DeezerTagSuggestion, String?> = enrichmentCoordinator.resolveDeezerTagSuggestion(suggestion)

    fun openBatchAutoTag(tracks: List<AudioTrack>, onlyMissingByDefault: Boolean) {
        enrichmentCoordinator.openBatchAutoTag(tracks, onlyMissingByDefault)
    }

    fun setBatchAutoTagOnlyMissing(value: Boolean) {
        enrichmentCoordinator.setBatchAutoTagOnlyMissing(value)
    }

    fun setBatchAutoTagOverwriteArtwork(value: Boolean) {
        enrichmentCoordinator.setBatchAutoTagOverwriteArtwork(value)
    }

    fun startBatchAutoTag() {
        enrichmentCoordinator.startBatchAutoTag()
    }

    fun resumeBatchAutoTagAfterPermission(granted: Boolean) {
        enrichmentCoordinator.resumeBatchAutoTagAfterPermission(granted)
    }

    fun cancelBatchAutoTag() {
        enrichmentCoordinator.cancelBatchAutoTag()
    }

    fun dismissBatchAutoTag() {
        enrichmentCoordinator.dismissBatchAutoTag()
    }

    fun openBatchLyrics(tracks: List<AudioTrack>) {
        enrichmentCoordinator.openBatchLyrics(tracks)
    }

    fun setBatchLyricsSyncedOnly(value: Boolean) {
        enrichmentCoordinator.setBatchLyricsSyncedOnly(value)
    }

    fun setBatchLyricsOverwrite(value: Boolean) {
        enrichmentCoordinator.setBatchLyricsOverwrite(value)
    }

    fun startBatchLyrics() {
        enrichmentCoordinator.startBatchLyrics()
    }

    fun cancelBatchLyrics() {
        enrichmentCoordinator.cancelBatchLyrics()
    }

    fun exportDownloadedLrcToTreeUri(treeUri: Uri) {
        enrichmentCoordinator.exportDownloadedLrcToTreeUri(treeUri)
    }

    fun dismissBatchLyrics() {
        enrichmentCoordinator.dismissBatchLyrics()
    }

    // On-demand ReplayGain / Loudness Scanner (from Opciones)
    fun openReplayGainScanner() {
        _replayGainScanState.update { cur ->
            if (cur.isRunning) {
                cur.copy(isVisible = true)
            } else {
                ReplayGainScanUiState(
                    isVisible = true,
                    onlyMissing = cur.onlyMissing,
                    totalCount = uiState.value.allTracks.size,
                    cachedTracksCount = repository.getComputedReplayGainCount()
                )
            }
        }
    }

    fun setReplayGainScanOnlyMissing(onlyMissing: Boolean) {
        _replayGainScanState.update { cur ->
            if (cur.isRunning) cur else cur.copy(onlyMissing = onlyMissing)
        }
    }

    fun startReplayGainScan() {
        if (_replayGainScanState.value.isRunning) return
        val tracks = uiState.value.allTracks.filter {
            it.contentUri.isNotBlank() && !it.contentUri.startsWith("http", ignoreCase = true)
        }
        if (tracks.isEmpty()) {
            snackbarFlow.value = "No hay canciones locales para analizar"
            return
        }
        val onlyMissing = _replayGainScanState.value.onlyMissing
        replayGainScanJob?.cancel()
        _replayGainScanState.value = ReplayGainScanUiState(
            isVisible = true,
            isRunning = true,
            completed = false,
            onlyMissing = onlyMissing,
            totalCount = tracks.size,
            cachedTracksCount = repository.getComputedReplayGainCount()
        )

        replayGainScanJob = viewModelScope.launch(Dispatchers.Default) {
            var analyzed = 0
            var skipped = 0
            var failed = 0
            var processed = 0
            val pendingBatch = LinkedHashMap<String, Float>()
            val updatedForPlayback = mutableListOf<AudioTrack>()

            try {
                for (track in tracks) {
                    ensureActive()
                    _replayGainScanState.update {
                        it.copy(
                            processedCount = processed,
                            currentTrackLabel = "${track.artist} — ${track.title}"
                        )
                    }

                    if (onlyMissing && track.replayGainDb != null) {
                        skipped++
                    } else {
                        val db = ReplayGainScanner.scanTrackReplayGainDb(getApplication(), track.contentUri)
                        if (db != null) {
                            pendingBatch[track.id] = db
                            updatedForPlayback += track.copy(replayGainDb = db)
                            analyzed++
                        } else {
                            failed++
                        }
                    }

                    processed++
                    if (pendingBatch.size >= 8) {
                        repository.saveComputedReplayGainBatch(pendingBatch.toMap())
                        pendingBatch.clear()
                    }
                    _replayGainScanState.update {
                        it.copy(
                            processedCount = processed,
                            analyzedCount = analyzed,
                            skippedCount = skipped,
                            failedCount = failed,
                            cachedTracksCount = repository.getComputedReplayGainCount()
                        )
                    }
                }

                if (pendingBatch.isNotEmpty()) {
                    repository.saveComputedReplayGainBatch(pendingBatch.toMap())
                    pendingBatch.clear()
                }
                if (updatedForPlayback.isNotEmpty()) {
                    playbackController.refreshTrackReferences(updatedForPlayback)
                }

                _replayGainScanState.update {
                    it.copy(
                        isRunning = false,
                        completed = true,
                        processedCount = processed,
                        analyzedCount = analyzed,
                        skippedCount = skipped,
                        failedCount = failed,
                        cachedTracksCount = repository.getComputedReplayGainCount(),
                        currentTrackLabel = ""
                    )
                }
                snackbarFlow.value = if (analyzed > 0) {
                    "ReplayGain calculado para $analyzed canciones"
                } else {
                    "Biblioteca verificada sin nuevos cálculos pendientes"
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                if (pendingBatch.isNotEmpty()) {
                    runCatching { repository.saveComputedReplayGainBatch(pendingBatch.toMap()) }
                }
                _replayGainScanState.update {
                    it.copy(
                        isRunning = false,
                        completed = false,
                        cachedTracksCount = repository.getComputedReplayGainCount(),
                        currentTrackLabel = ""
                    )
                }
            }
        }
    }

    fun cancelReplayGainScan() {
        replayGainScanJob?.cancel()
        replayGainScanJob = null
        _replayGainScanState.update {
            it.copy(
                isRunning = false,
                currentTrackLabel = ""
            )
        }
    }

    fun dismissReplayGainScan() {
        if (_replayGainScanState.value.isRunning) return
        _replayGainScanState.update { it.copy(isVisible = false) }
    }

    private fun checkAudioPermission(): Boolean {
        val perm = requiredAudioPermission()
        return ContextCompat.checkSelfPermission(
            getApplication(),
            perm
        ) == PackageManager.PERMISSION_GRANTED
    }
}
