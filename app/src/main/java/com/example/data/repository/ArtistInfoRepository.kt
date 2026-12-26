package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.remote.SharedHttpClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

data class ArtistInfo(
    val photoUri: String? = null,
    val biography: String? = null,
    val hasError: Boolean = false
)

class ArtistInfoRepository(context: Context) {
    private val appContext = context.applicationContext
    private val cache = appContext.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
    private val client = SharedHttpClients.publicMetadataClient()

    fun getCachedArtistInfo(artistName: String, language: String): ArtistInfo {
        val lang = if (language.startsWith("es", ignoreCase = true)) "es" else "en"
        val key = cacheKey(artistName.trim(), lang)
        val file = File(appContext.filesDir, "$ARTIST_PHOTO_DIR/$key.jpg")
        return ArtistInfo(
            photoUri = file.takeIf(File::isFile)?.let(::photoUri),
            biography = cache.getString("$key:bio", null)?.takeIf(String::isNotBlank)
        )
    }

    suspend fun getArtistInfo(artistName: String, language: String, forceRefresh: Boolean = false): ArtistInfo = withContext(Dispatchers.IO) {
        val name = artistName.trim()
        if (name.isBlank()) return@withContext ArtistInfo()
        val lang = if (language.startsWith("es", ignoreCase = true)) "es" else "en"
        val cacheKey = cacheKey(name, lang)
        val cachedBio = cache.getString("$cacheKey:bio", null)
        val cachedPhotoUrl = cache.getString("$cacheKey:photo_url", null)
        val photoFile = File(appContext.filesDir, "$ARTIST_PHOTO_DIR/$cacheKey.jpg")

        if (!forceRefresh && cache.getBoolean("$cacheKey:fetched", false)) {
            if (!photoFile.isFile && !cachedPhotoUrl.isNullOrBlank()) {
                downloadPhoto(cachedPhotoUrl, photoFile)
            }
            return@withContext ArtistInfo(
                photoUri = photoFile.takeIf(File::isFile)?.let(::photoUri),
                biography = cachedBio?.takeIf(String::isNotBlank),
                hasError = !photoFile.isFile && cachedBio.isNullOrBlank()
            )
        }

        val fetchedPhotoUrl = fetchDeezerPhoto(name)
        ensureActive()
        val fetchedBio = fetchWikipediaBiography(name, lang)
            ?: if (lang != "en") fetchWikipediaBiography(name, "en") else null
        ensureActive()
        val photoUrl = fetchedPhotoUrl ?: cachedPhotoUrl
        val biography = fetchedBio ?: cachedBio
        if (!photoUrl.isNullOrBlank()) cache.edit().putString("$cacheKey:photo_url", photoUrl).apply()
        if (!biography.isNullOrBlank()) cache.edit().putString("$cacheKey:bio", biography).apply()
        val photoSaved = photoUrl?.let { downloadPhoto(it, photoFile) } == true
        if (photoSaved || !biography.isNullOrBlank()) {
            cache.edit().putBoolean("$cacheKey:fetched", true).apply()
        }
        val resolvedPhotoUri = photoFile.takeIf(File::isFile)?.let(::photoUri)
        val resolvedBiography = biography?.takeIf(String::isNotBlank)
        ArtistInfo(
            photoUri = resolvedPhotoUri,
            biography = resolvedBiography,
            hasError = resolvedPhotoUri == null && resolvedBiography == null
        )
    }

    private fun fetchDeezerPhoto(artistName: String): String? {
        val query = URLEncoder.encode(artistName, StandardCharsets.UTF_8.name())
        val json = requestJson("https://api.deezer.com/search/artist?q=$query") ?: return null
        val artists = json.optJSONArray("data") ?: return null
        for (index in 0 until artists.length()) {
            val artist = artists.optJSONObject(index) ?: continue
            val name = artist.optString("name")
            if (name.equals(artistName, ignoreCase = true)) {
                return artist.optString("picture_xl")
                    .takeIf(String::isNotBlank)
                    ?: artist.optString("picture_big").takeIf(String::isNotBlank)
            }
        }
        return null
    }

    private fun fetchWikipediaBiography(artistName: String, language: String): String? {
        val title = URLEncoder.encode(artistName.replace(' ', '_'), StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        val json = requestJson("https://$language.wikipedia.org/api/rest_v1/page/summary/$title")
            ?: return null
        return json.optString("extract").takeIf(String::isNotBlank)
    }

    private fun requestJson(url: String): JSONObject? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DavooPlayer/2.3.2 (https://github.com/DavooPunk/Davoo-Player)")
            .get()
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                runCatching { JSONObject(body) }.getOrNull()
            }
        } catch (error: IOException) {
            Log.w("ArtistInfoRepository", "Artist metadata request failed", error)
            null
        }
    }

    private fun downloadPhoto(url: String, destination: File): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "https") return false
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DavooPlayer/2.3.2 (https://github.com/DavooPunk/Davoo-Player)")
            .get()
            .build()
        return runCatching {
            client.newCall(request).execute().use responseUse@ { response ->
                if (!response.isSuccessful) return@responseUse false
                val body = response.body ?: return@responseUse false
                if (body.contentLength() > MAX_PHOTO_BYTES) return@responseUse false
                val contentType = body.contentType()?.type
                if (contentType != "image") return@responseUse false
                val bytes = body.byteStream().use { input ->
                    val buffer = ByteArray(8192)
                    val output = ByteArrayOutputStream()
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (output.size().toLong() + read > MAX_PHOTO_BYTES) return@responseUse false
                        output.write(buffer, 0, read)
                    }
                    output.toByteArray()
                }
                if (bytes.isEmpty() || bytes.size.toLong() > MAX_PHOTO_BYTES) return@responseUse false
                val parent = destination.parentFile ?: return@responseUse false
                if (!parent.isDirectory && !parent.mkdirs() && !parent.isDirectory) return@responseUse false
                val temporary = File.createTempFile("artist-", ".tmp", parent)
                try {
                    FileOutputStream(temporary).use { it.write(bytes) }
                    if (temporary.renameTo(destination)) {
                        true
                    } else if (destination.exists() && destination.delete() && temporary.renameTo(destination)) {
                        true
                    } else {
                        false
                    }
                } finally {
                    temporary.delete()
                }
            }
        }.onFailure { Log.w("ArtistInfoRepository", "Artist photo download failed", it) }
            .getOrDefault(false)
    }

    private fun photoUri(file: File): String =
        Uri.fromFile(file).buildUpon()
            .appendQueryParameter("version", file.lastModified().toString())
            .build().toString()

    private fun cacheKey(name: String, language: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("$language:${name.lowercase()}".toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    private companion object {
        const val CACHE_PREFS = "artist_public_info_cache"
        const val ARTIST_PHOTO_DIR = "artist_info_cache"
        const val MAX_PHOTO_BYTES = 8L * 1024L * 1024L
    }
}
