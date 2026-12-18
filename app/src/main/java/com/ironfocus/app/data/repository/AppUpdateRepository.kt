package com.ironfocus.app.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.ironfocus.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val latestVersion: String) : UpdateUiState
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseTitle: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val fileSizeBytes: Long
    ) : UpdateUiState
    data class Downloading(
        val latestVersion: String,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState
    data class ReadyToInstall(
        val latestVersion: String,
        val apkPath: String,
        val needsInstallPermission: Boolean
    ) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

@Singleton
class AppUpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val GITHUB_OWNER = "hexcrest"
        private const val GITHUB_REPO = "ironfocus"
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
        private const val ALL_RELEASES_API =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=1"
    }

    suspend fun checkForUpdates(): UpdateUiState = withContext(Dispatchers.IO) {
        try {
            val releaseJson = fetchLatestReleaseJson()
                ?: return@withContext UpdateUiState.Error(
                    "No published APK releases found on github.com/$GITHUB_OWNER/$GITHUB_REPO yet."
                )

            val tagName = releaseJson.optString("tag_name").trim()
            val releaseName = releaseJson.optString("name").ifBlank { tagName }
            val body = releaseJson.optString("body").trim()
            val assets = releaseJson.optJSONArray("assets") ?: JSONArray()

            var apkUrl: String? = null
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name")
                if (name.equals("IronFocus.apk", ignoreCase = true) ||
                    name.endsWith(".apk", ignoreCase = true)
                ) {
                    apkUrl = asset.optString("browser_download_url")
                    apkSize = asset.optLong("size", 0L)
                    if (name.equals("IronFocus.apk", ignoreCase = true)) break
                }
            }

            if (tagName.isBlank()) {
                return@withContext UpdateUiState.Error("Invalid release metadata returned by GitHub.")
            }

            val isNewer = isRemoteVersionNewer(tagName, BuildConfig.VERSION_NAME)
            if (!isNewer) {
                return@withContext UpdateUiState.UpToDate(latestVersion = tagName)
            }

            if (apkUrl.isNullOrBlank()) {
                return@withContext UpdateUiState.Error(
                    "Release $tagName was found, but no .apk asset is attached to it yet."
                )
            }

            UpdateUiState.UpdateAvailable(
                latestVersion = tagName,
                releaseTitle = releaseName,
                releaseNotes = body,
                downloadUrl = apkUrl,
                fileSizeBytes = apkSize
            )
        } catch (t: Throwable) {
            UpdateUiState.Error(t.localizedMessage ?: "Failed to check GitHub for updates.")
        }
    }

    suspend fun downloadApk(
        downloadUrl: String,
        expectedSizeBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long, progress: Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val tmpFile = File(updatesDir, "IronFocus-update.apk.tmp")
            val targetFile = File(updatesDir, "IronFocus-update.apk")
            if (tmpFile.exists()) tmpFile.delete()

            val conn = openFollowingRedirects(downloadUrl)
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Download failed with HTTP $code")
                }
                val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: expectedSizeBytes
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)

                conn.inputStream.use { input ->
                    tmpFile.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val fraction = if (contentLength > 0L) {
                                (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            onProgress(downloaded, contentLength, fraction)
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            targetFile
        }
    }

    fun canRequestPackageInstalls(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallUnknownAppsSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (!canRequestPackageInstalls()) {
            openInstallUnknownAppsSettings()
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        return true
    }

    private fun fetchLatestReleaseJson(): JSONObject? {
        val latestConn = openFollowingRedirects(LATEST_RELEASE_API, acceptJson = true)
        try {
            if (latestConn.responseCode in 200..299) {
                val raw = latestConn.inputStream.bufferedReader().use { it.readText() }
                return JSONObject(raw)
            }
        } finally {
            latestConn.disconnect()
        }

        val listConn = openFollowingRedirects(ALL_RELEASES_API, acceptJson = true)
        try {
            if (listConn.responseCode in 200..299) {
                val raw = listConn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(raw)
                if (arr.length() > 0) return arr.getJSONObject(0)
            }
        } finally {
            listConn.disconnect()
        }
        return null
    }

    private fun openFollowingRedirects(urlString: String, acceptJson: Boolean = false): HttpURLConnection {
        var currentUrl = urlString
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "IronFocus-Android/${BuildConfig.VERSION_NAME}")
                if (acceptJson) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return conn
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        error("Too many HTTP redirects while fetching $urlString")
    }

    private fun isRemoteVersionNewer(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val currentParts = parseVersionParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        val cleaned = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return cleaned.split(".")
            .map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
    }
}
