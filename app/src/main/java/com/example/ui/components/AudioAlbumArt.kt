package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.DataSource
import coil.disk.DiskCache
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.ImageRequest
import coil.request.Options
import coil.size.pxOrElse
import com.example.R
import com.example.data.remote.SharedHttpClients
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * Model passed to Coil's [ImageLoader] to extract embedded album art directly from an
 * audio file URI (MP3 ID3 APIC / FLAC METADATA_BLOCK_PICTURE), falling back to a
 * MediaStore album art URI if present.
 */
@Immutable
data class EmbeddedAudioArtRequest(
    val audioUri: String,
    val fallbackAlbumArtUri: String? = null
)

class EmbeddedAudioArtKeyer : Keyer<EmbeddedAudioArtRequest> {
    override fun key(data: EmbeddedAudioArtRequest, options: Options): String {
        return buildKey(data.audioUri, options)
    }

    companion object {
        fun buildKey(audioUri: String, options: Options): String {
            val ver = AudioArtImageLoaderProvider.versionFor(audioUri)
            val base = "audio_art:$audioUri:${options.size.width}:${options.size.height}"
            return if (ver > 0L) "$base:v$ver" else base
        }
    }
}

class EmbeddedAudioArtFetcher(
    private val data: EmbeddedAudioArtRequest,
    private val options: Options,
    private val imageLoader: ImageLoader
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()
        val context = options.context
        val targetWidth = options.size.width.pxOrElse { DEFAULT_THUMBNAIL_PX }.coerceIn(32, 1024)
        val targetHeight = options.size.height.pxOrElse { DEFAULT_THUMBNAIL_PX }.coerceIn(32, 1024)
        val diskKey = EmbeddedAudioArtKeyer.buildKey(data.audioUri, options)

        readBitmapFromDiskCache(diskKey)?.let { cachedBitmap ->
            return@withContext DrawableResult(
                drawable = BitmapDrawable(context.resources, cachedBitmap),
                isSampled = true,
                dataSource = DataSource.DISK
            )
        }

        if (data.audioUri.isNotBlank()) {
            val audioUri = runCatching { Uri.parse(data.audioUri) }.getOrNull()
            if (audioUri != null) {
                // 1. Extract embedded picture directly from the MP3/FLAC file
                currentCoroutineContext().ensureActive()
                val embeddedBytes = extractEmbeddedArtBytes(context, audioUri)
                if (embeddedBytes != null) {
                    currentCoroutineContext().ensureActive()
                    val bitmap = decodeSampledBitmap(embeddedBytes, targetWidth, targetHeight)
                    if (bitmap != null) {
                        writeBitmapToDiskCache(diskKey, data.audioUri, bitmap)
                        return@withContext DrawableResult(
                            drawable = BitmapDrawable(context.resources, bitmap),
                            isSampled = true,
                            dataSource = DataSource.DISK
                        )
                    }
                }

                // 2. Fallback: system content resolver thumbnail (API 29+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val sysThumb = runCatching {
                        context.contentResolver.loadThumbnail(
                            audioUri,
                            Size(targetWidth, targetHeight),
                            null
                        )
                    }.getOrNull()
                    if (sysThumb != null) {
                        writeBitmapToDiskCache(diskKey, data.audioUri, sysThumb)
                        return@withContext DrawableResult(
                            drawable = BitmapDrawable(context.resources, sysThumb),
                            isSampled = true,
                            dataSource = DataSource.DISK
                        )
                    }
                }
            }
        }

        // 3. Fallback: MediaStore albumArtUri or custom picked image stream if available
        val fallbackStr = data.fallbackAlbumArtUri?.takeIf { it.isNotBlank() }
        val fallbackUri = fallbackStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (fallbackUri != null && !isLikelyAudioUri(context, fallbackUri)) {
            val fallbackBytes = runCatching {
                context.contentResolver.openInputStream(fallbackUri)?.use { stream ->
                    readUpToBytes(stream, MAX_IMAGE_STREAM_BYTES)
                }
            }.getOrNull()
            if (fallbackBytes != null) {
                val bitmap = decodeSampledBitmap(fallbackBytes, targetWidth, targetHeight)
                if (bitmap != null) {
                    writeBitmapToDiskCache(diskKey, data.audioUri, bitmap)
                    return@withContext DrawableResult(
                        drawable = BitmapDrawable(context.resources, bitmap),
                        isSampled = true,
                        dataSource = DataSource.DISK
                    )
                }
            }
        }

        null
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    private fun readBitmapFromDiskCache(diskKey: String): Bitmap? {
        val diskCache = imageLoader.diskCache ?: return null
        return runCatching {
            diskCache.openSnapshot(diskKey)?.use { snapshot ->
                val file = snapshot.data.toFile()
                if (!file.exists() || file.length() <= 0L) return@use null
                BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                )
            }
        }.getOrNull()
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    private fun writeBitmapToDiskCache(diskKey: String, audioUri: String, bitmap: Bitmap) {
        val diskCache = imageLoader.diskCache ?: return
        var editor: DiskCache.Editor? = null
        try {
            editor = diskCache.openEditor(diskKey) ?: return
            val targetFile = editor.data.toFile()
            val format = if (bitmap.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            targetFile.outputStream().use { out ->
                bitmap.compress(format, 88, out)
            }
            editor.commit()
            AudioArtImageLoaderProvider.recordDiskKey(audioUri, diskKey)
        } catch (_: Throwable) {
            runCatching { editor?.abort() }
        }
    }

    private fun isLikelyAudioUri(context: Context, uri: Uri): Boolean {
        val str = uri.toString().lowercase()
        if (str.contains("/audio/media/")) return true
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()?.lowercase()
        return mime?.startsWith("audio/") == true
    }

    private fun readUpToBytes(input: java.io.InputStream, maxBytes: Int): ByteArray? {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n <= 0) break
            total += n
            if (total > maxBytes) return null
            out.write(buffer, 0, n)
        }
        return if (out.size() > 0) out.toByteArray() else null
    }

    private fun extractEmbeddedArtBytes(context: Context, uri: Uri): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.embeddedPicture
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeSampledBitmap(
        bytes: ByteArray,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    class Factory : Fetcher.Factory<EmbeddedAudioArtRequest> {
        override fun create(
            data: EmbeddedAudioArtRequest,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher = EmbeddedAudioArtFetcher(data, options, imageLoader)
    }

    companion object {
        private const val DEFAULT_THUMBNAIL_PX = 256
        private const val MAX_IMAGE_STREAM_BYTES = 6 * 1024 * 1024
    }
}

object AudioArtImageLoaderProvider {
    @Volatile
    private var instance: ImageLoader? = null

    private val artVersionByUri = ConcurrentHashMap<String, Long>()
    private val diskKeysByAudioUri = ConcurrentHashMap<String, MutableSet<String>>()

    fun versionFor(audioUri: String): Long = artVersionByUri[audioUri] ?: 0L

    internal fun recordDiskKey(audioUri: String, diskKey: String) {
        if (audioUri.isBlank()) return
        val keys = diskKeysByAudioUri.getOrPut(audioUri) {
            Collections.synchronizedSet(HashSet())
        }
        keys.add(diskKey)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            val appContext = context.applicationContext
            val isLowRam = (appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
                ?.isLowRamDevice == true
            val maxDiskBytes = if (isLowRam) 50L * 1024L * 1024L else 96L * 1024L * 1024L
            instance ?: ImageLoader.Builder(appContext)
                .memoryCache {
                    coil.memory.MemoryCache.Builder(appContext)
                        .maxSizePercent(if (isLowRam) 0.06 else 0.10)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(File(appContext.cacheDir, "album_art_thumb_cache"))
                        .maxSizeBytes(maxDiskBytes)
                        .build()
                }
                .fetcherDispatcher(Dispatchers.IO.limitedParallelism(3))
                .decoderDispatcher(Dispatchers.IO.limitedParallelism(2))
                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                .networkCachePolicy(coil.request.CachePolicy.DISABLED)
                .components {
                    add(EmbeddedAudioArtKeyer())
                    add(EmbeddedAudioArtFetcher.Factory())
                }
                .crossfade(false)
                .build()
                .also { instance = it }
        }
    }

    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun trimMemory(level: Int) {
        val cache = instance?.memoryCache ?: return
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            cache.clear()
        } else {
            cache.trimMemory(level)
        }
    }

    /**
     * Invalidates memory and bounded disk thumbnail cache for an edited track cover without
     * blocking the main thread.
     */
    fun invalidateTrackArtwork(audioUri: String, fallbackAlbumArtUri: String? = null) {
        if (audioUri.isNotBlank()) {
            artVersionByUri.compute(audioUri) { _, prev -> (prev ?: 0L) + 1L }
        }
        val urisToEvict = buildList {
            if (audioUri.isNotBlank()) add(audioUri)
            if (!fallbackAlbumArtUri.isNullOrBlank()) add(fallbackAlbumArtUri)
        }
        if (urisToEvict.isNotEmpty()) {
            evictUrisAsync(urisToEvict)
        }
    }

    /**
     * Evicts cached thumbnails for removed audio URIs asynchronously on a background thread
     * so deleting large folders never stalls the UI thread.
     */
    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun evictUrisAsync(uris: Collection<String>) {
        if (uris.isEmpty()) return
        val loader = instance ?: return
        val memCache = loader.memoryCache
        val diskCache = loader.diskCache
        val uriSet = uris.toHashSet()
        cleanupScope.launch {
            if (memCache != null) {
                val keysToRemove = memCache.keys.filter { key ->
                    val raw = key.key
                    if (!raw.startsWith("audio_art:")) return@filter false
                    uriSet.any { uri -> raw.startsWith("audio_art:$uri:") }
                }
                keysToRemove.forEach { key -> memCache.remove(key) }
            }
            if (diskCache != null) {
                uriSet.forEach { uri ->
                    val tracked = diskKeysByAudioUri.remove(uri)
                    tracked?.forEach { diskKey ->
                        runCatching { diskCache.remove(diskKey) }
                    }
                }
            }
        }
    }
}

object RemoteArtImageLoaderProvider {
    @Volatile
    private var instance: ImageLoader? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            val appContext = context.applicationContext
            val okHttp = SharedHttpClients.noCacheClient(
                connectTimeoutSeconds = 10L,
                readTimeoutSeconds = 12L
            ).newBuilder()
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("User-Agent", "DavooPlayer/${com.example.BuildConfig.VERSION_NAME}")
                        .build()
                    chain.proceed(req)
                }
                .build()
            val isLowRam = (appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
                ?.isLowRamDevice == true
            val maxDiskBytes = if (isLowRam) 24L * 1024L * 1024L else 48L * 1024L * 1024L
            instance ?: ImageLoader.Builder(appContext)
                .okHttpClient(okHttp)
                .memoryCache {
                    coil.memory.MemoryCache.Builder(appContext)
                        .maxSizePercent(if (isLowRam) 0.04 else 0.08)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(File(appContext.cacheDir, "remote_art_cache"))
                        .maxSizeBytes(maxDiskBytes)
                        .build()
                }
                .fetcherDispatcher(Dispatchers.IO.limitedParallelism(3))
                .decoderDispatcher(Dispatchers.IO.limitedParallelism(2))
                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                .networkCachePolicy(coil.request.CachePolicy.ENABLED)
                .crossfade(true)
                .build()
                .also { instance = it }
        }
    }

    fun trimMemory(level: Int) {
        val cache = instance?.memoryCache ?: return
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            cache.clear()
        } else {
            cache.trimMemory(level)
        }
    }
}

/**
 * Uses Coil with [EmbeddedAudioArtFetcher] to extract, downsample, cache, and display
 * the embedded album art thumbnail for an audio file, or [RemoteArtImageLoaderProvider]
 * when displaying a remote Deezer HTTPS cover URL.
 */
@Composable
fun AudioAlbumArtThumbnail(
    audioUri: String,
    albumArtUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    thumbnailSizePx: Int = 144,
    crossfade: Boolean = false
) {
    val context = LocalContext.current
    val remoteArtworkUrl = albumArtUri?.takeIf {
        it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
    }
    val useRemoteLoader = remoteArtworkUrl != null &&
        (audioUri.isBlank() || audioUri.startsWith("http://", ignoreCase = true) || audioUri.startsWith("https://", ignoreCase = true))

    val imageLoader = remember(context, useRemoteLoader) {
        if (useRemoteLoader) RemoteArtImageLoaderProvider.get(context)
        else AudioArtImageLoaderProvider.get(context)
    }
    val boundedSizePx = remember(thumbnailSizePx) { thumbnailSizePx.coerceIn(48, 960) }
    val request = remember(audioUri, albumArtUri, boundedSizePx, crossfade, context, useRemoteLoader) {
        ImageRequest.Builder(context)
            .data(
                if (useRemoteLoader) {
                    remoteArtworkUrl
                } else {
                    EmbeddedAudioArtRequest(audioUri = audioUri, fallbackAlbumArtUri = albumArtUri)
                }
            )
            .size(boundedSizePx)
            .crossfade(crossfade || useRemoteLoader)
            .build()
    }

    AsyncImage(
        model = request,
        imageLoader = imageLoader,
        contentDescription = contentDescription,
        placeholder = painterResource(id = R.drawable.img_default_album_art),
        error = painterResource(id = R.drawable.img_default_album_art),
        fallback = painterResource(id = R.drawable.img_default_album_art),
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(cornerRadius))
    )
}
