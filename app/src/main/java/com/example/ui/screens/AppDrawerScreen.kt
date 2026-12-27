package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DrawerFilter
import com.example.data.IconSkinMode
import com.example.data.InstalledAppInfo
import com.example.ui.LauncherUiState
import com.example.ui.components.HolographicAppTile
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.SystemFrameCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SovereignAmber
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate

@Composable
fun AppDrawerScreen(
    state: LauncherUiState,
    bottomPadding: PaddingValues,
    onBackToHome: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (DrawerFilter) -> Unit,
    onRefreshApps: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onTogglePin: (String) -> Unit,
    onSetSkinOverride: (String, IconSkinMode) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToHome)

    val hue = state.settings.lightningHueMode
    val primary = Color(hue.primaryHex)
    val secondary = Color(hue.secondaryHex)

    val specialCount = remember(state.apps) { state.apps.count { it.specialSkin != null } }
    val filteredApps = remember(
        state.apps,
        state.searchQuery,
        state.drawerFilter,
        state.badgeCounts,
        state.settings.pinnedPackages
    ) {
        val q = state.searchQuery.trim().lowercase()
        state.apps.filter { app ->
            val matchesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            val matchesFilter = when (state.drawerFilter) {
                DrawerFilter.ALL -> true
                DrawerFilter.SPECIAL -> app.specialSkin != null
                DrawerFilter.BADGED -> (state.badgeCounts[app.packageName] ?: 0) > 0
                DrawerFilter.PINNED -> app.packageName in state.settings.pinnedPackages
            }
            matchesQuery && matchesFilter
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val columns = if (maxWidth >= 600.dp) 6 else 4

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionHeaderTag(tag = "SYSTEM", title = "App Vault", hueMode = hue)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${state.apps.size} installed · $specialCount custom skins · long-press any icon",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSlate
                    )
                }
                IconButton(
                    onClick = onRefreshApps,
                    modifier = Modifier.testTag("drawer_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh installed apps",
                        tint = secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Holographic Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianElevated.copy(alpha = 0.88f))
                    .border(1.dp, primary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.cd_search_apps),
                    tint = secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = "Search apps or packages...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSlate
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextIce),
                        cursorBrush = SolidColor(secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_search_input")
                    )
                }
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.testTag("drawer_clear_search")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = TextSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerFilter.entries.forEach { filter ->
                    val selected = state.drawerFilter == filter
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) primary.copy(alpha = 0.28f) else ObsidianVoid.copy(alpha = 0.7f))
                            .border(
                                width = 1.dp,
                                color = if (selected) secondary.copy(alpha = 0.8f) else primary.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 14.dp)
                            .testTag("drawer_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) TextIce else TextSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Optional notification access hint when filtering by Active Alerts
            if (state.drawerFilter == DrawerFilter.BADGED && !state.telemetry.notificationAccessEnabled) {
                SystemFrameCard(
                    hueMode = hue,
                    accentBorder = SovereignAmber,
                    contentPadding = 12.dp,
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNotificationAccess() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = SovereignAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Enable Notification Access to read live unread badges.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextIce
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ENABLE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SovereignAmber
                        )
                    }
                }
            }

            if (state.isLoadingApps) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = secondary, trackColor = ObsidianElevated)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Scanning installed apps...",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSlate
                        )
                    }
                }
            } else if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    SystemFrameCard(hueMode = hue, modifier = Modifier.fillMaxWidth(0.9f)) {
                        Text(
                            text = "No matching apps found",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIce,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.drawerFilter == DrawerFilter.BADGED) {
                                "No active notification badges right now. Try switching back to All."
                            } else {
                                "Try clearing your search query or switching filters."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(
                        top = 4.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("drawer_apps_grid")
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val skinMode = state.settings.skinOverrides[app.packageName] ?: IconSkinMode.AUTO
                        HolographicAppTile(
                            app = app,
                            frameStyle = state.settings.iconFrameStyle,
                            hueMode = hue,
                            skinMode = skinMode,
                            labelGlowEnabled = state.settings.labelGlowEnabled,
                            badgeCount = state.badgeCounts[app.packageName] ?: 0,
                            isPinned = app.packageName in state.settings.pinnedPackages,
                            onLaunch = { onLaunchApp(app) },
                            onTogglePin = { onTogglePin(app.packageName) },
                            onCycleSkinMode = { next -> onSetSkinOverride(app.packageName, next) },
                            onOpenAppInfo = { onOpenAppInfo(app.packageName) }
                        )
                    }
                }
            }
        }
    }
}
