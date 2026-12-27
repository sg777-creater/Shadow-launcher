package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SystemSfxCue
import com.example.audio.SystemSoundEngine
import com.example.data.AppRepository
import com.example.data.DrawerFilter
import com.example.data.ExportUiState
import com.example.data.IconFrameStyle
import com.example.data.IconPackEngine
import com.example.data.IconSkinMode
import com.example.data.InstalledAppInfo
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import com.example.data.LauncherTab
import com.example.data.LightningHueMode
import com.example.data.SpecialAppSkin
import com.example.data.SystemTelemetry
import com.example.data.WallpaperTarget
import com.example.service.ShadowNotificationListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LauncherUiState(
    val activeTab: LauncherTab = LauncherTab.HOME,
    val apps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val drawerFilter: DrawerFilter = DrawerFilter.ALL,
    val settings: LauncherSettings = LauncherSettings(),
    val badgeCounts: Map<String, Int> = emptyMap(),
    val telemetry: SystemTelemetry = SystemTelemetry(),
    val exportState: ExportUiState = ExportUiState.Idle,
    val lightningPulseTick: Int = 0,
    val wallpaperStatusMessage: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val preferences = LauncherPreferences(application)

    private val _activeTab = MutableStateFlow(LauncherTab.HOME)
    private val _apps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _searchQuery = MutableStateFlow("")
    private val _drawerFilter = MutableStateFlow(DrawerFilter.ALL)
    private val _telemetry = MutableStateFlow(SystemTelemetry())
    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    private val _lightningPulseTick = MutableStateFlow(0)
    private val _wallpaperStatusMessage = MutableStateFlow<String?>(null)

    private val settingsFlow: StateFlow<LauncherSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val uiState: StateFlow<LauncherUiState> = combine(
        combine(_activeTab, _apps, _isLoadingApps, _searchQuery, _drawerFilter) { tab, apps, loading, query, filter ->
            Tuple5(tab, apps, loading, query, filter)
        },
        combine(settingsFlow, ShadowNotificationListener.badgeCounts, _telemetry, _exportState, _lightningPulseTick) { settings, badges, telemetry, export, pulse ->
            Tuple5(settings, badges, telemetry, export, pulse)
        },
        _wallpaperStatusMessage
    ) { a, b, wallpaperMsg ->
        LauncherUiState(
            activeTab = a.v1,
            apps = a.v2,
            isLoadingApps = a.v3,
            searchQuery = a.v4,
            drawerFilter = a.v5,
            settings = b.v1,
            badgeCounts = b.v2,
            telemetry = b.v3,
            exportState = b.v4,
            lightningPulseTick = b.v5,
            wallpaperStatusMessage = wallpaperMsg
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherUiState())

    init {
        SystemSoundEngine.init(application)
        viewModelScope.launch {
            settingsFlow.collect { s ->
                SystemSoundEngine.updateSettings(s)
            }
        }
        refreshAppsAndTelemetry()
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                _telemetry.value = repository.readTelemetry()
            }
        }
    }

    fun refreshAppsAndTelemetry() {
        viewModelScope.launch {
            _isLoadingApps.value = _apps.value.isEmpty()
            val loaded = repository.loadInstalledApps()
            _apps.value = loaded
            _isLoadingApps.value = false
            _telemetry.value = repository.readTelemetry()

            // Seed smart default Home dock slots from real installed apps on very first launch
            val prioritized = mutableListOf<String>()
            val preferredSkins = listOf(
                SpecialAppSkin.YOUTUBE,
                SpecialAppSkin.WHATSAPP,
                SpecialAppSkin.CAMERA,
                SpecialAppSkin.GALLERY,
                SpecialAppSkin.FILES,
                SpecialAppSkin.BROWSER,
                SpecialAppSkin.PHONE,
                SpecialAppSkin.MESSAGES
            )
            preferredSkins.forEach { skin ->
                loaded.firstOrNull { it.specialSkin == skin }?.let { app ->
                    if (app.packageName !in prioritized) prioritized.add(app.packageName)
                }
            }
            if (prioritized.size < 8) {
                loaded.forEach { app ->
                    if (prioritized.size < 8 && app.packageName !in prioritized) {
                        prioritized.add(app.packageName)
                    }
                }
            }
            if (prioritized.isNotEmpty()) {
                preferences.setPinnedIfEmpty(prioritized.toSet())
            }
        }
    }

    fun refreshTelemetryOnly() {
        _telemetry.value = repository.readTelemetry()
    }

    fun selectTab(tab: LauncherTab) {
        if (_activeTab.value != tab) {
            if (tab == LauncherTab.DRAWER) {
                SystemSoundEngine.playCue(SystemSfxCue.DRAWER_OPEN)
                triggerLightningPulse()
            }
            _activeTab.value = tab
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDrawerFilter(filter: DrawerFilter) {
        _drawerFilter.value = filter
    }

    fun launchApp(app: InstalledAppInfo) {
        SystemSoundEngine.playCue(SystemSfxCue.APP_LAUNCH)
        triggerLightningPulse()
        repository.launchApp(app)
    }

    fun openAppInfo(packageName: String) {
        repository.openAppInfo(packageName)
    }

    fun togglePin(packageName: String) {
        viewModelScope.launch {
            preferences.togglePin(packageName)
        }
    }

    fun setSkinOverride(packageName: String, mode: IconSkinMode) {
        viewModelScope.launch {
            preferences.setSkinOverride(packageName, mode)
        }
    }

    fun setBrightness(value: Float) {
        viewModelScope.launch {
            preferences.setBrightness(value)
            if (settingsFlow.value.useSystemBrightness) {
                repository.applySystemBrightnessIfPermitted(value)
            }
        }
    }

    fun setUseSystemBrightness(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !repository.canWriteSystemSettings()) {
                repository.openWriteSettingsScreen()
            } else {
                preferences.setUseSystemBrightness(enabled)
                if (enabled) {
                    repository.applySystemBrightnessIfPermitted(settingsFlow.value.screenBrightness)
                }
            }
        }
    }

    fun setEdgeLightningEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setEdgeLightningEnabled(enabled)
            if (enabled) triggerLightningPulse()
        }
    }

    fun setEdgeLightningIntensity(value: Float) {
        viewModelScope.launch {
            preferences.setEdgeLightningIntensity(value)
        }
    }

    fun setLightningHueMode(mode: LightningHueMode) {
        viewModelScope.launch {
            preferences.setLightningHueMode(mode)
            IconPackEngine.clearCache()
            triggerLightningPulse()
        }
    }

    fun setIconFrameStyle(style: IconFrameStyle) {
        viewModelScope.launch {
            preferences.setIconFrameStyle(style)
            IconPackEngine.clearCache()
            triggerLightningPulse()
        }
    }

    fun setLabelGlowEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setLabelGlowEnabled(enabled)
        }
    }

    fun setSfxMuted(muted: Boolean) {
        viewModelScope.launch {
            preferences.setSfxMuted(muted)
        }
    }

    fun setSfxVolume(volume: Float) {
        viewModelScope.launch {
            preferences.setSfxVolume(volume)
        }
    }

    fun setSfxCooldownMs(ms: Int) {
        viewModelScope.launch {
            preferences.setSfxCooldownMs(ms)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setHapticsEnabled(enabled)
        }
    }

    fun setCustomAudioUri(uri: Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val displayName = resolveDisplayName(uri) ?: "custom_system_sfx.mp3"
            preferences.setCustomAudio(uri.toString(), displayName)
            SystemSoundEngine.playCue(SystemSfxCue.NOTIFICATION_PULSE, bypassCooldown = true)
        }
    }

    fun clearCustomAudio() {
        viewModelScope.launch {
            preferences.setCustomAudio(null, null)
        }
    }

    fun testSfx(cue: SystemSfxCue) {
        SystemSoundEngine.playCue(cue, bypassCooldown = true)
        triggerLightningPulse()
    }

    fun triggerLightningPulse() {
        _lightningPulseTick.value = _lightningPulseTick.value + 1
    }

    fun openHomeSettings() = repository.openHomeSettings()
    fun openNotificationListenerSettings() = repository.openNotificationListenerSettings()
    fun openWriteSettingsScreen() = repository.openWriteSettingsScreen()

    fun applyLiveWallpaper() {
        SystemSoundEngine.playCue(SystemSfxCue.NOTIFICATION_PULSE, bypassCooldown = true)
        triggerLightningPulse()
        val opened = repository.openLiveWallpaperPicker()
        if (!opened) {
            _wallpaperStatusMessage.value = "Live wallpaper picker isn't available on this device. Use Static Home/Lock wallpaper below."
        }
    }

    fun applyStaticWallpaper(target: WallpaperTarget) {
        val current = settingsFlow.value
        viewModelScope.launch {
            _wallpaperStatusMessage.value = "Rendering ${target.label} wallpaper..."
            val result = repository.setStaticShadowWallpaper(
                hueMode = current.lightningHueMode,
                edgeLightningEnabled = current.edgeLightningEnabled,
                edgeIntensity = current.edgeLightningIntensity,
                target = target
            )
            result.onSuccess { msg ->
                _wallpaperStatusMessage.value = msg
                SystemSoundEngine.playCue(SystemSfxCue.NOTIFICATION_PULSE, bypassCooldown = true)
                triggerLightningPulse()
            }.onFailure { err ->
                _wallpaperStatusMessage.value = "Wallpaper error: ${err.message ?: "Unable to apply"}"
            }
        }
    }

    fun dismissWallpaperStatus() {
        _wallpaperStatusMessage.value = null
    }

    fun exportIconPackToUri(uri: Uri) {
        val currentApps = _apps.value
        if (currentApps.isEmpty()) {
            _exportState.value = ExportUiState.Error("No installed apps found to export.")
            return
        }
        val currentSettings = settingsFlow.value
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0, currentApps.size, "Initializing System archive...")
            try {
                val cr = getApplication<Application>().contentResolver
                val out = cr.openOutputStream(uri)
                    ?: throw IllegalStateException("Unable to open destination file stream.")
                val exportedCount = IconPackEngine.exportIconPackZip(
                    outputStream = out,
                    apps = currentApps,
                    frameStyle = currentSettings.iconFrameStyle,
                    hueMode = currentSettings.lightningHueMode,
                    skinOverrides = currentSettings.skinOverrides,
                    onProgress = { curr, total, label ->
                        _exportState.value = ExportUiState.Exporting(curr, total, "Framing $label ($curr/$total)")
                    }
                )
                val name = resolveDisplayName(uri) ?: "ShadowSystemIcons.zip"
                _exportState.value = ExportUiState.Success(exportedCount, name)
                SystemSoundEngine.playCue(SystemSfxCue.NOTIFICATION_PULSE, bypassCooldown = true)
                triggerLightningPulse()
            } catch (e: Exception) {
                _exportState.value = ExportUiState.Error(e.message ?: "Export failed unexpectedly.")
            }
        }
    }

    fun dismissExportStatus() {
        _exportState.value = ExportUiState.Idle
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private data class Tuple5<A, B, C, D, E>(
        val v1: A, val v2: B, val v3: C, val v4: D, val v5: E
    )
}
