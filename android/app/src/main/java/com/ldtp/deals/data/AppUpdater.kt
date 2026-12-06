package com.ldtp.deals.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val sha256SumsUrl: String?,
    val publishedAt: String,
    val htmlUrl: String
)

data class DownloadedApkResult(
    val file: File,
    val sha256Verified: Boolean,
    val sha256Hash: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data object NotConfigured : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdater {
    private val REPO_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    fun isValidRepo(repo: String): Boolean = REPO_REGEX.matches(repo.trim())

    fun cleanupOldUpdates(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "updates")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    suspend fun checkForUpdates(
        githubRepo: String,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanRepo = githubRepo.trim().removePrefix("https://github.com/").trimEnd('/')
        if (!isValidRepo(cleanRepo)) {
            return@withContext UpdateCheckResult.NotConfigured
        }

        var connection: HttpsURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/$cleanRepo/releases/latest")
            connection = (url.openConnection() as HttpsURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DealsLDTP-Android/$currentVersionName")
            }

            val code = connection.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.UpToDate(currentVersionName)
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("GitHub returned HTTP $code")
            }

            val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
            if (remoteVersion.isBlank()) {
                return@withContext UpdateCheckResult.UpToDate(currentVersionName)
            }

            if (!isNewerVersion(remoteVersion, currentVersionName)) {
                return@withContext UpdateCheckResult.UpToDate(currentVersionName)
            }

            val assets = json.optJSONArray("assets")
            var chosenUrl = ""
            var chosenName = ""
            var chosenSize = 0L
            var shaSumsUrl: String? = null

            if (assets != null) {
                val apkCandidates = mutableListOf<JSONObject>()
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name")
                    if (name.equals("SHA256SUMS.txt", ignoreCase = true)) {
                        val candidateShaUrl = asset.optString("browser_download_url")
                        if (isTrustedHttpsUrl(candidateShaUrl)) {
                            shaSumsUrl = candidateShaUrl
                        }
                    } else if (name.endsWith(".apk", ignoreCase = true)) {
                        apkCandidates.add(asset)
                    }
                }
                val bestAsset = apkCandidates.firstOrNull {
                    val n = it.optString("name").lowercase()
                    n.contains("signed") || n.contains("release")
                } ?: apkCandidates.firstOrNull {
                    !it.optString("name").lowercase().contains("unsigned")
                } ?: apkCandidates.firstOrNull()

                if (bestAsset != null) {
                    val candidateUrl = bestAsset.optString("browser_download_url")
                    if (isTrustedHttpsUrl(candidateUrl)) {
                        chosenUrl = candidateUrl
                        chosenName = bestAsset.optString("name", "DealsLDTP-release.apk")
                        chosenSize = bestAsset.optLong("size", 0L)
                    }
                }
            }

            if (chosenUrl.isBlank()) {
                return@withContext UpdateCheckResult.Error("No signed APK found in release $tagName")
            }

            val rawNotes = json.optString("body", "")
                .replace(Regex("[#*`>]"), "")
                .trim()
                .take(400)

            UpdateCheckResult.UpdateAvailable(
                AppUpdateInfo(
                    versionName = remoteVersion,
                    tagName = tagName,
                    releaseNotes = rawNotes.ifBlank { "Bug fixes, optimizations, and latest improvements." },
                    apkDownloadUrl = chosenUrl,
                    apkFileName = chosenName,
                    apkSizeBytes = chosenSize,
                    sha256SumsUrl = shaSumsUrl,
                    publishedAt = json.optString("published_at", ""),
                    htmlUrl = json.optString("html_url", "https://github.com/$cleanRepo/releases")
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Unable to check GitHub releases")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadUpdateApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<DownloadedApkResult> = withContext(Dispatchers.IO) {
        if (!isTrustedHttpsUrl(info.apkDownloadUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Untrusted download URL"))
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { it.delete() }
        val targetFile = File(updatesDir, "deals-ldtp-${info.versionName}.apk")

        var connection: HttpsURLConnection? = null
        try {
            connection = openTrustedHttpsWithRedirects(info.apkDownloadUrl, "application/octet-stream")
                ?: return@withContext Result.failure(IllegalStateException("Unable to open secure APK stream"))

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: info.apkSizeBytes
            var downloaded = 0L
            var lastReported = -1
            val digest = MessageDigest.getInstance("SHA-256")

            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            val pct = ((downloaded * 96) / totalBytes).toInt().coerceIn(0, 96)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (!isValidApkFile(targetFile)) {
                targetFile.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded file is not a valid APK"))
            }

            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
            var shaVerified = false

            if (!info.sha256SumsUrl.isNullOrBlank()) {
                val expectedHash = fetchExpectedSha256(info.sha256SumsUrl, info.apkFileName)
                if (expectedHash != null) {
                    if (!actualSha256.equals(expectedHash, ignoreCase = true)) {
                        targetFile.delete()
                        return@withContext Result.failure(
                            SecurityException("SHA-256 checksum mismatch! Update blocked for safety.")
                        )
                    }
                    shaVerified = true
                }
            }

            onProgress(100)
            Result.success(
                DownloadedApkResult(
                    file = targetFile,
                    sha256Verified = shaVerified,
                    sha256Hash = actualSha256
                )
            )
        } catch (e: Exception) {
            targetFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun fetchExpectedSha256(sumsUrl: String, targetFileName: String): String? {
        var conn: HttpsURLConnection? = null
        return try {
            conn = openTrustedHttpsWithRedirects(sumsUrl, "text/plain") ?: return null
            val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            text.lineSequence()
                .map { it.trim() }
                .firstOrNull { line ->
                    line.endsWith(targetFileName, ignoreCase = true) ||
                        line.contains(" $targetFileName", ignoreCase = true)
                }
                ?.split(Regex("\\s+"))
                ?.firstOrNull()
                ?.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F' } }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun openTrustedHttpsWithRedirects(startUrl: String, accept: String): HttpsURLConnection? {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects < 5) {
            if (!isTrustedHttpsUrl(currentUrl)) return null
            val conn = (URL(currentUrl).openConnection() as HttpsURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "DealsLDTP-Android-Updater")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return null
                currentUrl = location
                redirects++
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                return null
            }
        }
        return null
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun installApkInPlace(context: Context, apkFile: File): Boolean {
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = remote.removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }
        val currentParts = current.removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }

        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun isTrustedHttpsUrl(rawUrl: String): Boolean {
        return runCatching {
            val uri = Uri.parse(rawUrl)
            val host = uri.host?.lowercase().orEmpty()
            uri.scheme.equals("https", ignoreCase = true) &&
                (host in ALLOWED_DOWNLOAD_HOSTS || host.endsWith(".githubusercontent.com"))
        }.getOrDefault(false)
    }

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return runCatching {
            file.inputStream().use { stream ->
                val header = ByteArray(4)
                val read = stream.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }
}
