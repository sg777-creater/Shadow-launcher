package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shadowDataStore by preferencesDataStore(name = "shadow_system_prefs")

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val SCREEN_BRIGHTNESS = floatPreferencesKey("screen_brightness")
        val USE_SYSTEM_BRIGHTNESS = booleanPreferencesKey("use_system_brightness")
        val EDGE_LIGHTNING_ENABLED = booleanPreferencesKey("edge_lightning_enabled")
        val EDGE_LIGHTNING_INTENSITY = floatPreferencesKey("edge_lightning_intensity")
        val LIGHTNING_HUE_MODE = stringPreferencesKey("lightning_hue_mode")
        val ICON_FRAME_STYLE = stringPreferencesKey("icon_frame_style")
        val LABEL_GLOW_ENABLED = booleanPreferencesKey("label_glow_enabled")
        val SFX_MUTED = booleanPreferencesKey("sfx_muted")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val SFX_COOLDOWN_MS = intPreferencesKey("sfx_cooldown_ms")
        val CUSTOM_AUDIO_URI = stringPreferencesKey("custom_audio_uri")
        val CUSTOM_AUDIO_NAME = stringPreferencesKey("custom_audio_name")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val PINNED_PACKAGES = stringSetPreferencesKey("pinned_packages")
        val SKIN_OVERRIDES = stringSetPreferencesKey("skin_overrides")
    }

    val settingsFlow: Flow<LauncherSettings> = context.shadowDataStore.data.map { prefs ->
        val hueName = prefs[Keys.LIGHTNING_HUE_MODE] ?: LightningHueMode.VIOLET_CYAN.name
        val frameName = prefs[Keys.ICON_FRAME_STYLE] ?: IconFrameStyle.SYSTEM_OCTAGON.name
        val rawOverrides = prefs[Keys.SKIN_OVERRIDES].orEmpty()
        val parsedOverrides = buildMap {
            rawOverrides.forEach { entry ->
                val parts = entry.split(":", limit = 2)
                if (parts.size == 2) {
                    runCatching { IconSkinMode.valueOf(parts[1]) }.getOrNull()?.let { mode ->
                        put(parts[0], mode)
                    }
                }
            }
        }
        LauncherSettings(
            screenBrightness = (prefs[Keys.SCREEN_BRIGHTNESS] ?: 0.85f).coerceIn(0.10f, 1.0f),
            useSystemBrightness = prefs[Keys.USE_SYSTEM_BRIGHTNESS] ?: false,
            edgeLightningEnabled = prefs[Keys.EDGE_LIGHTNING_ENABLED] ?: true,
            edgeLightningIntensity = (prefs[Keys.EDGE_LIGHTNING_INTENSITY] ?: 0.72f).coerceIn(0.1f, 1.0f),
            lightningHueMode = runCatching { LightningHueMode.valueOf(hueName) }.getOrDefault(LightningHueMode.VIOLET_CYAN),
            iconFrameStyle = runCatching { IconFrameStyle.valueOf(frameName) }.getOrDefault(IconFrameStyle.SYSTEM_OCTAGON),
            labelGlowEnabled = prefs[Keys.LABEL_GLOW_ENABLED] ?: true,
            sfxMuted = prefs[Keys.SFX_MUTED] ?: false,
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0.0f, 1.0f),
            sfxCooldownMs = (prefs[Keys.SFX_COOLDOWN_MS] ?: 600).coerceIn(200, 5000),
            customAudioUri = prefs[Keys.CUSTOM_AUDIO_URI],
            customAudioName = prefs[Keys.CUSTOM_AUDIO_NAME],
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            pinnedPackages = prefs[Keys.PINNED_PACKAGES].orEmpty(),
            skinOverrides = parsedOverrides
        )
    }

    suspend fun setBrightness(value: Float) {
        context.shadowDataStore.edit { it[Keys.SCREEN_BRIGHTNESS] = value.coerceIn(0.10f, 1.0f) }
    }

    suspend fun setUseSystemBrightness(enabled: Boolean) {
        context.shadowDataStore.edit { it[Keys.USE_SYSTEM_BRIGHTNESS] = enabled }
    }

    suspend fun setEdgeLightningEnabled(enabled: Boolean) {
        context.shadowDataStore.edit { it[Keys.EDGE_LIGHTNING_ENABLED] = enabled }
    }

    suspend fun setEdgeLightningIntensity(value: Float) {
        context.shadowDataStore.edit { it[Keys.EDGE_LIGHTNING_INTENSITY] = value.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setLightningHueMode(mode: LightningHueMode) {
        context.shadowDataStore.edit { it[Keys.LIGHTNING_HUE_MODE] = mode.name }
    }

    suspend fun setIconFrameStyle(style: IconFrameStyle) {
        context.shadowDataStore.edit { it[Keys.ICON_FRAME_STYLE] = style.name }
    }

    suspend fun setLabelGlowEnabled(enabled: Boolean) {
        context.shadowDataStore.edit { it[Keys.LABEL_GLOW_ENABLED] = enabled }
    }

    suspend fun setSfxMuted(muted: Boolean) {
        context.shadowDataStore.edit { it[Keys.SFX_MUTED] = muted }
    }

    suspend fun setSfxVolume(volume: Float) {
        context.shadowDataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setSfxCooldownMs(cooldownMs: Int) {
        context.shadowDataStore.edit { it[Keys.SFX_COOLDOWN_MS] = cooldownMs.coerceIn(200, 5000) }
    }

    suspend fun setCustomAudio(uri: String?, name: String?) {
        context.shadowDataStore.edit {
            if (uri == null) {
                it.remove(Keys.CUSTOM_AUDIO_URI)
                it.remove(Keys.CUSTOM_AUDIO_NAME)
            } else {
                it[Keys.CUSTOM_AUDIO_URI] = uri
                it[Keys.CUSTOM_AUDIO_NAME] = name ?: "Custom SFX"
            }
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.shadowDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun togglePin(packageName: String) {
        context.shadowDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES].orEmpty().toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.PINNED_PACKAGES] = current
        }
    }

    suspend fun setPinnedIfEmpty(defaultPackages: Set<String>) {
        context.shadowDataStore.edit { prefs ->
            if (prefs[Keys.PINNED_PACKAGES].isNullOrEmpty() && defaultPackages.isNotEmpty()) {
                prefs[Keys.PINNED_PACKAGES] = defaultPackages
            }
        }
    }

    suspend fun setSkinOverride(packageName: String, mode: IconSkinMode) {
        context.shadowDataStore.edit { prefs ->
            val updated = prefs[Keys.SKIN_OVERRIDES].orEmpty()
                .filterNot { it.startsWith("$packageName:") }
                .toMutableSet()
            if (mode != IconSkinMode.AUTO) {
                updated.add("$packageName:${mode.name}")
            }
            prefs[Keys.SKIN_OVERRIDES] = updated
        }
    }
}
