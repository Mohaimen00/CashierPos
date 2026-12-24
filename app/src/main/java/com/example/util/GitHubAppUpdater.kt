package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed class UpdateCheckResult {
    data object UpToDate : UpdateCheckResult()
    data object NotModified : UpdateCheckResult()
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

enum class AppUpdatePhase {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    AVAILABLE,
    DOWNLOADING,
    NEEDS_INSTALL_PERMISSION,
    READY_TO_INSTALL,
    ERROR
}

data class AppUpdateUiState(
    val phase: AppUpdatePhase = AppUpdatePhase.IDLE,
    val release: GitHubReleaseInfo? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkPath: String? = null,
    val statusMessage: String? = null,
    val showDialog: Boolean = false,
    val startedFromIndicator: Boolean = false,
    val pendingAutoInstall: Boolean = false
)

object GitHubAppUpdater {

    const val GITHUB_OWNER = "Mohaimen00"
    const val GITHUB_REPO = "CashierPos"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val AUTO_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L
    const val UPDATES_CACHE_SUBDIR = "app_updates"

    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5

    fun normalizeVersionString(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").trim()

    fun parseVersionParts(raw: String): List<Int> {
        val core = normalizeVersionString(raw)
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (core.isEmpty()) return emptyList()
        return core.split('.').mapNotNull { part ->
            part.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        }
    }

    /**
     * Returns true when [candidateTag] represents a strictly newer numeric semantic version
     * than [currentVersion] (e.g. `v2.7.10` > `2.7.3`, `2.8.0` > `2.7.9`).
     */
    fun isNewerVersion(candidateTag: String, currentVersion: String): Boolean {
        val candidate = parseVersionParts(candidateTag)
        val current = parseVersionParts(currentVersion)
        if (candidate.isEmpty() || current.isEmpty()) return false
        val maxLen = maxOf(candidate.size, current.size)
        for (i in 0 until maxLen) {
            val a = candidate.getOrElse(i) { 0 }
            val b = current.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    /**
     * Parses the JSON body of GitHub's `/releases/latest` endpoint.
     * Ignores drafts and prereleases, and selects the first `.apk` release asset if present.
     */
    fun parseLatestReleaseJson(jsonStr: String): GitHubReleaseInfo? {
        return try {
            val root = JSONObject(jsonStr)
            if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
                return null
            }
            val tagName = root.optString("tag_name", "").trim()
            if (tagName.isEmpty()) return null
            val versionName = normalizeVersionString(tagName).ifBlank { tagName }
            val releaseNotes = root.optString("body", "").trim()
            val htmlUrl = root.optString("html_url", "").trim().ifBlank { RELEASES_PAGE_URL }

            var apkUrl: String? = null
            var apkName = "CashierPos-$tagName.apk"
            var apkSize = 0L
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "").trim()
                    val url = asset.optString("browser_download_url", "").trim()
                    if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                        apkUrl = url
                        apkName = name
                        apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                        break
                    }
                }
            }

            GitHubReleaseInfo(
                tagName = tagName,
                versionName = versionName,
                releaseNotes = releaseNotes,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                apkSizeBytes = apkSize,
                htmlUrl = htmlUrl
            )
        } catch (_: Exception) {
            null
        }
    }

    fun serializeReleaseInfo(release: GitHubReleaseInfo): String =
        JSONObject().apply {
            put("tagName", release.tagName)
            put("versionName", release.versionName)
            put("releaseNotes", release.releaseNotes)
            put("apkDownloadUrl", release.apkDownloadUrl.orEmpty())
            put("apkFileName", release.apkFileName)
            put("apkSizeBytes", release.apkSizeBytes)
            put("htmlUrl", release.htmlUrl)
        }.toString()

    fun deserializeReleaseInfo(jsonStr: String?): GitHubReleaseInfo? {
        if (jsonStr.isNullOrBlank()) return null
        return try {
            val root = JSONObject(jsonStr)
            val tagName = root.optString("tagName", "").trim()
            if (tagName.isEmpty()) return null
            val apkUrl = root.optString("apkDownloadUrl", "").trim().ifBlank { null }
            GitHubReleaseInfo(
                tagName = tagName,
                versionName = root.optString("versionName", "").trim()
                    .ifBlank { normalizeVersionString(tagName).ifBlank { tagName } },
                releaseNotes = root.optString("releaseNotes", "").trim(),
                apkDownloadUrl = apkUrl,
                apkFileName = root.optString("apkFileName", "").trim()
                    .ifBlank { "CashierPos-$tagName.apk" },
                apkSizeBytes = root.optLong("apkSizeBytes", 0L).coerceAtLeast(0L),
                htmlUrl = root.optString("htmlUrl", "").trim().ifBlank { RELEASES_PAGE_URL }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearCachedUpdateApks(context: Context) {
        val updatesDir = File(context.cacheDir, UPDATES_CACHE_SUBDIR)
        updatesDir.listFiles()?.forEach { old ->
            try {
                old.delete()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Checks GitHub Releases for a newer version than [currentVersion].
     * Sends `If-None-Match` when [cachedEtag] is provided so unchanged checks avoid rate limits.
     */
    fun checkLatestRelease(
        currentVersion: String,
        cachedEtag: String? = null
    ): Pair<UpdateCheckResult, String?> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(LATEST_RELEASE_API_URL)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CashierPos-Android/$currentVersion")
                if (!cachedEtag.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", cachedEtag)
                }
            }

            val code = connection.responseCode
            val newEtag = connection.getHeaderField("ETag")?.trim()?.takeIf { it.isNotEmpty() } ?: cachedEtag
            when (code) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> UpdateCheckResult.NotModified to newEtag
                HttpURLConnection.HTTP_NOT_FOUND ->
                    UpdateCheckResult.Error("No releases published on GitHub yet.") to newEtag
                403, 429 ->
                    UpdateCheckResult.Error("GitHub rate limit reached. Try again later.") to newEtag
                in 200..299 -> {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val release = parseLatestReleaseJson(body)
                        ?: return UpdateCheckResult.UpToDate to newEtag
                    if (isNewerVersion(release.tagName, currentVersion)) {
                        UpdateCheckResult.UpdateAvailable(release) to newEtag
                    } else {
                        UpdateCheckResult.UpToDate to newEtag
                    }
                }
                else -> UpdateCheckResult.Error("Update check failed (HTTP $code).") to newEtag
            }
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message?.takeIf { it.isNotBlank() } ?: "Unable to reach GitHub.") to cachedEtag
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Downloads the release APK into `cacheDir/app_updates/` with redirect support and progress callbacks.
     */
    fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        expectedBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File {
        val updatesDir = File(context.cacheDir, UPDATES_CACHE_SUBDIR)
        if (!updatesDir.exists()) {
            updatesDir.mkdirs()
        }
        // Clean previous cached APKs / partial files
        updatesDir.listFiles()?.forEach { old ->
            try {
                old.delete()
            } catch (_: Throwable) {
            }
        }

        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "CashierPos-update.apk" }
        val finalName = if (safeName.endsWith(".apk", ignoreCase = true)) safeName else "$safeName.apk"
        val partFile = File(updatesDir, "$finalName.part")
        val targetFile = File(updatesDir, finalName)

        var currentUrl = downloadUrl
        var redirects = 0
        var connection: HttpURLConnection? = null
        try {
            while (true) {
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", "CashierPos-Android")
                    setRequestProperty("Accept", "application/octet-stream")
                }
                val code = connection.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (location.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
                        throw IllegalStateException("Too many redirects while downloading update.")
                    }
                    currentUrl = location
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    throw IllegalStateException("Download failed (HTTP $code).")
                }
                break
            }

            val conn = connection ?: throw IllegalStateException("Download connection failed.")
            val headerLength = conn.contentLengthLong.coerceAtLeast(0L)
            val totalBytes = if (headerLength > 0L) headerLength else expectedBytes.coerceAtLeast(0L)
            var downloaded = 0L
            var lastReportMs = 0L

            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportMs >= 80L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            lastReportMs = now
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded <= 0L) {
                throw IllegalStateException("Downloaded APK file is empty.")
            }
            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            onProgress(downloaded, maxOf(totalBytes, downloaded))
            return targetFile
        } catch (t: Throwable) {
            try {
                partFile.delete()
            } catch (_: Throwable) {
            }
            throw t
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                context.packageManager.canRequestPackageInstalls()
            } catch (_: Throwable) {
                false
            }
        } else {
            true
        }
    }

    fun createInstallPermissionIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
