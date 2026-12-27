package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.SystemSfxCue
import com.example.data.HONEST_OS_BOUNDARIES
import com.example.data.LightningHueMode
import com.example.data.WallpaperTarget
import com.example.ui.LauncherUiState
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.SystemFrameCard
import com.example.ui.theme.CrimsonGate
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SovereignAmber
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate

@Composable
fun SystemConsoleScreen(
    state: LauncherUiState,
    bottomPadding: PaddingValues,
    onBackToHome: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleSystemBrightness: (Boolean) -> Unit,
    onToggleEdgeLightning: (Boolean) -> Unit,
    onLightningIntensityChange: (Float) -> Unit,
    onSelectHueMode: (LightningHueMode) -> Unit,
    onTriggerLightningPulse: () -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCooldownChange: (Int) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onPickCustomAudio: (android.net.Uri) -> Unit,
    onClearCustomAudio: () -> Unit,
    onTestSfx: (SystemSfxCue) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onApplyLiveWallpaper: () -> Unit,
    onApplyStaticWallpaper: (WallpaperTarget) -> Unit,
    onDismissWallpaperStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToHome)

    val context = LocalContext.current
    val hue = state.settings.lightningHueMode
    val primary = Color(hue.primaryHex)
    val secondary = Color(hue.secondaryHex)

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onPickCustomAudio(uri)
        }
    }

    val audioSourceLabel = when {
        !state.settings.customAudioUri.isNullOrBlank() -> "Custom: ${state.settings.customAudioName ?: "Picked Audio"}"
        state.telemetry.hasBundledCustomAudio -> "Asset: assets/audio/system_notify.mp3"
        else -> "Built-in DSP Synth (Boom + Hold + Zap)"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = bottomPadding.calculateBottomPadding() + 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            SectionHeaderTag(tag = "CONSOLE", title = "System Controls", hueMode = hue)
            Spacer(modifier = Modifier.height(12.dp))

            // 0. Wallpaper Engine Card (Live animated + Static Home/Lock/Both)
            SystemFrameCard(hueMode = hue) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = secondary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SHADOW WALLPAPER ENGINE", style = MaterialTheme.typography.labelMedium, color = secondary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Keep your current launcher? Apply Shadow System as an animated Live Wallpaper with moving violet-cyan edge lightning, floating mana sparks, and touch ripples—synced to your hue and intensity sliders below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onApplyLiveWallpaper,
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = TextIce),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("console_apply_live_wallpaper")
                ) {
                    Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SET AS LIVE WALLPAPER", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "OR SET STATIC WALLPAPER DIRECTLY",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSlate
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperTarget.entries.forEach { target ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianVoid.copy(alpha = 0.7f))
                                .border(1.dp, secondary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable { onApplyStaticWallpaper(target) }
                                .testTag("console_static_wallpaper_${target.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = target.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextIce
                            )
                        }
                    }
                }
                if (state.wallpaperStatusMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldOnline.copy(alpha = 0.14f))
                            .border(1.dp, EmeraldOnline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .clickable { onDismissWallpaperStatus() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Brightness Controller Card
            SystemFrameCard(hueMode = hue) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SettingsBrightness, contentDescription = null, tint = secondary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("BRIGHTNESS CONTROLLER", style = MaterialTheme.typography.labelMedium, color = secondary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            .testTag("console_brightness_slider")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${(state.settings.screenBrightness * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextIce,
                        modifier = Modifier.width(46.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Apply System-Wide Brightness",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = TextIce
                        )
                        Text(
                            text = if (state.telemetry.writeSettingsEnabled) {
                                "Permission granted · syncs Android display brightness"
                            } else {
                                "Currently controls launcher window only (zero permission). Tap to grant WRITE_SETTINGS."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                    Switch(
                        checked = state.settings.useSystemBrightness && state.telemetry.writeSettingsEnabled,
                        onCheckedChange = onToggleSystemBrightness,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = secondary,
                            checkedTrackColor = primary.copy(alpha = 0.55f),
                            uncheckedThumbColor = TextSlate,
                            uncheckedTrackColor = ObsidianVoid
                        ),
                        modifier = Modifier.testTag("console_system_brightness_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Ambient Edge Lightning Card
            SystemFrameCard(hueMode = hue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = secondary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("EDGE-LIGHTNING GLOW", style = MaterialTheme.typography.labelMedium, color = secondary)
                    }
                    Switch(
                        checked = state.settings.edgeLightningEnabled,
                        onCheckedChange = onToggleEdgeLightning,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = secondary,
                            checkedTrackColor = primary.copy(alpha = 0.55f),
                            uncheckedThumbColor = TextSlate,
                            uncheckedTrackColor = ObsidianVoid
                        ),
                        modifier = Modifier.testTag("console_lightning_switch")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Intensity · ${(state.settings.edgeLightningIntensity * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSlate
                )
                Slider(
                    value = state.settings.edgeLightningIntensity,
                    onValueChange = onLightningIntensityChange,
                    valueRange = 0.1f..1.0f,
                    enabled = state.settings.edgeLightningEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = secondary,
                        activeTrackColor = primary,
                        inactiveTrackColor = ObsidianVoid
                    ),
                    modifier = Modifier.testTag("console_lightning_slider")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LightningHueMode.entries.forEach { mode ->
                        val selected = hue == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(mode.primaryHex).copy(alpha = if (selected) 0.45f else 0.14f),
                                            Color(mode.secondaryHex).copy(alpha = if (selected) 0.35f else 0.1f)
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color(mode.secondaryHex) else Color(mode.primaryHex).copy(alpha = 0.3f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectHueMode(mode) }
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onTriggerLightningPulse,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("console_pulse_test_button")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = secondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("TRIGGER EDGE LIGHTNING PULSE", style = MaterialTheme.typography.labelLarge, color = secondary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. System Sound Engine Card
            SystemFrameCard(hueMode = hue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (state.settings.sfxMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                            contentDescription = null,
                            tint = secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SYSTEM SOUND ENGINE", style = MaterialTheme.typography.labelMedium, color = secondary)
                    }
                    Switch(
                        checked = !state.settings.sfxMuted,
                        onCheckedChange = { active -> onToggleMute(!active) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = secondary,
                            checkedTrackColor = primary.copy(alpha = 0.55f),
                            uncheckedThumbColor = TextSlate,
                            uncheckedTrackColor = ObsidianVoid
                        ),
                        modifier = Modifier.testTag("console_sfx_active_switch")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianVoid.copy(alpha = 0.72f))
                        .border(1.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = audioSourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextIce,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Master SFX Volume · ${(state.settings.sfxVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSlate
                )
                Slider(
                    value = state.settings.sfxVolume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    enabled = !state.settings.sfxMuted,
                    colors = SliderDefaults.colors(
                        thumbColor = secondary,
                        activeTrackColor = primary,
                        inactiveTrackColor = ObsidianVoid
                    ),
                    modifier = Modifier.testTag("console_sfx_volume_slider")
                )

                Text(
                    text = "Trigger Cooldown · ${state.settings.sfxCooldownMs} ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSlate
                )
                Slider(
                    value = state.settings.sfxCooldownMs.toFloat(),
                    onValueChange = { onCooldownChange(it.toInt()) },
                    valueRange = 200f..5000f,
                    colors = SliderDefaults.colors(
                        thumbColor = secondary,
                        activeTrackColor = primary,
                        inactiveTrackColor = ObsidianVoid
                    ),
                    modifier = Modifier.testTag("console_sfx_cooldown_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Vibration, contentDescription = null, tint = TextSlate, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Haptic Impulse Feedback", style = MaterialTheme.typography.bodyMedium, color = TextIce)
                    }
                    Switch(
                        checked = state.settings.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = secondary,
                            checkedTrackColor = primary.copy(alpha = 0.55f),
                            uncheckedThumbColor = TextSlate,
                            uncheckedTrackColor = ObsidianVoid
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("TEST SFX CUES", style = MaterialTheme.typography.labelSmall, color = TextSlate)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SystemSfxCue.entries.forEach { cue ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(primary.copy(alpha = 0.22f))
                                .border(1.dp, secondary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable { onTestSfx(cue) }
                                .padding(horizontal = 6.dp)
                                .testTag("console_test_sfx_${cue.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cue.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = TextIce),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("console_pick_audio_button")
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PICK MP3 / WAV", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    if (!state.settings.customAudioUri.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onClearCustomAudio,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("RESET", style = MaterialTheme.typography.labelSmall, color = TextSlate)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Android Integration Status Card
            SystemFrameCard(hueMode = hue) {
                Text("ANDROID INTEGRATIONS", style = MaterialTheme.typography.labelMedium, color = secondary)
                Spacer(modifier = Modifier.height(10.dp))

                IntegrationRow(
                    icon = Icons.Filled.Home,
                    title = "Default Home Launcher",
                    subtitle = if (state.telemetry.isDefaultLauncher) "Active · CATEGORY_HOME bound" else "Tap to select Shadow System Launcher",
                    active = state.telemetry.isDefaultLauncher,
                    onClick = onOpenHomeSettings
                )
                Spacer(modifier = Modifier.height(8.dp))
                IntegrationRow(
                    icon = Icons.Filled.NotificationsActive,
                    title = "Notification Badge Access",
                    subtitle = if (state.telemetry.notificationAccessEnabled) {
                        "Active · reading live app badge counts & alert SFX"
                    } else {
                        "Disabled · enable to unlock live unread counts"
                    },
                    active = state.telemetry.notificationAccessEnabled,
                    onClick = onOpenNotificationAccess
                )
                Spacer(modifier = Modifier.height(8.dp))
                IntegrationRow(
                    icon = Icons.Filled.SettingsBrightness,
                    title = "System Brightness Write",
                    subtitle = if (state.telemetry.writeSettingsEnabled) {
                        "Granted · can sync device screen brightness"
                    } else {
                        "Optional · in-launcher dimming works without it"
                    },
                    active = state.telemetry.writeSettingsEnabled,
                    onClick = onOpenWriteSettings
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianVoid.copy(alpha = 0.65f))
                        .border(1.dp, secondary.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Quick Settings Tile: Swipe down twice from the top of Android -> Edit tiles -> drag \"Shadow System\" into your shade to toggle ambient lightning anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Honest OS Boundaries Card (explicitly required!)
            SystemFrameCard(
                hueMode = hue,
                accentBorder = SovereignAmber
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = SovereignAmber, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "HONEST OS BOUNDARIES (NON-ROOTED ANDROID)",
                        style = MaterialTheme.typography.labelMedium,
                        color = SovereignAmber
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Shadow System Launcher operates strictly at the launcher, icon pack, notification-badge, Quick Settings tile, and audio layers. Android prevents non-rooted apps from theming the internal UI of YouTube, WhatsApp, or other third-party apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextIce
                )
                Spacer(modifier = Modifier.height(12.dp))
                HONEST_OS_BOUNDARIES.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (item.supported) Icons.Filled.CheckCircle else Icons.Filled.Block,
                            contentDescription = if (item.supported) "Supported" else "Unsupported on non-rooted Android",
                            tint = if (item.supported) EmeraldOnline else CrimsonGate,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.title} · ${if (item.supported) "SUPPORTED" else "UNSUPPORTED"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (item.supported) EmeraldOnline else SovereignAmber
                            )
                            Text(
                                text = item.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSlate
                            )
                        }
                    }
                    if (idx < HONEST_OS_BOUNDARIES.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(ObsidianElevated)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntegrationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianVoid.copy(alpha = 0.65f))
            .border(
                1.dp,
                if (active) EmeraldOnline.copy(alpha = 0.45f) else TextSlate.copy(alpha = 0.25f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) EmeraldOnline else SovereignAmber,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TextIce
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSlate
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (active) "READY" else "OPEN",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (active) EmeraldOnline else SovereignAmber
        )
    }
}
