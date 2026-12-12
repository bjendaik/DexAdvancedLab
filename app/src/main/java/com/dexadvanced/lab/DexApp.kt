package com.dexadvanced.lab

import android.content.Context
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.dexadvanced.bridge.HostContext
import com.dexadvanced.bridge.ModularFeature
import com.dexadvanced.shizuku.ShizukuStatus

internal data class NavDestination(
    val id: String,
    val label: String,
    @DrawableRes val icon: Int,
    val feature: ModularFeature? = null,
)

internal object NavIds {
    const val OVERVIEW = "overview"
    const val MODULES = "modules"
    const val SETTINGS = "settings"
}

@Composable
internal fun DexApp(
    host: HostContext,
    appearance: Appearance,
    dark: Boolean,
    colors: ColorScheme,
    displayStatus: DisplayStatus,
    battery: BatteryStatus,
    shizuku: ShizukuStatus,
    permissions: PermissionSnapshot,
    installedSpecs: List<ModuleRegistry.Spec>,
    loadedFeatures: Map<String, ModularFeature>,
    pinnedModuleIds: Set<String>,
    requestedPageId: String?,
    onPageOpened: () -> Unit,
    onShizuku: () -> Unit,
    onRevokeShizuku: () -> Unit,
    onAppearance: (Appearance) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenForegroundModule: (ModuleRegistry.Spec) -> Unit,
    onToggleModulePin: (String) -> Unit,
    onOpenCoreDiagnostics: () -> Unit,
    onPickLocalSplit: (ModuleRegistry.Spec) -> Unit,
    onPickLocalUpdate: () -> Unit,
    onRefreshModules: () -> Unit,
    moduleRefreshNonce: Int,
) {
    val context = LocalContext.current
    val destinations = buildList {
        add(NavDestination(NavIds.OVERVIEW, stringResource(R.string.nav_overview), R.drawable.ic_dashboard))
        for (spec in installedSpecs) {
            val feature = loadedFeatures[spec.id]
            if (feature != null && feature.isSupported(context) && spec.id in pinnedModuleIds) {
                add(NavDestination(spec.id, stringResource(spec.titleRes), spec.iconRes, feature))
            }
        }
        add(NavDestination(NavIds.MODULES, stringResource(R.string.nav_modules), R.drawable.ic_menu))
        add(NavDestination(NavIds.SETTINGS, stringResource(R.string.nav_settings), R.drawable.ic_settings))
    }

    var savedPageId by rememberSaveable { mutableStateOf(NavIds.OVERVIEW) }
    val selected = destinations.firstOrNull { it.id == savedPageId } ?: destinations.first()
    var collapsed by rememberSaveable { mutableStateOf(false) }
    val pageState = rememberSaveableStateHolder()

    LaunchedEffect(requestedPageId, destinations) {
        if (requestedPageId != null) {
            if (destinations.any { it.id == requestedPageId }) {
                savedPageId = requestedPageId
            }
            onPageOpened()
        }
    }

    MaterialTheme(colorScheme = colors) {
        BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
            val left = when (appearance.menu) {
                MenuPosition.AUTO -> maxWidth >= 840.dp
                MenuPosition.BOTTOM -> false
                MenuPosition.LEFT -> true
            }
            val canExpand = maxWidth >= 500.dp
            val useRail = collapsed || !canExpand
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    if (left) {
                        Sidebar(destinations, selected, useRail, canExpand, { collapsed = !collapsed }) {
                            savedPageId = it.id
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        pageState.SaveableStateProvider(selected.id) {
                            when (selected.id) {
                                NavIds.OVERVIEW -> OverviewPage(
                                    host = host,
                                    displayStatus = displayStatus,
                                    battery = battery,
                                    shizuku = shizuku,
                                    installedSpecs = installedSpecs,
                                    loadedFeatures = loadedFeatures,
                                    onShizuku = onShizuku,
                                    onOpenFeature = { id -> savedPageId = id },
                                    onOpenForegroundModule = onOpenForegroundModule,
                                    onOpenModuleCenter = { savedPageId = NavIds.MODULES },
                                    onRefresh = onRefreshModules,
                                    refreshNonce = moduleRefreshNonce,
                                )
                                NavIds.MODULES -> ModuleCenterPage(
                                    refreshNonce = moduleRefreshNonce,
                                    loadedFeatures = loadedFeatures,
                                    pinnedIds = pinnedModuleIds,
                                    onTogglePin = onToggleModulePin,
                                    onOpenFeature = { id -> savedPageId = id },
                                    onOpenForegroundModule = onOpenForegroundModule,
                                    onPickLocalApk = onPickLocalSplit,
                                    onRefresh = onRefreshModules,
                                )
                                NavIds.SETTINGS -> SettingsPage(
                                    appearance = appearance,
                                    shizuku = shizuku,
                                    permissions = permissions,
                                    displayStatus = displayStatus,
                                    loadedFeatures = loadedFeatures,
                                    onAppearance = onAppearance,
                                    onLanguage = onLanguage,
                                    onShizuku = onShizuku,
                                    onRevokeShizuku = onRevokeShizuku,
                                    onExport = onExport,
                                    onImport = onImport,
                                    onOpenCoreDiagnostics = onOpenCoreDiagnostics,
                                    onPickLocalUpdate = onPickLocalUpdate,
                                )
                                else -> {
                                    val feature = selected.feature
                                    val spec = installedSpecs.firstOrNull { it.id == selected.id }
                                    if (feature != null && spec != null) {
                                        val primaryInt = colors.primary.toArgb()
                                        val onPrimaryInt = colors.onPrimary.toArgb()
                                        val surfaceInt = colors.surface.toArgb()
                                        val density = LocalDensity.current
                                        val viewProbe = key(dark, density, selected.id) {
                                            feature.createAndroidView(
                                                context, dark, primaryInt, onPrimaryInt, surfaceInt, spec.iconRes
                                            )
                                        }
                                        if (viewProbe != null) {
                                            key(dark, density, selected.id) {
                                                AndroidView(
                                                    factory = { viewProbe },
                                                    modifier = Modifier.fillMaxSize(),
                                                    onReset = null,
                                                    onRelease = { view -> feature.releaseAndroidView(view) },
                                                )
                                            }
                                        } else {
                                            feature.ComposeContent(
                                                host = host,
                                                shizuku = shizuku,
                                                dark = dark,
                                                primaryColor = primaryInt,
                                                onPrimaryColor = onPrimaryInt,
                                                surfaceColor = surfaceInt,
                                                iconRes = spec.iconRes,
                                                tooltip = { tip, content -> HoverTooltip(tip, content = content) },
                                                heading = { PageHeading(selected.label, selected.icon) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (!left) {
                    BottomNavigation(destinations, selected) { savedPageId = it.id }
                }
            }
        }
    }
}

@Composable
private fun BottomNavigation(
    destinations: List<NavDestination>,
    selected: NavDestination,
    onSelect: (NavDestination) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val visibleCount = if (maxWidth < 400.dp) 4 else 5
        val scrollable = maxWidth < 600.dp && destinations.size > visibleCount
        val itemWidth = (maxWidth / (visibleCount + 0.5f)).coerceAtLeast(60.dp)
        NavigationBar(windowInsets = WindowInsets(0, 0, 0, 0)) {
            if (scrollable) {
                val listState = rememberLazyListState()
                LaunchedEffect(selected.id, destinations, itemWidth) {
                    val selectedIndex = destinations.indexOfFirst { it.id == selected.id }
                    if (selectedIndex < 0) return@LaunchedEffect
                    val layout = listState.layoutInfo
                    val item = layout.visibleItemsInfo.firstOrNull { it.key == selected.id }
                    if (item == null) {
                        listState.animateScrollToItem(selectedIndex)
                    } else if (item.offset < layout.viewportStartOffset) {
                        listState.animateScrollBy((item.offset - layout.viewportStartOffset).toFloat())
                    } else if (item.offset + item.size > layout.viewportEndOffset) {
                        listState.animateScrollBy((item.offset + item.size - layout.viewportEndOffset).toFloat())
                    }
                }
                LazyRow(modifier = Modifier.fillMaxWidth(), state = listState) {
                    items(destinations, key = { it.id }) { item ->
                        Row(Modifier.width(itemWidth)) {
                            DestinationBarItem(item, selected, onSelect, wrapLabel = true)
                        }
                    }
                }
            } else {
                destinations.forEach { DestinationBarItem(it, selected, onSelect) }
            }
        }
    }
}

@Composable
private fun RowScope.DestinationBarItem(
    item: NavDestination,
    selected: NavDestination,
    onSelect: (NavDestination) -> Unit,
    wrapLabel: Boolean = false,
) {
    NavigationBarItem(
        selected = item.id == selected.id,
        onClick = { onSelect(item) },
        icon = { DestinationIcon(item.icon, item.label) },
        label = {
            Text(
                item.label,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = if (wrapLabel) 11.sp else 10.sp,
                maxLines = if (wrapLabel) 2 else 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun Sidebar(
    destinations: List<NavDestination>,
    selected: NavDestination,
    collapsed: Boolean,
    canExpand: Boolean,
    onToggle: () -> Unit,
    onSelect: (NavDestination) -> Unit,
) {
    if (collapsed) {
        NavigationRail(
            windowInsets = WindowInsets(0, 0, 0, 0),
            header = { if (canExpand) MenuButton(stringResource(R.string.expand_menu), onToggle) },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                destinations.forEach { item ->
                    NavigationRailItem(
                        selected = item.id == selected.id,
                        onClick = { onSelect(item) },
                        icon = { DestinationIcon(item.icon, item.label) },
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = Modifier.width(230.dp).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                MenuButton(stringResource(R.string.collapse_menu), onToggle)
                Text(
                    "DexAdvanced Lab",
                    Modifier.padding(start = 10.dp, top = 12.dp, bottom = 23.dp),
                    style = MaterialTheme.typography.titleLarge,
                )
                destinations.forEach { item ->
                    NavigationDrawerItem(
                        label = { Text(item.label, color = MaterialTheme.colorScheme.onBackground) },
                        selected = item.id == selected.id,
                        onClick = { onSelect(item) },
                        icon = { DestinationIcon(item.icon) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuButton(label: String, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(R.drawable.ic_menu), label) }
}

@Composable
private fun DestinationIcon(@DrawableRes icon: Int, label: String? = null) {
    Icon(painterResource(icon), label, Modifier.size(23.dp))
}
