package com.focus.app.util

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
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
            info.versionName ?: "1.4.1"
        }.getOrDefault("1.4.1")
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
     * Queues the APK download in Android's system DownloadManager (zero REQUEST_INSTALL_PACKAGES needed).
     * Falls back to opening the browser on Android 8/9 where public Downloads requires legacy storage permission.
     */
    fun enqueueDirectSystemDownload(context: Context, release: ReleaseInfo): Boolean {
        val url = release.apkDownloadUrl.ifBlank { release.htmlUrl }
        if (url.isBlank()) return false

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return openUpdateDownload(context, release)
        }

        return runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val fileName = "Focus-${release.tagName}.apk"
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("Focus ${release.tagName}")
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
            dm.enqueue(request)
            true
        }.getOrElse {
            openUpdateDownload(context, release)
        }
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
