package com.example.data

import android.graphics.drawable.Drawable

enum class LauncherTab(val label: String) {
    HOME("Home"),
    DRAWER("Drawer"),
    ICONS("Icons"),
    CONSOLE("Console")
}

enum class LightningHueMode(val label: String, val primaryHex: Long, val secondaryHex: Long) {
    VIOLET_CYAN("Violet-Cyan", 0xFF7C5CFF, 0xFF22D3EE),
    MONARCH_INDIGO("Monarch Indigo", 0xFF6366F1, 0xFFA855F7),
    CYAN_PULSE("Cyan Pulse", 0xFF06B6D4, 0xFF818CF8)
}

enum class IconFrameStyle(val label: String, val description: String) {
    SYSTEM_OCTAGON("System Frame", "Chamfered HUD corners"),
    MONARCH_DIAMOND("Monarch Crest", "Sharp diamond sigil"),
    ARCANE_HEX("Arcane Hex", "Hexagonal mana seal")
}

enum class IconSkinMode(val label: String) {
    AUTO("Auto System"),
    SPECIAL("Special Skin"),
    ORIGINAL("Original")
}

enum class SpecialAppSkin(val displayName: String, val packageHints: List<String>, val labelHints: List<String>) {
    YOUTUBE(
        "YouTube",
        listOf("com.google.android.youtube", "app.revanced.android.youtube", "youtube"),
        listOf("youtube", "yt")
    ),
    WHATSAPP(
        "WhatsApp",
        listOf("com.whatsapp", "com.whatsapp.w4b"),
        listOf("whatsapp")
    ),
    GALLERY(
        "Gallery",
        listOf("com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery", "com.simplemobiletools.gallery", "gallery", "photos"),
        listOf("gallery", "photos", "album")
    ),
    FILES(
        "Files",
        listOf("com.google.android.apps.nbu.files", "com.google.android.documentsui", "com.sec.android.app.myfiles", "com.mi.android.globalFileexplorer", "filemanager"),
        listOf("files", "file manager", "my files")
    ),
    CAMERA(
        "Camera",
        listOf("com.android.camera", "com.google.android.GoogleCamera", "com.sec.android.app.camera", "com.oneplus.camera", "camera"),
        listOf("camera")
    ),
    PHONE(
        "Phone",
        listOf("com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer"),
        listOf("phone", "dialer")
    ),
    MESSAGES(
        "Messages",
        listOf("com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging"),
        listOf("messages", "sms", "messenger")
    ),
    BROWSER(
        "Browser",
        listOf("com.android.chrome", "org.mozilla.firefox", "com.brave.browser", "com.sec.android.app.sbrowser", "com.opera"),
        listOf("chrome", "browser", "firefox", "brave", "internet")
    ),
    SETTINGS(
        "Settings",
        listOf("com.android.settings"),
        listOf("settings")
    ),
    CLOCK(
        "Clock",
        listOf("com.google.android.deskclock", "com.android.deskclock", "com.sec.android.app.clockpackage"),
        listOf("clock", "alarm")
    ),
    MUSIC(
        "Music",
        listOf("com.spotify.music", "com.google.android.apps.youtube.music", "com.apple.android.music"),
        listOf("music", "spotify")
    ),
    CALCULATOR(
        "Calculator",
        listOf("com.google.android.calculator", "com.android.calculator2", "com.sec.android.app.popupcalculator"),
        listOf("calculator", "calc")
    )
}

enum class DrawerFilter(val label: String) {
    ALL("All"),
    SPECIAL("Special Skins"),
    BADGED("Active Alerts"),
    PINNED("Pinned")
}

data class InstalledAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val specialSkin: SpecialAppSkin?,
    val originalIcon: Drawable?
)

data class LauncherSettings(
    val screenBrightness: Float = 0.85f, // 0.10f..1.0f applied via WindowManager (and system if granted)
    val useSystemBrightness: Boolean = false,
    val edgeLightningEnabled: Boolean = true,
    val edgeLightningIntensity: Float = 0.72f, // 0.1f..1.0f
    val lightningHueMode: LightningHueMode = LightningHueMode.VIOLET_CYAN,
    val iconFrameStyle: IconFrameStyle = IconFrameStyle.SYSTEM_OCTAGON,
    val labelGlowEnabled: Boolean = true,
    val sfxMuted: Boolean = false,
    val sfxVolume: Float = 0.85f, // 0.0f..1.0f
    val sfxCooldownMs: Int = 600, // 200..5000ms
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val hapticsEnabled: Boolean = true,
    val pinnedPackages: Set<String> = emptySet(),
    val skinOverrides: Map<String, IconSkinMode> = emptyMap(),
    val useCustomAssetIfPresent: Boolean = true
)

data class SystemTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val ramUsedPercent: Int = 0,
    val ramFreeMb: Long = 0,
    val isDefaultLauncher: Boolean = false,
    val notificationAccessEnabled: Boolean = false,
    val writeSettingsEnabled: Boolean = false,
    val hasBundledCustomAudio: Boolean = false
)

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val current: Int, val total: Int, val statusText: String) : ExportUiState
    data class Success(val iconCount: Int, val fileLabel: String) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

enum class WallpaperTarget(val label: String) {
    HOME("Home"),
    LOCK("Lock"),
    BOTH("Both")
}

data class OsBoundaryItem(
    val title: String,
    val supported: Boolean,
    val detail: String
)

val HONEST_OS_BOUNDARIES = listOf(
    OsBoundaryItem(
        title = "Home Launcher & App Drawer",
        supported = true,
        detail = "Registered via CATEGORY_HOME; queries all launchable apps through PackageManager."
    ),
    OsBoundaryItem(
        title = "System-Framed Icons & ZIP Export",
        supported = true,
        detail = "Generates custom skins inside the launcher and exports Nova/Lawnchair-ready ZIP icon packs."
    ),
    OsBoundaryItem(
        title = "Notification Badges & Alert SFX",
        supported = true,
        detail = "Uses Android NotificationListenerService when enabled by you to read live badge counts and play SFX."
    ),
    OsBoundaryItem(
        title = "Brightness & Ambient Edge Glow",
        supported = true,
        detail = "Instant in-launcher window dimming/glow; optional WRITE_SETTINGS unlocks system-wide brightness."
    ),
    OsBoundaryItem(
        title = "Quick Settings Tile",
        supported = true,
        detail = "Native Android TileService toggles System Lightning directly from your pull-down shade."
    ),
    OsBoundaryItem(
        title = "Inside-App UI (YouTube, WhatsApp, etc.)",
        supported = false,
        detail = "Unsupported on non-rooted Android. Android sandboxes every app's internal views for security."
    ),
    OsBoundaryItem(
        title = "System Status Bar & Settings Replacement",
        supported = false,
        detail = "Unsupported without root or custom ROM overlays. Only launcher, badge, audio, and icon layers can be themed."
    )
)
