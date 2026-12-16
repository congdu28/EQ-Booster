package com.congdu28.eqbooster

import com.congdu28.eqbooster.audio.SystemAudioSettingsLauncher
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
}
