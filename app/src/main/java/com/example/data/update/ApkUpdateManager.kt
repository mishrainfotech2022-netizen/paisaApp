package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

sealed interface ApkUpdateState {
    data object Idle : ApkUpdateState
    data object Checking : ApkUpdateState
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val versionLabel: String
    ) : ApkUpdateState
    data class ReadyToInstall(
        val apkFile: File,
        val versionLabel: String,
        val needsInstallPermission: Boolean
    ) : ApkUpdateState
    data class Error(val message: String) : ApkUpdateState
}

data class ResolvedApkAsset(
    val downloadUrl: String,
    val versionLabel: String
)

class ApkUpdateManager(private val context: Context) {

    /**
     * Resolves a user-configured HTTPS URL:
     * - Direct `.apk` download link
     * - GitHub API URL (`https://api.github.com/repos/owner/repo/releases/latest`)
     * - GitHub web URL (`https://github.com/owner/repo` or `https://github.com/owner/repo/releases/...`)
     */
    suspend fun resolveLatestApk(configuredUrl: String): Result<ResolvedApkAsset> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = configuredUrl.trim()
                require(trimmed.startsWith("https://", ignoreCase = true)) {
                    "Please enter a valid HTTPS GitHub Releases URL or direct .apk URL."
                }

                // Direct APK file URL
                if (trimmed.substringBefore("?").endsWith(".apk", ignoreCase = true)) {
                    return@runCatching ResolvedApkAsset(
                        downloadUrl = trimmed,
                        versionLabel = trimmed.substringBefore("?").substringAfterLast("/")
                    )
                }

                // Convert github.com repo/releases page URL to GitHub REST API latest release endpoint
                val apiUrl = normalizeGitHubApiUrl(trimmed)
                    ?: throw IllegalArgumentException(
                        "Unsupported URL. Use a GitHub Releases URL (https://github.com/<owner>/<repo>/releases) or direct .apk HTTPS URL."
                    )

                val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "PaisaTrack-Android-Updater")
                }

                try {
                    val code = connection.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("GitHub returned HTTP $code. Check that the repository and release are public.")
                    }
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val tag = json.optString("tag_name", json.optString("name", "latest"))
                    val assets = json.optJSONArray("assets")
                        ?: throw IllegalStateException("No release assets found in $tag.")

                    var chosenUrl: String? = null
                    var chosenName: String? = null
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        val url = asset.optString("browser_download_url", "")
                        if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                            // Prefer release APK if multiple APKs exist
                            if (chosenUrl == null || name.contains("release", ignoreCase = true)) {
                                chosenUrl = url
                                chosenName = name
                            }
                        }
                    }

                    val finalUrl = chosenUrl
                        ?: throw IllegalStateException("Release $tag does not contain an .apk asset.")
                    ResolvedApkAsset(
                        downloadUrl = finalUrl,
                        versionLabel = "$tag (${chosenName ?: "app.apk"})"
                    )
                } finally {
                    connection.disconnect()
                }
            }
        }

    suspend fun downloadApk(
        asset: ResolvedApkAsset,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val tempFile = File(updatesDir, "paisatrack-latest.apk.part")
            val finalFile = File(updatesDir, "paisatrack-latest.apk")
            if (tempFile.exists()) tempFile.delete()

            val connection = (URL(asset.downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "PaisaTrack-Android-Updater")
            }

            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Download failed with HTTP $code.")
                }

                val totalBytes = connection.contentLengthLong
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val percent = if (totalBytes > 0L) {
                                ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }
                            onProgress(percent, downloaded, totalBytes)
                        }
                        output.flush()
                    }
                }

                if (downloaded == 0L) {
                    throw IllegalStateException("Downloaded APK file is empty.")
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
                finalFile
            } finally {
                connection.disconnect()
            }
        }
    }

    fun canInstallUnknownApps(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun createUnknownAppsPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    fun createInstallApkIntent(apkFile: File): Intent {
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

    private fun normalizeGitHubApiUrl(raw: String): String? {
        val clean = raw.removeSuffix("/")
        if (clean.startsWith("https://api.github.com/repos/", ignoreCase = true)) {
            return clean
        }
        val githubPrefix = "https://github.com/"
        if (!clean.startsWith(githubPrefix, ignoreCase = true)) return null
        val segments = clean.substring(githubPrefix.length).split("/").filter { it.isNotBlank() }
        if (segments.size < 2) return null
        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")
        return "https://api.github.com/repos/$owner/$repo/releases/latest"
    }
}
