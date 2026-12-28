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

data class BilingualReleaseNotes(
    val english: String,
    val arabic: String,
    val hasArabicSection: Boolean
)

enum class ReleaseNoteCategory {
    NEW_FEATURES,
    IMPROVEMENTS,
    BUG_FIXES,
    SECURITY,
    GENERAL
}

data class ReleaseNoteSection(
    val title: String,
    val category: ReleaseNoteCategory,
    val items: List<String>
)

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
    data class UpToDate(val release: GitHubReleaseInfo? = null) : UpdateCheckResult()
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
    val pendingAutoInstall: Boolean = false,
    val hasUnseenNotes: Boolean = false,
    val isCheckingInDialog: Boolean = false
)

object GitHubAppUpdater {

    const val GITHUB_OWNER = "Mohaimen00"
    const val GITHUB_REPO = "CashierPos"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val AUTO_CHECK_INTERVAL_MS = 3L * 60L * 60L * 1000L
    const val UPDATES_CACHE_SUBDIR = "app_updates"

    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5
    private val ARABIC_CHAR_REGEX = Regex("[\\u0600-\\u06FF]")
    private val HEADING_REGEX = Regex("^#{1,6}\\s+(.+?)\\s*$")
    private val STANDALONE_BOLD_HEADER_REGEX = Regex("^\\*\\*([^*\\n]+)\\*\\*:?$")
    private val BULLET_REGEX = Regex("^(?:[-*+•]|\\d+[.)])\\s+(.+)$")
    private val HORIZONTAL_RULE_REGEX = Regex("^(?:---+|\\*\\*\\*+|___+)$")
    private val EXPLICIT_AR_MARKER_REGEX = Regex("^(?:---\\s*ar\\s*---|<!--\\s*ar\\s*-->)$", RegexOption.IGNORE_CASE)
    private val EN_ONLY_HEADING_REGEX = Regex("^#{1,6}\\s*english\\s*$", RegexOption.IGNORE_CASE)
    private val AR_ONLY_HEADING_REGEX = Regex("^#{1,6}\\s*(?:arabic|العربية|بالعربية|عربي)\\s*$", RegexOption.IGNORE_CASE)
    private val AR_SECTION_HEADING_KEYWORDS = listOf("العربية", "بالعربية", "ما الجديد", "التحديثات", "التغييرات")

    /**
     * Splits GitHub release notes into English and Arabic parts using:
     * 1. Explicit `---ar---` or `<!-- ar -->` standalone marker line.
     * 2. Markdown heading containing Arabic release-note keywords (`العربية`, `ما الجديد`, etc.).
     * 3. Standalone horizontal rule (`---` / `***`) separating non-Arabic content from Arabic content.
     */
    fun splitBilingualReleaseNotes(rawNotes: String): BilingualReleaseNotes {
        val normalized = rawNotes.replace("\r\n", "\n").replace("\r", "\n").trim()
        if (normalized.isEmpty()) {
            return BilingualReleaseNotes(english = "", arabic = "", hasArabicSection = false)
        }
        val lines = normalized.lines()

        // 1. Explicit standalone marker line (---ar--- or <!-- ar -->)
        val explicitIdx = lines.indexOfFirst { EXPLICIT_AR_MARKER_REGEX.matches(it.trim()) }
        if (explicitIdx >= 0) {
            val en = stripLeadingEnglishHeading(lines.subList(0, explicitIdx)).joinToString("\n").trim()
            val ar = stripLeadingArabicWrapperHeading(lines.subList(explicitIdx + 1, lines.size)).joinToString("\n").trim()
            return BilingualReleaseNotes(english = en, arabic = ar, hasArabicSection = ar.isNotBlank())
        }

        // 2. Markdown heading indicating start of Arabic section
        val headingIdx = lines.indexOfFirst { line ->
            val match = HEADING_REGEX.matchEntire(line.trim()) ?: return@indexOfFirst false
            val title = match.groupValues[1].trim()
            AR_SECTION_HEADING_KEYWORDS.any { kw -> title.contains(kw, ignoreCase = true) }
        }
        if (headingIdx >= 0) {
            val beforeLines = lines.subList(0, headingIdx)
            val headingLine = lines[headingIdx].trim()
            val afterLines = lines.subList(headingIdx + 1, lines.size)
            val keepHeading = !AR_ONLY_HEADING_REGEX.matches(headingLine)
            val arLines = if (keepHeading) listOf(headingLine) + afterLines else afterLines
            val en = stripLeadingEnglishHeading(beforeLines).joinToString("\n").trim()
            val ar = arLines.joinToString("\n").trim()
            return BilingualReleaseNotes(english = en, arabic = ar, hasArabicSection = ar.isNotBlank())
        }

        // 3. Standalone horizontal rule (--- / ***) splitting non-Arabic above from Arabic below
        for (i in lines.indices) {
            if (!HORIZONTAL_RULE_REGEX.matches(lines[i].trim())) continue
            val beforeText = lines.subList(0, i).joinToString("\n").trim()
            val afterText = lines.subList(i + 1, lines.size).joinToString("\n").trim()
            if (beforeText.isNotEmpty() && afterText.isNotEmpty() &&
                !ARABIC_CHAR_REGEX.containsMatchIn(beforeText) &&
                ARABIC_CHAR_REGEX.containsMatchIn(afterText)
            ) {
                val en = stripLeadingEnglishHeading(lines.subList(0, i)).joinToString("\n").trim()
                val ar = stripLeadingArabicWrapperHeading(lines.subList(i + 1, lines.size)).joinToString("\n").trim()
                return BilingualReleaseNotes(english = en, arabic = ar, hasArabicSection = ar.isNotBlank())
            }
        }

        val cleaned = stripLeadingEnglishHeading(lines).joinToString("\n").trim()
        return BilingualReleaseNotes(english = cleaned, arabic = "", hasArabicSection = false)
    }

    private fun stripLeadingEnglishHeading(lines: List<String>): List<String> {
        val firstNonBlank = lines.indexOfFirst { it.isNotBlank() }
        if (firstNonBlank < 0) return emptyList()
        return if (EN_ONLY_HEADING_REGEX.matches(lines[firstNonBlank].trim())) {
            lines.subList(firstNonBlank + 1, lines.size)
        } else {
            lines
        }
    }

    private fun stripLeadingArabicWrapperHeading(lines: List<String>): List<String> {
        val firstNonBlank = lines.indexOfFirst { it.isNotBlank() }
        if (firstNonBlank < 0) return emptyList()
        return if (AR_ONLY_HEADING_REGEX.matches(lines[firstNonBlank].trim())) {
            lines.subList(firstNonBlank + 1, lines.size)
        } else {
            lines
        }
    }

    fun classifyReleaseSectionCategory(title: String): ReleaseNoteCategory {
        val lower = title.lowercase()
        return when {
            listOf("fix", "bug", "issue", "crash", "repair", "إصلاح", "اصلاح", "أخطاء", "اخطاء", "مشاكل", "حل")
                .any { lower.contains(it) } -> ReleaseNoteCategory.BUG_FIXES
            listOf("secur", "auth", "pin", "ban", "encrypt", "أمان", "امان", "حماية", "تشفير", "صلاحيات")
                .any { lower.contains(it) } -> ReleaseNoteCategory.SECURITY
            listOf("new", "feature", "added", "highlight", "جديد", "ميزات", "ميزة", "إضافة", "اضافة", "إضافات")
                .any { lower.contains(it) } -> ReleaseNoteCategory.NEW_FEATURES
            listOf("improv", "enhanc", "perf", "update", "change", "optim", "ui", "ux", "تحسين", "تطوير", "تحديث", "أداء", "اداء", "واجهة")
                .any { lower.contains(it) } -> ReleaseNoteCategory.IMPROVEMENTS
            else -> ReleaseNoteCategory.GENERAL
        }
    }

    /**
     * Parses Markdown-style release notes into categorized sections with bullet items,
     * preserving inline `**bold**` and `` `code` `` markers for rich rendering.
     */
    fun parseReleaseNoteSections(markdown: String): List<ReleaseNoteSection> {
        val normalized = markdown.replace("\r\n", "\n").replace("\r", "\n").trim()
        if (normalized.isEmpty()) return emptyList()

        val sections = mutableListOf<ReleaseNoteSection>()
        var currentTitle = ""
        val currentItems = mutableListOf<String>()

        fun flushCurrent() {
            if (currentItems.isNotEmpty()) {
                sections.add(
                    ReleaseNoteSection(
                        title = currentTitle,
                        category = classifyReleaseSectionCategory(currentTitle),
                        items = currentItems.toList()
                    )
                )
                currentItems.clear()
            }
        }

        for (rawLine in normalized.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || HORIZONTAL_RULE_REGEX.matches(trimmed)) {
                continue
            }

            val headingMatch = HEADING_REGEX.matchEntire(trimmed)
            if (headingMatch != null) {
                flushCurrent()
                currentTitle = headingMatch.groupValues[1]
                    .trim()
                    .removePrefix("**")
                    .removeSuffix("**")
                    .trim()
                continue
            }

            val standaloneBold = STANDALONE_BOLD_HEADER_REGEX.matchEntire(trimmed)
            if (standaloneBold != null) {
                flushCurrent()
                currentTitle = standaloneBold.groupValues[1].trim()
                continue
            }

            val bulletMatch = BULLET_REGEX.matchEntire(trimmed)
            if (bulletMatch != null) {
                currentItems.add(bulletMatch.groupValues[1].trim())
            } else {
                currentItems.add(trimmed)
            }
        }
        flushCurrent()
        return sections
    }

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
                        ?: return UpdateCheckResult.UpToDate(null) to newEtag
                    if (isNewerVersion(release.tagName, currentVersion)) {
                        UpdateCheckResult.UpdateAvailable(release) to newEtag
                    } else {
                        UpdateCheckResult.UpToDate(release) to newEtag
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
