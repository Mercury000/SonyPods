package dev.sonypods.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import com.mercury.sonypods.R
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun isMainNavigationWideScreen(): Boolean {
    val windowSize = LocalWindowInfo.current.containerSize
    val (width, height) = with(LocalDensity.current) {
        windowSize.width.toDp() to windowSize.height.toDp()
    }
    return width >= 840.dp || (width >= 600.dp && height / width < 1.2f)
}

internal enum class MainNavigationLayout { Bottom, Rail, GlassRail }

@Composable
internal fun mainNavigationLayout(settings: ThemeSettings): MainNavigationLayout = when {
    !isMainNavigationWideScreen() -> MainNavigationLayout.Bottom
    settings.floatingBottomBar.value && settings.floatingBottomBarStyle.value == 1 -> MainNavigationLayout.Bottom
    settings.floatingBottomBar.value && settings.floatingBottomBarStyle.value == 2 -> MainNavigationLayout.GlassRail
    else -> MainNavigationLayout.Rail
}

@Composable
internal fun shouldShowMainNavigationRail(settings: ThemeSettings): Boolean =
    mainNavigationLayout(settings) != MainNavigationLayout.Bottom

internal val LocalMainNavigationTitleAlpha = staticCompositionLocalOf<() -> Float> { { 1f } }
internal val LocalMainNavigationGlassRail = staticCompositionLocalOf { false }
private val LocalMainNavigationStartInset = staticCompositionLocalOf<() -> Dp> { { 0.dp } }

/** The demo reserves foreground space while keeping the recorded page background full size. */
@Composable
internal fun Modifier.mainNavigationPageInsets(): Modifier {
    val startInset = LocalMainNavigationStartInset.current
    return layout { measurable, constraints ->
        val inset = startInset().roundToPx().coerceIn(0, constraints.maxWidth)
        val page = measurable.measure(constraints.offset(horizontal = -inset))
        layout(page.width + inset, page.height) { page.placeRelative(inset, 0) }
    }.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.captionBar)
        .union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal))
}

/** Persistent adaptive chrome beside/over a single navigation pane, as in AppContent. */
@Composable
internal fun MainNavigationHost(settings: ThemeSettings, tabs: List<MainTab>, selectedTab: MainTab, onSelected: (MainTab) -> Unit,
    content: @Composable () -> Unit) {
    val layout = mainNavigationLayout(settings)
    val wide = isMainNavigationWideScreen()
    val expanded = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() >= 1200.dp }
    val state = rememberGlassNavigationRailState(initialExpanded = expanded)
    LaunchedEffect(expanded) { state.expanded = expanded }
    val glass = layout == MainNavigationLayout.GlassRail
    val surface = MiuixTheme.colorScheme.surface
    val backdrop = if (glass && settings.blurBottomBar.value && isRuntimeShaderSupported()) {
        rememberLayerBackdrop { drawRect(surface); drawContent() }
    } else null
    val titleAlpha: () -> Float = remember(glass, state) { if (glass) ({ state.progress }) else ({ 1f }) }
    val startInset: () -> Dp = remember(glass, state) {
        if (glass) ({ (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * state.progress })
        else ({ 0.dp })
    }
    val safeInsets = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)
    CompositionLocalProvider(LocalMainNavigationGlassRail provides glass, LocalMainNavigationTitleAlpha provides titleAlpha,
        LocalMainNavigationStartInset provides startInset) {
        Row(Modifier.fillMaxSize()) {
            if (layout == MainNavigationLayout.Rail) MainNavigationRail(tabs, selectedTab, expanded, onSelected)
            Box(Modifier.weight(1f).fillMaxHeight()
                .then(if (layout == MainNavigationLayout.Rail)
                    Modifier.consumeWindowInsets(safeInsets.only(WindowInsetsSides.Start)) else Modifier)
                .then(if (wide) Modifier.clipToBounds() else Modifier)) {
                Box(Modifier.fillMaxSize().background(surface)
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)) { content() }
                if (glass) {
                    GlassNavigationRail(items = tabs.map { tab -> GlassNavigationItem(tab.glassIcon, label = tab.title()) }, selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0), onSelect = { onSelected(tabs[it]) }, backdrop = backdrop, state = state,
                        defaultWindowInsetsPadding = false,
                        expandContentDescription = stringResource(R.string.expand_navigation), collapseContentDescription = stringResource(R.string.collapse_navigation),
                        modifier = Modifier.windowInsetsPadding(safeInsets).testTag("main-glass-navigation-rail"))
                }
            }
        }
    }
}

@Composable
internal fun MainNavigationRail(tabs: List<MainTab>, selectedTab: MainTab, expanded: Boolean, onSelected: (MainTab) -> Unit) {
    val state = rememberNavigationRailState(
        initialValue = if (expanded) NavigationRailValue.Expanded else NavigationRailValue.Collapsed,
    )
    LaunchedEffect(expanded) { if (expanded) state.expand() else state.collapse() }
    val safeInsets = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)
    NavigationRail(state = state, defaultWindowInsetsPadding = false,
        modifier = Modifier.fillMaxHeight().background(MiuixTheme.colorScheme.surface)
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .testTag("main-navigation-rail")) {
        tabs.forEach { tab ->
            NavigationRailItem(selected = selectedTab == tab, onClick = { onSelected(tab) },
                icon = tab.icon, label = tab.title())
        }
    }
}
