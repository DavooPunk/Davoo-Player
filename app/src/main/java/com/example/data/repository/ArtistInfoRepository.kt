package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.remote.SharedHttpClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

data class ArtistInfo(
    val photoUri: String? = null,
    val biography: String? = null
)

class ArtistInfoRepository(context: Context) {
    private val appContext = context.applicationContext
    private val cache = appContext.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
    private val client = SharedHttpClients.publicMetadataClient()

    suspend fun getArtistInfo(artistName: String, language: String): ArtistInfo = withContext(Dispatchers.IO) {
        val name = artistName.trim()
        if (name.isBlank()) return@withContext ArtistInfo()
        val lang = if (language.startsWith("es", ignoreCase = true)) "es" else "en"
        val cacheKey = cacheKey(name, lang)
        val cachedBio = cache.getString("$cacheKey:bio", null)
        val cachedPhotoUrl = cache.getString("$cacheKey:photo_url", null)
        val photoFile = File(appContext.filesDir, "$ARTIST_PHOTO_DIR/$cacheKey.jpg")

        if (cache.getBoolean("$cacheKey:fetched", false)) {
            if (!photoFile.isFile && !cachedPhotoUrl.isNullOrBlank()) {
                downloadPhoto(cachedPhotoUrl, photoFile)
            }
            return@withContext ArtistInfo(
                photoUri = photoFile.takeIf(File::isFile)?.let { Uri.fromFile(it).toString() },
                biography = cachedBio?.takeIf(String::isNotBlank)
            )
        }

        val photoUrl = fetchDeezerPhoto(name) ?: cachedPhotoUrl
        val biography = fetchWikipediaBiography(name, lang) ?: cachedBio
        if (!photoUrl.isNullOrBlank()) cache.edit().putString("$cacheKey:photo_url", photoUrl).apply()
        if (!biography.isNullOrBlank()) cache.edit().putString("$cacheKey:bio", biography).apply()
        val photoSaved = photoUrl?.let { downloadPhoto(it, photoFile) } == true
        if (photoSaved || !biography.isNullOrBlank()) {
            cache.edit().putBoolean("$cacheKey:fetched", true).apply()
        }
        ArtistInfo(
            photoUri = photoFile.takeIf(File::isFile)?.let { Uri.fromFile(it).toString() },
            biography = biography?.takeIf(String::isNotBlank)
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
        return artists.optJSONObject(0)?.let { artist ->
            artist.optString("picture_xl").takeIf(String::isNotBlank)
                ?: artist.optString("picture_big").takeIf(String::isNotBlank)
        }
    }

    private fun fetchWikipediaBiography(artistName: String, language: String): String? {
        val title = URLEncoder.encode(artistName.replace(' ', '_'), StandardCharsets.UTF_8.name())
        val json = requestJson("https://$language.wikipedia.org/api/rest_v1/page/summary/$title")
            ?: return null
        return json.optString("extract").takeIf(String::isNotBlank)
    }

    private fun requestJson(url: String): JSONObject? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DavooPlayer/2.3.1 (public artist metadata)")
            .get()
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body?.string() ?: return@use null
            runCatching { JSONObject(body) }.getOrNull()
        }
    }

    private fun downloadPhoto(url: String, destination: File): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "https") return false
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DavooPlayer/2.3.1 (public artist metadata)")
            .get()
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val body = response.body ?: return@use false
                if (body.contentLength() > MAX_PHOTO_BYTES) return@use false
                val contentType = body.contentType()?.type
                if (contentType != "image") return@use false
                val bytes = body.bytes()
                if (bytes.isEmpty() || bytes.size.toLong() > MAX_PHOTO_BYTES) return@use false
                destination.parentFile?.mkdirs()
                FileOutputStream(destination).use { it.write(bytes) }
                true
            }
        }.getOrDefault(false)
    }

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
