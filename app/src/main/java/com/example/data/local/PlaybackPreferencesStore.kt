package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.annotation.VisibleForTesting
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.example.ai.TranslationEngine
import com.example.model.AppThemeMode
import com.example.model.AppearancePreferences
import com.example.model.ArtistSplitSettings
import com.example.model.AudioSettings
import com.example.model.AudioTrack
import com.example.model.CollectionLayoutPreferences
import com.example.model.FastScrollStyle
import com.example.model.ArtistAlbumSortOrder
import com.example.model.CollectionViewStyle
import com.example.model.CustomThemeColors
import com.example.model.EqPreset
import com.example.model.HeadphoneEqProfile
import com.example.model.SdCardFolder
import com.example.model.ThemePreset
import com.example.model.VisualizerColorMode
import com.example.model.VisualizerDensity
import com.example.model.VisualizerPreferences
import com.example.model.VisualizerStyle
import com.example.playback.PlaybackShuffleMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

@Serializable
private data class VisualizerPreferencesDto(
    val enabled: Boolean = true,
    val styleName: String = VisualizerStyle.BARS.name,
    val densityName: String = VisualizerDensity.MEDIUM.name,
    val colorModeName: String = VisualizerColorMode.DYNAMIC_ARTWORK.name
)

@Serializable
private data class CollectionLayoutPreferencesDto(
    val viewStyleName: String = CollectionViewStyle.GRID.name,
    val columnsPerRow: Int = 2,
    val fastScrollStyleName: String = FastScrollStyle.SIMPLE.name,
    val artistAlbumSortOrderName: String = ArtistAlbumSortOrder.CHRONOLOGICAL.name
)

@Serializable
data class SavedMediaItemSnapshot(
    val id: String,
    val contentUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtUri: String? = null,
    val formatName: String = "MP3",
    val durationMs: Long = 0L
)

@Serializable
data class SavedPlaybackSession(
    val items: List<SavedMediaItemSnapshot> = emptyList(),
    val currentIndex: Int = 0,
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF
)

@Serializable
data class ExactPlaybackSession(
    val lastTrackId: String,
    val lastQueueTrackIds: List<String> = emptyList(),
    val lastQueueIndex: Int = 0,
    val lastPositionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF
)

@Serializable
private data class ExactPositionStateDto(
    val trackId: String,
    val queueIndex: Int = 0,
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val savedIndex: Int = -1
)

data class RestoredQueuePlan(
    val tracks: List<AudioTrack>,
    val startIndex: Int,
    val positionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: Int
)

object PlaybackSessionRestorePlanner {
    fun buildPlan(
        saved: ExactPlaybackSession,
        libraryTracks: List<AudioTrack>
    ): RestoredQueuePlan? {
        if (libraryTracks.isEmpty() || saved.lastTrackId.isBlank()) return null
        val trackById = libraryTracks.associateBy { it.id }
        val reconstructed = if (saved.lastQueueTrackIds.isNotEmpty()) {
            saved.lastQueueTrackIds.mapNotNull { trackById[it] }
        } else {
            emptyList()
        }
        val queue = if (reconstructed.isNotEmpty()) {
            reconstructed
        } else {
            val single = trackById[saved.lastTrackId] ?: return null
            listOf(single)
        }
        val matchingIndices = queue.indices.filter { queue[it].id == saved.lastTrackId }
        val resolvedIndex = if (matchingIndices.isNotEmpty()) {
            matchingIndices.minByOrNull { abs(it - saved.lastQueueIndex) } ?: matchingIndices.first()
        } else {
            saved.lastQueueIndex.coerceIn(0, queue.lastIndex)
        }
        val resolvedPosMs = if (queue[resolvedIndex].id == saved.lastTrackId) {
            saved.lastPositionMs.coerceAtLeast(0L)
        } else {
            0L
        }
        return RestoredQueuePlan(
            tracks = queue,
            startIndex = resolvedIndex,
            positionMs = resolvedPosMs,
            shuffleEnabled = saved.shuffleEnabled,
            repeatMode = saved.repeatMode
        )
    }
}

@Serializable
private data class AudioSettingsDto(
    val eqEnabled: Boolean = false,
    val eqPresetName: String = EqPreset.FLAT.name,
    val bandGainsMb: List<Int> = List(10) { 0 },
    val preampDb: Float = 0f,
    val activeProfileId: String? = null,
    val activeProfileName: String? = null,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val crossfadeSeconds: Int = 0,
    val gaplessEnabled: Boolean = true,
    val replayGainEnabled: Boolean = false,
    val replayGainPreampDb: Float = 3.0f,
    val replayGainUntaggedPreampDb: Float = -4.0f,
    val playbackSpeed: Float = 1.0f,
    val stereoBalance: Float = 0f,
    val dynamicArtworkColors: Boolean = true,
    val fadeOnPauseEnabled: Boolean = false
)

@Serializable
private data class CustomEqProfileDto(
    val id: String,
    val name: String,
    val preampDb: Float = 0f,
    val bandGainsMb: List<Int> = List(10) { 0 }
)

@Serializable
private data class PersistedTreeFolderDto(
    val treeUri: String,
    val displayName: String,
    val addedAtMs: Long = 0L
)

@Serializable
private data class AppearancePreferencesDto(
    val themeModeName: String = AppThemeMode.DARK.name,
    val presetName: String = ThemePreset.COPPER_AMBER.name,
    val primaryArgb: Long = 0xFFF5A623L,
    val secondaryArgb: Long = 0xFF38BDF8L,
    val backgroundArgb: Long = 0xFF0C0E13L,
    val surfaceArgb: Long = 0xFF14171FL,
    val textArgb: Long? = null,
    val dynamicArtworkColors: Boolean = true
)

@Serializable
private data class ArtistSplitSettingsDto(
    val enabled: Boolean = false,
    val splitOnSlash: Boolean = true,
    val splitOnSemicolon: Boolean = true,
    val splitOnFeat: Boolean = true,
    val splitOnComma: Boolean = true,
    val splitOnAmpersand: Boolean = true,
    val customExceptions: List<String> = emptyList()
)

class PlaybackPreferencesStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secretsPrefs = appContext.getSharedPreferences(SECRETS_PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    @VisibleForTesting
    @Volatile
    var queueSerializationCount: Int = 0
        private set

    @VisibleForTesting
    @Volatile
    var positionWriteCount: Int = 0
        private set

    @VisibleForTesting
    fun resetTestCounters() {
        queueSerializationCount = 0
        positionWriteCount = 0
    }

    init {
        migrateLegacySecretsIfNeeded()
        clearRetiredAccountData()
    }

    private fun clearRetiredAccountData() {
        val keys = listOf(
            "lfm_session_key",
            "lfm_username",
            "lfm_avatar_url",
            "lfm_api_key_override",
            "lfm_shared_secret_override",
            "lfm_auth_pending_at_ms"
        )
        prefs.edit().apply { keys.forEach { remove(it) } }.apply()
        secretsPrefs.edit().apply { keys.forEach { remove(it) } }.apply()
    }

    private fun migrateLegacySecretsIfNeeded() {
        val secretKeys = listOf(
            KEY_DEEPSEEK_API_KEY
        )
        val hasLegacy = secretKeys.any { prefs.contains(it) }
        if (!hasLegacy) return

        synchronized(secretsMigrationLock) {
            if (secretKeys.none { prefs.contains(it) }) return
            val secretsEditor = secretsPrefs.edit()
            var copiedAny = false
            for (key in secretKeys) {
                if (prefs.contains(key)) {
                    val value = prefs.getString(key, null)
                    if (value != null && !secretsPrefs.contains(key)) {
                        secretsEditor.putString(key, value)
                        copiedAny = true
                    }
                }
            }
            val committed = if (copiedAny) secretsEditor.commit() else true
            if (committed) {
                prefs.edit().apply {
                    secretKeys.forEach { remove(it) }
                }.commit()
            }
        }
    }

    fun loadAudioSettings(): AudioSettings {
        val raw = prefs.getString(KEY_AUDIO_SETTINGS, null) ?: return AudioSettings()
        return runCatching {
            val dto = json.decodeFromString<AudioSettingsDto>(raw)
            AudioSettings(
                eqEnabled = dto.eqEnabled,
                eqPreset = EqPreset.entries.firstOrNull { it.name == dto.eqPresetName } ?: EqPreset.FLAT,
                bandGainsMb = EqPreset.normalizeToTenBands(dto.bandGainsMb),
                preampDb = dto.preampDb.takeIf { it.isFinite() }?.coerceIn(-12f, 12f) ?: 0f,
                activeProfileId = dto.activeProfileId,
                activeProfileName = dto.activeProfileName,
                bassBoostStrength = dto.bassBoostStrength.coerceIn(0, 1000),
                virtualizerStrength = dto.virtualizerStrength.coerceIn(0, 1000),
                crossfadeSeconds = dto.crossfadeSeconds.coerceIn(0, 12),
                gaplessEnabled = dto.gaplessEnabled,
                replayGainEnabled = dto.replayGainEnabled,
                replayGainPreampDb = dto.replayGainPreampDb.takeIf { it.isFinite() }?.coerceIn(-6f, 12f) ?: 3.0f,
                replayGainUntaggedPreampDb = dto.replayGainUntaggedPreampDb.takeIf { it.isFinite() }?.coerceIn(-12f, 0f) ?: -4.0f,
                playbackSpeed = dto.playbackSpeed.coerceIn(0.5f, 2.0f),
                stereoBalance = dto.stereoBalance.coerceIn(-1f, 1f),
                dynamicArtworkColors = dto.dynamicArtworkColors,
                fadeOnPauseEnabled = dto.fadeOnPauseEnabled
            )
        }.getOrDefault(AudioSettings())
    }

    fun saveAudioSettings(settings: AudioSettings) {
        val dto = AudioSettingsDto(
            eqEnabled = settings.eqEnabled,
            eqPresetName = settings.eqPreset.name,
            bandGainsMb = EqPreset.normalizeToTenBands(settings.bandGainsMb),
            preampDb = settings.preampDb.takeIf { it.isFinite() }?.coerceIn(-12f, 12f) ?: 0f,
            activeProfileId = settings.activeProfileId,
            activeProfileName = settings.activeProfileName,
            bassBoostStrength = settings.bassBoostStrength,
            virtualizerStrength = settings.virtualizerStrength,
            crossfadeSeconds = settings.crossfadeSeconds,
            gaplessEnabled = settings.gaplessEnabled,
            replayGainEnabled = settings.replayGainEnabled,
            replayGainPreampDb = settings.replayGainPreampDb.takeIf { it.isFinite() }?.coerceIn(-6f, 12f) ?: 3.0f,
            replayGainUntaggedPreampDb = settings.replayGainUntaggedPreampDb.takeIf { it.isFinite() }?.coerceIn(-12f, 0f) ?: -4.0f,
            playbackSpeed = settings.playbackSpeed,
            stereoBalance = settings.stereoBalance,
            dynamicArtworkColors = settings.dynamicArtworkColors,
            fadeOnPauseEnabled = settings.fadeOnPauseEnabled
        )
        runCatching {
            prefs.edit().putString(KEY_AUDIO_SETTINGS, json.encodeToString(dto)).apply()
        }
    }

    fun loadCustomEqProfiles(): List<HeadphoneEqProfile> {
        val raw = prefs.getString(KEY_CUSTOM_EQ_PROFILES, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<CustomEqProfileDto>>(raw).map { dto ->
                HeadphoneEqProfile(
                    id = dto.id,
                    brand = "Personal",
                    model = dto.name,
                    formFactor = "Perfil guardado",
                    preampDb = dto.preampDb.takeIf { it.isFinite() }?.coerceIn(-12f, 12f) ?: 0f,
                    bandGainsMb = EqPreset.normalizeToTenBands(dto.bandGainsMb),
                    isCustom = true
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomEqProfile(profile: HeadphoneEqProfile): List<HeadphoneEqProfile> {
        val current = loadCustomEqProfiles().filterNot { it.id == profile.id }
        val updated = listOf(profile.copy(isCustom = true, bandGainsMb = EqPreset.normalizeToTenBands(profile.bandGainsMb))) + current
        saveCustomEqProfiles(updated)
        return updated
    }

    fun deleteCustomEqProfile(profileId: String): List<HeadphoneEqProfile> {
        val updated = loadCustomEqProfiles().filterNot { it.id == profileId }
        saveCustomEqProfiles(updated)
        return updated
    }

    fun renameCustomEqProfile(profileId: String, newName: String): List<HeadphoneEqProfile> {
        val updated = com.example.model.EqualizerProCalculator.resolveRenameForCustomProfiles(
            profiles = loadCustomEqProfiles(),
            profileId = profileId,
            newName = newName
        )
        saveCustomEqProfiles(updated)
        return updated
    }

    fun saveCustomEqProfiles(profiles: List<HeadphoneEqProfile>) {
        val dtos = profiles.map {
            CustomEqProfileDto(
                id = it.id,
                name = it.model,
                preampDb = it.preampDb,
                bandGainsMb = EqPreset.normalizeToTenBands(it.bandGainsMb)
            )
        }
        runCatching {
            prefs.edit().putString(KEY_CUSTOM_EQ_PROFILES, json.encodeToString(dtos)).apply()
        }
    }

    fun loadAppearancePreferences(): AppearancePreferences {
        val raw = prefs.getString(KEY_APPEARANCE_PREFS, null)
        if (raw == null) {
            return AppearancePreferences(
                dynamicArtworkColors = loadAudioSettings().dynamicArtworkColors
            )
        }
        return runCatching {
            val dto = json.decodeFromString<AppearancePreferencesDto>(raw)
            AppearancePreferences(
                themeMode = AppThemeMode.entries.firstOrNull { it.name == dto.themeModeName } ?: AppThemeMode.DARK,
                preset = ThemePreset.entries.firstOrNull { it.name == dto.presetName } ?: ThemePreset.COPPER_AMBER,
                customColors = CustomThemeColors(
                    primaryArgb = dto.primaryArgb,
                    secondaryArgb = dto.secondaryArgb,
                    backgroundArgb = dto.backgroundArgb,
                    surfaceArgb = dto.surfaceArgb,
                    textArgb = dto.textArgb
                ),
                dynamicArtworkColors = dto.dynamicArtworkColors
            )
        }.getOrDefault(
            AppearancePreferences(dynamicArtworkColors = loadAudioSettings().dynamicArtworkColors)
        )
    }

    fun saveAppearancePreferences(appearance: AppearancePreferences) {
        val dto = AppearancePreferencesDto(
            themeModeName = appearance.themeMode.name,
            presetName = appearance.preset.name,
            primaryArgb = appearance.customColors.primaryArgb,
            secondaryArgb = appearance.customColors.secondaryArgb,
            backgroundArgb = appearance.customColors.backgroundArgb,
            surfaceArgb = appearance.customColors.surfaceArgb,
            textArgb = appearance.customColors.textArgb,
            dynamicArtworkColors = appearance.dynamicArtworkColors
        )
        runCatching {
            prefs.edit().putString(KEY_APPEARANCE_PREFS, json.encodeToString(dto)).apply()
            val currentAudio = loadAudioSettings()
            if (currentAudio.dynamicArtworkColors != appearance.dynamicArtworkColors) {
                saveAudioSettings(currentAudio.copy(dynamicArtworkColors = appearance.dynamicArtworkColors))
            }
        }
    }

    private val sessionCacheLock = Any()
    @Volatile
    private var cachedSavedSession: SavedPlaybackSession? = null
    @Volatile
    private var cachedExactSession: ExactPlaybackSession? = null

    fun savePlaybackSession(
        session: SavedPlaybackSession,
        synchronous: Boolean = false
    ) {
        if (session.items.isEmpty()) return
        synchronized(sessionCacheLock) {
            cachedSavedSession = session
            queueSerializationCount++
            runCatching {
                val editor = prefs.edit().putString(KEY_SAVED_SESSION, json.encodeToString(session))
                if (synchronous) editor.commit() else editor.apply()
            }
        }
    }

    fun loadPlaybackSession(): SavedPlaybackSession? {
        cachedSavedSession?.let { return it }
        return synchronized(sessionCacheLock) {
            loadPlaybackSessionUnlocked()
        }
    }

    fun saveExactPlaybackSession(
        session: ExactPlaybackSession,
        synchronous: Boolean = false
    ) {
        if (session.lastTrackId.isBlank()) return
        synchronized(sessionCacheLock) {
            val capped = capExactSessionQueue(session)
            cachedExactSession = capped
            queueSerializationCount++
            val savedIdx = cachedSavedSession?.items?.indexOfFirst { it.id == capped.lastTrackId } ?: -1
            val posDto = ExactPositionStateDto(
                trackId = capped.lastTrackId,
                queueIndex = capped.lastQueueIndex,
                positionMs = capped.lastPositionMs,
                shuffleEnabled = capped.shuffleEnabled,
                repeatMode = capped.repeatMode,
                savedIndex = savedIdx
            )
            runCatching {
                val editor = prefs.edit()
                    .putString(KEY_EXACT_SESSION, json.encodeToString(capped))
                    .putString(KEY_EXACT_POSITION_STATE, json.encodeToString(posDto))
                if (synchronous) editor.commit() else editor.apply()
            }
        }
    }

    fun loadExactPlaybackSession(): ExactPlaybackSession? {
        cachedExactSession?.let { return it }
        return synchronized(sessionCacheLock) {
            loadExactPlaybackSessionUnlocked()
        }
    }

    /**
     * Fast path for periodic position ticks, pauses, and seeks when the queue structure has not
     * changed: updates cached exact & fallback session metadata in memory and persists ONLY the
     * tiny [ExactPositionStateDto] record without re-serializing queue JSON.
     */
    fun updateExactPosition(
        trackId: String,
        queueIndex: Int,
        positionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: Int,
        synchronous: Boolean = false
    ): Boolean {
        if (trackId.isBlank()) return false
        val safePos = positionMs.coerceAtLeast(0L)
        return synchronized(sessionCacheLock) {
            val existing = loadExactPlaybackSessionUnlocked() ?: return@synchronized false
            if (existing.lastQueueTrackIds.isEmpty()) return@synchronized false
            val clampedIdx = queueIndex.coerceIn(0, existing.lastQueueTrackIds.lastIndex)
            if (existing.lastQueueTrackIds[clampedIdx] != trackId && trackId !in existing.lastQueueTrackIds) {
                return@synchronized false
            }
            val resolvedIdx = if (existing.lastQueueTrackIds[clampedIdx] == trackId) {
                clampedIdx
            } else {
                val matching = existing.lastQueueTrackIds.indices.filter { existing.lastQueueTrackIds[it] == trackId }
                matching.minByOrNull { abs(it - existing.lastQueueIndex) } ?: return@synchronized false
            }

            val updatedExact = existing.copy(
                lastTrackId = trackId,
                lastQueueIndex = resolvedIdx,
                lastPositionMs = safePos,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode
            )
            cachedExactSession = updatedExact

            val existingSaved = loadPlaybackSessionUnlocked()
            val savedIdx = existingSaved?.items?.indexOfFirst { it.id == trackId } ?: -1
            if (existingSaved != null && savedIdx >= 0) {
                cachedSavedSession = existingSaved.copy(
                    currentIndex = savedIdx,
                    positionMs = safePos,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode
                )
            }

            val posDto = ExactPositionStateDto(
                trackId = trackId,
                queueIndex = resolvedIdx,
                positionMs = safePos,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                savedIndex = savedIdx
            )
            positionWriteCount++
            runCatching {
                val editor = prefs.edit().putString(KEY_EXACT_POSITION_STATE, json.encodeToString(posDto))
                if (synchronous) editor.commit() else editor.apply()
            }
            true
        }
    }

    private fun loadExactPositionStateUnlocked(): ExactPositionStateDto? {
        val raw = prefs.getString(KEY_EXACT_POSITION_STATE, null) ?: return null
        return runCatching {
            json.decodeFromString<ExactPositionStateDto>(raw)
        }.getOrNull()?.takeIf { it.trackId.isNotBlank() }
    }

    private fun loadPlaybackSessionUnlocked(): SavedPlaybackSession? {
        cachedSavedSession?.let { return it }
        val raw = prefs.getString(KEY_SAVED_SESSION, null) ?: return null
        val base = runCatching {
            json.decodeFromString<SavedPlaybackSession>(raw)
        }.getOrNull()?.takeIf { it.items.isNotEmpty() } ?: return null
        val posOverride = loadExactPositionStateUnlocked()
        val merged = if (posOverride != null) {
            val idx = if (posOverride.savedIndex in base.items.indices && base.items[posOverride.savedIndex].id == posOverride.trackId) {
                posOverride.savedIndex
            } else {
                base.items.indexOfFirst { it.id == posOverride.trackId }
            }
            if (idx >= 0) {
                base.copy(
                    currentIndex = idx,
                    positionMs = posOverride.positionMs.coerceAtLeast(0L),
                    shuffleEnabled = posOverride.shuffleEnabled,
                    repeatMode = posOverride.repeatMode
                )
            } else {
                base
            }
        } else {
            base
        }
        cachedSavedSession = merged
        return merged
    }

    private fun loadExactPlaybackSessionUnlocked(): ExactPlaybackSession? {
        cachedExactSession?.let { return it }
        val raw = prefs.getString(KEY_EXACT_SESSION, null) ?: return null
        val base = runCatching {
            json.decodeFromString<ExactPlaybackSession>(raw)
        }.getOrNull()?.takeIf { it.lastTrackId.isNotBlank() } ?: return null
        val posOverride = loadExactPositionStateUnlocked()
        val merged = if (posOverride != null && base.lastQueueTrackIds.isNotEmpty()) {
            val clampedIdx = posOverride.queueIndex.coerceIn(0, base.lastQueueTrackIds.lastIndex)
            val resolvedIdx = when {
                base.lastQueueTrackIds[clampedIdx] == posOverride.trackId -> clampedIdx
                posOverride.trackId in base.lastQueueTrackIds -> {
                    base.lastQueueTrackIds.indices
                        .filter { base.lastQueueTrackIds[it] == posOverride.trackId }
                        .minByOrNull { abs(it - base.lastQueueIndex) }
                        ?: -1
                }
                else -> -1
            }
            if (resolvedIdx >= 0) {
                base.copy(
                    lastTrackId = posOverride.trackId,
                    lastQueueIndex = resolvedIdx,
                    lastPositionMs = posOverride.positionMs.coerceAtLeast(0L),
                    shuffleEnabled = posOverride.shuffleEnabled,
                    repeatMode = posOverride.repeatMode
                )
            } else {
                base
            }
        } else {
            base
        }
        cachedExactSession = merged
        return merged
    }

    fun updateExactFromService(
        trackId: String,
        windowTrackIds: List<String>,
        windowIndex: Int,
        positionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: Int,
        synchronous: Boolean = false
    ) {
        if (trackId.isBlank()) return
        val safePos = positionMs.coerceAtLeast(0L)
        synchronized(sessionCacheLock) {
            val existing = loadExactPlaybackSessionUnlocked()
            val canReuseExistingQueue = existing != null &&
                existing.lastQueueTrackIds.size >= windowTrackIds.size &&
                trackId in existing.lastQueueTrackIds
            if (canReuseExistingQueue && existing != null) {
                val matching = existing.lastQueueTrackIds.indices.filter { existing.lastQueueTrackIds[it] == trackId }
                val bestIdx = matching.minByOrNull { abs(it - existing.lastQueueIndex) } ?: matching.first()
                cachedExactSession = existing.copy(
                    lastTrackId = trackId,
                    lastQueueIndex = bestIdx,
                    lastPositionMs = safePos,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode
                )
                val existingSaved = loadPlaybackSessionUnlocked()
                val savedIdx = existingSaved?.items?.indexOfFirst { it.id == trackId } ?: -1
                if (existingSaved != null && savedIdx >= 0) {
                    cachedSavedSession = existingSaved.copy(
                        currentIndex = savedIdx,
                        positionMs = safePos,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode
                    )
                }
                val posDto = ExactPositionStateDto(
                    trackId = trackId,
                    queueIndex = bestIdx,
                    positionMs = safePos,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode,
                    savedIndex = savedIdx
                )
                positionWriteCount++
                runCatching {
                    val editor = prefs.edit().putString(KEY_EXACT_POSITION_STATE, json.encodeToString(posDto))
                    if (synchronous) editor.commit() else editor.apply()
                }
            } else {
                val safeIds = if (windowTrackIds.isNotEmpty()) windowTrackIds else listOf(trackId)
                val safeIdx = windowIndex.coerceIn(0, safeIds.lastIndex)
                val capped = capExactSessionQueue(
                    ExactPlaybackSession(
                        lastTrackId = trackId,
                        lastQueueTrackIds = safeIds,
                        lastQueueIndex = safeIdx,
                        lastPositionMs = safePos,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode
                    )
                )
                cachedExactSession = capped
                queueSerializationCount++
                val posDto = ExactPositionStateDto(
                    trackId = capped.lastTrackId,
                    queueIndex = capped.lastQueueIndex,
                    positionMs = capped.lastPositionMs,
                    shuffleEnabled = capped.shuffleEnabled,
                    repeatMode = capped.repeatMode
                )
                runCatching {
                    val editor = prefs.edit()
                        .putString(KEY_EXACT_SESSION, json.encodeToString(capped))
                        .putString(KEY_EXACT_POSITION_STATE, json.encodeToString(posDto))
                    if (synchronous) editor.commit() else editor.apply()
                }
            }
        }
    }

    private fun capExactSessionQueue(session: ExactPlaybackSession): ExactPlaybackSession {
        val ids = session.lastQueueTrackIds
        if (ids.size <= MAX_EXACT_QUEUE_IDS) {
            val safeIdx = if (ids.isEmpty()) 0 else session.lastQueueIndex.coerceIn(0, ids.lastIndex)
            return session.copy(
                lastQueueIndex = safeIdx,
                lastPositionMs = session.lastPositionMs.coerceAtLeast(0L)
            )
        }
        val clampedIdx = session.lastQueueIndex.coerceIn(0, ids.lastIndex)
        val half = MAX_EXACT_QUEUE_IDS / 2
        val start = (clampedIdx - half).coerceIn(0, ids.size - MAX_EXACT_QUEUE_IDS)
        val end = (start + MAX_EXACT_QUEUE_IDS).coerceAtMost(ids.size)
        return session.copy(
            lastQueueTrackIds = ids.subList(start, end),
            lastQueueIndex = (clampedIdx - start).coerceIn(0, (end - start - 1).coerceAtLeast(0)),
            lastPositionMs = session.lastPositionMs.coerceAtLeast(0L)
        )
    }

    fun savedItemToMediaItem(snap: SavedMediaItemSnapshot): MediaItem {
        val artwork = Uri.parse(snap.albumArtUri ?: snap.contentUri)
        val metadata = MediaMetadata.Builder()
            .setTitle(snap.title)
            .setDisplayTitle(snap.title)
            .setArtist(snap.artist)
            .setAlbumTitle(snap.album)
            .setArtworkUri(artwork)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .build()
        return MediaItem.Builder()
            .setMediaId(snap.id)
            .setUri(Uri.parse(snap.contentUri))
            .setMediaMetadata(metadata)
            .build()
    }

    fun loadSdCardFolders(): List<SdCardFolder> {
        val raw = prefs.getString(KEY_SD_TREE_FOLDERS, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<PersistedTreeFolderDto>>(raw).map {
                SdCardFolder(
                    treeUri = it.treeUri,
                    displayName = it.displayName,
                    addedAtMs = it.addedAtMs
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveSdCardFolders(folders: List<SdCardFolder>) {
        val dtos = folders.distinctBy { it.treeUri }.map {
            PersistedTreeFolderDto(
                treeUri = it.treeUri,
                displayName = it.displayName,
                addedAtMs = it.addedAtMs
            )
        }
        runCatching {
            prefs.edit().putString(KEY_SD_TREE_FOLDERS, json.encodeToString(dtos)).apply()
        }
    }

    fun addSdCardFolder(folder: SdCardFolder): List<SdCardFolder> {
        val current = loadSdCardFolders().filterNot { it.treeUri == folder.treeUri }
        val updated = current + folder
        saveSdCardFolders(updated)
        return updated
    }

    fun removeSdCardFolder(treeUri: String): List<SdCardFolder> {
        val updated = loadSdCardFolders().filterNot { it.treeUri == treeUri }
        saveSdCardFolders(updated)
        return updated
    }

    fun loadTranslationEngine(): TranslationEngine {
        val raw = prefs.getString(KEY_TRANSLATION_ENGINE, null)
        return if (raw != null) {
            TranslationEngine.fromName(raw)
        } else if (com.example.ai.DeepLLyricsTranslator.isValidApiKey(loadDeepLApiKey())) {
            TranslationEngine.DEEPL
        } else {
            TranslationEngine.GOOGLE
        }
    }

    fun saveTranslationEngine(engine: TranslationEngine) {
        runCatching {
            prefs.edit().putString(KEY_TRANSLATION_ENGINE, engine.name).apply()
        }
    }

    fun loadDeepSeekApiKey(): String =
        secretsPrefs.getString(KEY_DEEPSEEK_API_KEY, null)?.trim().orEmpty()

    fun saveDeepSeekApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        runCatching {
            secretsPrefs.edit().apply {
                if (trimmed.isEmpty()) remove(KEY_DEEPSEEK_API_KEY)
                else putString(KEY_DEEPSEEK_API_KEY, trimmed)
            }.apply()
        }
    }

    fun loadShuffleMode(): PlaybackShuffleMode =
        PlaybackShuffleMode.entries.firstOrNull {
            it.name == prefs.getString(KEY_SHUFFLE_MODE, PlaybackShuffleMode.OFF.name)
        } ?: PlaybackShuffleMode.OFF

    fun saveShuffleMode(mode: PlaybackShuffleMode) {
        prefs.edit().putString(KEY_SHUFFLE_MODE, mode.name).apply()
    }

    fun loadFetchArtistInfoEnabled(): Boolean =
        prefs.getBoolean(KEY_FETCH_ARTIST_INFO, false)

    fun saveFetchArtistInfoEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FETCH_ARTIST_INFO, enabled).apply()
    }

    fun loadDeepLApiKey(): String =
        secretsPrefs.getString(KEY_DEEPL_API_KEY, null)?.trim().orEmpty()

    fun saveDeepLApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        runCatching {
            secretsPrefs.edit().apply {
                if (trimmed.isEmpty()) remove(KEY_DEEPL_API_KEY)
                else putString(KEY_DEEPL_API_KEY, trimmed)
            }.apply()
        }
    }

    fun isAutoUpdateCheckEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_UPDATE_CHECK, true)

    fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        runCatching {
            prefs.edit().putBoolean(KEY_AUTO_UPDATE_CHECK, enabled).apply()
        }
    }

    fun loadGithubRepoUrl(defaultUrl: String = ""): String {
        return prefs.getString(KEY_GITHUB_REPO_URL, defaultUrl)?.trim().orEmpty()
    }

    fun saveGithubRepoUrl(url: String) {
        runCatching {
            prefs.edit().putString(KEY_GITHUB_REPO_URL, url.trim()).apply()
        }
    }

    fun loadLastUpdateCheckTimestampMs(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)

    fun saveLastUpdateCheckTimestampMs(timestampMs: Long) {
        runCatching {
            prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_MS, timestampMs).apply()
        }
    }

    fun loadLastNotifiedUpdateVersion(): String? = prefs.getString(KEY_LAST_NOTIFIED_VERSION, null)

    fun saveLastNotifiedUpdateVersion(version: String) {
        runCatching {
            prefs.edit().putString(KEY_LAST_NOTIFIED_VERSION, version).apply()
        }
    }

    fun loadLibrarySortOrder(): com.example.model.SortOrder {
        val raw = prefs.getString(KEY_LIBRARY_SORT_ORDER, null) ?: return com.example.model.SortOrder.RECENT
        return com.example.model.SortOrder.entries.firstOrNull { it.name == raw } ?: com.example.model.SortOrder.RECENT
    }

    fun saveLibrarySortOrder(order: com.example.model.SortOrder) {
        runCatching {
            prefs.edit().putString(KEY_LIBRARY_SORT_ORDER, order.name).apply()
        }
    }

    fun loadComputedReplayGainMap(): Map<String, Float> {
        val raw = prefs.getString(KEY_COMPUTED_REPLAY_GAIN_MAP, null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, Float>>(raw)
                .filterValues { it.isFinite() }
                .mapValues { (_, db) -> db.coerceIn(-12f, 12f) }
        }.getOrDefault(emptyMap())
    }

    fun loadComputedReplayGain(trackId: String): Float? {
        if (trackId.isBlank()) return null
        return loadComputedReplayGainMap()[trackId]
    }

    fun saveComputedReplayGainMap(entries: Map<String, Float>) {
        val clean = entries
            .filterKeys { it.isNotBlank() }
            .filterValues { it.isFinite() }
            .mapValues { (_, db) -> db.coerceIn(-12f, 12f) }
        runCatching {
            prefs.edit().putString(KEY_COMPUTED_REPLAY_GAIN_MAP, json.encodeToString(clean)).apply()
        }
    }

    fun mergeComputedReplayGains(newEntries: Map<String, Float>): Map<String, Float> {
        val merged = loadComputedReplayGainMap().toMutableMap()
        newEntries.forEach { (id, db) ->
            if (id.isNotBlank() && db.isFinite()) {
                merged[id] = db.coerceIn(-12f, 12f)
            }
        }
        saveComputedReplayGainMap(merged)
        return merged
    }

    fun clearComputedReplayGains() {
        runCatching {
            prefs.edit().remove(KEY_COMPUTED_REPLAY_GAIN_MAP).apply()
        }
    }

    fun loadArtistSplitSettings(): ArtistSplitSettings {
        val raw = prefs.getString(KEY_ARTIST_SPLIT_SETTINGS, null) ?: return ArtistSplitSettings()
        return runCatching {
            val dto = json.decodeFromString<ArtistSplitSettingsDto>(raw)
            ArtistSplitSettings(
                enabled = dto.enabled,
                splitOnSlash = dto.splitOnSlash,
                splitOnSemicolon = dto.splitOnSemicolon,
                splitOnFeat = dto.splitOnFeat,
                splitOnComma = dto.splitOnComma,
                splitOnAmpersand = dto.splitOnAmpersand,
                customExceptions = dto.customExceptions.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            )
        }.getOrDefault(ArtistSplitSettings())
    }

    fun saveArtistSplitSettings(settings: ArtistSplitSettings) {
        val dto = ArtistSplitSettingsDto(
            enabled = settings.enabled,
            splitOnSlash = settings.splitOnSlash,
            splitOnSemicolon = settings.splitOnSemicolon,
            splitOnFeat = settings.splitOnFeat,
            splitOnComma = settings.splitOnComma,
            splitOnAmpersand = settings.splitOnAmpersand,
            customExceptions = settings.customExceptions.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        )
        runCatching {
            prefs.edit().putString(KEY_ARTIST_SPLIT_SETTINGS, json.encodeToString(dto)).apply()
        }
    }

    fun loadVisualizerPreferences(): VisualizerPreferences {
        val raw = prefs.getString(KEY_VISUALIZER_PREFS, null) ?: return VisualizerPreferences()
        return runCatching {
            val dto = json.decodeFromString<VisualizerPreferencesDto>(raw)
            VisualizerPreferences(
                enabled = dto.enabled,
                style = VisualizerStyle.entries.firstOrNull { it.name == dto.styleName } ?: VisualizerStyle.BARS,
                density = VisualizerDensity.entries.firstOrNull { it.name == dto.densityName } ?: VisualizerDensity.MEDIUM,
                colorMode = VisualizerColorMode.entries.firstOrNull { it.name == dto.colorModeName }
                    ?: VisualizerColorMode.DYNAMIC_ARTWORK
            )
        }.getOrDefault(VisualizerPreferences())
    }

    fun saveVisualizerPreferences(preferences: VisualizerPreferences) {
        val dto = VisualizerPreferencesDto(
            enabled = preferences.enabled,
            styleName = preferences.style.name,
            densityName = preferences.density.name,
            colorModeName = preferences.colorMode.name
        )
        runCatching {
            prefs.edit().putString(KEY_VISUALIZER_PREFS, json.encodeToString(dto)).apply()
        }
    }

    fun loadLandscapeLyricsEnabled(): Boolean =
        prefs.getBoolean(KEY_LANDSCAPE_LYRICS_ENABLED, true)

    fun saveLandscapeLyricsEnabled(enabled: Boolean) {
        runCatching {
            prefs.edit().putBoolean(KEY_LANDSCAPE_LYRICS_ENABLED, enabled).apply()
        }
    }

    fun loadCollectionLayoutPreferences(): CollectionLayoutPreferences {
        val raw = prefs.getString(KEY_COLLECTION_LAYOUT_PREFS, null) ?: return CollectionLayoutPreferences()
        return runCatching {
            val dto = json.decodeFromString<CollectionLayoutPreferencesDto>(raw)
            CollectionLayoutPreferences(
                viewStyle = CollectionViewStyle.entries.firstOrNull { it.name == dto.viewStyleName }
                    ?: CollectionViewStyle.GRID,
                columnsPerRow = dto.columnsPerRow.coerceIn(2, 4),
                fastScrollStyle = FastScrollStyle.entries.firstOrNull { it.name == dto.fastScrollStyleName }
                    ?: FastScrollStyle.SIMPLE,
                artistAlbumSortOrder = ArtistAlbumSortOrder.entries.firstOrNull {
                    it.name == dto.artistAlbumSortOrderName
                } ?: ArtistAlbumSortOrder.CHRONOLOGICAL
            )
        }.getOrDefault(CollectionLayoutPreferences())
    }

    fun saveCollectionLayoutPreferences(preferences: CollectionLayoutPreferences) {
        val dto = CollectionLayoutPreferencesDto(
            viewStyleName = preferences.viewStyle.name,
            columnsPerRow = preferences.safeColumns,
            fastScrollStyleName = preferences.fastScrollStyle.name,
            artistAlbumSortOrderName = preferences.artistAlbumSortOrder.name
        )
        runCatching {
            prefs.edit().putString(KEY_COLLECTION_LAYOUT_PREFS, json.encodeToString(dto)).apply()
        }
    }

    fun loadAutoScanInterval(): AutoScanInterval =
        AutoScanInterval.fromHours(
            prefs.getInt(KEY_AUTO_SCAN_INTERVAL_HOURS, AutoScanInterval.EVERY_6_HOURS.hours)
        )

    fun saveAutoScanInterval(interval: AutoScanInterval) {
        runCatching {
            prefs.edit().putInt(KEY_AUTO_SCAN_INTERVAL_HOURS, interval.hours).apply()
        }
    }

    fun loadLastLibraryScanAtMs(): Long =
        prefs.getLong(KEY_LAST_LIBRARY_SCAN_AT_MS, 0L)

    fun saveLastLibraryScanAtMs(timestampMs: Long) {
        runCatching {
            prefs.edit().putLong(KEY_LAST_LIBRARY_SCAN_AT_MS, timestampMs).apply()
        }
    }

    companion object {
        private val secretsMigrationLock = Any()
        private const val PREFS_NAME = "sonora_audio_prefs"
        const val SECRETS_PREFS_NAME = "sonora_secrets_prefs"
        private const val KEY_AUDIO_SETTINGS = "audio_settings_json"
        private const val KEY_CUSTOM_EQ_PROFILES = "custom_eq_profiles_json"
        private const val KEY_SAVED_SESSION = "saved_playback_session_json"
        private const val KEY_EXACT_SESSION = "exact_playback_session_json"
        private const val KEY_EXACT_POSITION_STATE = "exact_position_state_json"
        private const val MAX_EXACT_QUEUE_IDS = 2500
        private const val KEY_SD_TREE_FOLDERS = "sd_tree_folders_json"
        private const val KEY_TRANSLATION_ENGINE = "preferred_translation_engine"
        private const val KEY_AUTO_UPDATE_CHECK = "auto_update_check_enabled"
        private const val KEY_GITHUB_REPO_URL = "github_repo_url"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_ms"
        private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_update_version"
        private const val KEY_APPEARANCE_PREFS = "appearance_preferences_json"
        private const val KEY_LIBRARY_SORT_ORDER = "library_sort_order"
        private const val KEY_COMPUTED_REPLAY_GAIN_MAP = "computed_replay_gain_map_json"
        private const val KEY_DEEPSEEK_API_KEY = "deepseek_api_key"
        private const val KEY_DEEPL_API_KEY = "deepl_api_key"
        private const val KEY_ARTIST_SPLIT_SETTINGS = "artist_split_settings_json"
        private const val KEY_VISUALIZER_PREFS = "visualizer_preferences_json"
        private const val KEY_LANDSCAPE_LYRICS_ENABLED = "landscape_lyrics_enabled"
        private const val KEY_COLLECTION_LAYOUT_PREFS = "collection_layout_preferences_json"
        private const val KEY_SHUFFLE_MODE = "playback_shuffle_mode"
        private const val KEY_FETCH_ARTIST_INFO = "fetch_artist_info_enabled"
        private const val KEY_AUTO_SCAN_INTERVAL_HOURS = "library_auto_scan_interval_hours"
        private const val KEY_LAST_LIBRARY_SCAN_AT_MS = "library_last_scan_at_ms"
    }
}
