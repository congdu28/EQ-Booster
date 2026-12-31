package com.congdu28.eqbooster.audio

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast

data class AudioSettingsLaunchResult(
    val launched: Boolean,
    val openedDirectPanel: Boolean,
    val guidanceMessage: String
)

object SystemAudioSettingsLauncher {
    private const val REQ_CODE_AUDIO_EFFECT_PANEL = 7081

    fun oemAudioEffectsPathHint(manufacturer: String, brand: String): String {
        val raw = "$manufacturer $brand".lowercase()
        return when {
            raw.contains("xiaomi") || raw.contains("redmi") || raw.contains("poco") ->
                "Vào Âm thanh & rung → Hiệu ứng âm thanh để tắt Dolby Atmos / Xiaomi Sound."
            raw.contains("samsung") ->
                "Vào Âm thanh và rung → Chất lượng âm thanh và hiệu ứng để tắt Dolby Atmos / Bộ chỉnh âm."
            raw.contains("oppo") || raw.contains("realme") || raw.contains("oneplus") ->
                "Vào Âm thanh & rung → Hiệu ứng âm thanh / OReality / Dolby Atmos để tắt EQ gốc."
            raw.contains("vivo") || raw.contains("iqoo") ->
                "Vào Âm thanh & rung → Hiệu ứng âm thanh (DeepField / Super Audio) để tắt."
            raw.contains("honor") || raw.contains("huawei") ->
                "Vào Âm thanh & rung → Hiệu ứng âm thanh Histen để tắt."
            raw.contains("asus") || raw.contains("rog") ->
                "Vào Âm thanh & rung → AudioWizard để chuyển sang phẳng hoặc tắt."
            raw.contains("motorola") || raw.contains("moto") ->
                "Vào Âm thanh & rung → Dolby Atmos để tắt EQ gốc."
            raw.contains("nubia") || raw.contains("redmagic") || raw.contains("tecno") || raw.contains("infinix") ->
                "Vào Âm thanh & rung → DTS Sound để tắt bộ chỉnh âm gốc."
            else ->
                "Tìm mục Hiệu ứng âm thanh / Equalizer / Dolby Atmos trong Cài đặt Âm thanh để tắt."
        }
    }

    fun openSystemAudioEffects(context: Context): AudioSettingsLaunchResult {
        val pm = context.packageManager
        val activity = findActivity(context)
        val ownPkg = context.packageName
        val oem = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        val pathHint = oemAudioEffectsPathHint(Build.MANUFACTURER.orEmpty(), Build.BRAND.orEmpty())

        val isXiaomi = oem.contains("xiaomi") || oem.contains("redmi") || oem.contains("poco")
        val isRestrictedOem = oem.contains("oppo") || oem.contains("realme") || oem.contains("oneplus") ||
            oem.contains("vivo") || oem.contains("iqoo") || oem.contains("honor") || oem.contains("huawei")

        val directCandidates = mutableListOf<Pair<Intent, Boolean>>()

        if (isXiaomi) {
            // Xiaomi MIUI/HyperOS restricts or auto-closes non-exported com.miui.misound panels; only try exported intents
            directCandidates += Intent("miui.intent.action.SOUND_EFFECT") to false
            directCandidates += Intent().setComponent(
                ComponentName("com.miui.misound", "com.miui.misound.SoundEffectActivity")
            ) to false
            directCandidates += Intent().setComponent(
                ComponentName("com.miui.misound", "com.miui.misound.HeadsetSettingsActivity")
            ) to false
            directCandidates += Intent().setComponent(
                ComponentName("com.miui.misound", "com.miui.misound.MainActivity")
            ) to false
            addDolbyIntents(directCandidates)
        } else if (isRestrictedOem) {
            directCandidates += Intent().setComponent(
                ComponentName("com.oplus.audio.effectcenter", "com.oplus.audio.effectcenter.ui.MainActivity")
            ) to false
            directCandidates += Intent().setComponent(
                ComponentName("com.heytap.audio.effect", "com.heytap.audio.effect.MainActivity")
            ) to false
            directCandidates += Intent().setComponent(
                ComponentName("com.vivo.audiofx", "com.vivo.audiofx.MainActivity")
            ) to false
            directCandidates += Intent().setComponent(
                ComponentName("com.iqoo.audiofx", "com.iqoo.audiofx.MainActivity")
            ) to false
            directCandidates += Intent().setComponent(
                ComponentName("com.hihonor.audioengine", "com.hihonor.audioengine.MainActivity")
            ) to false
            directCandidates += Intent().setComponent(
                ComponentName("com.huawei.audioengine", "com.huawei.audioengine.MainActivity")
            ) to false
            addDolbyIntents(directCandidates)
            directCandidates += buildStandardEffectPanelIntent(context) to true
        } else {
            // Samsung (SoundAlive), Pixel, Sony, ASUS & AOSP expect a valid sessionId + startActivityForResult
            directCandidates += buildStandardEffectPanelIntent(context) to true
            addDolbyIntents(directCandidates)
        }

        for ((intent, forResult) in directCandidates) {
            if (isExportedAndLaunchable(pm, intent, ownPkg)) {
                if (launchSafe(context, activity, intent, forResult)) {
                    return AudioSettingsLaunchResult(
                        launched = true,
                        openedDirectPanel = true,
                        guidanceMessage = "Đã mở bộ hiệu ứng âm thanh của máy."
                    )
                }
            }
        }

        // Reliable universal fallback: Android Sound Settings + clear OEM path hint Toast
        val soundIntent = Intent(Settings.ACTION_SOUND_SETTINGS)
        if (launchSafe(context, activity, soundIntent, forResult = false)) {
            Toast.makeText(context, pathHint, Toast.LENGTH_LONG).show()
            return AudioSettingsLaunchResult(
                launched = true,
                openedDirectPanel = false,
                guidanceMessage = pathHint
            )
        }

        val settingsIntent = Intent(Settings.ACTION_SETTINGS)
        if (launchSafe(context, activity, settingsIntent, forResult = false)) {
            Toast.makeText(context, pathHint, Toast.LENGTH_LONG).show()
            return AudioSettingsLaunchResult(
                launched = true,
                openedDirectPanel = false,
                guidanceMessage = pathHint
            )
        }

        return AudioSettingsLaunchResult(
            launched = false,
            openedDirectPanel = false,
            guidanceMessage = "Không thể mở tự động. $pathHint"
        )
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        }.getOrDefault(false)
    }

    fun oemAutoStartPathHint(manufacturer: String, brand: String): String {
        val raw = "$manufacturer $brand".lowercase()
        return when {
            raw.contains("xiaomi") || raw.contains("redmi") || raw.contains("poco") ->
                "Vào Cài đặt ứng dụng EQ Booster → bật Tự khởi chạy (Autostart)."
            raw.contains("oppo") || raw.contains("realme") || raw.contains("oneplus") ->
                "Vào Quản lý ứng dụng EQ Booster → Sử dụng pin → bật Cho phép tự khởi chạy."
            raw.contains("vivo") || raw.contains("iqoo") ->
                "Vào iManager / Quyền ứng dụng → bật Tự khởi chạy cho EQ Booster."
            raw.contains("honor") || raw.contains("huawei") ->
                "Vào Cài đặt → Ứng dụng → Khởi chạy ứng dụng → chuyển EQ Booster sang Quản lý thủ công."
            raw.contains("samsung") ->
                "Vào Pin & Chăm sóc thiết bị → Đưa EQ Booster ra khỏi danh sách Ứng dụng ngủ sâu."
            else ->
                "Vào Thông tin ứng dụng EQ Booster → bật Tự khởi chạy / Cho phép chạy nền."
        }
    }

    fun openAutoStartSettings(context: Context): AudioSettingsLaunchResult {
        val pm = context.packageManager
        val activity = findActivity(context)
        val ownPkg = context.packageName
        val hint = oemAutoStartPathHint(Build.MANUFACTURER.orEmpty(), Build.BRAND.orEmpty())

        val candidates = listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentName("com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity")
        )

        for (component in candidates) {
            val intent = Intent().setComponent(component)
            if (isExportedAndLaunchable(pm, intent, ownPkg)) {
                if (launchSafe(context, activity, intent, forResult = false)) {
                    return AudioSettingsLaunchResult(
                        launched = true,
                        openedDirectPanel = true,
                        guidanceMessage = "Hãy bật Tự khởi chạy cho EQ Booster."
                    )
                }
            }
        }

        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", ownPkg, null)
        }
        if (launchSafe(context, activity, appDetails, forResult = false)) {
            Toast.makeText(context, hint, Toast.LENGTH_LONG).show()
            return AudioSettingsLaunchResult(
                launched = true,
                openedDirectPanel = false,
                guidanceMessage = hint
            )
        }

        return AudioSettingsLaunchResult(
            launched = false,
            openedDirectPanel = false,
            guidanceMessage = hint
        )
    }

    fun openBatteryOptimizationSettings(context: Context): AudioSettingsLaunchResult {
        if (isIgnoringBatteryOptimizations(context)) {
            return AudioSettingsLaunchResult(
                launched = true,
                openedDirectPanel = true,
                guidanceMessage = "EQ Booster đã được đặt Không hạn chế pin."
            )
        }

        val activity = findActivity(context)
        val ownPkg = context.packageName
        val hint = "Chọn Pin → Không hạn chế để EQ không bị hệ thống tắt ngầm."

        val directRequest = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.fromParts("package", ownPkg, null)
        }
        if (launchSafe(context, activity, directRequest, forResult = false)) {
            return AudioSettingsLaunchResult(
                launched = true,
                openedDirectPanel = true,
                guidanceMessage = "Chọn Cho phép để EQ Booster chạy ổn định khi tắt màn hình."
            )
        }

        val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (launchSafe(context, activity, batteryListIntent, forResult = false)) {
            Toast.makeText(context, hint, Toast.LENGTH_LONG).show()
            return AudioSettingsLaunchResult(
                launched = true,
                openedDirectPanel = false,
                guidanceMessage = hint
            )
        }

        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", ownPkg, null)
        }
        if (launchSafe(context, activity, appDetails, forResult = false)) {
            Toast.makeText(context, hint, Toast.LENGTH_LONG).show()
            return AudioSettingsLaunchResult(
                launched = true,
                openedDirectPanel = false,
                guidanceMessage = hint
            )
        }

        return AudioSettingsLaunchResult(
            launched = false,
            openedDirectPanel = false,
            guidanceMessage = hint
        )
    }

    private fun buildStandardEffectPanelIntent(context: Context): Intent {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val sessionId = runCatching { audioManager?.generateAudioSessionId() ?: 0 }.getOrDefault(0)
        return Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            if (sessionId > 0) {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
            }
        }
    }

    private fun addDolbyIntents(target: MutableList<Pair<Intent, Boolean>>) {
        target += Intent().setComponent(
            ComponentName("com.dolby.daxappui", "com.dolby.daxappui.MainActivity")
        ) to false
        target += Intent().setComponent(
            ComponentName("com.dolby.daxappui2", "com.dolby.daxappui2.MainActivity")
        ) to false
    }

    private fun isExportedAndLaunchable(
        pm: PackageManager,
        intent: Intent,
        ownPackage: String
    ): Boolean {
        val resolved = runCatching {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull() ?: return false
        val info = resolved.activityInfo ?: return false
        if (info.packageName == ownPackage) return false
        if (!info.exported) return false
        return info.permission.isNullOrEmpty()
    }

    private fun launchSafe(
        context: Context,
        activity: Activity?,
        intent: Intent,
        forResult: Boolean
    ): Boolean {
        return runCatching {
            if (activity != null) {
                if (forResult) {
                    @Suppress("DEPRECATION")
                    activity.startActivityForResult(intent, REQ_CODE_AUDIO_EFFECT_PANEL)
                } else {
                    activity.startActivity(intent)
                }
            } else {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            true
        }.getOrDefault(false)
    }

    private fun findActivity(context: Context): Activity? {
        var current: Context? = context
        var guard = 0
        while (current is ContextWrapper && guard < 12) {
            if (current is Activity) return current
            current = current.baseContext
            guard++
        }
        return null
    }
}
