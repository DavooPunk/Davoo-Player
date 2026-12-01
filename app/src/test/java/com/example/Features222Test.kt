package com.example

import android.content.Context
import android.content.res.XmlResourceParser
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.media3.common.Player
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ExactPlaybackSession
import com.example.data.local.PlaybackPreferencesStore
import com.example.data.remote.MusicApiService
import com.example.data.remote.SharedHttpClients
import com.example.data.repository.AudioTagWriter
import com.example.data.repository.PhysicalTagEditOutcome
import com.example.data.repository.TagMetadataPayload
import com.example.data.repository.TrackTagEditRequest
import com.example.model.AudioFormat
import com.example.model.AudioTrack
import com.example.ui.theme.ArtworkColorExtractor
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Features222Test {

    private lateinit var context: Context
    private val tempFiles = mutableListOf<File>()

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        ArtworkColorExtractor.clearCache()
        context.getSharedPreferences("sonora_audio_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(PlaybackPreferencesStore.SECRETS_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        ArtworkColorExtractor.clearCache()
        tempFiles.forEach { runCatching { it.delete() } }
        tempFiles.clear()
    }

    private fun createSolidCoverFile(name: String, rgbColor: Int, quality: Int): File {
        val file = File(context.cacheDir, name)
        tempFiles.add(file)
        val bmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawRect(0f, 0f, 120f, 120f, Paint().apply { color = rgbColor })
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        bmp.recycle()
        return file
    }

    @Test
    fun `same album tracks resolve strictly identical dynamic colors even across different fallback hues`() = runTest {
        val crimsonCover1 = createSolidCoverFile("crimson_1.jpg", android.graphics.Color.rgb(198, 28, 42), 95)
        val crimsonCover2 = createSolidCoverFile("crimson_2.jpg", android.graphics.Color.rgb(198, 28, 42), 75)

        val lossyFallback = Color(0xFFF5A623)
        val losslessFallback = Color(0xFF38BDF8)

        val colorsTrack1 = ArtworkColorExtractor.extractDynamicColors(
            context = context,
            audioUri = "content://media/external/audio/media/1001",
            albumArtUri = Uri.fromFile(crimsonCover1).toString(),
            fallbackColor = lossyFallback,
            albumId = 88L,
            album = "Crimson Skies",
            albumArtist = "Aurora Band",
            artist = "Aurora Band"
        )

        val peekTrack2 = ArtworkColorExtractor.peekCachedDynamicColors(
            audioUri = "content://media/external/audio/media/1002",
            albumArtUri = Uri.fromFile(crimsonCover2).toString(),
            fallbackColor = losslessFallback,
            albumId = 88L,
            album = "Crimson Skies",
            albumArtist = "Aurora Band",
            artist = "Aurora Band feat. Guest"
        )
        assertNotNull("Expected synchronous cached album palette on track switch", peekTrack2)
        assertEquals(colorsTrack1, peekTrack2)

        val colorsTrack2 = ArtworkColorExtractor.extractDynamicColors(
            context = context,
            audioUri = "content://media/external/audio/media/1002",
            albumArtUri = Uri.fromFile(crimsonCover2).toString(),
            fallbackColor = losslessFallback,
            albumId = 88L,
            album = "Crimson Skies",
            albumArtist = "Aurora Band",
            artist = "Aurora Band feat. Guest"
        )
        assertEquals(colorsTrack1.accentColor, colorsTrack2.accentColor)
        assertEquals(colorsTrack1.backdropBaseColor, colorsTrack2.backdropBaseColor)
    }

    @Test
    fun `normalized album metadata reuses a stable cached color for grayscale covers`() = runTest {
        val grayCover = createSolidCoverFile("gray_album.jpg", android.graphics.Color.rgb(128, 128, 128), 95)
        val blueCover = createSolidCoverFile("blue_album_track.jpg", android.graphics.Color.rgb(32, 96, 220), 95)
        val firstFallback = Color(0xFFF5A623)
        val secondFallback = Color(0xFF38BDF8)

        val firstTrackColors = ArtworkColorExtractor.extractDynamicColors(
            context = context,
            audioUri = "content://media/external/audio/media/3001",
            albumArtUri = Uri.fromFile(grayCover).toString(),
            fallbackColor = firstFallback,
            album = "Silver Lines",
            albumArtist = "The Echoes"
        )
        val secondTrackPreview = ArtworkColorExtractor.peekCachedDynamicColors(
            audioUri = "content://media/external/audio/media/3002",
            albumArtUri = Uri.fromFile(blueCover).toString(),
            fallbackColor = secondFallback,
            album = "  SILVER   LINES ",
            albumArtist = " the echoes "
        )
        val secondTrackColors = ArtworkColorExtractor.extractDynamicColors(
            context = context,
            audioUri = "content://media/external/audio/media/3002",
            albumArtUri = Uri.fromFile(blueCover).toString(),
            fallbackColor = secondFallback,
            album = "  SILVER   LINES ",
            albumArtist = " the echoes "
        )

        assertEquals(firstTrackColors, secondTrackPreview)
        assertEquals(firstTrackColors, secondTrackColors)
        assertEquals(
            "id:88",
            ArtworkColorExtractor.buildAlbumKey(88L, "", "", "")
        )
    }

    @Test
    fun `tracks without valid album fall back per track and missing or corrupt art does not crash`() = runTest {
        val redCover = createSolidCoverFile("single_red.jpg", android.graphics.Color.rgb(210, 30, 35), 90)
        val tealCover = createSolidCoverFile("single_teal.jpg", android.graphics.Color.rgb(18, 175, 165), 90)

        assertNull(ArtworkColorExtractor.buildAlbumKey(-1L, "", "", "Artist A"))
        assertNull(ArtworkColorExtractor.buildAlbumKey(-1L, "Álbum desconocido", "", "Artist A"))
        assertNull(ArtworkColorExtractor.buildAlbumKey(-1L, "Unknown Album", "", "Artist B"))

        val colorsA = ArtworkColorExtractor.extractDynamicColors(
            context = context,
            audioUri = "content://media/external/audio/media/2001",
            albumArtUri = Uri.fromFile(redCover).toString(),
            fallbackColor = Color(0xFFF5A623),
            albumId = -1L,
            album = "Álbum desconocido",
            albumArtist = "",
            artist = "Artist A"
        )
        val colorsB = ArtworkColorExtractor.extractDynamicColors(
            context = context,
            audioUri = "content://media/external/audio/media/2002",
            albumArtUri = Uri.fromFile(tealCover).toString(),
            fallbackColor = Color(0xFFF5A623),
            albumId = -1L,
            album = "Álbum desconocido",
            albumArtist = "",
            artist = "Artist B"
        )
        assertNotEquals(colorsA.accentColor, colorsB.accentColor)

        val corruptFile = File(context.cacheDir, "corrupt_cover.jpg").apply {
            writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x04, 0x05))
        }
        tempFiles.add(corruptFile)

        val fallbackColor = Color(0xFF4F46E5)
        val missingColors = ArtworkColorExtractor.extractDynamicColors(
            context = context,
            audioUri = "content://media/external/audio/media/2003",
            albumArtUri = null,
            fallbackColor = fallbackColor,
            albumId = 99L,
            album = "No Art Album",
            albumArtist = "Nobody",
            artist = "Nobody"
        )
        val corruptColors = ArtworkColorExtractor.extractDynamicColors(
            context = context,
            audioUri = "content://media/external/audio/media/2004",
            albumArtUri = Uri.fromFile(corruptFile).toString(),
            fallbackColor = fallbackColor,
            albumId = 99L,
            album = "No Art Album",
            albumArtist = "Nobody",
            artist = "Nobody"
        )
        assertEquals(missingColors, corruptColors)
    }

    @Test
    fun `sensitive secrets migrate to excluded prefs file and backup rules exclude them`() {
        val legacyPrefs = context.getSharedPreferences("sonora_audio_prefs", Context.MODE_PRIVATE)
        val secretsPrefs = context.getSharedPreferences(PlaybackPreferencesStore.SECRETS_PREFS_NAME, Context.MODE_PRIVATE)
        secretsPrefs.edit()
            .putString("lfm_session_key", "old-session")
            .putString("lfm_shared_secret_override", "old-secret")
            .commit()
        legacyPrefs.edit()
            .putString("deepseek_api_key", "sk-legacy-secret")
            .putString("lfm_session_key", "sess-key-123")
            .putString("lfm_username", "musicfan")
            .putString("lfm_avatar_url", "https://example.test/avatar.png")
            .putString("lfm_api_key_override", "lfm-key-999")
            .putString("lfm_shared_secret_override", "lfm-secret-888")
            .putString("lfm_auth_pending_at_ms", "123")
            .commit()

        val store = PlaybackPreferencesStore(context)
        assertEquals("sk-legacy-secret", store.loadDeepSeekApiKey())

        // Legacy main prefs must no longer retain secrets
        assertFalse(legacyPrefs.contains("deepseek_api_key"))
        assertFalse(legacyPrefs.contains("lfm_session_key"))
        assertFalse(legacyPrefs.contains("lfm_username"))
        assertFalse(legacyPrefs.contains("lfm_avatar_url"))
        assertFalse(legacyPrefs.contains("lfm_api_key_override"))
        assertFalse(legacyPrefs.contains("lfm_shared_secret_override"))
        assertFalse(legacyPrefs.contains("lfm_auth_pending_at_ms"))
        assertFalse(secretsPrefs.contains("lfm_session_key"))
        assertFalse(secretsPrefs.contains("lfm_shared_secret_override"))

        assertEquals("sk-legacy-secret", secretsPrefs.getString("deepseek_api_key", null))

        // Verify both XML backup manifests exclude sonora_secrets_prefs.xml
        assertXmlContainsSecretExclusion(R.xml.backup_rules)
        assertXmlContainsSecretExclusion(R.xml.data_extraction_rules)
    }

    private fun assertXmlContainsSecretExclusion(xmlResId: Int) {
        val excludedPaths = mutableListOf<String>()
        context.resources.getXml(xmlResId).use { parser ->
            while (parser.eventType != XmlResourceParser.END_DOCUMENT) {
                if (parser.eventType == XmlResourceParser.START_TAG && parser.name == "exclude") {
                    val path = parser.getAttributeValue(null, "path").orEmpty()
                    excludedPaths.add(path)
                }
                parser.next()
            }
        }
        assertTrue(
            "Expected ${PlaybackPreferencesStore.SECRETS_PREFS_NAME}.xml in $xmlResId exclusions, got $excludedPaths",
            "${PlaybackPreferencesStore.SECRETS_PREFS_NAME}.xml" in excludedPaths
        )
    }

    @Test
    fun `audio tag writer aborts corrupt output before modifying original and preserves audio payload on valid write`() = runTest {
        val audioPayload = ByteArray(1024) { idx -> ((idx * 37 + 13) and 0xFF).toByte() }
        // Build minimal valid ID3v2.3 header (10 bytes, size 0) + audioPayload
        val mp3File = File(context.cacheDir, "safe_test.mp3").apply {
            writeBytes(
                byteArrayOf(
                    'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
                    3, 0, 0, 0, 0, 0, 0
                ) + audioPayload
            )
        }
        tempFiles.add(mp3File)

        // Corrupt destination file fails verification before any overwrite occurs
        val badDest = File(context.cacheDir, "bad_dest.mp3").apply {
            writeBytes(byteArrayOf('B'.code.toByte(), 'A'.code.toByte(), 'D'.code.toByte()))
        }
        tempFiles.add(badDest)
        val payload = TagMetadataPayload(
            title = "Clean Song",
            artist = "Clean Artist",
            album = "Clean Album",
            albumArtist = "Clean Artist",
            genre = "Rock",
            year = 2025,
            trackNumber = 1
        )
        assertFalse(AudioTagWriter.verifyWrittenAudioFile(mp3File, badDest, AudioFormat.MP3, payload))

        // Corrupt source file aborts cleanly leaving bytes completely intact
        val corruptSourceBytes = byteArrayOf(0x00, 0x11, 0x22, 0x33, 0x44, 0x55)
        val flacCorrupt = File(context.cacheDir, "corrupt_src.flac").apply {
            writeBytes(corruptSourceBytes)
        }
        tempFiles.add(flacCorrupt)
        val corruptTrack = AudioTrack(
            id = "t_corrupt",
            contentUri = Uri.fromFile(flacCorrupt).toString(),
            title = "Corrupt",
            artist = "Nobody",
            album = "None",
            albumId = -1L,
            albumArtUri = null,
            durationMs = 10_000L,
            format = AudioFormat.FLAC,
            mimeType = "audio/flac",
            sizeBytes = corruptSourceBytes.size.toLong(),
            dateAddedSec = 100L,
            folderName = "Music",
            filePath = flacCorrupt.absolutePath,
            isSafImported = true
        )
        val corruptOutcome = AudioTagWriter.writeTagsAndRename(
            context = context,
            request = TrackTagEditRequest(
                track = corruptTrack,
                newFileNameBase = "corrupt_src",
                title = "Updated Title",
                artist = "Updated Artist",
                album = "Updated Album",
                albumArtist = "",
                genre = "",
                year = 2025,
                trackNumber = 1,
                customArtworkUri = null
            )
        )
        assertTrue(corruptOutcome is PhysicalTagEditOutcome.Success)
        assertFalse((corruptOutcome as PhysicalTagEditOutcome.Success).physicalTagsWritten)
        assertArrayEquals(corruptSourceBytes, flacCorrupt.readBytes())

        // Valid MP3 file: writes new ID3v2.3 tags and preserves exact trailing audioPayload bytes
        val validTrack = AudioTrack(
            id = "t_valid_mp3",
            contentUri = Uri.fromFile(mp3File).toString(),
            title = "Old Title",
            artist = "Old Artist",
            album = "Old Album",
            albumId = -1L,
            albumArtUri = null,
            durationMs = 10_000L,
            format = AudioFormat.MP3,
            mimeType = "audio/mpeg",
            sizeBytes = mp3File.length(),
            dateAddedSec = 100L,
            folderName = "Music",
            filePath = mp3File.absolutePath,
            isSafImported = true
        )
        val validOutcome = AudioTagWriter.writeTagsAndRename(
            context = context,
            request = TrackTagEditRequest(
                track = validTrack,
                newFileNameBase = "safe_test",
                title = "Clean Song",
                artist = "Clean Artist",
                album = "Clean Album",
                albumArtist = "Clean Artist",
                genre = "Rock",
                year = 2025,
                trackNumber = 1,
                customArtworkUri = null
            )
        )
        assertTrue(validOutcome is PhysicalTagEditOutcome.Success)
        assertTrue((validOutcome as PhysicalTagEditOutcome.Success).physicalTagsWritten)
        val rewrittenBytes = mp3File.readBytes()
        assertEquals('I'.code.toByte(), rewrittenBytes[0])
        assertEquals('D'.code.toByte(), rewrittenBytes[1])
        assertEquals('3'.code.toByte(), rewrittenBytes[2])
        val tagSize = ((rewrittenBytes[6].toInt() and 0x7F) shl 21) or
            ((rewrittenBytes[7].toInt() and 0x7F) shl 14) or
            ((rewrittenBytes[8].toInt() and 0x7F) shl 7) or
            (rewrittenBytes[9].toInt() and 0x7F)
        val trailingAudio = rewrittenBytes.copyOfRange(10 + tagSize, rewrittenBytes.size)
        assertArrayEquals(audioPayload, trailingAudio)
    }

    @Test
    fun `shared http clients isolate disk cache exclusively to public deezer and lrclib GET requests`() {
        SharedHttpClients.init(context)
        assertNull(SharedHttpClients.noCacheClient().cache)
        assertNotNull(SharedHttpClients.publicMetadataClient().cache)

        assertTrue(
            SharedHttpClients.isEligiblePublicCacheRequest(
                Request.Builder().url("https://api.deezer.com/search?q=daft+punk&limit=1").get().build()
            )
        )
        assertTrue(
            SharedHttpClients.isEligiblePublicCacheRequest(
                Request.Builder().url("https://lrclib.net/api/get?artist_name=Muse&track_name=Starlight").get().build()
            )
        )
        assertFalse(
            SharedHttpClients.isEligiblePublicCacheRequest(
                Request.Builder().url("https://ws.audioscrobbler.com/2.0/?method=user.getInfo&api_key=abc").get().build()
            )
        )
        assertFalse(
            SharedHttpClients.isEligiblePublicCacheRequest(
                Request.Builder().url("https://api.deezer.com/search?q=x&token=secret").get().build()
            )
        )
        assertFalse(
            SharedHttpClients.isEligiblePublicCacheRequest(
                Request.Builder()
                    .url("https://api.deezer.com/search?q=x")
                    .header("Authorization", "Bearer secret")
                    .get()
                    .build()
            )
        )
        assertFalse(
            SharedHttpClients.isEligiblePublicCacheRequest(
                Request.Builder()
                    .url("https://api.deepseek.com/chat/completions")
                    .post("{}".toRequestBody("application/json".toMediaType()))
                    .build()
            )
        )

        val serverHits = AtomicInteger(0)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/2.0/") { exchange ->
            serverHits.incrementAndGet()
            val body = """{"ok":true}""".toByteArray()
            exchange.responseHeaders.add("Cache-Control", "public, max-age=3600")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val client = SharedHttpClients.publicMetadataClient()
            val req = Request.Builder()
                .url("http://127.0.0.1:${server.address.port}/2.0/?method=test&api_key=secret")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                assertEquals(200, resp.code)
                assertTrue(resp.header("Cache-Control").orEmpty().contains("no-store", ignoreCase = true))
            }
            client.newCall(req).execute().use { resp ->
                assertEquals(200, resp.code)
            }
            assertEquals("Non-eligible request must always hit origin server without disk cache", 2, serverHits.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `exact position updates skip queue json reserialization and survive cold start restore`() {
        val store = PlaybackPreferencesStore(context)
        val queueIds = (1..50).map { "track_$it" }
        store.saveExactPlaybackSession(
            ExactPlaybackSession(
                lastTrackId = "track_1",
                lastQueueTrackIds = queueIds,
                lastQueueIndex = 0,
                lastPositionMs = 1_000L,
                shuffleEnabled = false,
                repeatMode = Player.REPEAT_MODE_OFF
            )
        )
        val baselineQueueWrites = store.queueSerializationCount
        assertEquals(1, baselineQueueWrites)

        val updated = store.updateExactPosition(
            trackId = "track_15",
            queueIndex = 14,
            positionMs = 83_450L,
            shuffleEnabled = true,
            repeatMode = Player.REPEAT_MODE_ALL,
            synchronous = true
        )
        assertTrue(updated)
        store.updateExactFromService(
            trackId = "track_15",
            windowTrackIds = queueIds,
            windowIndex = 14,
            positionMs = 95_200L,
            shuffleEnabled = true,
            repeatMode = Player.REPEAT_MODE_ALL,
            synchronous = true
        )

        assertEquals(
            "Position updates within the same queue must not re-serialize the full queue JSON",
            baselineQueueWrites,
            store.queueSerializationCount
        )
        assertEquals(2, store.positionWriteCount)

        // Fresh PlaybackPreferencesStore simulates cold app process restart
        val coldStore = PlaybackPreferencesStore(context)
        val restored = coldStore.loadExactPlaybackSession()
        assertNotNull(restored)
        assertEquals("track_15", restored?.lastTrackId)
        assertEquals(14, restored?.lastQueueIndex)
        assertEquals(95_200L, restored?.lastPositionMs)
        assertTrue(restored?.shuffleEnabled == true)
        assertEquals(Player.REPEAT_MODE_ALL, restored?.repeatMode)
        assertEquals(50, restored?.lastQueueTrackIds?.size)
    }
}
