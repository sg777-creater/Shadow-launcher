package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.LauncherTab
import com.example.ui.LauncherViewModel
import com.example.ui.components.EdgeLightningOverlay
import com.example.ui.components.SystemDockBar
import com.example.ui.components.SystemNavRail
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IconStudioScreen
import com.example.ui.screens.SystemConsoleScreen
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowSystemTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshAppsAndTelemetry()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(packageChangeReceiver, filter)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            // Immediately apply window brightness (zero-permission real hardware control)
            LaunchedEffect(state.settings.screenBrightness) {
                val attrs = window.attributes
                attrs.screenBrightness = state.settings.screenBrightness.coerceIn(0.10f, 1.0f)
                window.attributes = attrs
            }

            ShadowSystemTheme {
                ShadowLauncherRoot(
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTelemetryOnly()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.selectTab(LauncherTab.HOME)
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageChangeReceiver) }
        super.onDestroy()
    }
}

@Composable
private fun ShadowLauncherRoot(
    viewModel: LauncherViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val totalBadges = state.badgeCounts.values.sum()

    val previewBg = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_shadow_void_bg)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Atmospheric obsidian void art layer (subtle depth without blocking icon legibility)
        AsyncImage(
            model = R.drawable.img_shadow_void_bg,
            contentDescription = null,
            placeholder = previewBg,
            error = previewBg,
            contentScale = ContentScale.Crop,
            alpha = 0.68f,
            modifier = Modifier.fillMaxSize()
        )

        // Adaptive layout switching between bottom dock (Compact) and NavigationRail (Expanded)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp
            val screenContent: @Composable (PaddingValues) -> Unit = { bottomPad ->
                AnimatedContent(
                    targetState = state.activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "launcher_tab_transition"
                ) { tab ->
                    when (tab) {
                        LauncherTab.HOME -> HomeScreen(
                            state = state,
                            bottomPadding = bottomPad,
                            onOpenDrawer = { viewModel.selectTab(LauncherTab.DRAWER) },
                            onOpenConsole = { viewModel.selectTab(LauncherTab.CONSOLE) },
                            onLaunchApp = viewModel::launchApp,
                            onTogglePin = viewModel::togglePin,
                            onSetSkinOverride = viewModel::setSkinOverride,
                            onOpenAppInfo = viewModel::openAppInfo,
                            onToggleLightning = {
                                viewModel.setEdgeLightningEnabled(!state.settings.edgeLightningEnabled)
                            },
                            onToggleMute = {
                                viewModel.setSfxMuted(!state.settings.sfxMuted)
                            },
                            onBrightnessChange = viewModel::setBrightness,
                            onOpenHomeSettings = viewModel::openHomeSettings,
                            onOpenNotificationAccess = viewModel::openNotificationListenerSettings,
                            onSetLiveWallpaper = viewModel::applyLiveWallpaper,
                            onDismissWallpaperStatus = viewModel::dismissWallpaperStatus
                        )
                        LauncherTab.DRAWER -> AppDrawerScreen(
                            state = state,
                            bottomPadding = bottomPad,
                            onBackToHome = { viewModel.selectTab(LauncherTab.HOME) },
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectFilter = viewModel::selectDrawerFilter,
                            onRefreshApps = viewModel::refreshAppsAndTelemetry,
                            onLaunchApp = viewModel::launchApp,
                            onTogglePin = viewModel::togglePin,
                            onSetSkinOverride = viewModel::setSkinOverride,
                            onOpenAppInfo = viewModel::openAppInfo,
                            onOpenNotificationAccess = viewModel::openNotificationListenerSettings
                        )
                        LauncherTab.ICONS -> IconStudioScreen(
                            state = state,
                            bottomPadding = bottomPad,
                            onBackToHome = { viewModel.selectTab(LauncherTab.HOME) },
                            onSelectFrameStyle = viewModel::setIconFrameStyle,
                            onSelectHueMode = viewModel::setLightningHueMode,
                            onToggleLabelGlow = viewModel::setLabelGlowEnabled,
                            onSetSkinOverride = viewModel::setSkinOverride,
                            onExportToUri = viewModel::exportIconPackToUri,
                            onDismissExport = viewModel::dismissExportStatus
                        )
                        LauncherTab.CONSOLE -> SystemConsoleScreen(
                            state = state,
                            bottomPadding = bottomPad,
                            onBackToHome = { viewModel.selectTab(LauncherTab.HOME) },
                            onBrightnessChange = viewModel::setBrightness,
                            onToggleSystemBrightness = viewModel::setUseSystemBrightness,
                            onToggleEdgeLightning = viewModel::setEdgeLightningEnabled,
                            onLightningIntensityChange = viewModel::setEdgeLightningIntensity,
                            onSelectHueMode = viewModel::setLightningHueMode,
                            onTriggerLightningPulse = viewModel::triggerLightningPulse,
                            onToggleMute = viewModel::setSfxMuted,
                            onVolumeChange = viewModel::setSfxVolume,
                            onCooldownChange = viewModel::setSfxCooldownMs,
                            onToggleHaptics = viewModel::setHapticsEnabled,
                            onPickCustomAudio = viewModel::setCustomAudioUri,
                            onClearCustomAudio = viewModel::clearCustomAudio,
                            onTestSfx = viewModel::testSfx,
                            onOpenHomeSettings = viewModel::openHomeSettings,
                            onOpenNotificationAccess = viewModel::openNotificationListenerSettings,
                            onOpenWriteSettings = viewModel::openWriteSettingsScreen,
                            onApplyLiveWallpaper = viewModel::applyLiveWallpaper,
                            onApplyStaticWallpaper = viewModel::applyStaticWallpaper,
                            onDismissWallpaperStatus = viewModel::dismissWallpaperStatus
                        )
                    }
                }
            }

            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    SystemNavRail(
                        activeTab = state.activeTab,
                        hueMode = state.settings.lightningHueMode,
                        totalBadges = totalBadges,
                        onSelectTab = viewModel::selectTab
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        screenContent(PaddingValues(bottom = 16.dp))
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    screenContent(PaddingValues(bottom = 86.dp))
                    SystemDockBar(
                        activeTab = state.activeTab,
                        hueMode = state.settings.lightningHueMode,
                        totalBadges = totalBadges,
                        onSelectTab = viewModel::selectTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Subtle ambient violet-cyan edge lightning around screen borders (zero touch blocking)
        EdgeLightningOverlay(
            enabled = state.settings.edgeLightningEnabled,
            intensity = state.settings.edgeLightningIntensity,
            hueMode = state.settings.lightningHueMode,
            pulseTick = state.lightningPulseTick
        )
    }
}
