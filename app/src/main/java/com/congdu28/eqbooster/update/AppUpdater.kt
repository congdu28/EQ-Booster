package com.congdu28.eqbooster.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.congdu28.eqbooster.MainActivity
import com.congdu28.eqbooster.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

@Immutable
data class UpdateReleaseInfo(
    val versionName: String,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String,
    val isUpdateAvailable: Boolean
)

@Immutable
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class Available(val info: UpdateReleaseInfo) : UpdateState
    data class Downloading(
        val info: UpdateReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progressFraction: Float
    ) : UpdateState

    data class ReadyToInstall(
        val info: UpdateReleaseInfo,
        val apkFile: File,
        val needsInstallPermission: Boolean
    ) : UpdateState

    data class Error(val message: String) : UpdateState
}

object AppUpdater {
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/congdu28/EQ-Booster/releases/latest"
    private const val RELEASES_LIST_API = "https://api.github.com/repos/congdu28/EQ-Booster/releases?per_page=3"
    private const val UPDATE_CHANNEL_ID = "eq_booster_updates"
    private const val UPDATE_NOTIFICATION_ID = 2027
    private const val MIN_VALID_APK_BYTES = 100 * 1024L
    private const val RELEASE_CACHE_TTL_NS = 60L * 1_000_000_000L

    @Volatile
    private var cachedReleaseInfo: UpdateReleaseInfo? = null

    @Volatile
    private var cachedCheckedVersion: String = ""

    @Volatile
    private var cachedAtNanos: Long = 0L

    fun compareVersions(v1: String, v2: String): Int {
        val p1 = v1.trim().trimStart('v', 'V').split('.').map { it.toIntOrNull() ?: 0 }
        val p2 = v2.trim().trimStart('v', 'V').split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(p1.size, p2.size)
        for (i in 0 until maxLen) {
            val a = p1.getOrElse(i) { 0 }
            val b = p2.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    fun parseLatestReleaseJson(jsonText: String, currentVersion: String): UpdateReleaseInfo? {
        return runCatching {
            val root = JSONObject(jsonText)
            val tagName = root.optString("tag_name", "").trim()
            if (tagName.isEmpty()) return null

            val cleanVersion = tagName.trimStart('v', 'V')
            val assets = root.optJSONArray("assets") ?: return null
            var apkUrl = ""
            var apkName = ""
            var apkSize = 0L

            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    val candidateUrl = asset.optString("browser_download_url", "").trim()
                    if (candidateUrl.startsWith("https://", ignoreCase = true)) {
                        apkName = sanitizeApkFileName(name, tagName)
                        apkUrl = candidateUrl
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            if (apkUrl.isBlank()) return null

            UpdateReleaseInfo(
                versionName = cleanVersion,
                tagName = tagName,
                title = root.optString("name", "EQ Booster $tagName").ifBlank { "EQ Booster $tagName" },
                releaseNotes = root.optString("body", "").trim(),
                apkUrl = apkUrl,
                apkFileName = apkName,
                apkSizeBytes = apkSize,
                releasePageUrl = root.optString("html_url", "https://github.com/congdu28/EQ-Booster/releases"),
                isUpdateAvailable = compareVersions(cleanVersion, currentVersion) > 0
            )
        }.getOrNull()
    }

    fun parseReleasesListJson(jsonArrayText: String, currentVersion: String): UpdateReleaseInfo? {
        return runCatching {
            val array = JSONArray(jsonArrayText)
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                if (item.optBoolean("draft", false) || item.optBoolean("prerelease", false)) {
                    continue
                }
                val parsed = parseLatestReleaseJson(item.toString(), currentVersion)
                if (parsed != null) return@runCatching parsed
            }
            null
        }.getOrNull()
    }

    fun sanitizeApkFileName(rawName: String, tagName: String): String {
        val base = File(rawName).name.trim()
        val safe = base.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val fallback = "EQ-Booster-${tagName.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk"
        return if (safe.endsWith(".apk", ignoreCase = true) && safe.length > 4) safe else fallback
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "-- MB"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.2f MB", mb)
    }

    suspend fun checkForUpdate(
        currentVersion: String,
        forceRefresh: Boolean = false
    ): Result<UpdateReleaseInfo?> = withContext(Dispatchers.IO) {
        val nowNs = System.nanoTime()
        if (!forceRefresh &&
            cachedCheckedVersion == currentVersion &&
            cachedAtNanos > 0L &&
            (nowNs - cachedAtNanos) in 0L until RELEASE_CACHE_TTL_NS &&
            cachedReleaseInfo != null
        ) {
            return@withContext Result.success(cachedReleaseInfo)
        }

        runCatching {
            val latestResult = fetchApiJson(LATEST_RELEASE_API, currentVersion)
            val parsedFromLatest = if (latestResult != null) {
                parseLatestReleaseJson(latestResult, currentVersion)
            } else {
                null
            }

            val finalParsed = parsedFromLatest ?: run {
                val listJson = fetchApiJson(RELEASES_LIST_API, currentVersion)
                    ?: throw IllegalStateException("Không lấy được danh sách phát hành từ GitHub")
                parseReleasesListJson(listJson, currentVersion)
            }

            if (finalParsed != null) {
                cachedReleaseInfo = finalParsed
                cachedCheckedVersion = currentVersion
                cachedAtNanos = System.nanoTime()
            }
            finalParsed
        }
    }

    private fun fetchApiJson(apiUrl: String, currentVersion: String): String? {
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            useCaches = false
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", "EQBooster-Android/$currentVersion")
        }
        return try {
            val code = conn.responseCode
            if (code == 403 || code == 429) {
                throw IllegalStateException("GitHub tạm giới hạn lượt kiểm tra, hãy thử lại sau ít phút")
            }
            if (code == 404) {
                return null
            }
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: UpdateReleaseInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(info.apkUrl.startsWith("https://", ignoreCase = true)) {
                "URL tải APK không hợp lệ"
            }
            val updatesDir = File(context.cacheDir, "updates").apply {
                mkdirs()
                listFiles()?.forEach { it.delete() }
            }
            val safeFileName = sanitizeApkFileName(info.apkFileName, info.tagName)
            val destFile = File(updatesDir, safeFileName)

            val conn = openFollowingRedirects(info.apkUrl)
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Tải xuống thất bại (HTTP $code)")
                }
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSizeBytes
                var downloaded = 0L
                var lastReportMs = 0L

                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 80L || (total > 0 && downloaded >= total)) {
                                lastReportMs = now
                                onProgress(downloaded, total)
                            }
                        }
                        output.flush()
                    }
                }

                if (destFile.length() < MIN_VALID_APK_BYTES) {
                    destFile.delete()
                    throw IllegalStateException("File APK tải về không hợp lệ hoặc bị hỏng.")
                }
                destFile
            } catch (t: Throwable) {
                runCatching { destFile.delete() }
                throw t
            } finally {
                conn.disconnect()
            }
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun createUnknownSourcesIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun launchApkInstall(context: Context, apkFile: File): Boolean {
        return runCatching {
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
            true
        }.getOrDefault(false)
    }

    fun postUpdateNotification(context: Context, info: UpdateReleaseInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            UPDATE_CHANNEL_ID,
            context.getString(R.string.update_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.update_channel_desc)
        }
        nm.createNotificationChannel(channel)

        val openIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_UPDATE, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_eq)
            .setContentTitle("Có bản cập nhật mới EQ Booster v${info.versionName}")
            .setContentText("Chạm để tải và cài đặt trực tiếp trong ứng dụng (${formatFileSize(info.apkSizeBytes)})")
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()

        nm.notify(UPDATE_NOTIFICATION_ID, notification)
    }

    private fun openFollowingRedirects(startUrl: String, maxRedirects: Int = 5): HttpURLConnection {
        var currentUrl = startUrl
        repeat(maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "EQBooster-Android")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Chuyển hướng tải xuống không hợp lệ")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Quá nhiều lượt chuyển hướng khi tải APK")
    }

    const val EXTRA_OPEN_UPDATE = "open_update_dialog"
}
