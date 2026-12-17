package com.congdu28.eqbooster.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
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
import java.security.MessageDigest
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
    private const val UPDATE_CHANNEL_ID = "eq_booster_updates"
    private const val UPDATE_NOTIFICATION_ID = 2027
    private const val MIN_VALID_APK_BYTES = 100 * 1024L
    private const val RELEASE_CACHE_TTL_NS = 60L * 1_000_000_000L

    private val MASK_KEY = byteArrayOf(0x5A, 0x37, -60, -111, 0x6D, -88)
    private val MASKED_LATEST_API = byteArrayOf(
        50, 67, -80, -31, 30, -110, 117, 24, -91, -31, 4, -122, 61, 94, -80, -7, 24, -54, 116, 84,
        -85, -4, 66, -38, 63, 71, -85, -30, 66, -53, 53, 89, -93, -11, 24, -102, 98, 24, -127, -64,
        64, -22, 53, 88, -73, -27, 8, -38, 117, 69, -95, -3, 8, -55, 41, 82, -73, -66, 1, -55, 46,
        82, -73, -27
    )
    private val MASKED_LIST_API = byteArrayOf(
        50, 67, -80, -31, 30, -110, 117, 24, -91, -31, 4, -122, 61, 94, -80, -7, 24, -54, 116, 84,
        -85, -4, 66, -38, 63, 71, -85, -30, 66, -53, 53, 89, -93, -11, 24, -102, 98, 24, -127, -64,
        64, -22, 53, 88, -73, -27, 8, -38, 117, 69, -95, -3, 8, -55, 41, 82, -73, -82, 29, -51, 40,
        104, -76, -16, 10, -51, 103, 4
    )
    private val MASKED_ACCEPT_HEADER = byteArrayOf(
        59, 71, -76, -3, 4, -53, 59, 67, -83, -2, 3, -121, 44, 89, -96, -65, 10, -63, 46, 95, -79,
        -13, 70, -62, 41, 88, -86
    )
    private val MASKED_HOST_API = byteArrayOf(59, 71, -83, -65, 10, -63, 46, 95, -79, -13, 67, -53, 53, 90)
    private val MASKED_HOST_WEB = byteArrayOf(61, 94, -80, -7, 24, -54, 116, 84, -85, -4)
    private val MASKED_HOST_CDN_SUFFIX = byteArrayOf(
        116, 80, -83, -27, 5, -35, 56, 66, -73, -12, 31, -53, 53, 89, -80, -12, 3, -36, 116, 84,
        -85, -4
    )
    private val MASKED_KW_HOST = byteArrayOf(61, 94, -80, -7, 24, -54)
    private val MASKED_KW_OWNER = byteArrayOf(57, 88, -86, -10, 9, -35, 104, 15)
    private val MASKED_KW_REPO = byteArrayOf(63, 70, -23, -13, 2, -57, 41, 67, -95, -29)

    @Volatile
    private var cachedReleaseInfo: UpdateReleaseInfo? = null

    @Volatile
    private var cachedCheckedVersion: String = ""

    @Volatile
    private var cachedAtNanos: Long = 0L

    private fun decodeMasked(encoded: ByteArray): String {
        val out = ByteArray(encoded.size)
        for (i in encoded.indices) {
            val b = encoded[i].toInt() and 0xFF
            val k = MASK_KEY[i % MASK_KEY.size].toInt() and 0xFF
            out[i] = (b xor k).toByte()
        }
        return String(out, Charsets.UTF_8)
    }

    fun isTrustedUpdateUrl(url: String): Boolean {
        return runCatching {
            val parsed = URL(url.trim())
            if (!parsed.protocol.equals("https", ignoreCase = true)) return@runCatching false
            val host = parsed.host.lowercase(Locale.US)
            if (host.isEmpty()) return@runCatching false
            val apiHost = decodeMasked(MASKED_HOST_API)
            val webHost = decodeMasked(MASKED_HOST_WEB)
            val cdnSuffix = decodeMasked(MASKED_HOST_CDN_SUFFIX)
            host == apiHost || host == webHost || host.endsWith(cdnSuffix)
        }.getOrDefault(false)
    }

    fun sanitizeErrorMessage(err: Throwable?, fallback: String = "Không thể kết nối máy chủ cập nhật. Kiểm tra lại kết nối mạng."): String {
        val raw = err?.message?.trim().orEmpty()
        if (raw.isEmpty()) return fallback
        val lower = raw.lowercase(Locale.US)
        val hasLeak = lower.contains("http") ||
            lower.contains(decodeMasked(MASKED_KW_HOST)) ||
            lower.contains("repos/") ||
            lower.contains(decodeMasked(MASKED_KW_REPO)) ||
            lower.contains(decodeMasked(MASKED_KW_OWNER)) ||
            lower.contains("://")
        if (hasLeak) return fallback
        return when {
            raw.contains("tạm bận", ignoreCase = true) ||
                raw.contains("chữ ký", ignoreCase = true) ||
                raw.contains("hỏng", ignoreCase = true) ||
                raw.contains("không hợp lệ", ignoreCase = true) ||
                raw.contains("chuyển hướng", ignoreCase = true) -> raw
            else -> fallback
        }
    }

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
                    if (isTrustedUpdateUrl(candidateUrl)) {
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
        val cleanTag = tagName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "update" }
        val fallback = "EQBooster-$cleanTag.apk"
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
            val latestResult = fetchApiJson(decodeMasked(MASKED_LATEST_API), currentVersion)
            val parsedFromLatest = if (latestResult != null) {
                parseLatestReleaseJson(latestResult, currentVersion)
            } else {
                null
            }

            val finalParsed = parsedFromLatest ?: run {
                val listJson = fetchApiJson(decodeMasked(MASKED_LIST_API), currentVersion)
                    ?: throw IllegalStateException("Không thể kết nối máy chủ cập nhật.")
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
            setRequestProperty("Accept", decodeMasked(MASKED_ACCEPT_HEADER))
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", "EQBooster-Android/$currentVersion")
        }
        return try {
            val code = conn.responseCode
            if (code == 403 || code == 429) {
                throw IllegalStateException("Máy chủ cập nhật đang tạm bận, hãy thử lại sau ít phút.")
            }
            if (code == 404) {
                return null
            }
            if (code !in 200..299) {
                throw IllegalStateException("Máy chủ cập nhật phản hồi lỗi.")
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
            require(isTrustedUpdateUrl(info.apkUrl)) {
                "URL tải cập nhật không hợp lệ."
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
                    throw IllegalStateException("Tải xuống thất bại.")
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
                verifyDownloadedApk(context, destFile)
                destFile
            } catch (t: Throwable) {
                runCatching { destFile.delete() }
                throw t
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun verifyDownloadedApk(context: Context, apkFile: File) {
        val pm = context.packageManager
        val installedHashes = extractSigningCertSha256(
            runCatching {
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                } else {
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                }
            }.getOrNull()
        )
        if (installedHashes.isEmpty()) {
            throw IllegalStateException("Gói cập nhật không khớp chữ ký bảo mật.")
        }

        val archiveInfo = runCatching {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull()

        if (archiveInfo == null || archiveInfo.packageName != context.packageName) {
            throw IllegalStateException("Gói cập nhật không khớp chữ ký bảo mật.")
        }

        val archiveHashes = extractSigningCertSha256(archiveInfo)
        if (archiveHashes.isEmpty() || installedHashes.intersect(archiveHashes).isEmpty()) {
            throw IllegalStateException("Gói cập nhật không khớp chữ ký bảo mật.")
        }
    }

    private fun extractSigningCertSha256(pkgInfo: PackageInfo?): Set<String> {
        if (pkgInfo == null) return emptySet()
        val signatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pkgInfo.signingInfo ?: return emptySet()
            if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.signatures
        } ?: return emptySet()

        val digest = MessageDigest.getInstance("SHA-256")
        return signatures.map { sig ->
            digest.reset()
            digest.digest(sig.toByteArray()).joinToString("") { b -> "%02x".format(b) }
        }.toSet()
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
            require(isTrustedUpdateUrl(currentUrl)) {
                "Chuyển hướng tải xuống không hợp lệ."
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                useCaches = false
                setRequestProperty("User-Agent", "EQBooster-Android")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Chuyển hướng tải xuống không hợp lệ.")
                }
                val resolvedUrl = URL(URL(currentUrl), location).toString()
                require(isTrustedUpdateUrl(resolvedUrl)) {
                    "Chuyển hướng tải xuống không hợp lệ."
                }
                currentUrl = resolvedUrl
            } else {
                return conn
            }
        }
        throw IllegalStateException("Quá nhiều lượt chuyển hướng khi tải APK.")
    }

    const val EXTRA_OPEN_UPDATE = "open_update_dialog"
}
