package com.example.data.local

import android.content.Context
import com.example.R
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.model.SdCardFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

enum class AutoScanInterval(val hours: Int, val labelRes: Int) {
    MANUAL(0, R.string.settings_auto_scan_manual),
    HOURLY(1, R.string.settings_auto_scan_1h),
    EVERY_6_HOURS(6, R.string.settings_auto_scan_6h),
    EVERY_12_HOURS(12, R.string.settings_auto_scan_12h),
    DAILY(24, R.string.settings_auto_scan_24h);

    fun shouldAutoScan(lastScanAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (hours <= 0) return false
        if (lastScanAtMs <= 0L) return true
        return (nowMs - lastScanAtMs) >= hours * MILLIS_PER_HOUR
    }

    companion object {
        private const val MILLIS_PER_HOUR = 3_600_000L

        fun fromHours(hours: Int): AutoScanInterval {
            return entries.firstOrNull { it.hours == hours } ?: EVERY_6_HOURS
        }
    }
}

data class CachedLibrarySnapshot(
    val lastScanAtMs: Long,
    val mediaStoreTracks: List<AudioTrack>,
    val sdTracks: List<AudioTrack>,
    val sdCardFolders: List<SdCardFolder>
)

@Serializable
private data class CachedTrackDto(
    val id: String,
    val contentUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long = 0L,
    val albumArtUri: String? = null,
    val durationMs: Long = 0L,
    val formatName: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val dateAddedSec: Long = 0L,
    val folderName: String,
    val isSafImported: Boolean = false,
    val albumArtist: String = "",
    val genre: String = "",
    val year: Int = 0,
    val trackNumber: Int = 0,
    val discNumber: Int = 1,
    val filePath: String = "",
    val isDocumentTreeTrack: Boolean = false,
    val sourceTreeUri: String? = null
)

@Serializable
private data class CachedSdFolderDto(
    val treeUri: String,
    val displayName: String,
    val trackCount: Int = 0,
    val addedAtMs: Long = 0L
)

@Serializable
private data class CachedLibrarySnapshotDto(
    val version: Int = CACHE_VERSION,
    val lastScanAtMs: Long = 0L,
    val mediaStoreTracks: List<CachedTrackDto> = emptyList(),
    val sdTracks: List<CachedTrackDto> = emptyList(),
    val sdCardFolders: List<CachedSdFolderDto> = emptyList()
)

private const val CACHE_VERSION = 1
private const val CACHE_FILE_NAME = "library_cache_v1.json"

/**
 * Persists the scanned MediaStore and SD folder track catalog to internal storage so
 * the app can render the user's library almost instantaneously on startup without
 * forcing a full storage scan on every launch.
 */
class LibraryCacheStore(context: Context) {
    private val cacheFile = File(context.applicationContext.filesDir, CACHE_FILE_NAME)
    private val tempFile = File(context.applicationContext.filesDir, "$CACHE_FILE_NAME.tmp")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    suspend fun load(): CachedLibrarySnapshot? = withContext(Dispatchers.IO) {
        if (!cacheFile.isFile) return@withContext null
        runCatching {
            val raw = cacheFile.readText()
            if (raw.isBlank()) return@withContext null
            val dto = json.decodeFromString<CachedLibrarySnapshotDto>(raw)
            if (dto.version != CACHE_VERSION) return@withContext null
            CachedLibrarySnapshot(
                lastScanAtMs = dto.lastScanAtMs,
                mediaStoreTracks = dto.mediaStoreTracks.map { it.toAudioTrack() },
                sdTracks = dto.sdTracks.map { it.toAudioTrack() },
                sdCardFolders = dto.sdCardFolders.map {
                    SdCardFolder(
                        treeUri = it.treeUri,
                        displayName = it.displayName,
                        trackCount = it.trackCount,
                        addedAtMs = it.addedAtMs
                    )
                }
            )
        }.getOrNull()
    }

    suspend fun save(snapshot: CachedLibrarySnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val dto = CachedLibrarySnapshotDto(
                version = CACHE_VERSION,
                lastScanAtMs = snapshot.lastScanAtMs,
                mediaStoreTracks = snapshot.mediaStoreTracks.map { it.toDto() },
                sdTracks = snapshot.sdTracks.map { it.toDto() },
                sdCardFolders = snapshot.sdCardFolders.map {
                    CachedSdFolderDto(
                        treeUri = it.treeUri,
                        displayName = it.displayName,
                        trackCount = it.trackCount,
                        addedAtMs = it.addedAtMs
                    )
                }
            )
            val encoded = json.encodeToString(dto)
            cacheFile.parentFile?.mkdirs()
            tempFile.writeText(encoded)
            if (!tempFile.renameTo(cacheFile)) {
                if (cacheFile.exists()) cacheFile.delete()
                if (!tempFile.renameTo(cacheFile)) {
                    cacheFile.writeText(encoded)
                    tempFile.delete()
                }
            }
        }
    }

    private fun AudioTrack.toDto(): CachedTrackDto = CachedTrackDto(
        id = id,
        contentUri = contentUri,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        albumArtUri = albumArtUri,
        durationMs = durationMs,
        formatName = format.name,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        dateAddedSec = dateAddedSec,
        folderName = folderName,
        isSafImported = isSafImported,
        albumArtist = albumArtist,
        genre = genre,
        year = year,
        trackNumber = trackNumber,
        discNumber = discNumber,
        filePath = filePath,
        isDocumentTreeTrack = isDocumentTreeTrack,
        sourceTreeUri = sourceTreeUri
    )

    private fun CachedTrackDto.toAudioTrack(): AudioTrack = AudioTrack(
        id = id,
        contentUri = contentUri,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        albumArtUri = albumArtUri,
        durationMs = durationMs,
        format = AudioFormat.entries.firstOrNull { it.name == formatName } ?: AudioFormat.MP3,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        dateAddedSec = dateAddedSec,
        folderName = folderName,
        isSafImported = isSafImported,
        albumArtist = albumArtist,
        genre = genre,
        year = year,
        trackNumber = trackNumber,
        discNumber = discNumber,
        filePath = filePath,
        isDocumentTreeTrack = isDocumentTreeTrack,
        sourceTreeUri = sourceTreeUri
    )
}
