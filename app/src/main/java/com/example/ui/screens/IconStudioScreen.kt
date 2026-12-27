package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExportUiState
import com.example.data.IconFrameStyle
import com.example.data.IconPackEngine
import com.example.data.IconSkinMode
import com.example.data.LightningHueMode
import com.example.data.SpecialAppSkin
import com.example.ui.LauncherUiState
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.SystemFrameCard
import com.example.ui.theme.CrimsonGate
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun IconStudioScreen(
    state: LauncherUiState,
    bottomPadding: PaddingValues,
    onBackToHome: () -> Unit,
    onSelectFrameStyle: (IconFrameStyle) -> Unit,
    onSelectHueMode: (LightningHueMode) -> Unit,
    onToggleLabelGlow: (Boolean) -> Unit,
    onSetSkinOverride: (String, IconSkinMode) -> Unit,
    onExportToUri: (android.net.Uri) -> Unit,
    onDismissExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToHome)

    val hue = state.settings.lightningHueMode
    val primary = Color(hue.primaryHex)
    val secondary = Color(hue.secondaryHex)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onExportToUri(uri)
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_system_banner)
    } else null

    val specialAppsMatched = remember(state.apps) {
        state.apps.filter { it.specialSkin != null }
    }
    val overrideSampleApps = remember(state.apps) {
        val special = state.apps.filter { it.specialSkin != null }
        val others = state.apps.filter { it.specialSkin == null }.take(12)
        special + others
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
            SectionHeaderTag(tag = "FORGE", title = "Icon Pack Engine", hueMode = hue)
            Spacer(modifier = Modifier.height(10.dp))

            // Hero Artwork Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, secondary.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_system_banner,
                    contentDescription = "Shadow System Icon Engine banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    ObsidianVoid.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "${specialAppsMatched.size} SPECIAL SKINS MAPPED · ${state.apps.size - specialAppsMatched.size} AUTO-FRAMED",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = secondary
                    )
                    Text(
                        text = "Solo Leveling System Icon Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextIce
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Special Mapped Skins Live Showcase
            SystemFrameCard(hueMode = hue) {
                Text(
                    text = "SPECIAL MAPPED SKINS PREVIEW",
                    style = MaterialTheme.typography.labelMedium,
                    color = secondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Custom obsidian-neon glyphs for YouTube, WhatsApp, Gallery, Files, Camera & more. Every other installed app gets an auto-generated lightning badge.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpecialAppSkin.entries.forEach { skin ->
                        SpecialSkinPreviewItem(
                            skin = skin,
                            frameStyle = state.settings.iconFrameStyle,
                            hueMode = hue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Frame Style & Hue Customization Card
            SystemFrameCard(hueMode = hue) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "FRAME GEOMETRY",
                        style = MaterialTheme.typography.labelMedium,
                        color = secondary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconFrameStyle.entries.forEach { style ->
                        val selected = state.settings.iconFrameStyle == style
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) primary.copy(alpha = 0.28f) else ObsidianVoid.copy(alpha = 0.65f))
                                .border(
                                    1.dp,
                                    if (selected) secondary else primary.copy(alpha = 0.28f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectFrameStyle(style) }
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                                .testTag("frame_style_${style.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) TextIce else TextSlate,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = style.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSlate,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "LIGHTNING HUE",
                    style = MaterialTheme.typography.labelMedium,
                    color = secondary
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
                                .padding(horizontal = 6.dp)
                                .testTag("icon_hue_${mode.name.lowercase()}"),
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Holographic Label Glow",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = TextIce
                        )
                        Text(
                            text = "Subtle electric violet glow behind app names",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                    Switch(
                        checked = state.settings.labelGlowEnabled,
                        onCheckedChange = onToggleLabelGlow,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = secondary,
                            checkedTrackColor = primary.copy(alpha = 0.55f),
                            uncheckedThumbColor = TextSlate,
                            uncheckedTrackColor = ObsidianVoid
                        ),
                        modifier = Modifier.testTag("toggle_label_glow")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Export Icon Pack for Nova Launcher / Lawnchair
            SystemFrameCard(hueMode = hue) {
                Text(
                    text = "EXPORT FOR NOVA / LAWNCHAIR",
                    style = MaterialTheme.typography.labelMedium,
                    color = secondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Keeping your existing launcher? Export a real ZIP archive containing rendered PNG icons plus appfilter.xml, drawable.xml, and theme_resources.xml.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(modifier = Modifier.height(12.dp))

                when (val export = state.exportState) {
                    is ExportUiState.Exporting -> {
                        LinearProgressIndicator(
                            progress = { (export.current.toFloat() / export.total.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = secondary,
                            trackColor = ObsidianVoid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = export.statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = secondary
                        )
                    }
                    is ExportUiState.Success -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldOnline.copy(alpha = 0.14f))
                                .border(1.dp, EmeraldOnline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldOnline, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Exported ${export.iconCount} icons",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextIce
                                )
                                Text(
                                    text = "Saved as ${export.fileLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSlate
                                )
                            }
                            Text(
                                text = "OK",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldOnline,
                                modifier = Modifier
                                    .clickable { onDismissExport() }
                                    .padding(8.dp)
                            )
                        }
                    }
                    is ExportUiState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CrimsonGate.copy(alpha = 0.14f))
                                .border(1.dp, CrimsonGate.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CrimsonGate, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = export.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextIce,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    ExportUiState.Idle -> Unit
                }

                if (state.exportState !is ExportUiState.Exporting) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { exportLauncher.launch("ShadowSystemIconPack.zip") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = TextIce
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_icon_pack_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "EXPORT ICON PACK (.ZIP)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Per-App Skin Override List
            if (overrideSampleApps.isNotEmpty()) {
                SystemFrameCard(hueMode = hue) {
                    Text(
                        text = "PER-APP SKIN MAPPING",
                        style = MaterialTheme.typography.labelMedium,
                        color = secondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    overrideSampleApps.forEachIndexed { idx, app ->
                        val currentMode = state.settings.skinOverrides[app.packageName] ?: IconSkinMode.AUTO
                        val isOriginal = currentMode == IconSkinMode.ORIGINAL
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (app.specialSkin != null) {
                                        "Special Skin · ${app.specialSkin.displayName}"
                                    } else {
                                        "Auto Lightning Badge"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (app.specialSkin != null) secondary else TextSlate
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isOriginal) ObsidianVoid else primary.copy(alpha = 0.24f))
                                    .border(
                                        1.dp,
                                        if (isOriginal) TextSlate.copy(alpha = 0.35f) else secondary.copy(alpha = 0.65f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        onSetSkinOverride(
                                            app.packageName,
                                            if (isOriginal) IconSkinMode.AUTO else IconSkinMode.ORIGINAL
                                        )
                                    }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isOriginal) "ORIGINAL" else "SYSTEM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isOriginal) TextSlate else TextIce
                                )
                            }
                        }
                        if (idx < overrideSampleApps.lastIndex) {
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
}

@Composable
private fun SpecialSkinPreviewItem(
    skin: SpecialAppSkin,
    frameStyle: IconFrameStyle,
    hueMode: LightningHueMode
) {
    val bmp by produceState<Bitmap?>(
        initialValue = null,
        key1 = "${skin.name}|${frameStyle.name}|${hueMode.name}"
    ) {
        value = withContext(Dispatchers.Default) {
            IconPackEngine.renderPreviewGlyphBitmap(
                skin = skin,
                frameStyle = frameStyle,
                hueMode = hueMode,
                sizePx = 152
            )
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(68.dp)
    ) {
        Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            if (bmp != null) {
                Image(
                    bitmap = bmp!!.asImageBitmap(),
                    contentDescription = "${skin.displayName} System skin preview",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = skin.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = TextIce,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
