package com.example.data.repository

import androidx.annotation.Keep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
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
@Serializable
data class QqSearchResponseDto(
    val code: Int = 0,
    val data: QqSearchDataDto? = null
)

@Keep
@Serializable
data class QqSearchDataDto(
    val song: QqSearchSongBlockDto? = null
)

@Keep
@Serializable
data class QqSearchSongBlockDto(
    val list: List<QqSongItemDto> = emptyList()
)

@Keep
@Serializable
data class QqSongItemDto(
    val songmid: String = "",
    val songid: Long = 0L,
    @SerialName("songname")
    val songName: String = "",
    @SerialName("albumname")
    val albumName: String = "",
    val interval: Int = 0,
    val singer: List<QqSingerDto> = emptyList()
)

@Keep
@Serializable
data class QqSingerDto(
    val name: String = ""
)

@Keep
@Serializable
data class QqLyricResponseDto(
    val code: Int = 0,
    val retcode: Int = 0,
    val lyric: String? = null,
    val trans: String? = null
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
    val sourceProvider: String = PROVIDER_LRCLIB,
    val isWordSynced: Boolean = false
) {
    companion object {
        const val PROVIDER_NETEASE = "NetEase"
        const val PROVIDER_QQ_MUSIC = "QQ Music"
        const val PROVIDER_LRCLIB = "LRCLIB"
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
    private val client: OkHttpClient = defaultProviderClient(),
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

            val yrcRaw = lyricDto.yrc?.lyric?.trim().orEmpty()
            val convertedElrc = if (yrcRaw.isNotEmpty()) convertYrcToEnhancedLrc(yrcRaw) else null
            val standardLrc = lyricDto.lrc?.lyric?.trim()?.takeIf { it.isNotEmpty() }

            val songDurSec = (song.duration / 1000.0).roundToInt().takeIf { it > 0 }
            val songArtist = song.artists.joinToString(", ") { it.name.trim() }
                .ifBlank { "Artista desconocido" }
            val songAlbum = song.album?.name?.trim().orEmpty()

            if (!convertedElrc.isNullOrBlank()) {
                candidates += OnlineLyricsCandidate(
                    id = ID_OFFSET + song.id,
                    title = song.name.ifBlank { "Sin título" },
                    artist = songArtist,
                    album = songAlbum,
                    durationSec = songDurSec,
                    rawLyrics = convertedElrc,
                    isSynced = true,
                    sourceProvider = OnlineLyricsCandidate.PROVIDER_NETEASE,
                    isWordSynced = true
                )
                break
            } else if (!standardLrc.isNullOrBlank()) {
                val hasSyncedLines = LRC_LINE_TAG_REGEX.containsMatchIn(standardLrc)
                candidates += OnlineLyricsCandidate(
                    id = ID_OFFSET + song.id,
                    title = song.name.ifBlank { "Sin título" },
                    artist = songArtist,
                    album = songAlbum,
                    durationSec = songDurSec,
                    rawLyrics = standardLrc,
                    isSynced = hasSyncedLines,
                    sourceProvider = OnlineLyricsCandidate.PROVIDER_NETEASE,
                    isWordSynced = false
                )
            }
        }
        return candidates
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://music.163.com"
        private const val REFERER = "https://music.163.com/"
        private const val ID_OFFSET = 100_000_000_000L
        private val YRC_LINE_HEADER_REGEX = Regex("^\\[(\\d+),(\\d+)](.*)$")
        private val YRC_WORD_TOKEN_REGEX = Regex("\\((\\d+),(\\d+)(?:,\\d+)?\\)([^(]*)")

        fun convertYrcToEnhancedLrc(rawYrc: String): String? {
            if (rawYrc.isBlank()) return null
            val outLines = mutableListOf<String>()
            var hasWordTimestamp = false

            rawYrc.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("{")) return@forEach

                val headerMatch = YRC_LINE_HEADER_REGEX.find(line) ?: return@forEach
                val lineStartMs = headerMatch.groupValues[1].toLongOrNull() ?: return@forEach
                val body = headerMatch.groupValues[3]
                if (body.isBlank()) return@forEach

                val wordMatches = YRC_WORD_TOKEN_REGEX.findAll(body).toList()
                if (wordMatches.isEmpty()) return@forEach

                val sb = StringBuilder()
                sb.append(AudioTagParsers.formatLrcTimestamp(lineStartMs)).append(' ')
                var lastWordEndMs: Long? = null
                var lineHasVisibleText = false

                for (match in wordMatches) {
                    val wordStartMs = match.groupValues[1].toLongOrNull() ?: continue
                    val wordDurMs = match.groupValues[2].toLongOrNull() ?: 0L
                    val text = match.groupValues[3]
                    if (text.isNotEmpty()) {
                        if (text.isNotBlank()) lineHasVisibleText = true
                        sb.append(AudioTagParsers.formatEnhancedWordTimestamp(wordStartMs))
                        sb.append(text)
                        hasWordTimestamp = true
                        lastWordEndMs = wordStartMs + wordDurMs.coerceAtLeast(0L)
                    }
                }

                if (lineHasVisibleText) {
                    if (lastWordEndMs != null && lastWordEndMs > lineStartMs) {
                        sb.append(AudioTagParsers.formatEnhancedWordTimestamp(lastWordEndMs))
                    }
                    outLines += sb.toString().trimEnd()
                }
            }

            return if (hasWordTimestamp && outLines.isNotEmpty()) {
                outLines.joinToString("\n")
            } else {
                null
            }
        }
    }
}

class QqMusicLyricsProvider(
    private val client: OkHttpClient = defaultProviderClient(),
    private val baseUrl: String = DEFAULT_BASE_URL
) {
    private val json = sharedLenientJson

    fun searchCandidates(query: String, durationSec: Int?): List<OnlineLyricsCandidate> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return emptyList()

        val searchUrl = "$baseUrl/soso/fcgi-bin/client_search_cp".toHttpUrl().newBuilder()
            .addQueryParameter("w", cleanQuery)
            .addQueryParameter("format", "json")
            .addQueryParameter("n", "5")
            .build()

        val searchReq = Request.Builder()
            .url(searchUrl)
            .header("Referer", REFERER)
            .header("User-Agent", BROWSER_USER_AGENT)
            .get()
            .build()

        val songs = client.newCall(searchReq).execute().use { response ->
            if (!response.isSuccessful) throw IOException("QQ Music search HTTP ${response.code}")
            val body = stripJsonpWrapper(response.body?.string().orEmpty())
            if (body.isBlank()) return emptyList()
            json.decodeFromString<QqSearchResponseDto>(body).data?.song?.list.orEmpty()
        }
        if (songs.isEmpty()) return emptyList()

        val rankedSongs = songs
            .filter { it.songmid.isNotBlank() }
            .sortedBy { song ->
                val songDurSec = song.interval.takeIf { it > 0 }
                if (durationSec != null && durationSec > 0 && songDurSec != null) {
                    abs(songDurSec - durationSec)
                } else {
                    Int.MAX_VALUE
                }
            }

        val candidates = ArrayList<OnlineLyricsCandidate>(4)
        for ((index, song) in rankedSongs.take(3).withIndex()) {
            val lyricUrl = "$baseUrl/lyric/fcgi-bin/fcg_query_lyric_new.fcg".toHttpUrl().newBuilder()
                .addQueryParameter("songmid", song.songmid)
                .addQueryParameter("format", "json")
                .addQueryParameter("nobase64", "1")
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
                    val cleanedBody = stripJsonpWrapper(resp.body?.string().orEmpty())
                    if (cleanedBody.isBlank()) return@use null
                    json.decodeFromString<QqLyricResponseDto>(cleanedBody)
                }
            }.getOrNull() ?: continue

            val rawLyric = lyricDto.lyric?.trim().orEmpty()
            if (rawLyric.isEmpty()) continue

            val parsedResult = parseAndConvertQqLyric(rawLyric) ?: continue
            val (finalLyrics, isWordSynced) = parsedResult
            val hasSynced = isWordSynced || LRC_LINE_TAG_REGEX.containsMatchIn(finalLyrics)

            val stableId = ID_OFFSET + (song.songid.takeIf { it > 0L }
                ?: (song.songmid.hashCode().toLong() and 0x7FFFFFFFL) + index)
            val artistName = song.singer.joinToString(", ") { it.name.trim() }
                .ifBlank { "Artista desconocido" }

            candidates += OnlineLyricsCandidate(
                id = stableId,
                title = song.songName.ifBlank { "Sin título" },
                artist = artistName,
                album = song.albumName.trim(),
                durationSec = song.interval.takeIf { it > 0 },
                rawLyrics = finalLyrics,
                isSynced = hasSynced,
                sourceProvider = OnlineLyricsCandidate.PROVIDER_QQ_MUSIC,
                isWordSynced = isWordSynced
            )
            if (isWordSynced) break
        }
        return candidates
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://c.y.qq.com"
        private const val REFERER = "https://y.qq.com/"
        private const val ID_OFFSET = 200_000_000_000L
        private val QRC_LINE_HEADER_REGEX = Regex("^\\[(\\d+),(\\d+)](.*)$")
        private val QRC_TOKEN_TIME_FIRST_REGEX = Regex("\\((\\d+),(\\d+)(?:,\\d+)?\\)([^(]*)")
        private val QRC_TOKEN_TEXT_FIRST_REGEX = Regex("([^(]+)\\((\\d+),(\\d+)(?:,\\d+)?\\)")
        private val XML_LYRIC_CONTENT_REGEX = Regex("LyricContent\\s*=\\s*\"([^\"]*)\"", RegexOption.DOT_MATCHES_ALL)

        fun stripJsonpWrapper(rawBody: String): String {
            val trimmed = rawBody.trim().trimEnd(';')
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) return trimmed
            val openParen = trimmed.indexOf('(')
            val closeParen = trimmed.lastIndexOf(')')
            if (openParen >= 0 && closeParen > openParen) {
                return trimmed.substring(openParen + 1, closeParen).trim()
            }
            return trimmed
        }

        fun unescapeHtmlEntities(raw: String): String {
            return raw
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&#10;", "\n")
                .replace("&#13;", "\n")
                .replace("\r\n", "\n")
        }

        fun parseAndConvertQqLyric(rawLyric: String): Pair<String, Boolean>? {
            val unescaped = unescapeHtmlEntities(rawLyric).trim()
            val normalizedContent = XML_LYRIC_CONTENT_REGEX.find(unescaped)
                ?.groupValues
                ?.getOrNull(1)
                ?.let { unescapeHtmlEntities(it).trim() }
                ?: unescaped

            if (normalizedContent.isBlank()) return null

            val convertedElrc = convertQrcToEnhancedLrc(normalizedContent)
            if (!convertedElrc.isNullOrBlank()) {
                return convertedElrc to true
            }
            return normalizedContent to false
        }

        fun convertQrcToEnhancedLrc(rawQrc: String): String? {
            if (rawQrc.isBlank()) return null
            val outLines = mutableListOf<String>()
            var hasWordTimestamp = false

            rawQrc.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty()) return@forEach

                val headerMatch = QRC_LINE_HEADER_REGEX.find(line) ?: return@forEach
                val lineStartMs = headerMatch.groupValues[1].toLongOrNull() ?: return@forEach
                val body = headerMatch.groupValues[3]
                if (body.isBlank()) return@forEach

                val sb = StringBuilder()
                sb.append(AudioTagParsers.formatLrcTimestamp(lineStartMs)).append(' ')
                var lastWordEndMs: Long? = null
                var lineHasVisibleText = false

                val isTimeFirst = body.trimStart().startsWith("(")
                if (isTimeFirst) {
                    val matches = QRC_TOKEN_TIME_FIRST_REGEX.findAll(body).toList()
                    if (matches.isEmpty()) return@forEach
                    for (match in matches) {
                        val wordStartMs = match.groupValues[1].toLongOrNull() ?: continue
                        val wordDurMs = match.groupValues[2].toLongOrNull() ?: 0L
                        val text = match.groupValues[3]
                        if (text.isNotEmpty()) {
                            if (text.isNotBlank()) lineHasVisibleText = true
                            sb.append(AudioTagParsers.formatEnhancedWordTimestamp(wordStartMs))
                            sb.append(text)
                            hasWordTimestamp = true
                            lastWordEndMs = wordStartMs + wordDurMs.coerceAtLeast(0L)
                        }
                    }
                } else {
                    val matches = QRC_TOKEN_TEXT_FIRST_REGEX.findAll(body).toList()
                    if (matches.isEmpty()) return@forEach
                    for (match in matches) {
                        val text = match.groupValues[1]
                        val wordStartMs = match.groupValues[2].toLongOrNull() ?: continue
                        val wordDurMs = match.groupValues[3].toLongOrNull() ?: 0L
                        if (text.isNotEmpty()) {
                            if (text.isNotBlank()) lineHasVisibleText = true
                            sb.append(AudioTagParsers.formatEnhancedWordTimestamp(wordStartMs))
                            sb.append(text)
                            hasWordTimestamp = true
                            lastWordEndMs = wordStartMs + wordDurMs.coerceAtLeast(0L)
                        }
                    }
                }

                if (lineHasVisibleText) {
                    if (lastWordEndMs != null && lastWordEndMs > lineStartMs) {
                        sb.append(AudioTagParsers.formatEnhancedWordTimestamp(lastWordEndMs))
                    }
                    outLines += sb.toString().trimEnd()
                }
            }

            return if (hasWordTimestamp && outLines.isNotEmpty()) {
                outLines.joinToString("\n")
            } else {
                null
            }
        }
    }
}

class LrcLibLyricsFetcher(
    private val client: OkHttpClient = defaultClient(),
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
                    compareByDescending<OnlineLyricsCandidate> { it.isWordSynced }
                        .thenByDescending { it.isSynced }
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
        val isWord = synced != null && ENHANCED_WORD_TAG_REGEX.containsMatchIn(synced)
        return OnlineLyricsCandidate(
            id = id,
            title = trackName.ifBlank { "Sin título" },
            artist = artistName.ifBlank { "Artista desconocido" },
            album = albumName,
            durationSec = duration?.roundToInt()?.takeIf { it > 0 },
            rawLyrics = raw,
            isSynced = synced != null,
            sourceProvider = OnlineLyricsCandidate.PROVIDER_LRCLIB,
            isWordSynced = isWord
        )
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://lrclib.net"
        private const val USER_AGENT = "DavooPlayer/2.2.0 (https://www.lyricsify.com)"

        private fun defaultClient(): OkHttpClient = defaultProviderClient()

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

/**
 * Priority fallback chain for synced karaoke lyrics without API keys:
 * 1. NetEase Cloud Music (YRC word-by-word -> Enhanced LRC)
 * 2. QQ Music (QRC word-by-word -> Enhanced LRC)
 * 3. LRCLIB (standard LRC / plain lyrics fallback)
 */
class ChainedOnlineLyricsFetcher(
    private val netEaseProvider: NetEaseLyricsProvider = NetEaseLyricsProvider(),
    private val qqMusicProvider: QqMusicLyricsProvider = QqMusicLyricsProvider(),
    private val lrcLibFetcher: LrcLibLyricsFetcher = LrcLibLyricsFetcher()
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

        val fallbackStandardCandidates = mutableListOf<OnlineLyricsCandidate>()
        var lastError: Throwable? = null
        var anyProviderSucceeded = false

        // 1. Provider 1: NetEase Cloud Music (YRC word-by-word)
        val netEaseResult = runCatching { netEaseProvider.searchCandidates(searchQuery, durationSec) }
        netEaseResult.onSuccess { list ->
            anyProviderSucceeded = true
            val elrc = list.filter { it.isWordSynced }
            if (elrc.isNotEmpty()) {
                return@withContext Result.success(sortCandidates(elrc, durationSec))
            }
            fallbackStandardCandidates += list
        }.onFailure { lastError = it }

        // 2. Provider 2: QQ Music (QRC word-by-word)
        val qqResult = runCatching { qqMusicProvider.searchCandidates(searchQuery, durationSec) }
        qqResult.onSuccess { list ->
            anyProviderSucceeded = true
            val elrc = list.filter { it.isWordSynced }
            if (elrc.isNotEmpty()) {
                return@withContext Result.success(sortCandidates(elrc, durationSec))
            }
            fallbackStandardCandidates += list
        }.onFailure { lastError = it }

        // 3. Provider 3: LRCLIB fallback (standard LRC / plain)
        val lrcLibResult = lrcLibFetcher.searchLyrics(
            title = title,
            artist = artist,
            album = album,
            durationSec = durationSec,
            customQuery = customQuery
        )
        lrcLibResult.onSuccess { lrcLibList ->
            anyProviderSucceeded = true
            val combined = lrcLibList + fallbackStandardCandidates
            return@withContext Result.success(sortCandidates(combined, durationSec))
        }.onFailure { lastError = it }

        if (anyProviderSucceeded || fallbackStandardCandidates.isNotEmpty()) {
            Result.success(sortCandidates(fallbackStandardCandidates, durationSec))
        } else {
            Result.failure(lastError ?: IOException("No se pudo conectar con los proveedores de letras"))
        }
    }

    private fun sortCandidates(
        candidates: List<OnlineLyricsCandidate>,
        durationSec: Int?
    ): List<OnlineLyricsCandidate> {
        return candidates.sortedWith(
            compareByDescending<OnlineLyricsCandidate> { it.isWordSynced }
                .thenByDescending { it.isSynced }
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
        OnlineLyricsCandidate.PROVIDER_QQ_MUSIC -> 1
        OnlineLyricsCandidate.PROVIDER_LRCLIB -> 2
        else -> 3
    }
}

private const val BROWSER_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private val LRC_LINE_TAG_REGEX = Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?]")
private val ENHANCED_WORD_TAG_REGEX = Regex("<\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?>")

private val sharedLenientJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

private fun defaultProviderClient(): OkHttpClient {
    return OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
}
