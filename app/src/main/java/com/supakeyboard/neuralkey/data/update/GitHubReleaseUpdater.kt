package com.supakeyboard.neuralkey.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.supakeyboard.neuralkey.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.TimeUnit

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = ""
)

data class AppUpdateInfo(
    val versionTag: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String,
    val apkSizeBytes: Long
)

object GitHubReleaseUpdater {

    private const val REPO_OWNER = "mirzaarsyad74-cmyk"
    private const val REPO_NAME = "ai-keyboard"
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient by lazy {
        HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(15, TimeUnit.SECONDS)
                    readTimeout(120, TimeUnit.SECONDS)
                }
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 120_000
                connectTimeoutMillis = 15_000
            }
        }
    }

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val response = httpClient.get(LATEST_RELEASE_URL) {
                header(HttpHeaders.Accept, "application/vnd.github+json")
                header(HttpHeaders.UserAgent, "AiKeyboard/${BuildConfig.VERSION_NAME}")
            }
            val status = response.status.value
            if (status == 404) return@runCatching null
            if (status !in 200..299) {
                error("GitHub update check failed (HTTP $status)")
            }
            val release = json.decodeFromString<GitHubReleaseDto>(response.bodyAsText())
            if (release.draft || release.tagName.isBlank()) return@runCatching null
            if (!isNewerVersion(release.tagName, currentVersion)) {
                return@runCatching null
            }
            val apkAsset = release.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true)
            }
            AppUpdateInfo(
                versionTag = release.tagName,
                releaseTitle = release.name.ifBlank { release.tagName },
                releaseNotes = release.body.ifBlank { "New update available on GitHub Releases." },
                htmlUrl = release.htmlUrl,
                apkDownloadUrl = apkAsset?.downloadUrl,
                apkFileName = apkAsset?.name ?: "ai-keyboard-${release.tagName}.apk",
                apkSizeBytes = apkAsset?.size ?: 0L
            )
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "ai-keyboard-update.apk")
            if (outFile.exists()) outFile.delete()

            httpClient.prepareGet(downloadUrl) {
                header(HttpHeaders.UserAgent, "AiKeyboard/${BuildConfig.VERSION_NAME}")
            }.execute { response ->
                if (response.status.value !in 200..299) {
                    error("Download failed (HTTP ${response.status.value})")
                }
                val total = response.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: -1L
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L

                outFile.outputStream().use { fos ->
                    while (!channel.isClosedForRead) {
                        val read = channel.readAvailable(buffer, 0, buffer.size)
                        if (read <= 0) break
                        fos.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0L) {
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            require(outFile.exists() && outFile.length() > 100_000L) {
                "Downloaded APK is incomplete."
            }
            onProgress(1f)
            outFile
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val localParts = parseVersionParts(currentVersion)
        val len = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until len) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return clean.split(".").map { it.toIntOrNull() ?: 0 }
    }
}
