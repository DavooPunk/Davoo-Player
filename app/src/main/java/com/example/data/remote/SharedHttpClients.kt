package com.example.data.remote

import android.content.Context
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Provides a single lazily-initialized [OkHttpClient] connection pool and dispatcher shared across
 * all networking components via [OkHttpClient.newBuilder].
 *
 * Disk HTTP caching is strictly isolated to public GET requests against Deezer (`api.deezer.com`)
 * and LRCLIB (`lrclib.net`). Requests carrying API keys, auth headers, tokens, or Last.fm sessions
 * always bypass cache via [noCacheClient] and an explicit [CacheControl.FORCE_NETWORK] guard.
 */
object SharedHttpClients {

    private const val PUBLIC_CACHE_DIR = "http_public_metadata_cache"
    private const val PUBLIC_CACHE_MAX_BYTES = 20L * 1024L * 1024L

    private val ALLOWED_PUBLIC_CACHE_HOSTS = setOf(
        "api.deezer.com",
        "lrclib.net"
    )

    private val SENSITIVE_QUERY_KEYS = setOf(
        "api_key",
        "api_sig",
        "token",
        "sk",
        "key"
    )

    @Volatile
    private var publicCacheDir: File? = null

    @Volatile
    private var publicCache: Cache? = null

    private val baseClient: OkHttpClient by lazy {
        OkHttpClient.Builder().build()
    }

    private fun getOrCreatePublicCache(): Cache? {
        publicCache?.let { return it }
        val dir = publicCacheDir ?: return null
        return synchronized(this) {
            publicCache ?: runCatching {
                if (!dir.exists()) dir.mkdirs()
                Cache(dir, PUBLIC_CACHE_MAX_BYTES)
            }.getOrNull()?.also { publicCache = it }
        }
    }

    fun init(context: Context) {
        if (publicCacheDir == null || publicCache == null) {
            synchronized(this) {
                if (publicCacheDir == null) {
                    publicCacheDir = File(context.applicationContext.cacheDir, PUBLIC_CACHE_DIR)
                }
                if (publicCache == null) {
                    publicCacheDir?.let { dir ->
                        publicCache = runCatching {
                            if (!dir.exists()) dir.mkdirs()
                            Cache(dir, PUBLIC_CACHE_MAX_BYTES)
                        }.getOrNull()
                    }
                }
            }
        }
    }

    /**
     * Derives a non-caching client sharing [baseClient]'s connection pool and thread dispatcher.
     */
    fun noCacheClient(
        connectTimeoutSeconds: Long = 10L,
        readTimeoutSeconds: Long = 12L,
        writeTimeoutSeconds: Long = 10L,
        followRedirects: Boolean = true,
        followSslRedirects: Boolean = true
    ): OkHttpClient {
        return baseClient.newBuilder()
            .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(writeTimeoutSeconds, TimeUnit.SECONDS)
            .followRedirects(followRedirects)
            .followSslRedirects(followSslRedirects)
            .cache(null)
            .build()
    }

    /**
     * Derives a client sharing [baseClient]'s connection pool/threads that caches ONLY public GET
     * responses from Deezer and LRCLIB when [init] has been called. Any request containing API keys,
     * tokens, auth headers, or targeting any other host is forced to network without caching.
     */
    fun publicMetadataClient(
        connectTimeoutSeconds: Long = 10L,
        readTimeoutSeconds: Long = 12L
    ): OkHttpClient {
        val builder = baseClient.newBuilder()
            .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)

        val cache = getOrCreatePublicCache()
        if (cache != null) {
            builder.cache(cache)
                .addInterceptor { chain ->
                    val req = chain.request()
                    val isEligiblePublicGet = isEligiblePublicCacheRequest(req)
                    if (!isEligiblePublicGet) {
                        chain.proceed(
                            req.newBuilder()
                                .cacheControl(CacheControl.FORCE_NETWORK)
                                .build()
                        )
                    } else {
                        chain.proceed(req)
                    }
                }
                .addNetworkInterceptor { chain ->
                    val req = chain.request()
                    val response = chain.proceed(req)
                    if (isEligiblePublicCacheRequest(req) && response.isSuccessful) {
                        val existingCacheControl = response.header("Cache-Control").orEmpty()
                        if (existingCacheControl.contains("no-store", ignoreCase = true) ||
                            existingCacheControl.contains("private", ignoreCase = true) ||
                            existingCacheControl.contains("no-cache", ignoreCase = true)
                        ) {
                            response
                        } else {
                            response.newBuilder()
                                .header("Cache-Control", "public, max-age=3600")
                                .removeHeader("Pragma")
                                .build()
                        }
                    } else if (!isEligiblePublicCacheRequest(req)) {
                        response.newBuilder()
                            .header("Cache-Control", "no-store")
                            .build()
                    } else {
                        response
                    }
                }
        }
        return builder.build()
    }

    internal fun isEligiblePublicCacheRequest(request: okhttp3.Request): Boolean {
        if (!request.method.equals("GET", ignoreCase = true)) return false
        val host = request.url.host.lowercase()
        if (host !in ALLOWED_PUBLIC_CACHE_HOSTS) return false
        if (request.header("Authorization") != null) return false
        for (name in request.url.queryParameterNames) {
            if (name.lowercase() in SENSITIVE_QUERY_KEYS) return false
        }
        return true
    }
}
