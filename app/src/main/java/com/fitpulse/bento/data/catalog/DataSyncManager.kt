package com.fitpulse.bento.data.catalog

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.fitpulse.bento.BuildConfig
import com.fitpulse.bento.data.local.ExerciseSeed
import com.fitpulse.bento.workers.CatalogSyncScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale

enum class CatalogSyncStatus {
    CACHED,
    UPDATING,
    OFFLINE_FALLBACK
}

data class CatalogSyncState(
    val status: CatalogSyncStatus,
    val message: String,
    val remoteExercises: List<ExerciseSeed> = emptyList()
)

class DataSyncManager(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("catalog_sync", Context.MODE_PRIVATE)
    private val cacheFile = File(File(appContext.filesDir, "catalog"), CATALOG_FILE)
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<CatalogSyncState> = _state.asStateFlow()

    fun requestSync() {
        if (BuildConfig.CATALOG_URL.isBlank()) {
            update(CatalogSyncStatus.CACHED, "Bundled catalog ready · no remote source configured.")
            return
        }
        try {
            configuredUrl()
        } catch (error: IllegalArgumentException) {
            update(CatalogSyncStatus.OFFLINE_FALLBACK, "Remote catalog configuration rejected: ${error.message}")
            return
        } catch (error: SecurityException) {
            update(CatalogSyncStatus.OFFLINE_FALLBACK, "Catalog access blocked · using bundled and cached exercise data.")
            return
        }
        if (!hasValidatedNetwork()) {
            update(CatalogSyncStatus.OFFLINE_FALLBACK, "Offline · using bundled and cached exercise data.")
            return
        }
        update(CatalogSyncStatus.UPDATING, "Updating catalog securely…")
        CatalogSyncScheduler.enqueueOnce(appContext)
    }

    suspend fun restoreCachedCatalog() = withContext(Dispatchers.IO) {
        val cached = readCachedPack()
        val currentStatus = _state.value.status
        if (cached == null) {
            val status = when (currentStatus) {
                CatalogSyncStatus.UPDATING, CatalogSyncStatus.OFFLINE_FALLBACK -> currentStatus
                CatalogSyncStatus.CACHED -> CatalogSyncStatus.CACHED
            }
            val message = when (status) {
                CatalogSyncStatus.UPDATING -> "Updating catalog · bundled exercises remain available."
                CatalogSyncStatus.OFFLINE_FALLBACK -> "Offline · using bundled catalog; no valid cache is available."
                CatalogSyncStatus.CACHED -> "Bundled catalog ready."
            }
            update(status, message, emptyList())
        } else {
            val message = when (currentStatus) {
                CatalogSyncStatus.UPDATING -> "Updating catalog · cached version ${cached.version} is available."
                CatalogSyncStatus.OFFLINE_FALLBACK -> "Offline · using cached catalog ${cached.version}."
                CatalogSyncStatus.CACHED -> "Cached locally · catalog ${cached.version}."
            }
            update(currentStatus, message, cached.exercises)
        }
    }

    suspend fun syncConfiguredCatalog() = withContext(Dispatchers.IO) {
        update(CatalogSyncStatus.UPDATING, "Updating catalog securely…")
        try {
            if (BuildConfig.CATALOG_URL.isBlank()) {
                update(CatalogSyncStatus.CACHED, "Bundled catalog ready · no remote source configured.")
                return@withContext
            }
            val url = configuredUrl()
            if (!hasValidatedNetwork()) {
                fallback("Offline · using bundled and cached exercise data.")
                return@withContext
            }
            val content = download(url)
            val pack = CatalogPackCodec.parse(content.toString(Charsets.UTF_8))
            writeAtomically(content)
            update(CatalogSyncStatus.CACHED, "Updated and cached locally · catalog ${pack.version}.", pack.exercises)
        } catch (error: IOException) {
            fallback("Download failed · using bundled and cached exercise data.")
        } catch (error: IllegalArgumentException) {
            fallback("Catalog rejected · using bundled and cached exercise data.")
        } catch (error: SecurityException) {
            fallback("Catalog access blocked · using bundled and cached exercise data.")
        }
    }

    private fun configuredUrl(): URL {
        val uri = try {
            URI(BuildConfig.CATALOG_URL)
        } catch (error: URISyntaxException) {
            throw IllegalArgumentException("Catalog URL is malformed.", error)
        }
        val host = uri.host?.lowercase(Locale.ROOT)
        val allowedHosts = BuildConfig.CATALOG_ALLOWED_HOSTS
            .split(',')
            .map(String::trim)
            .filter(String::isNotEmpty)
            .map { it.lowercase(Locale.ROOT) }
            .toSet()
        require(uri.scheme.equals("https", ignoreCase = true)) { "HTTPS is required." }
        require(host != null && host in allowedHosts) { "Host is not in the configured allowlist." }
        require(uri.rawUserInfo == null && uri.rawFragment == null) { "URL credentials and fragments are not allowed." }
        require(uri.port == -1 || uri.port == 443) { "Only the default HTTPS port is allowed." }
        return try {
            uri.toURL()
        } catch (error: MalformedURLException) {
            throw IllegalArgumentException("Catalog URL is malformed.", error)
        }
    }

    private fun hasValidatedNetwork(): Boolean {
        val connectivity = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun download(url: URL): ByteArray {
        val connection = url.openConnection() as? HttpURLConnection
            ?: throw IOException("Unsupported catalog connection.")
        try {
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Accept-Encoding", "identity")
            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("Unexpected catalog HTTP status.")
            val contentLength = connection.contentLengthLong
            if (contentLength > MAX_DOWNLOAD_BYTES) throw IOException("Catalog exceeds the size limit.")
            return connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_DOWNLOAD_BYTES) throw IOException("Catalog exceeds the size limit.")
                    output.write(buffer, 0, count)
                }
                if (total == 0) throw IOException("Catalog response is empty.")
                output.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun writeAtomically(content: ByteArray) {
        val directory = cacheFile.parentFile ?: throw IOException("Catalog cache path is invalid.")
        if (!directory.exists() && !directory.mkdirs()) throw IOException("Could not create catalog cache.")
        val temporary = File(directory, "$CATALOG_FILE.tmp")
        try {
            FileOutputStream(temporary).use { output ->
                output.write(content)
                output.fd.sync()
            }
        } catch (error: IOException) {
            temporary.delete()
            throw error
        } catch (error: SecurityException) {
            temporary.delete()
            throw error
        }
        try {
            Files.move(
                temporary.toPath(),
                cacheFile.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (error: IOException) {
            temporary.delete()
            throw error
        }
    }

    private fun readCachedPack(): ExerciseCatalogPack? {
        return try {
            if (!cacheFile.isFile || cacheFile.length() !in 1L..MAX_DOWNLOAD_BYTES.toLong()) return null
            CatalogPackCodec.parse(cacheFile.readText(Charsets.UTF_8))
        } catch (error: IOException) {
            null
        } catch (error: IllegalArgumentException) {
            null
        } catch (error: SecurityException) {
            null
        }
    }

    private fun fallback(message: String) {
        val cached = readCachedPack()
        val detail = if (cached == null) {
            "Catalog unavailable · using bundled exercises."
        } else {
            message
        }
        update(CatalogSyncStatus.OFFLINE_FALLBACK, detail, cached?.exercises.orEmpty())
    }

    private fun initialState(): CatalogSyncState {
        val storedStatus = preferences.getString(STATUS_KEY, null)
            ?.let { runCatching { CatalogSyncStatus.valueOf(it) }.getOrNull() }
            ?: CatalogSyncStatus.CACHED
        val status = if (storedStatus == CatalogSyncStatus.UPDATING) CatalogSyncStatus.CACHED else storedStatus
        val message = if (status == CatalogSyncStatus.OFFLINE_FALLBACK) {
            "Offline · using bundled and cached exercise data."
        } else {
            "Bundled catalog ready."
        }
        return CatalogSyncState(status, message)
    }

    private fun update(
        status: CatalogSyncStatus,
        message: String,
        remoteExercises: List<ExerciseSeed> = _state.value.remoteExercises
    ) {
        _state.value = CatalogSyncState(status, message, remoteExercises)
        preferences.edit().putString(STATUS_KEY, status.name).apply()
    }

    private companion object {
        const val STATUS_KEY = "status"
        const val CATALOG_FILE = "exercise-catalog.json"
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 15_000
        const val MAX_DOWNLOAD_BYTES = 1_048_576
    }
}
