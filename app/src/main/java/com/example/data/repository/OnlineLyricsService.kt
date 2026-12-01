package com.example.data.repository

import android.text.Html
import androidx.annotation.Keep
import com.example.BuildConfig
import com.example.data.remote.SharedHttpClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.math.abs
import kotlin.math.roundToInt

@Keep
@Serializable
data class LrcLibTrackDto(
    val id: Long = 0L,
    val trackName: String = "",
    val artistName: String = "",
    val albumName: String = "",
    val duration: Double? = null,
    val instrumental: Boolean = false,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null
)

@Keep
@Serializable
data class NetEaseSearchResponseDto(
    val code: Int = 0,
    val result: NetEaseSearchResultDto? = null
)

@Keep
@Serializable
data class NetEaseSearchResultDto(
    val songs: List<NetEaseSongDto> = emptyList()
)

@Keep
@Serializable
data class NetEaseSongDto(
    val id: Long = 0L,
    val name: String = "",
    val duration: Long = 0L,
    val artists: List<NetEaseArtistDto> = emptyList(),
    val album: NetEaseAlbumDto? = null
)

@Keep
@Serializable
data class NetEaseArtistDto(
    val name: String = ""
)

@Keep
@Serializable
data class NetEaseAlbumDto(
    val name: String = ""
)

@Keep
@Serializable
data class NetEaseLyricResponseDto(
    val code: Int = 0,
    val lrc: NetEaseLyricBodyDto? = null,
    val yrc: NetEaseLyricBodyDto? = null,
    val klyric: NetEaseLyricBodyDto? = null
)

@Keep
@Serializable
data class NetEaseLyricBodyDto(
    val lyric: String? = null
)

@Keep
data class OnlineLyricsCandidate(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int?,
    val rawLyrics: String,
    val isSynced: Boolean,
    val sourceProvider: String = PROVIDER_LRCLIB
) {
    companion object {
        const val PROVIDER_NETEASE = "NetEase"
        const val PROVIDER_LRCLIB = "LRCLIB"
        const val PROVIDER_GENIUS = "Genius"
    }
}

interface OnlineLyricsFetcher {
    suspend fun searchLyrics(
        title: String,
        artist: String,
        album: String,
        durationSec: Int?,
        customQuery: String? = null
    ): Result<List<OnlineLyricsCandidate>>
}

class NetEaseLyricsProvider(
    private val client: OkHttpClient = SharedHttpClients.noCacheClient(10L, 12L),
    private val baseUrl: String = DEFAULT_BASE_URL
) {
    private val json = sharedLenientJson

    fun searchCandidates(query: String, durationSec: Int?): List<OnlineLyricsCandidate> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return emptyList()

        val searchUrl = "$baseUrl/api/search/get/web".toHttpUrl().newBuilder()
            .addQueryParameter("s", cleanQuery)
            .addQueryParameter("type", "1")
            .addQueryParameter("limit", "5")
            .build()

        val searchReq = Request.Builder()
            .url(searchUrl)
            .header("Referer", REFERER)
            .header("User-Agent", BROWSER_USER_AGENT)
            .get()
            .build()

        val songs = client.newCall(searchReq).execute().use { response ->
            if (!response.isSuccessful) throw IOException("NetEase search HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            json.decodeFromString<NetEaseSearchResponseDto>(body).result?.songs.orEmpty()
        }
        if (songs.isEmpty()) return emptyList()

        val rankedSongs = songs.sortedBy { song ->
            val songDurSec = (song.duration / 1000.0).roundToInt().takeIf { it > 0 }
            if (durationSec != null && durationSec > 0 && songDurSec != null) {
                abs(songDurSec - durationSec)
            } else {
                Int.MAX_VALUE
            }
        }

        val candidates = ArrayList<OnlineLyricsCandidate>(4)
        for (song in rankedSongs.take(3)) {
            if (song.id <= 0L) continue
            val lyricUrl = "$baseUrl/api/song/lyric".toHttpUrl().newBuilder()
                .addQueryParameter("id", song.id.toString())
                .addQueryParameter("yv", "1")
                .addQueryParameter("tv", "-1")
                .build()
            val lyricReq = Request.Builder()
                .url(lyricUrl)
                .header("Referer", REFERER)
                .header("User-Agent", BROWSER_USER_AGENT)
                .get()
                .build()

            val lyricDto = runCatching {
                client.newCall(lyricReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) return@use null
                    json.decodeFromString<NetEaseLyricResponseDto>(body)
                }
            }.getOrNull() ?: continue

            val standardLrc = lyricDto.lrc?.lyric?.trim()?.takeIf { it.isNotEmpty() }
            val hasSyncedStandardLrc = standardLrc != null && LRC_LINE_TAG_REGEX.containsMatchIn(standardLrc)
            val yrcRaw = lyricDto.yrc?.lyric?.trim().orEmpty()
            val yrcAsLineSynced = if (yrcRaw.isNotEmpty()) convertYrcToStandardLrc(yrcRaw) else null

            val resolvedLyrics = when {
                hasSyncedStandardLrc -> standardLrc
                !yrcAsLineSynced.isNullOrBlank() -> yrcAsLineSynced
                !standardLrc.isNullOrBlank() -> standardLrc
                else -> null
            } ?: continue

            val isSynced = hasSyncedStandardLrc || !yrcAsLineSynced.isNullOrBlank()
            val songDurSec = (song.duration / 1000.0).roundToInt().takeIf { it > 0 }
            val songArtist = song.artists.joinToString(", ") { it.name.trim() }
                .ifBlank { "Artista desconocido" }
            val songAlbum = song.album?.name?.trim().orEmpty()

            candidates += OnlineLyricsCandidate(
                id = ID_OFFSET + song.id,
                title = song.name.ifBlank { "Sin título" },
                artist = songArtist,
                album = songAlbum,
                durationSec = songDurSec,
                rawLyrics = resolvedLyrics,
                isSynced = isSynced,
                sourceProvider = OnlineLyricsCandidate.PROVIDER_NETEASE
            )
            if (isSynced) break
        }
        return candidates
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://music.163.com"
        private const val REFERER = "https://music.163.com/"
        private const val ID_OFFSET = 100_000_000_000L
        private val YRC_LINE_HEADER_REGEX = Regex("^\\[(\\d+),(\\d+)](.*)$")
        private val YRC_WORD_TOKEN_REGEX = Regex("\\(\\d+,\\d+(?:,\\d+)?\\)([^(]*)")

        fun convertYrcToStandardLrc(rawYrc: String): String? {
            if (rawYrc.isBlank()) return null
            val outLines = mutableListOf<String>()

            rawYrc.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("{")) return@forEach

                val headerMatch = YRC_LINE_HEADER_REGEX.find(line) ?: return@forEach
                val lineStartMs = headerMatch.groupValues[1].toLongOrNull() ?: return@forEach
                val body = headerMatch.groupValues[3]
                if (body.isBlank()) return@forEach

                val text = YRC_WORD_TOKEN_REGEX.findAll(body)
                    .joinToString(separator = "") { it.groupValues[1] }
                    .replace(Regex("\\s+"), " ")
                    .trim()

                if (text.isNotEmpty()) {
                    outLines += "${AudioTagParsers.formatLrcTimestamp(lineStartMs)}$text"
                }
            }

            return if (outLines.isNotEmpty()) outLines.joinToString("\n") else null
        }
    }
}

class LrcLibLyricsFetcher(
    private val client: OkHttpClient = SharedHttpClients.publicMetadataClient(10L, 12L),
    private val baseUrl: String = DEFAULT_BASE_URL
) : OnlineLyricsFetcher {

    private val json = sharedLenientJson

    override suspend fun searchLyrics(
        title: String,
        artist: String,
        album: String,
        durationSec: Int?,
        customQuery: String?
    ): Result<List<OnlineLyricsCandidate>> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = linkedMapOf<Long, OnlineLyricsCandidate>()
            val cleanQuery = customQuery?.trim().orEmpty()

            if (cleanQuery.isNotEmpty()) {
                fetchSearch(q = cleanQuery).forEach { dto ->
                    dto.toCandidate()?.let { candidates[it.id] = it }
                }
            } else {
                val cleanedTitle = cleanMetadataTerm(title)
                val cleanedArtist = cleanArtistTerm(artist)
                val cleanedAlbum = cleanAlbumTerm(album)

                if (cleanedTitle.isNotEmpty() && cleanedArtist.isNotEmpty()) {
                    fetchExactGet(
                        trackName = cleanedTitle,
                        artistName = cleanedArtist,
                        albumName = cleanedAlbum,
                        durationSec = durationSec
                    )?.toCandidate()?.let { candidates[it.id] = it }
                }

                val searchQuery = listOf(cleanedArtist, cleanedTitle)
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                    .ifEmpty { title.trim() }

                if (searchQuery.isNotEmpty()) {
                    fetchSearch(q = searchQuery).forEach { dto ->
                        dto.toCandidate()?.let { candidates.putIfAbsent(it.id, it) }
                    }
                }

                if (candidates.isEmpty() && cleanedTitle.isNotEmpty() && cleanedTitle != searchQuery) {
                    fetchSearch(q = cleanedTitle).forEach { dto ->
                        dto.toCandidate()?.let { candidates.putIfAbsent(it.id, it) }
                    }
                }
            }

            candidates.values
                .sortedWith(
                    compareByDescending<OnlineLyricsCandidate> { it.isSynced }
                        .thenBy {
                            if (durationSec != null && durationSec > 0 && it.durationSec != null) {
                                abs(it.durationSec - durationSec)
                            } else Int.MAX_VALUE
                        }
                )
        }
    }

    private fun fetchExactGet(
        trackName: String,
        artistName: String,
        albumName: String?,
        durationSec: Int?
    ): LrcLibTrackDto? {
        val urlBuilder = "$baseUrl/api/get".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", trackName)
            .addQueryParameter("artist_name", artistName)
        if (!albumName.isNullOrBlank()) {
            urlBuilder.addQueryParameter("album_name", albumName)
        }
        if (durationSec != null && durationSec > 0) {
            urlBuilder.addQueryParameter("duration", durationSec.toString())
        }
        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return@use null
            runCatching { json.decodeFromString<LrcLibTrackDto>(body) }.getOrNull()
        }
    }

    private fun fetchSearch(q: String): List<LrcLibTrackDto> {
        val url = "$baseUrl/api/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", q)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            return json.decodeFromString<List<LrcLibTrackDto>>(body)
        }
    }

    private fun LrcLibTrackDto.toCandidate(): OnlineLyricsCandidate? {
        val synced = syncedLyrics?.trim()?.takeIf { it.isNotEmpty() }
        val plain = plainLyrics?.trim()?.takeIf { it.isNotEmpty() }
        val raw = synced ?: plain ?: return null
        return OnlineLyricsCandidate(
            id = id,
            title = trackName.ifBlank { "Sin título" },
            artist = artistName.ifBlank { "Artista desconocido" },
            album = albumName,
            durationSec = duration?.roundToInt()?.takeIf { it > 0 },
            rawLyrics = raw,
            isSynced = synced != null,
            sourceProvider = OnlineLyricsCandidate.PROVIDER_LRCLIB
        )
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://lrclib.net"
        private val USER_AGENT = "DavooPlayer/${BuildConfig.VERSION_NAME} (https://www.lyricsify.com)"

        fun buildDefaultSearchQuery(title: String, artist: String): String {
            val cleanTitle = cleanMetadataTerm(title)
            val cleanArtist = cleanArtistTerm(artist)
            return listOf(cleanArtist, cleanTitle)
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifEmpty { title.trim() }
        }

        fun buildLyricsifySearchUrl(query: String): String {
            return "https://www.lyricsify.com/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", query.trim())
                .build()
                .toString()
        }

        internal fun cleanMetadataTerm(raw: String): String {
            return raw
                .replace(Regex("\\s*[\\[(](?:official\\s*(?:audio|video|music\\s*video|lyric\\s*video)|hd|hq|flac|mp3|320kbps|remaster(?:ed)?|explicit|lyrics?)[\\])]\\s*", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        internal fun cleanArtistTerm(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.equals("Artista desconocido", ignoreCase = true) ||
                trimmed.equals("Unknown Artist", ignoreCase = true) ||
                trimmed.equals("<unknown>", ignoreCase = true)
            ) {
                return ""
            }
            return trimmed
        }

        internal fun cleanAlbumTerm(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.equals("Álbum desconocido", ignoreCase = true) ||
                trimmed.equals("Unknown Album", ignoreCase = true) ||
                trimmed.equals("<unknown>", ignoreCase = true)
            ) {
                return ""
            }
            return trimmed
        }
    }
}

class GeniusLyricsFetcher(
    private val client: OkHttpClient = SharedHttpClients.noCacheClient(8L, 10L),
    private val baseUrl: String = DEFAULT_BASE_URL
) : OnlineLyricsFetcher {
    override suspend fun searchLyrics(
        title: String,
        artist: String,
        album: String,
        durationSec: Int?,
        customQuery: String?
    ): Result<List<OnlineLyricsCandidate>> = withContext(Dispatchers.IO) {
        runCatching {
            val query = customQuery?.trim()?.takeIf { it.isNotEmpty() }
                ?: LrcLibLyricsFetcher.buildDefaultSearchQuery(title, artist)
            if (query.isBlank()) return@runCatching emptyList()

            val searchUrl = "$baseUrl/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", query)
                .build()
            val searchRequest = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .get()
                .build()
            val searchHtml = client.newCall(searchRequest).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Genius search HTTP ${response.code}")
                response.body?.string().orEmpty()
            }
            val songUrl = SONG_URL_REGEX.findAll(searchHtml)
                .map { it.groupValues[1] }
                .firstOrNull { it.contains("-lyrics", ignoreCase = true) }
                ?.let { href ->
                    if (href.startsWith("http", ignoreCase = true)) href else "$baseUrl$href"
                }
                ?: return@runCatching emptyList()

            val songRequest = Request.Builder()
                .url(songUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .get()
                .build()
            val songHtml = client.newCall(songRequest).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Genius lyrics HTTP ${response.code}")
                response.body?.string().orEmpty()
            }
            val lyrics = extractLyricsFromHtml(songHtml).takeIf { it.isNotBlank() }
                ?: return@runCatching emptyList()

            listOf(
                OnlineLyricsCandidate(
                    id = songUrl.hashCode().toLong(),
                    title = title,
                    artist = artist,
                    album = album,
                    durationSec = durationSec,
                    rawLyrics = lyrics,
                    isSynced = false,
                    sourceProvider = OnlineLyricsCandidate.PROVIDER_GENIUS
                )
            )
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://genius.com"
        private val SONG_URL_REGEX = Regex(
            """href=["']((?:https?://(?:www\.)?genius\.com)?/[^"']+-lyrics)["']""",
            RegexOption.IGNORE_CASE
        )
        private val LYRICS_CONTAINER_REGEX = Regex(
            """<div\b[^>]*data-lyrics-container=["']true["'][^>]*>""",
            RegexOption.IGNORE_CASE
        )
        private val DIV_TAG_REGEX = Regex("""</?div\b[^>]*>""", RegexOption.IGNORE_CASE)

        internal fun extractLyricsFromHtml(html: String): String {
            val openTag = LYRICS_CONTAINER_REGEX.find(html) ?: return ""
            val contentStart = openTag.range.last + 1
            var depth = 1
            val tagMatcher = DIV_TAG_REGEX.findAll(html, contentStart)
            for (tag in tagMatcher) {
                if (tag.value.startsWith("</", ignoreCase = true)) {
                    depth--
                    if (depth == 0) {
                        return Html.fromHtml(
                            html.substring(contentStart, tag.range.first),
                            Html.FROM_HTML_MODE_LEGACY
                        ).toString().trim()
                    }
                } else {
                    depth++
                }
            }
            return ""
        }
    }
}

/**
 * Fallback chain for online synced lyrics without API keys:
 * 1. NetEase Cloud Music (line-synced LRC or YRC converted to standard LRC)
 * 2. LRCLIB (standard LRC / plain lyrics fallback)
 * 3. Genius page search, only when the existing providers return no lyrics
 */
class ChainedOnlineLyricsFetcher(
    private val netEaseProvider: NetEaseLyricsProvider = NetEaseLyricsProvider(),
    private val lrcLibFetcher: LrcLibLyricsFetcher = LrcLibLyricsFetcher(),
    private val geniusFetcher: OnlineLyricsFetcher = GeniusLyricsFetcher()
) : OnlineLyricsFetcher {

    override suspend fun searchLyrics(
        title: String,
        artist: String,
        album: String,
        durationSec: Int?,
        customQuery: String?
    ): Result<List<OnlineLyricsCandidate>> = withContext(Dispatchers.IO) {
        val searchQuery = customQuery?.trim()?.takeIf { it.isNotEmpty() }
            ?: LrcLibLyricsFetcher.buildDefaultSearchQuery(title, artist)

        val collected = mutableListOf<OnlineLyricsCandidate>()
        var lastError: Throwable? = null
        var anyProviderSucceeded = false

        // 1. NetEase Cloud Music
        val netEaseResult = runCatching { netEaseProvider.searchCandidates(searchQuery, durationSec) }
        netEaseResult.onSuccess { list ->
            anyProviderSucceeded = true
            val synced = list.filter { it.isSynced }
            if (synced.isNotEmpty()) {
                return@withContext Result.success(sortCandidates(synced, durationSec))
            }
            collected += list
        }.onFailure { lastError = it }

        // 2. LRCLIB fallback (standard LRC / plain)
        val lrcLibResult = lrcLibFetcher.searchLyrics(
            title = title,
            artist = artist,
            album = album,
            durationSec = durationSec,
            customQuery = customQuery
        )
        lrcLibResult.onSuccess { lrcLibList ->
            anyProviderSucceeded = true
            collected += lrcLibList
        }.onFailure { lastError = it }

        if (collected.isNotEmpty()) {
            return@withContext Result.success(sortCandidates(collected, durationSec))
        }

        // 3. Genius is intentionally a final fallback so normal lyric searches are unchanged.
        val geniusResult = geniusFetcher.searchLyrics(
            title = title,
            artist = artist,
            album = album,
            durationSec = durationSec,
            customQuery = customQuery
        )
        geniusResult.onSuccess { list ->
            anyProviderSucceeded = true
            collected += list
        }.onFailure { lastError = it }

        if (collected.isNotEmpty()) {
            return@withContext Result.success(sortCandidates(collected, durationSec))
        }

        if (anyProviderSucceeded || collected.isNotEmpty()) {
            Result.success(sortCandidates(collected, durationSec))
        } else {
            Result.failure(lastError ?: IOException("No se pudo conectar con los proveedores de letras"))
        }
    }

    private fun sortCandidates(
        candidates: List<OnlineLyricsCandidate>,
        durationSec: Int?
    ): List<OnlineLyricsCandidate> {
        return candidates.sortedWith(
            compareByDescending<OnlineLyricsCandidate> { it.isSynced }
                .thenBy {
                    if (durationSec != null && durationSec > 0 && it.durationSec != null) {
                        abs(it.durationSec - durationSec)
                    } else Int.MAX_VALUE
                }
                .thenBy { providerOrder(it.sourceProvider) }
        )
    }

    private fun providerOrder(provider: String): Int = when (provider) {
        OnlineLyricsCandidate.PROVIDER_NETEASE -> 0
        OnlineLyricsCandidate.PROVIDER_LRCLIB -> 1
        else -> 2
    }
}

private const val BROWSER_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private val LRC_LINE_TAG_REGEX = Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?]")

private val sharedLenientJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}
