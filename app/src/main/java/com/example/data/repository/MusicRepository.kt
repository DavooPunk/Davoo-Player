package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.ai.LyricsTranslationLanguage
import com.example.data.local.CachedLibrarySnapshot
import com.example.data.local.ExcludedFolderDao
import com.example.data.local.ExcludedFolderEntity
import com.example.data.local.ImportedTrackDao
import com.example.data.local.LibraryCacheStore
import com.example.data.local.PlaybackPreferencesStore
import com.example.data.local.PlaylistDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.TrackLyricsDao
import com.example.data.local.TrackLyricsEntity
import com.example.data.local.TrackLyricsTranslationDao
import com.example.data.local.TrackLyricsTranslationEntity
import com.example.data.local.TrackStatsDao
import com.example.data.local.TrackTagOverrideDao
import com.example.data.local.TrackTagOverrideEntity
import com.example.model.AudioTechSpecs
import com.example.model.AudioTrack
import com.example.model.AudioTrackMetadata
import com.example.model.LyricsData
import com.example.model.PlaylistSummary
import com.example.model.SdCardFolder
import com.example.ui.components.AudioArtImageLoaderProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class MusicRepository(
    private val context: Context,
    private val scanner: DeviceMusicScanner,
    private val playlistDao: PlaylistDao,
    private val importedTrackDao: ImportedTrackDao,
    private val trackStatsDao: TrackStatsDao,
    private val trackTagOverrideDao: TrackTagOverrideDao,
    private val excludedFolderDao: ExcludedFolderDao,
    private val trackLyricsDao: TrackLyricsDao,
    private val onlineLyricsFetcher: OnlineLyricsFetcher = ChainedOnlineLyricsFetcher(),
    private val trackLyricsTranslationDao: TrackLyricsTranslationDao? = null
) {
    private val prefsStore = PlaybackPreferencesStore(context)
    private val libraryCacheStore = LibraryCacheStore(context)
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val scanMutex = Mutex()
    private val mediaStoreTracksFlow = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val sdTracksFlow = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val _sdCardFolders = MutableStateFlow(prefsStore.loadSdCardFolders())
    val sdCardFoldersFlow: StateFlow<List<SdCardFolder>> = _sdCardFolders.asStateFlow()
    private val computedReplayGainFlow = MutableStateFlow(prefsStore.loadComputedReplayGainMap())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _lastScanAtMs = MutableStateFlow(prefsStore.loadLastLibraryScanAtMs())
    val lastScanAtMs: StateFlow<Long> = _lastScanAtMs.asStateFlow()

    val excludedFoldersFlow: Flow<Set<String>> = excludedFolderDao.observeExcludedFolders()
        .map { list -> list.map { it.folderName }.toSet() }

    private val rawSourcesFlow: Flow<List<AudioTrack>> = combine(
        mediaStoreTracksFlow,
        sdTracksFlow,
        importedTrackDao.observeImportedTracks()
    ) { mediaTracks, sdTracks, importedEntities ->
        val seenUris = HashSet<String>(mediaTracks.size + sdTracks.size + importedEntities.size)
        val result = ArrayList<AudioTrack>(mediaTracks.size + sdTracks.size + importedEntities.size)
        for (track in mediaTracks) {
            if (seenUris.add(track.contentUri)) result.add(track)
        }
        for (track in sdTracks) {
            if (seenUris.add(track.contentUri)) result.add(track)
        }
        for (entity in importedEntities) {
            val track = entity.toAudioTrack()
            if (seenUris.add(track.contentUri)) result.add(track)
        }
        result.distinctBy { it.id }
    }

    private val combinedRawTracksFlow: Flow<List<AudioTrack>> = combine(
        rawSourcesFlow,
        trackStatsDao.observeAllStats(),
        trackTagOverrideDao.observeAllOverrides(),
        computedReplayGainFlow
    ) { merged, statsList, overridesList, computedGains ->
        val statsMap = statsList.associateBy { it.trackId }
        val overrideMap = overridesList.associateBy { it.trackId }

        merged.map { track ->
            val stats = statsMap[track.id]
            val ov = overrideMap[track.id]
            track.copy(
                title = ov?.title?.takeIf { it.isNotBlank() } ?: track.title,
                artist = ov?.artist?.takeIf { it.isNotBlank() } ?: track.artist,
                album = ov?.album?.takeIf { it.isNotBlank() } ?: track.album,
                albumArtist = ov?.albumArtist?.takeIf { it.isNotBlank() } ?: track.albumArtist,
                genre = ov?.genre?.takeIf { it.isNotBlank() } ?: track.genre,
                year = ov?.year?.takeIf { it > 0 } ?: track.year,
                trackNumber = ov?.trackNumber?.takeIf { it > 0 } ?: track.trackNumber,
                albumArtUri = ov?.customArtworkUri ?: track.albumArtUri,
                isFavorite = stats?.isFavorite ?: false,
                playCount = stats?.playCount ?: 0,
                lastPlayedAt = stats?.lastPlayedAt ?: 0L,
                replayGainDb = track.replayGainDb ?: computedGains[track.id]
            )
        }
    }

    fun getComputedReplayGainCount(): Int = computedReplayGainFlow.value.size

    suspend fun saveComputedReplayGainBatch(entries: Map<String, Float>) = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext
        val merged = prefsStore.mergeComputedReplayGains(entries)
        computedReplayGainFlow.value = merged
    }

    suspend fun clearComputedReplayGains() = withContext(Dispatchers.IO) {
        prefsStore.clearComputedReplayGains()
        computedReplayGainFlow.value = emptyMap()
    }

    /** Full track list including tracks in excluded folders (for Folder manager UI). */
    val unfilteredTracksFlow: Flow<List<AudioTrack>> = combinedRawTracksFlow

    /** Visible library tracks excluding blacklisted folders. */
    val allTracksFlow: Flow<List<AudioTrack>> = combine(
        combinedRawTracksFlow,
        excludedFoldersFlow
    ) { tracks, excluded ->
        if (excluded.isEmpty()) tracks else tracks.filterNot { it.folderName in excluded }
    }

    val playlistsFlow: Flow<List<PlaylistSummary>> = combine(
        playlistDao.observePlaylistsWithEntries(),
        combinedRawTracksFlow,
        trackStatsDao.observeAllStats()
    ) { list, allTracks, statsList ->
        val trackById = allTracks.associateBy { it.id }
        val statsMap = statsList.associateBy { it.trackId }
        list.map { item ->
            val sortedTracks = item.entries
                .sortedBy { it.position }
                .map { entry ->
                    trackById[entry.trackId]?.copy(
                        playlistEntryId = entry.entryId,
                        playlistPosition = entry.position
                    ) ?: entry.toAudioTrack().let { fallback ->
                        val stats = statsMap[fallback.id]
                        if (stats != null) {
                            fallback.copy(
                                isFavorite = stats.isFavorite,
                                playCount = stats.playCount,
                                lastPlayedAt = stats.lastPlayedAt
                            )
                        } else fallback
                    }
                }
            PlaylistSummary(
                id = item.playlist.id,
                name = item.playlist.name,
                description = item.playlist.description,
                createdAt = item.playlist.createdAt,
                tracks = sortedTracks
            )
        }
    }
    val playHistoryFlow = trackStatsDao.observePlayHistory()

    /**
     * Hydrates in-memory library flows from disk cache for near-instant app startup.
     * Returns true if at least one cached MediaStore or SD track was restored.
     */
    suspend fun loadCachedLibrary(): Boolean {
        val snapshot = libraryCacheStore.load() ?: return false
        val hasTracks = snapshot.mediaStoreTracks.isNotEmpty() || snapshot.sdTracks.isNotEmpty()
        if (mediaStoreTracksFlow.value.isEmpty() && snapshot.mediaStoreTracks.isNotEmpty()) {
            mediaStoreTracksFlow.value = snapshot.mediaStoreTracks
        }
        if (sdTracksFlow.value.isEmpty() && snapshot.sdTracks.isNotEmpty()) {
            sdTracksFlow.value = snapshot.sdTracks
        }
        if (snapshot.sdCardFolders.isNotEmpty()) {
            val countsByUri = snapshot.sdCardFolders.associate { it.treeUri to it.trackCount }
            _sdCardFolders.update { current ->
                current.map { folder ->
                    if (folder.trackCount == 0) folder.copy(trackCount = countsByUri[folder.treeUri] ?: 0)
                    else folder
                }
            }
        }
        if (snapshot.lastScanAtMs > _lastScanAtMs.value) {
            _lastScanAtMs.value = snapshot.lastScanAtMs
            prefsStore.saveLastLibraryScanAtMs(snapshot.lastScanAtMs)
        }
        return hasTracks
    }

    suspend fun refreshMediaStoreLibrary(
        includeMediaStore: Boolean = true,
        reuseCachedMetadata: Boolean = false
    ) {
        scanMutex.withLock {
            _isScanning.value = true
            try {
                if (includeMediaStore) {
                    val cachedMediaById = if (reuseCachedMetadata) {
                        mediaStoreTracksFlow.value.associateBy { it.id }
                    } else emptyMap()
                    mediaStoreTracksFlow.value = runCatching {
                        scanner.scanMediaStoreAudio(cachedById = cachedMediaById)
                    }.getOrDefault(mediaStoreTracksFlow.value)
                }
                scanPersistedSdFoldersLocked(reuseCachedMetadata = reuseCachedMetadata)
                val scanTime = System.currentTimeMillis()
                _lastScanAtMs.value = scanTime
                prefsStore.saveLastLibraryScanAtMs(scanTime)
                persistLibraryCacheLocked(scanTime)
            } finally {
                _isScanning.value = false
            }
        }
    }

    private suspend fun persistLibraryCacheLocked(lastScanAtMs: Long) {
        libraryCacheStore.save(
            CachedLibrarySnapshot(
                lastScanAtMs = lastScanAtMs,
                mediaStoreTracks = mediaStoreTracksFlow.value,
                sdTracks = sdTracksFlow.value,
                sdCardFolders = _sdCardFolders.value
            )
        )
    }

    suspend fun addSdCardFolder(treeUri: Uri): SdCardFolder? {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val uriString = treeUri.toString()
        val displayName = runCatching { scanner.resolveTreeFolderDisplayName(treeUri) }
            .getOrDefault("Tarjeta SD")
        val added = SdCardFolder(
            treeUri = uriString,
            displayName = displayName,
            addedAtMs = System.currentTimeMillis()
        )
        return scanMutex.withLock {
            _isScanning.value = true
            try {
                prefsStore.addSdCardFolder(added)
                scanPersistedSdFoldersLocked(reuseCachedMetadata = true)
                persistLibraryCacheLocked(_lastScanAtMs.value)
                _sdCardFolders.value.firstOrNull { it.treeUri == uriString } ?: added
            } finally {
                _isScanning.value = false
            }
        }
    }

    suspend fun removeSdCardFolder(treeUri: String) {
        val removedUris = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(treeUri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            scanMutex.withLock {
                prefsStore.removeSdCardFolder(treeUri)
                val targetFolderName = _sdCardFolders.value
                    .firstOrNull { it.treeUri == treeUri }
                    ?.displayName
                val currentTracks = sdTracksFlow.value
                val (toRemove, remaining) = currentTracks.partition { track ->
                    track.sourceTreeUri == treeUri ||
                        track.contentUri.startsWith(treeUri) ||
                        (targetFolderName != null &&
                            track.isDocumentTreeTrack &&
                            track.folderName == targetFolderName)
                }
                sdTracksFlow.value = remaining
                _sdCardFolders.value = _sdCardFolders.value.filterNot { it.treeUri == treeUri }
                persistLibraryCacheLocked(_lastScanAtMs.value)
                toRemove.map { it.contentUri }
            }
        }
        evictRemovedUrisInBackground(removedUris)
    }

    private fun evictRemovedUrisInBackground(uris: List<String>) {
        if (uris.isEmpty()) return
        cleanupScope.launch {
            AudioArtImageLoaderProvider.evictUrisAsync(uris)
            DeviceMusicScanner.evictDurationsAsync(uris)
        }
    }

    private suspend fun scanPersistedSdFoldersLocked(reuseCachedMetadata: Boolean = false) {
        val persisted = prefsStore.loadSdCardFolders()
        if (persisted.isEmpty()) {
            sdTracksFlow.value = emptyList()
            _sdCardFolders.value = emptyList()
            return
        }
        val cachedSdByUri = if (reuseCachedMetadata) {
            sdTracksFlow.value.associateBy { it.contentUri }
        } else emptyMap()
        val (tracks, counts) = runCatching {
            scanner.scanDocumentTreeFolders(persisted, cachedByUri = cachedSdByUri)
        }.getOrDefault(emptyList<AudioTrack>() to emptyMap())
        sdTracksFlow.value = tracks
        _sdCardFolders.value = persisted.map { folder ->
            folder.copy(trackCount = counts[folder.treeUri] ?: 0)
        }
    }

    suspend fun importAudioFiles(uris: List<Uri>): Int {
        if (uris.isEmpty()) return 0
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        val inspected = scanner.inspectSafUris(uris)
        if (inspected.isNotEmpty()) {
            importedTrackDao.upsertTracks(inspected)
        }
        return inspected.size
    }

    suspend fun extractTechSpecs(uriString: String): AudioTechSpecs {
        return scanner.extractTechSpecs(uriString)
    }

    suspend fun extractTrackMetadata(track: AudioTrack): AudioTrackMetadata {
        if (track.contentUri.startsWith("http://", ignoreCase = true) ||
            track.contentUri.startsWith("https://", ignoreCase = true)
        ) {
            return AudioTrackMetadata(
                title = track.title,
                artist = track.artist,
                album = track.album,
                albumArtist = track.albumArtist,
                genre = track.genre,
                year = track.year,
                trackNumber = track.trackNumber,
                durationMs = track.durationMs,
                format = track.format,
                mimeType = track.mimeType,
                sizeBytes = track.sizeBytes,
                folderName = track.folderName,
                hasEmbeddedArtwork = !track.albumArtUri.isNullOrBlank(),
                techSpecs = AudioTechSpecs(
                    sampleRateHz = 44100,
                    bitrateBps = 128000,
                    channelCount = 2
                )
            )
        }
        return scanner.extractTrackMetadata(track).let { meta ->
            meta.copy(
                title = track.title,
                artist = track.artist,
                album = track.album,
                albumArtist = track.albumArtist.ifBlank { meta.albumArtist },
                genre = track.genre.ifBlank { meta.genre },
                year = if (track.year > 0) track.year else meta.year,
                trackNumber = if (track.trackNumber > 0) track.trackNumber else meta.trackNumber
            )
        }
    }

    suspend fun setFavorite(trackId: String, isFavorite: Boolean): Boolean =
        trackStatsDao.setFavorite(trackId, isFavorite)

    suspend fun toggleFavorite(trackId: String): Boolean = trackStatsDao.toggleFavorite(trackId)

    suspend fun recordPlay(trackId: String, timestampMs: Long = System.currentTimeMillis()) {
        trackStatsDao.recordPlay(trackId, timestampMs)
    }

    suspend fun clearPlayHistory() {
        trackStatsDao.clearPlayHistory()
    }

    suspend fun saveTrackTagOverride(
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
        trackTagOverrideDao.upsert(
            TrackTagOverrideEntity(
                trackId = trackId,
                title = title.trim(),
                artist = artist.trim(),
                album = album.trim(),
                albumArtist = albumArtist.trim(),
                genre = genre.trim(),
                year = year.coerceAtLeast(0),
                trackNumber = trackNumber.coerceAtLeast(0),
                customArtworkUri = customArtworkUri
            )
        )
        val matchingUri = (mediaStoreTracksFlow.value + sdTracksFlow.value)
            .firstOrNull { it.id == trackId }
            ?.contentUri
            .orEmpty()
        if (matchingUri.isNotBlank()) {
            com.example.ui.components.AudioArtImageLoaderProvider.invalidateTrackArtwork(
                audioUri = matchingUri,
                fallbackAlbumArtUri = customArtworkUri
            )
        }
        com.example.ui.theme.ArtworkColorExtractor.invalidateTrack(
            audioUri = matchingUri,
            albumArtUri = customArtworkUri,
            album = album,
            albumArtist = albumArtist,
            artist = artist
        )
    }

    suspend fun applyEditedTrackInLibrary(
        originalTrack: AudioTrack,
        updatedTrack: AudioTrack
    ) = withContext(Dispatchers.IO) {
        saveTrackTagOverride(
            trackId = updatedTrack.id,
            title = updatedTrack.title,
            artist = updatedTrack.artist,
            album = updatedTrack.album,
            albumArtist = updatedTrack.albumArtist,
            genre = updatedTrack.genre,
            year = updatedTrack.year,
            trackNumber = updatedTrack.trackNumber,
            customArtworkUri = updatedTrack.albumArtUri
        )

        if (originalTrack.isSafImported) {
            if (originalTrack.contentUri != updatedTrack.contentUri) {
                importedTrackDao.deleteByUri(originalTrack.contentUri)
            }
            importedTrackDao.upsertTracks(
                listOf(
                    com.example.data.local.ImportedTrackEntity(
                        uri = updatedTrack.contentUri,
                        title = updatedTrack.title,
                        artist = updatedTrack.artist,
                        album = updatedTrack.album,
                        durationMs = updatedTrack.durationMs,
                        formatName = updatedTrack.format.name,
                        mimeType = updatedTrack.mimeType,
                        sizeBytes = updatedTrack.sizeBytes,
                        folderName = updatedTrack.folderName
                    )
                )
            )
        } else if (originalTrack.isDocumentTreeTrack) {
            sdTracksFlow.update { current ->
                current.map { item -> if (item.id == originalTrack.id) updatedTrack else item }
            }
        } else {
            mediaStoreTracksFlow.update { current ->
                current.map { item -> if (item.id == originalTrack.id) updatedTrack else item }
            }
        }

        com.example.ui.components.AudioArtImageLoaderProvider.invalidateTrackArtwork(
            audioUri = originalTrack.contentUri,
            fallbackAlbumArtUri = originalTrack.albumArtUri
        )
        if (updatedTrack.contentUri != originalTrack.contentUri) {
            com.example.ui.components.AudioArtImageLoaderProvider.invalidateTrackArtwork(
                audioUri = updatedTrack.contentUri,
                fallbackAlbumArtUri = updatedTrack.albumArtUri
            )
        }
        com.example.ui.theme.ArtworkColorExtractor.invalidateTrack(
            audioUri = originalTrack.contentUri,
            albumArtUri = originalTrack.albumArtUri,
            albumId = originalTrack.albumId,
            album = originalTrack.album,
            albumArtist = originalTrack.albumArtist,
            artist = originalTrack.artist
        )
        com.example.ui.theme.ArtworkColorExtractor.invalidateTrack(
            audioUri = updatedTrack.contentUri,
            albumArtUri = updatedTrack.albumArtUri,
            albumId = updatedTrack.albumId,
            album = updatedTrack.album,
            albumArtist = updatedTrack.albumArtist,
            artist = updatedTrack.artist
        )
    }

    suspend fun excludeFolder(folderName: String) {
        val removedUris = withContext(Dispatchers.IO) {
            val uris = combinedRawTracksFlow.first()
                .filter { it.folderName == folderName }
                .map { it.contentUri }
            excludedFolderDao.excludeFolder(ExcludedFolderEntity(folderName = folderName))
            uris
        }
        evictRemovedUrisInBackground(removedUris)
    }

    suspend fun excludeFolders(folderNames: List<String>) {
        if (folderNames.isEmpty()) return
        val distinct = folderNames.distinct()
        val removedUris = withContext(Dispatchers.IO) {
            val nameSet = distinct.toHashSet()
            val uris = combinedRawTracksFlow.first()
                .filter { it.folderName in nameSet }
                .map { it.contentUri }
            excludedFolderDao.excludeFolders(
                distinct.map { ExcludedFolderEntity(folderName = it) }
            )
            uris
        }
        evictRemovedUrisInBackground(removedUris)
    }

    suspend fun includeFolder(folderName: String) {
        excludedFolderDao.includeFolder(folderName)
    }

    suspend fun loadLyrics(track: AudioTrack): LyricsData? = withContext(Dispatchers.IO) {
        val saved = runCatching { trackLyricsDao.getLyricsForTrack(track.id) }.getOrNull()
        if (saved != null) {
            AudioTagParsers.parseLrcText(saved.rawLrcText, saved.sourceLabel)
                ?.let { return@withContext it.copy(offsetMs = saved.offsetMs) }
        }
        AudioTagParsers.extractLyricsForTrack(context, track)
    }

    suspend fun saveLyricsOffset(
        track: AudioTrack,
        currentLyrics: LyricsData,
        newOffsetMs: Long
    ): LyricsData = withContext(Dispatchers.IO) {
        val clamped = newOffsetMs.coerceIn(-60_000L, 60_000L)
        runCatching {
            val updatedRows = trackLyricsDao.updateOffset(track.id, clamped)
            if (updatedRows == 0) {
                val baseLyrics = currentLyrics.copy(offsetMs = 0L)
                val rawLrc = AudioTagParsers.exportLyricsToLrc(
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    trackAlbum = track.album,
                    lyrics = baseLyrics,
                    includeTranslation = currentLyrics.hasEmbeddedTranslation
                )
                trackLyricsDao.upsert(
                    TrackLyricsEntity(
                        trackId = track.id,
                        rawLrcText = rawLrc,
                        sourceLabel = currentLyrics.sourceLabel,
                        offsetMs = clamped
                    )
                )
            }
        }
        currentLyrics.copy(offsetMs = clamped)
    }

    suspend fun exportLyricsLrcToUri(uri: Uri, lrcContent: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                writer.write(lrcContent)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun createShareableLrcUri(fileName: String, lrcContent: String): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val shareDir = java.io.File(context.cacheDir, "lyrics_share").apply { mkdirs() }
            val safeName = fileName.ifBlank { "letra.lrc" }
            val outFile = java.io.File(shareDir, safeName)
            outFile.writeText(lrcContent, Charsets.UTF_8)
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        }.getOrNull()
    }

    suspend fun loadAndSaveLyricsFromUri(trackId: String, uri: Uri): LyricsData? = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val maxBytes = 1024 * 1024
                val buffer = ByteArray(8192)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) break
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        }.getOrNull() ?: return@withContext null

        val parsed = AudioTagParsers.parseLrcText(raw, AudioTagParsers.SAVED_LRC_SOURCE_LABEL)
            ?: return@withContext null

        runCatching {
            trackLyricsDao.upsert(
                TrackLyricsEntity(
                    trackId = trackId,
                    rawLrcText = raw,
                    sourceLabel = AudioTagParsers.SAVED_LRC_SOURCE_LABEL
                )
            )
            trackLyricsTranslationDao?.deleteForTrack(trackId)
        }
        parsed
    }

    suspend fun clearSavedLyrics(track: AudioTrack): LyricsData? = withContext(Dispatchers.IO) {
        runCatching {
            trackLyricsDao.deleteForTrack(track.id)
            trackLyricsTranslationDao?.deleteForTrack(track.id)
        }
        AudioTagParsers.extractLyricsForTrack(context, track)
    }

    data class SaveEditedLyricsResult(
        val lyrics: LyricsData?,
        val savedToRoom: Boolean,
        val savedSidecarFile: Boolean,
        val sidecarFileName: String? = null,
        val scopedStorageBlocked: Boolean = false
    )

    suspend fun loadRawLyricsText(track: AudioTrack): String = withContext(Dispatchers.IO) {
        val saved = runCatching { trackLyricsDao.getLyricsForTrack(track.id) }.getOrNull()
        if (saved != null && saved.rawLrcText.isNotBlank()) {
            return@withContext saved.rawLrcText
        }
        if (track.filePath.isNotBlank()) {
            val audioFile = java.io.File(track.filePath)
            val parent = audioFile.parentFile
            if (parent != null) {
                val sidecar = java.io.File(parent, "${audioFile.nameWithoutExtension}.lrc")
                if (sidecar.exists() && sidecar.canRead()) {
                    val text = runCatching { sidecar.readText(Charsets.UTF_8) }.getOrNull()
                    if (!text.isNullOrBlank()) return@withContext text
                }
            }
        }
        val extracted = AudioTagParsers.extractLyricsForTrack(context, track) ?: return@withContext ""
        AudioTagParsers.exportLyricsToLrc(
            trackTitle = track.title,
            trackArtist = track.artist,
            trackAlbum = track.album,
            lyrics = extracted,
            includeTranslation = extracted.hasEmbeddedTranslation
        )
    }

    suspend fun saveEditedLyrics(
        track: AudioTrack,
        rawContent: String
    ): SaveEditedLyricsResult = withContext(Dispatchers.IO) {
        val normalized = rawContent.removePrefix("\uFEFF").replace("\r\n", "\n").trim()
        if (normalized.isEmpty()) {
            return@withContext SaveEditedLyricsResult(
                lyrics = null,
                savedToRoom = false,
                savedSidecarFile = false
            )
        }
        val parsed = AudioTagParsers.parseLrcText(normalized, AudioTagParsers.SAVED_LRC_SOURCE_LABEL)
            ?: return@withContext SaveEditedLyricsResult(
                lyrics = null,
                savedToRoom = false,
                savedSidecarFile = false
            )

        val roomSaved = runCatching {
            trackLyricsDao.upsert(
                TrackLyricsEntity(
                    trackId = track.id,
                    rawLrcText = normalized,
                    sourceLabel = AudioTagParsers.SAVED_LRC_SOURCE_LABEL,
                    offsetMs = 0L
                )
            )
            trackLyricsTranslationDao?.deleteForTrack(track.id)
            true
        }.getOrDefault(false)

        var sidecarSaved = false
        var sidecarName: String? = null
        var scopedBlocked = false

        if (track.filePath.startsWith("/")) {
            val audioFile = java.io.File(track.filePath)
            val parent = audioFile.parentFile
            val targetName = "${audioFile.nameWithoutExtension.ifBlank { "lyrics" }}.lrc"
            sidecarName = targetName
            if (parent != null && parent.exists() && parent.canWrite()) {
                val writeOk = runCatching {
                    java.io.File(parent, targetName).writeText(normalized + "\n", Charsets.UTF_8)
                    true
                }.getOrDefault(false)
                if (writeOk) {
                    sidecarSaved = true
                } else {
                    scopedBlocked = true
                }
            } else if (parent != null) {
                scopedBlocked = true
            }
        }

        if (!sidecarSaved && track.isDocumentTreeTrack && !track.sourceTreeUri.isNullOrBlank()) {
            val safWriteResult = runCatching {
                writeCompanionLrcToSafParent(track, normalized + "\n")
            }.getOrNull()
            if (safWriteResult != null) {
                sidecarSaved = true
                sidecarName = safWriteResult
                scopedBlocked = false
            }
        }

        SaveEditedLyricsResult(
            lyrics = parsed,
            savedToRoom = roomSaved,
            savedSidecarFile = sidecarSaved,
            sidecarFileName = sidecarName,
            scopedStorageBlocked = scopedBlocked && !sidecarSaved
        )
    }

    private fun writeCompanionLrcToSafParent(track: AudioTrack, lrcContent: String): String? {
        val treeUri = runCatching { Uri.parse(track.sourceTreeUri) }.getOrNull() ?: return null
        val trackUri = runCatching { Uri.parse(track.contentUri) }.getOrNull() ?: return null
        val docId = runCatching { android.provider.DocumentsContract.getDocumentId(trackUri) }.getOrNull()
            ?: return null
        val parentDocId = if (docId.contains('/')) {
            docId.substringBeforeLast('/')
        } else {
            runCatching { android.provider.DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        } ?: return null

        val parentUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val parts = AudioTagWriter.splitFileName(track, context)
        val lrcFileName = "${parts.baseName}.lrc"

        val childrenUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        var existingLrcUri: Uri? = null
        context.contentResolver.query(
            childrenUri,
            arrayOf(
                android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                if (name.equals(lrcFileName, ignoreCase = true) && idCol >= 0) {
                    val childId = cursor.getString(idCol)
                    existingLrcUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    break
                }
            }
        }

        val targetUri = existingLrcUri ?: android.provider.DocumentsContract.createDocument(
            context.contentResolver,
            parentUri,
            "application/octet-stream",
            lrcFileName
        ) ?: return null

        context.contentResolver.openOutputStream(targetUri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
            writer.write(lrcContent)
        } ?: return null
        return lrcFileName
    }

    suspend fun searchOnlineLyrics(
        track: AudioTrack,
        customQuery: String? = null
    ): Result<List<OnlineLyricsCandidate>> {
        val durationSec = (track.durationMs / 1000L).toInt().takeIf { it > 0 }
        return onlineLyricsFetcher.searchLyrics(
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationSec = durationSec,
            customQuery = customQuery
        )
    }

    suspend fun getAllSavedLyricsOnce(): Map<String, TrackLyricsEntity> = withContext(Dispatchers.IO) {
        runCatching {
            trackLyricsDao.getAllLyricsOnce().associateBy { it.trackId }
        }.getOrDefault(emptyMap())
    }

    suspend fun hasEmbeddedSyncedLyrics(track: AudioTrack): Boolean = withContext(Dispatchers.IO) {
        AudioTagParsers.extractLyricsForTrack(context, track)?.isSynced == true
    }

    data class ForceReloadLyricsOutcome(
        val lyrics: LyricsData?,
        val providerLabel: String? = null,
        val networkError: Throwable? = null
    )

    suspend fun forceReloadLyrics(track: AudioTrack): ForceReloadLyricsOutcome = withContext(Dispatchers.IO) {
        runCatching {
            trackLyricsDao.deleteForTrack(track.id)
            trackLyricsTranslationDao?.deleteForTrack(track.id)
        }

        val searchResult = searchOnlineLyrics(track)
        val candidates = searchResult.getOrNull().orEmpty()
        val durationSec = (track.durationMs / 1000L).toInt().takeIf { it > 0 }
        val chosen = LibraryEnrichmentCoordinator.pickBestLyricsCandidate(
            candidates = candidates,
            trackDurationSec = durationSec,
            syncedOnly = false
        )

        if (chosen != null) {
            val saved = saveDownloadedLyrics(track.id, chosen)
            if (saved != null) {
                return@withContext ForceReloadLyricsOutcome(
                    lyrics = saved,
                    providerLabel = chosen.sourceProvider
                )
            }
        }

        val localFallback = AudioTagParsers.extractLyricsForTrack(context, track)
        ForceReloadLyricsOutcome(
            lyrics = localFallback,
            providerLabel = null,
            networkError = searchResult.exceptionOrNull()
        )
    }

    suspend fun saveDownloadedLyrics(
        trackId: String,
        candidate: OnlineLyricsCandidate
    ): LyricsData? = withContext(Dispatchers.IO) {
        val resolvedSource = AudioTagParsers.resolveOnlineSourceLabel(
            sourceProvider = candidate.sourceProvider
        )
        val parsed = AudioTagParsers.parseLrcText(
            candidate.rawLyrics,
            resolvedSource
        ) ?: return@withContext null

        runCatching {
            trackLyricsDao.upsert(
                TrackLyricsEntity(
                    trackId = trackId,
                    rawLrcText = candidate.rawLyrics,
                    sourceLabel = resolvedSource
                )
            )
            trackLyricsTranslationDao?.deleteForTrack(trackId)
        }
        parsed
    }

    suspend fun saveBatchDownloadedLyrics(
        trackId: String,
        candidate: OnlineLyricsCandidate
    ): Boolean = saveDownloadedLyrics(trackId, candidate) != null

    data class SavedOfflineTranslation(
        val language: LyricsTranslationLanguage,
        val translatedLyrics: LyricsData
    )

    suspend fun loadSavedLyricsTranslation(
        trackId: String,
        originalLyrics: LyricsData
    ): SavedOfflineTranslation? = withContext(Dispatchers.IO) {
        val dao = trackLyricsTranslationDao ?: return@withContext null
        val saved = runCatching { dao.getTranslationForTrack(trackId) }.getOrNull()
            ?: return@withContext null
        val aligned = AudioTagParsers.alignTranslationLines(
            original = originalLyrics,
            rawTranslatedText = saved.rawTranslatedText,
            sourceLabel = saved.sourceLabel
        ) ?: return@withContext null
        SavedOfflineTranslation(
            language = LyricsTranslationLanguage.fromCode(saved.languageCode),
            translatedLyrics = aligned
        )
    }

    suspend fun saveLyricsTranslation(
        trackId: String,
        language: LyricsTranslationLanguage,
        translatedLyrics: LyricsData
    ) = withContext(Dispatchers.IO) {
        val dao = trackLyricsTranslationDao ?: return@withContext
        val serialized = AudioTagParsers.serializeTranslationLines(translatedLyrics)
        if (serialized.isBlank()) return@withContext
        runCatching {
            dao.upsert(
                TrackLyricsTranslationEntity(
                    trackId = trackId,
                    languageCode = language.code,
                    rawTranslatedText = serialized,
                    sourceLabel = translatedLyrics.sourceLabel
                )
            )
        }
    }

    suspend fun saveManualLyricsTranslation(
        trackId: String,
        originalLyrics: LyricsData,
        rawPastedText: String,
        language: LyricsTranslationLanguage
    ): LyricsData? = withContext(Dispatchers.IO) {
        val label = "${AudioTagParsers.MANUAL_TRANSLATION_SOURCE_LABEL} (${language.displayName})"
        val aligned = AudioTagParsers.alignTranslationLines(
            original = originalLyrics,
            rawTranslatedText = rawPastedText,
            sourceLabel = label
        ) ?: return@withContext null
        saveLyricsTranslation(trackId, language, aligned)
        aligned
    }

    suspend fun clearSavedLyricsTranslation(trackId: String) = withContext(Dispatchers.IO) {
        runCatching { trackLyricsTranslationDao?.deleteForTrack(trackId) }
    }

    suspend fun exportPlaylistM3uToUri(playlist: PlaylistSummary, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val m3u = AudioTagParsers.exportPlaylistToM3u(playlist.name, playlist.tracks)
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write(m3u)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun importPlaylistFromM3u(uri: Uri): Pair<String, Int> = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull().orEmpty()
        if (raw.isBlank()) return@withContext ("Lista importada" to 0)

        val playlistName = raw.lineSequence()
            .firstOrNull { it.startsWith("#PLAYLIST:", ignoreCase = true) }
            ?.substringAfter(":")?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "Lista M3U"

        val entries = AudioTagParsers.parseM3uPaths(raw)
        val library = combinedRawTracksFlow.first()
        val matched = entries.mapNotNull { entryPath ->
            val fileName = entryPath.substringAfterLast('/').substringAfterLast('\\')
            library.firstOrNull { t ->
                t.contentUri == entryPath ||
                    (t.filePath.isNotBlank() && t.filePath == entryPath) ||
                    (fileName.isNotBlank() && (t.filePath.endsWith(fileName, ignoreCase = true) ||
                        t.title.equals(fileName.substringBeforeLast('.'), ignoreCase = true)))
            }
        }.distinctBy { it.id }

        val id = createPlaylist(playlistName, "Importada desde archivo .m3u")
        val added = if (matched.isNotEmpty()) addTracksToPlaylist(id, matched) else 0
        playlistName to added
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty())
        return playlistDao.insertPlaylist(
            PlaylistEntity(name = trimmed, description = description.trim())
        )
    }

    suspend fun updatePlaylist(playlistId: Long, name: String, description: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            playlistDao.updatePlaylistDetails(playlistId, trimmed, description.trim())
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylistById(playlistId)
    }

    suspend fun addTracksToPlaylist(playlistId: Long, tracks: List<AudioTrack>): Int {
        var pos = playlistDao.getMaxPosition(playlistId) + 1
        var insertedCount = 0
        tracks.forEach { track ->
            val rowId = playlistDao.insertPlaylistTrack(
                PlaylistTrackEntity.fromAudioTrack(
                    playlistId = playlistId,
                    track = track,
                    position = pos
                )
            )
            if (rowId != -1L) {
                pos++
                insertedCount++
            }
        }
        return insertedCount
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, entryId: Long) {
        playlistDao.deleteTrackFromPlaylist(playlistId, entryId)
    }

    suspend fun removeTracksFromPlaylist(playlistId: Long, entryIds: List<Long>): Int {
        if (entryIds.isEmpty()) return 0
        val distinct = entryIds.distinct()
        distinct.chunked(500).forEach { chunk ->
            playlistDao.deleteTracksFromPlaylist(playlistId, chunk)
        }
        return distinct.size
    }

    suspend fun removeImportedTracksByUris(uris: List<String>): Int {
        if (uris.isEmpty()) return 0
        val distinct = uris.distinct()
        distinct.chunked(500).forEach { chunk ->
            importedTrackDao.deleteByUris(chunk)
        }
        evictRemovedUrisInBackground(distinct)
        return distinct.size
    }

    suspend fun cleanupDeletedTracks(tracks: List<AudioTrack>) {
        if (tracks.isEmpty()) return
        val distinctIds = tracks.map { it.id }.distinct()
        val distinctUris = tracks.map { it.contentUri }.distinct()
        val idSet = distinctIds.toHashSet()
        val uriSet = distinctUris.toHashSet()

        withContext(Dispatchers.IO) {
            distinctIds.chunked(500).forEach { chunk ->
                runCatching { playlistDao.deleteTracksFromAllPlaylists(chunk) }
                runCatching { trackStatsDao.deleteStatsForTracks(chunk) }
                runCatching { trackStatsDao.deleteHistoryForTracks(chunk) }
                runCatching { trackTagOverrideDao.deleteOverridesForTracks(chunk) }
                runCatching { trackLyricsDao.deleteLyricsForTracks(chunk) }
                runCatching { trackLyricsTranslationDao?.deleteTranslationsForTracks(chunk) }
            }
            val importedUris = tracks.filter { it.isSafImported }.map { it.contentUri }.distinct()
            importedUris.chunked(500).forEach { chunk ->
                runCatching { importedTrackDao.deleteByUris(chunk) }
            }

            mediaStoreTracksFlow.update { current ->
                current.filterNot { it.id in idSet || it.contentUri in uriSet }
            }
            val removedSdByTree = mutableMapOf<String, Int>()
            sdTracksFlow.update { current ->
                current.filterNot { track ->
                    val match = track.id in idSet || track.contentUri in uriSet
                    val treeUri = track.sourceTreeUri
                    if (match && !treeUri.isNullOrBlank()) {
                        removedSdByTree[treeUri] = (removedSdByTree[treeUri] ?: 0) + 1
                    }
                    match
                }
            }
            if (removedSdByTree.isNotEmpty()) {
                _sdCardFolders.update { folders ->
                    folders.map { folder ->
                        val dec = removedSdByTree[folder.treeUri] ?: 0
                        if (dec > 0) folder.copy(trackCount = (folder.trackCount - dec).coerceAtLeast(0))
                        else folder
                    }
                }
            }
        }
        evictRemovedUrisInBackground(distinctUris)
    }

    suspend fun moveTrackInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) {
        playlistDao.reorderTrack(playlistId, fromIndex, toIndex)
    }
}
