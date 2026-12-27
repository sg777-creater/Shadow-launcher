package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IconFrameStyle
import com.example.data.IconPackEngine
import com.example.data.IconSkinMode
import com.example.data.InstalledAppInfo
import com.example.data.LauncherTab
import com.example.data.LightningHueMode
import com.example.ui.theme.CrimsonGate
import com.example.ui.theme.MonarchViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SystemCyan
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ambient violet-cyan edge lightning border overlay inside the launcher.
 * Non-interactive (pure Canvas) and reacts to intensity, hue mode, and pulse ticks.
 */
@Composable
fun EdgeLightningOverlay(
    enabled: Boolean,
    intensity: Float,
    hueMode: LightningHueMode,
    pulseTick: Int,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    val primary = Color(hueMode.primaryHex)
    val secondary = Color(hueMode.secondaryHex)
    val transition = rememberInfiniteTransition(label = "edge_lightning")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightning_sweep"
    )
    val breath by transition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lightning_breath"
    )

    val pulseFlash = remember { Animatable(0f) }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0) {
            pulseFlash.snapTo(1f)
            pulseFlash.animateTo(0f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val alphaBase = (intensity * breath + pulseFlash.value * 0.55f).coerceIn(0f, 1f)
        val borderWidth = (2.dp.toPx() + pulseFlash.value * 2.5.dp.toPx())
        val glowWidth = (18.dp.toPx() * intensity) + pulseFlash.value * 14.dp.toPx()

        val angle = sweep * 2.0 * Math.PI
        val dx = cos(angle).toFloat() * size.width * 0.6f
        val dy = sin(angle).toFloat() * size.height * 0.6f
        val center = Offset(size.width / 2f, size.height / 2f)

        val brush = Brush.linearGradient(
            colors = listOf(
                primary.copy(alpha = alphaBase * 0.9f),
                secondary.copy(alpha = alphaBase * 0.78f),
                primary.copy(alpha = alphaBase * 0.35f),
                secondary.copy(alpha = alphaBase * 0.9f)
            ),
            start = center - Offset(dx, dy),
            end = center + Offset(dx, dy)
        )

        // Outer diffused neon halo along screen edges
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    primary.copy(alpha = alphaBase * 0.22f),
                    secondary.copy(alpha = alphaBase * 0.16f),
                    primary.copy(alpha = alphaBase * 0.24f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(24.dp.toPx()),
            style = Stroke(width = glowWidth)
        )

        // Sharp inner plasma hairline
        drawRoundRect(
            brush = brush,
            topLeft = Offset(borderWidth / 2f, borderWidth / 2f),
            size = Size(size.width - borderWidth, size.height - borderWidth),
            cornerRadius = CornerRadius(22.dp.toPx()),
            style = Stroke(width = borderWidth)
        )

        // Corner electric micro-arcs on pulse or high intensity
        if (pulseFlash.value > 0.05f || intensity > 0.55f) {
            val arcAlpha = (pulseFlash.value * 0.9f + (intensity - 0.55f).coerceAtLeast(0f) * 0.55f).coerceIn(0f, 1f)
            val cornerArc = Path().apply {
                moveTo(0f, size.height * 0.08f)
                lineTo(14.dp.toPx(), size.height * 0.06f)
                lineTo(8.dp.toPx(), size.height * 0.035f)
                lineTo(28.dp.toPx(), 10.dp.toPx())
            }
            drawPath(
                cornerArc,
                color = secondary.copy(alpha = arcAlpha),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val bottomArc = Path().apply {
                moveTo(size.width, size.height * 0.91f)
                lineTo(size.width - 15.dp.toPx(), size.height * 0.93f)
                lineTo(size.width - 9.dp.toPx(), size.height * 0.955f)
                lineTo(size.width - 30.dp.toPx(), size.height - 12.dp.toPx())
            }
            drawPath(
                bottomArc,
                color = primary.copy(alpha = arcAlpha),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/**
 * Iconic Solo Leveling "System Frame" obsidian glass container with dual-tone violet/cyan borders
 * and angular corner HUD brackets.
 */
@Composable
fun SystemFrameCard(
    modifier: Modifier = Modifier,
    hueMode: LightningHueMode = LightningHueMode.VIOLET_CYAN,
    accentBorder: Color? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val primary = accentBorder ?: Color(hueMode.primaryHex)
    val secondary = accentBorder ?: Color(hueMode.secondaryHex)
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianElevated.copy(alpha = 0.86f),
                        ObsidianSurface.copy(alpha = 0.92f)
                    )
                )
            )
            .drawWithContent {
                drawContent()
                val stroke = 1.2.dp.toPx()
                val r = 14.dp.toPx()
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.55f),
                            primary.copy(alpha = 0.35f),
                            primary.copy(alpha = 0.65f)
                        )
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = stroke)
                )
                // Sharp cyan HUD L-brackets in top-left and bottom-right corners
                val tick = 14.dp.toPx()
                val tStroke = 2.dp.toPx()
                drawLine(secondary.copy(alpha = 0.9f), Offset(0f, tick), Offset(0f, r * 0.45f), tStroke, StrokeCap.Round)
                drawLine(secondary.copy(alpha = 0.9f), Offset(r * 0.45f, 0f), Offset(tick, 0f), tStroke, StrokeCap.Round)
                drawLine(
                    primary.copy(alpha = 0.9f),
                    Offset(size.width - tick, size.height),
                    Offset(size.width - r * 0.45f, size.height),
                    tStroke,
                    StrokeCap.Round
                )
                drawLine(
                    primary.copy(alpha = 0.9f),
                    Offset(size.width, size.height - tick),
                    Offset(size.width, size.height - r * 0.45f),
                    tStroke,
                    StrokeCap.Round
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Renders an installed app with its auto-generated / special Solo Leveling System-framed icon,
 * live notification badge dot, holographic label, and long-press quick menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HolographicAppTile(
    app: InstalledAppInfo,
    frameStyle: IconFrameStyle,
    hueMode: LightningHueMode,
    skinMode: IconSkinMode,
    labelGlowEnabled: Boolean,
    badgeCount: Int,
    isPinned: Boolean,
    iconSize: Dp = 60.dp,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onCycleSkinMode: (IconSkinMode) -> Unit,
    onOpenAppInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "app_tile_scale"
    )
    var showMenu by remember { mutableStateOf(false) }

    val iconBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = app.packageName,
        key2 = "${frameStyle.name}|${hueMode.name}|${skinMode.name}"
    ) {
        value = IconPackEngine.getOrRenderIcon(
            app = app,
            frameStyle = frameStyle,
            hueMode = hueMode,
            skinMode = skinMode,
            sizePx = 168
        )
    }

    val cyanGlow = Color(hueMode.secondaryHex)
    val violetGlow = Color(hueMode.primaryHex)

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale)
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = cyanGlow),
                    onClick = onLaunch,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showMenu = true
                    }
                )
                .padding(vertical = 8.dp, horizontal = 4.dp)
                .testTag("app_tile_${app.packageName}"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(iconSize),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap!!.asImageBitmap(),
                        contentDescription = app.label,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianElevated)
                            .border(1.dp, violetGlow.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    )
                }

                // Special mapped skin spark indicator (subtle cyan micro-dot on bottom-left)
                if (app.specialSkin != null && skinMode != IconSkinMode.ORIGINAL) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = 2.dp, y = (-2).dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(cyanGlow)
                            .border(1.dp, ObsidianVoid, CircleShape)
                    )
                }

                // Live notification badge count from NotificationListenerService
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .height(20.dp)
                            .clip(CircleShape)
                            .background(CrimsonGate)
                            .border(1.5.dp, ObsidianVoid, CircleShape)
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextIce
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = app.label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    shadow = if (labelGlowEnabled) {
                        Shadow(
                            color = violetGlow.copy(alpha = 0.85f),
                            offset = Offset(0f, 0f),
                            blurRadius = 10f
                        )
                    } else null
                ),
                color = TextIce,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier
                .background(ObsidianElevated)
                .border(1.dp, violetGlow.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
        ) {
            DropdownMenuItem(
                text = { Text(if (isPinned) "Unpin from Home" else "Pin to Home", color = TextIce) },
                onClick = {
                    showMenu = false
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                text = {
                    val nextMode = when (skinMode) {
                        IconSkinMode.AUTO -> IconSkinMode.ORIGINAL
                        IconSkinMode.SPECIAL -> IconSkinMode.ORIGINAL
                        IconSkinMode.ORIGINAL -> IconSkinMode.AUTO
                    }
                    Text(
                        if (nextMode == IconSkinMode.ORIGINAL) "Use Original Icon" else "Apply System Skin",
                        color = cyanGlow
                    )
                },
                onClick = {
                    showMenu = false
                    val nextMode = if (skinMode == IconSkinMode.ORIGINAL) IconSkinMode.AUTO else IconSkinMode.ORIGINAL
                    onCycleSkinMode(nextMode)
                }
            )
            DropdownMenuItem(
                text = { Text("App Info", color = TextSlate) },
                onClick = {
                    showMenu = false
                    onOpenAppInfo()
                }
            )
        }
    }
}

/**
 * Floating obsidian bottom dock bar for Compact screens (phones).
 * Properly respects WindowInsets.navigationBars and enforces >= 48.dp touch targets.
 */
@Composable
fun SystemDockBar(
    activeTab: LauncherTab,
    hueMode: LightningHueMode,
    totalBadges: Int,
    onSelectTab: (LauncherTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = Color(hueMode.primaryHex)
    val secondary = Color(hueMode.secondaryHex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianGlass)
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            primary.copy(alpha = 0.5f),
                            secondary.copy(alpha = 0.6f),
                            primary.copy(alpha = 0.5f)
                        )
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LauncherTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val tint by animateColorAsState(
                    targetValue = if (selected) secondary else TextSlate,
                    label = "dock_tint"
                )
                val icon = when (tab) {
                    LauncherTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                    LauncherTab.DRAWER -> if (selected) Icons.Filled.Apps else Icons.Outlined.Apps
                    LauncherTab.ICONS -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                    LauncherTab.CONSOLE -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (selected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                primary.copy(alpha = 0.30f),
                                                secondary.copy(alpha = 0.14f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = secondary.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            } else Modifier
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            if (tab == LauncherTab.DRAWER && totalBadges > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-3).dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(CrimsonGate)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.7.sp
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Adaptive NavigationRail for Expanded screens (tablets / unfolded foldables).
 */
@Composable
fun SystemNavRail(
    activeTab: LauncherTab,
    hueMode: LightningHueMode,
    totalBadges: Int,
    onSelectTab: (LauncherTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = Color(hueMode.primaryHex)
    val secondary = Color(hueMode.secondaryHex)

    NavigationRail(
        modifier = modifier
            .drawBehind {
                drawLine(
                    color = primary.copy(alpha = 0.35f),
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            },
        containerColor = ObsidianVoid.copy(alpha = 0.92f)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        LauncherTab.entries.forEach { tab ->
            val selected = activeTab == tab
            val icon = when (tab) {
                LauncherTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                LauncherTab.DRAWER -> if (selected) Icons.Filled.Apps else Icons.Outlined.Apps
                LauncherTab.ICONS -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                LauncherTab.CONSOLE -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Box {
                        Icon(icon, contentDescription = tab.label)
                        if (tab == LauncherTab.DRAWER && totalBadges > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-2).dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonGate)
                            )
                        }
                    }
                },
                label = {
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = secondary,
                    selectedTextColor = secondary,
                    unselectedIconColor = TextSlate,
                    unselectedTextColor = TextSlate,
                    indicatorColor = MonarchViolet.copy(alpha = 0.25f)
                ),
                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
fun SectionHeaderTag(
    tag: String,
    title: String,
    hueMode: LightningHueMode,
    modifier: Modifier = Modifier
) {
    val secondary = Color(hueMode.secondaryHex)
    val primary = Color(hueMode.primaryHex)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(secondary, primary)))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "[$tag]",
            style = MaterialTheme.typography.labelMedium,
            color = secondary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextIce,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
