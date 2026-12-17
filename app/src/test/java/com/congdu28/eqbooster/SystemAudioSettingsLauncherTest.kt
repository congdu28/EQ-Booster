package com.congdu28.eqbooster

import com.congdu28.eqbooster.audio.SystemAudioSettingsLauncher
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.SessionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemAudioSettingsLauncherTest {
    @Test
    fun oemAudioEffectsPathHint_coversMajorBrands() {
        assertTrue(SystemAudioSettingsLauncher.oemAudioEffectsPathHint("Xiaomi", "Xiaomi").contains("Xiaomi Sound"))
        assertTrue(SystemAudioSettingsLauncher.oemAudioEffectsPathHint("samsung", "samsung").contains("Chất lượng âm thanh"))
        assertTrue(SystemAudioSettingsLauncher.oemAudioEffectsPathHint("OPPO", "OPPO").contains("OReality"))
        assertTrue(SystemAudioSettingsLauncher.oemAudioEffectsPathHint("vivo", "iQOO").contains("DeepField"))
        assertTrue(SystemAudioSettingsLauncher.oemAudioEffectsPathHint("HONOR", "HONOR").contains("Histen"))
        assertTrue(SystemAudioSettingsLauncher.oemAudioEffectsPathHint("Google", "google").contains("Equalizer"))
    }

    @Test
    fun oemAutoStartPathHint_andDefaultSessionMode_areConfigured() {
        assertTrue(SystemAudioSettingsLauncher.oemAutoStartPathHint("Xiaomi", "Redmi").contains("Autostart"))
        assertTrue(SystemAudioSettingsLauncher.oemAutoStartPathHint("OPPO", "OPPO").contains("tự khởi chạy"))
        assertTrue(SystemAudioSettingsLauncher.oemAutoStartPathHint("vivo", "vivo").contains("iManager"))
        assertTrue(SystemAudioSettingsLauncher.oemAutoStartPathHint("HONOR", "HONOR").contains("Quản lý thủ công"))
        assertTrue(SystemAudioSettingsLauncher.oemAutoStartPathHint("samsung", "samsung").contains("ngủ sâu"))
        assertTrue(SystemAudioSettingsLauncher.oemAutoStartPathHint("Google", "Pixel").contains("chạy nền"))

        assertEquals(SessionMode.GLOBAL_MIX, AppSettings().sessionMode)
    }
}
