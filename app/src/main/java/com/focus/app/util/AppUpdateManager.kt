package com.focus.app.util

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

data class DownloadedUpdate(
    val fileName: String,
    val uri: Uri?
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val release: ReleaseInfo
    ) : UpdateCheckResult()

    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdateManager {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/PourhajiDeV/Focus/releases/latest"

    fun isInternetAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun getCurrentVersionName(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            info.versionName ?: "1.5.1"
        }.getOrDefault("1.5.1")
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = getCurrentVersionName(context)
        try {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Focus-Android-App/$currentVersion")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val cleanLatest = tagName.removePrefix("v").removePrefix("V").trim()
            if (cleanLatest.isBlank()) {
                return@withContext UpdateCheckResult.UpToDate(currentVersion)
            }

            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            val htmlUrl = json.optString("html_url", "")
            val targetUrl = apkUrl.ifBlank { htmlUrl }

            if (compareVersions(cleanLatest, currentVersion) > 0 && targetUrl.isNotBlank()) {
                val release = ReleaseInfo(
                    tagName = tagName,
                    versionName = cleanLatest,
                    title = json.optString("name", tagName).ifBlank { tagName },
                    releaseNotes = json.optString("body", "").trim(),
                    apkDownloadUrl = targetUrl,
                    apkSizeBytes = apkSize,
                    htmlUrl = htmlUrl
                )
                UpdateCheckResult.UpdateAvailable(currentVersion, release)
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Network error")
        }
    }

    /**
     * Streams the APK directly inside the app into public Downloads without REQUEST_INSTALL_PACKAGES
     * and without falling back to an external browser link.
     */
    suspend fun downloadApkInApp(
        context: Context,
        release: ReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long, percent: Int) -> Unit
    ): Result<DownloadedUpdate> = withContext(Dispatchers.IO) {
        val rawUrl = release.apkDownloadUrl.ifBlank { release.htmlUrl }
        if (rawUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing APK URL"))
        }

        val desiredName = "Focus-${release.tagName}.apk"

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return@withContext downloadViaLegacyDownloadManager(context, rawUrl, desiredName, release.apkSizeBytes, onProgress)
        }

        val resolver = context.contentResolver
        var targetUri: Uri? = null
        var conn: HttpURLConnection? = null

        try {
            conn = openFollowingRedirects(rawUrl)
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("HTTP $code"))
            }

            val totalBytes = if (conn.contentLengthLong > 0L) conn.contentLengthLong else release.apkSizeBytes

            // Clean up any prior copy owned by Focus with the same display name
            runCatching {
                resolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf(desiredName)
                )
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, desiredName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            targetUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(IllegalStateException("Cannot create download entry"))

            val outStream: OutputStream = resolver.openOutputStream(targetUri)
                ?: return@withContext Result.failure(IllegalStateException("Cannot open download stream"))

            var downloaded = 0L
            var lastPercent = -1

            conn.inputStream.use { input ->
                outStream.use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val pct = if (totalBytes > 0L) {
                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        if (pct != lastPercent || read == -1) {
                            lastPercent = pct
                            onProgress(downloaded, totalBytes, pct)
                        }
                    }
                    output.flush()
                }
            }

            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(targetUri, publishValues, null, null)

            val savedName = queryDisplayName(context, targetUri) ?: desiredName
            onProgress(downloaded, totalBytes, 100)
            Result.success(DownloadedUpdate(fileName = savedName, uri = targetUri))
        } catch (e: Exception) {
            if (targetUri != null) {
                runCatching { resolver.delete(targetUri, null, null) }
            }
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun openFollowingRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Focus-Android-Updater")
                setRequestProperty("Accept", "application/octet-stream,*/*")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect missing Location")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    private suspend fun downloadViaLegacyDownloadManager(
        context: Context,
        url: String,
        fileName: String,
        expectedBytes: Long,
        onProgress: (Long, Long, Int) -> Unit
    ): Result<DownloadedUpdate> {
        return try {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("Focus Update")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
            val downloadId = dm.enqueue(request)
            val query = DownloadManager.Query().setFilterById(downloadId)
            while (true) {
                coroutineContext.ensureActive()
                dm.query(query)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val bytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                            .let { if (it > 0L) it else expectedBytes }
                        val pct = if (total > 0L) ((bytes * 100L) / total).toInt().coerceIn(0, 100) else 0
                        onProgress(bytes, total, pct)
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                return Result.success(DownloadedUpdate(fileName = fileName, uri = dm.getUriForDownloadedFile(downloadId)))
                            }
                            DownloadManager.STATUS_FAILED -> {
                                return Result.failure(IllegalStateException("Download failed"))
                            }
                        }
                    }
                }
                kotlinx.coroutines.delay(250L)
            }
            @Suppress("UNREACHABLE_CODE")
            Result.failure(IllegalStateException("Aborted"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openSystemDownloads(context: Context): Boolean {
        val primary = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(primary) }.isSuccess) return true

        val fallback = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload"),
                "vnd.android.document/directory"
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallback) }.isSuccess
    }

    fun openUpdateDownload(context: Context, release: ReleaseInfo): Boolean {
        val target = release.apkDownloadUrl.ifBlank { release.htmlUrl }
        if (target.isBlank()) return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun compareVersions(v1: String, v2: String): Int {
        val parts1 = v1.trim().split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val parts2 = v2.trim().split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(parts1.size, parts2.size)
        for (i in 0 until maxLen) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }
            if (p1 != p2) return p1.compareTo(p2)
        }
        return 0
    }
}
