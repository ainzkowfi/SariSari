package com.example.sarisari.update

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object NotConfigured : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateState
    data class Downloading(
        val release: AppReleaseInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateState
    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFile: File,
        val needsInstallPermission: Boolean = false
    ) : UpdateState
    data class Error(val message: String) : UpdateState
}

object AppUpdateManager {
    private val repoRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val safeFileRegex = Regex("[^A-Za-z0-9._-]")

    @Volatile
    private var cachedRepo: String? = null
    @Volatile
    private var cachedVersion: String? = null
    @Volatile
    private var cachedEtag: String? = null
    @Volatile
    private var cachedState: UpdateState? = null

    fun isValidRepoSlug(slug: String): Boolean = repoRegex.matches(slug.trim())

    /**
     * Compares two semantic version strings (e.g. "v1.2.0" vs "1.1", "v1.2.0-debug" vs "1.1.0").
     * Returns > 0 if [remote] is newer than [current].
     */
    fun compareVersions(remote: String, current: String): Int {
        fun parseParts(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            return cleaned.split(".").mapNotNull { it.toIntOrNull() }
        }
        val r = parseParts(remote)
        val c = parseParts(current)
        val maxLen = maxOf(r.size, c.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv.compareTo(cv)
        }
        return 0
    }

    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersion: String
    ): UpdateState = withContext(Dispatchers.IO) {
        val cleanedRepo = repoSlug.trim()
        if (cleanedRepo.isEmpty()) return@withContext UpdateState.NotConfigured
        if (!isValidRepoSlug(cleanedRepo)) {
            return@withContext UpdateState.Error("Use GitHub repo format owner/repo")
        }

        val apiUrl = "https://api.github.com/repos/$cleanedRepo/releases/latest"
        var connection: HttpURLConnection? = null
        try {
            val reusableEtag = if (cachedRepo == cleanedRepo && cachedVersion == currentVersion && cachedState != null) {
                cachedEtag
            } else {
                null
            }

            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Sari-Sari-Android/$currentVersion")
                if (!reusableEtag.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", reusableEtag)
                }
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                cachedState?.let { return@withContext it }
            }
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                cachedRepo = cleanedRepo
                cachedVersion = currentVersion
                cachedEtag = connection.getHeaderField("ETag")
                return@withContext UpdateState.UpToDate(currentVersion).also { cachedState = it }
            }
            if (code !in 200..299) {
                return@withContext UpdateState.Error("Update check failed (HTTP $code)")
            }

            val responseEtag = connection.getHeaderField("ETag")
            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isEmpty()) {
                return@withContext UpdateState.UpToDate(currentVersion).also {
                    cachedRepo = cleanedRepo
                    cachedVersion = currentVersion
                    cachedEtag = responseEtag
                    cachedState = it
                }
            }
            val versionName = tagName.removePrefix("v").removePrefix("V")
            val releaseNotes = json.optString("body").trim()
            val htmlUrl = json.optString("html_url").trim()

            if (compareVersions(versionName, currentVersion) <= 0) {
                return@withContext UpdateState.UpToDate(currentVersion).also {
                    cachedRepo = cleanedRepo
                    cachedVersion = currentVersion
                    cachedEtag = responseEtag
                    cachedState = it
                }
            }

            val assets = json.optJSONArray("assets")
            var apkName = ""
            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                        apkName = name
                        apkUrl = url
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            if (apkUrl.isEmpty()) {
                return@withContext UpdateState.Error("New release $tagName found, but no APK asset attached.")
            }

            UpdateState.UpdateAvailable(
                AppReleaseInfo(
                    tagName = tagName,
                    versionName = versionName,
                    releaseNotes = releaseNotes,
                    apkName = apkName,
                    apkUrl = apkUrl,
                    apkSizeBytes = apkSize,
                    htmlUrl = htmlUrl
                )
            ).also {
                cachedRepo = cleanedRepo
                cachedVersion = currentVersion
                cachedEtag = responseEtag
                cachedState = it
            }
        } catch (e: Exception) {
            UpdateState.Error("Could not reach GitHub Releases: ${e.localizedMessage ?: "offline"}")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!release.apkUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Only HTTPS APK downloads are allowed."))
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous cached APKs to avoid wasting device storage
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".apk", ignoreCase = true)) {
                old.delete()
            }
        }

        val safeName = release.apkName
            .replace(safeFileRegex, "_")
            .ifBlank { "SariSari-update.apk" }
        val targetFile = File(updatesDir, safeName)

        var connection: HttpURLConnection? = null
        try {
            var currentUrl = release.apkUrl
            var redirectCount = 0
            while (redirectCount < 5) {
                if (!currentUrl.startsWith("https://")) {
                    return@withContext Result.failure(IllegalStateException("Insecure redirect blocked."))
                }
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "Sari-Sari-Android")
                }
                val status = connection.responseCode
                if (status in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: return@withContext Result.failure(IllegalStateException("Redirect missing location header."))
                    connection.disconnect()
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirectCount++
                } else if (status in 200..299) {
                    break
                } else {
                    return@withContext Result.failure(IllegalStateException("Download failed (HTTP $status)."))
                }
            }

            val finalConn = connection
                ?: return@withContext Result.failure(IllegalStateException("No connection opened."))
            val headerLength = finalConn.contentLengthLong
            val totalBytes = when {
                headerLength > 0L -> headerLength
                release.apkSizeBytes > 0L -> release.apkSizeBytes
                else -> -1L
            }

            var downloaded = 0L
            var lastReportedPct = -1
            finalConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val pct = if (totalBytes > 0L) {
                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        if (pct != lastReportedPct) {
                            lastReportedPct = pct
                            onProgress(pct, downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Downloaded APK file is empty."))
            }
            Result.success(targetFile)
        } catch (e: Exception) {
            targetFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Triggers the system package installer for the downloaded APK.
     * Returns true if the installer was launched, false if "Install unknown apps" permission was requested first.
     */
    fun launchInstaller(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = "package:${context.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return false
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    }
}
