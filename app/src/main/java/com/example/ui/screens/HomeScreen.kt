package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IconSkinMode
import com.example.data.InstalledAppInfo
import com.example.ui.LauncherUiState
import com.example.ui.components.HolographicAppTile
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.SystemFrameCard
import com.example.ui.theme.CrimsonGate
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SovereignAmber
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: LauncherUiState,
    bottomPadding: PaddingValues,
    onOpenDrawer: () -> Unit,
    onOpenConsole: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onTogglePin: (String) -> Unit,
    onSetSkinOverride: (String, IconSkinMode) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onToggleLightning: () -> Unit,
    onToggleMute: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onSetLiveWallpaper: () -> Unit,
    onDismissWallpaperStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hue = state.settings.lightningHueMode
    val primary = Color(hue.primaryHex)
    val secondary = Color(hue.secondaryHex)

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L * (60 - (nowMs / 1000 % 60)).coerceAtLeast(1))
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE · dd MMM yyyy", Locale.getDefault()) }
    val timeText = remember(nowMs) { timeFormat.format(Date(nowMs)) }
    val dateText = remember(nowMs) { dateFormat.format(Date(nowMs)).uppercase() }

    val pulseTransition = rememberInfiniteTransition(label = "online_pulse")
    val onlineAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_dot"
    )

    val pinnedApps = remember(state.apps, state.settings.pinnedPackages) {
        val pinnedSet = state.settings.pinnedPackages
        val list = state.apps.filter { it.packageName in pinnedSet }
        if (list.isNotEmpty()) list.take(8) else state.apps.take(8)
    }
    val totalBadges = remember(state.badgeCounts) { state.badgeCounts.values.sum() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var accumulatedDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (accumulatedDrag < -110f) {
                            accumulatedDrag = 0f
                            onOpenDrawer()
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = bottomPadding.calculateBottomPadding() + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                // Top Telemetry HUD Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .alpha(onlineAlpha)
                                .clip(CircleShape)
                                .background(EmeraldOnline)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SHADOW SYSTEM",
                            style = MaterialTheme.typography.labelMedium,
                            color = secondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (state.telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                                contentDescription = "Battery",
                                tint = if (state.telemetry.isCharging) EmeraldOnline else TextSlate,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${state.telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextIce
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = "RAM",
                                tint = primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${state.telemetry.ramUsedPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextIce
                            )
                        }
                    }
                }

                // Set Default Home Launcher CTA chip (only when not currently default)
                if (!state.telemetry.isDefaultLauncher) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianElevated.copy(alpha = 0.85f))
                            .border(1.dp, SovereignAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .clickable { onOpenHomeSettings() }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("home_set_default_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = null,
                                tint = SovereignAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Not set as default Home launcher",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = TextIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SET HOME",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SovereignAmber
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Prominent Set as Live Wallpaper CTA so users can apply Shadow System on any home screen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    primary.copy(alpha = 0.28f),
                                    secondary.copy(alpha = 0.20f)
                                )
                            )
                        )
                        .border(1.dp, secondary.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .clickable { onSetLiveWallpaper() }
                        .padding(horizontal = 14.dp)
                        .testTag("home_set_live_wallpaper_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Wallpaper,
                            contentDescription = null,
                            tint = secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Set as Animated Home Wallpaper",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "APPLY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = secondary
                    )
                }

                if (state.wallpaperStatusMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldOnline.copy(alpha = 0.14f))
                            .border(1.dp, EmeraldOnline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .clickable { onDismissWallpaperStatus() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.wallpaperStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextIce,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "OK",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldOnline
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Monumental Holographic System Clock
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 68.sp,
                            letterSpacing = 4.sp,
                            shadow = Shadow(
                                color = primary.copy(alpha = 0.75f),
                                offset = Offset(0f, 0f),
                                blurRadius = 26f
                            )
                        ),
                        color = TextIce
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.4.sp),
                        color = secondary
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // System Frame Status Widget
                SystemFrameCard(hueMode = hue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SYSTEM STATUS",
                                style = MaterialTheme.typography.labelMedium,
                                color = secondary
                            )
                            Text(
                                text = "Shadow Sovereign HUD",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextIce
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(primary.copy(alpha = 0.22f))
                                .border(1.dp, primary.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .clickable { onOpenConsole() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("widget_open_console")
                        ) {
                            Text(
                                text = "CONTROL",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Telemetry Triad
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetMetricCell(
                            label = "APPS",
                            value = state.apps.size.toString(),
                            accent = secondary,
                            modifier = Modifier.weight(1f)
                        )
                        WidgetMetricCell(
                            label = "ALERTS",
                            value = if (state.telemetry.notificationAccessEnabled) totalBadges.toString() else "OFF",
                            accent = if (totalBadges > 0) CrimsonGate else if (state.telemetry.notificationAccessEnabled) primary else SovereignAmber,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (!state.telemetry.notificationAccessEnabled) onOpenNotificationAccess()
                                    else onOpenDrawer()
                                }
                        )
                        WidgetMetricCell(
                            label = "GLOW",
                            value = if (state.settings.edgeLightningEnabled) "${(state.settings.edgeLightningIntensity * 100).toInt()}%" else "OFF",
                            accent = primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Quick Action Toggles inside Widget
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickToggleChip(
                            label = if (state.settings.edgeLightningEnabled) "Lightning ON" else "Lightning OFF",
                            active = state.settings.edgeLightningEnabled,
                            icon = if (state.settings.edgeLightningEnabled) Icons.Filled.Bolt else Icons.Outlined.Bolt,
                            activeColor = secondary,
                            onClick = onToggleLightning,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_toggle_lightning")
                        )
                        QuickToggleChip(
                            label = if (state.settings.sfxMuted) "SFX Muted" else "SFX Active",
                            active = !state.settings.sfxMuted,
                            icon = if (state.settings.sfxMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                            activeColor = primary,
                            onClick = onToggleMute,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_toggle_sfx")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick Brightness Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SettingsBrightness,
                            contentDescription = "Brightness",
                            tint = secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = state.settings.screenBrightness,
                            onValueChange = onBrightnessChange,
                            valueRange = 0.10f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = secondary,
                                activeTrackColor = primary,
                                inactiveTrackColor = ObsidianVoid
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_brightness_slider")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${(state.settings.screenBrightness * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextIce,
                            modifier = Modifier.width(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Quick Command Pinned Apps Grid
                SectionHeaderTag(
                    tag = "DOCK",
                    title = "Command Grid",
                    hueMode = hue
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (pinnedApps.isEmpty() && !state.isLoadingApps) {
                    SystemFrameCard(hueMode = hue) {
                        Text(
                            text = "No launchable apps detected yet. Open the Drawer or refresh PackageManager.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSlate
                        )
                    }
                } else {
                    val rows = pinnedApps.chunked(4)
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowApps.forEach { app ->
                                val mode = state.settings.skinOverrides[app.packageName] ?: IconSkinMode.AUTO
                                HolographicAppTile(
                                    app = app,
                                    frameStyle = state.settings.iconFrameStyle,
                                    hueMode = hue,
                                    skinMode = mode,
                                    labelGlowEnabled = state.settings.labelGlowEnabled,
                                    badgeCount = state.badgeCounts[app.packageName] ?: 0,
                                    isPinned = app.packageName in state.settings.pinnedPackages,
                                    onLaunch = { onLaunchApp(app) },
                                    onTogglePin = { onTogglePin(app.packageName) },
                                    onCycleSkinMode = { next -> onSetSkinOverride(app.packageName, next) },
                                    onOpenAppInfo = { onOpenAppInfo(app.packageName) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(4 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Open App Drawer Trigger (plus swipe-up anywhere on Home!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    primary.copy(alpha = 0.24f),
                                    secondary.copy(alpha = 0.16f),
                                    primary.copy(alpha = 0.24f)
                                )
                            )
                        )
                        .border(1.dp, secondary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .clickable { onOpenDrawer() }
                        .testTag("home_open_drawer_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SWIPE UP OR TAP · ALL APPS",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextIce
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetMetricCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianVoid.copy(alpha = 0.7f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSlate,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickToggleChip(
    label: String,
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) activeColor.copy(alpha = 0.16f) else ObsidianVoid.copy(alpha = 0.55f))
            .border(1.dp, if (active) activeColor.copy(alpha = 0.6f) else TextSlate.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) activeColor else TextSlate,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (active) TextIce else TextSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
