package dev.sonypods.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.sonypods.ui.components.barBlurBackground
import dev.sonypods.ui.components.floatingBarColor
import dev.sonypods.ui.components.liquid.IosLiquidGlassNavigationBar
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MainBottomNavigation(
    tabs: List<MainTab>, selectedTab: MainTab, floating: Boolean, blur: Boolean,
    style: Int, backdrop: LayerBackdrop?, onTabClick: (MainTab) -> Unit,
) {
    val sampling = backdrop.takeIf { blur }
    if (floating && style == 2) {
        GlassNavigationBar(items = tabs.map { GlassNavigationItem(it.glassIcon, label = it.title()) },
            selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0), onSelect = { onTabClick(tabs[it]) },
            backdrop = sampling, modifier = Modifier.padding(horizontal = 24.dp).zIndex(2f))
    } else if (floating && style == 1) {
        IosLiquidGlassNavigationBar(items = tabs.map { NavigationItem(label = it.title(), icon = it.icon) },
            selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0), onItemClick = { onTabClick(tabs[it]) },
            backdrop = sampling, modifier = Modifier.zIndex(2f))
    } else {
        val barModifier = Modifier.barBlurBackground(
            shape = if (floating) RoundedCornerShape(FloatingToolbarDefaults.CornerRadius) else RectangleShape,
            backgroundColor = if (floating) floatingBarColor() else MiuixTheme.colorScheme.surface,
        ).zIndex(2f)
        if (floating) {
            val naturalWidth = FloatingNavigationBarDefaults.HorizontalPadding * 2 +
                (FloatingNavigationBarDefaults.IconSize + FloatingNavigationBarDefaults.IconPadding * 2) * tabs.size +
                FloatingNavigationBarDefaults.ItemSpacing * (tabs.size - 1)
            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                FloatingNavigationBar(modifier = barModifier.widthIn(max = naturalWidth).fillMaxWidth(),
                    color = if (blur) Color.Transparent else floatingBarColor()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FloatingNavigationBarDefaults.ItemSpacing)) {
                        tabs.forEach { tab -> FloatingNavigationBarItem(selected = selectedTab == tab,
                            onClick = { onTabClick(tab) }, icon = tab.icon, label = tab.title(), modifier = Modifier.weight(1f)) }
                    }
                }
            }
        } else {
            NavigationBar(modifier = barModifier, color = if (blur) Color.Transparent else MiuixTheme.colorScheme.surface,
                showDivider = true) {
                tabs.forEach { tab -> NavigationBarItem(selected = selectedTab == tab,
                    onClick = { onTabClick(tab) }, icon = tab.icon, label = tab.title()) }
            }
        }
    }
}
