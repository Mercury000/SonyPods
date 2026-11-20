package dev.sonypods.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.mercury.sonypods.R
import dev.sonypods.ui.components.AppIcons
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.SettingsOutline as GlassSettings
import top.yukonga.miuix.kmp.icon.glass.Info as GlassInfo
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Settings

internal enum class MainTab(val icon: ImageVector) {
    Module(AppIcons.Home),
    Earphones(AppIcons.Headphones),
    Settings(MiuixIcons.Settings),
    About(MiuixIcons.Info),
}

@Composable
internal fun MainTab.title(): String = when (this) {
    MainTab.Module -> stringResource(R.string.module)
    MainTab.Earphones -> stringResource(R.string.earphones)
    MainTab.Settings -> stringResource(R.string.settings)
    MainTab.About -> stringResource(R.string.about_tab)
}

internal val MainTab.glassIcon: ImageVector get() = when (this) {
    MainTab.Module -> AppIcons.Home
    MainTab.Earphones -> AppIcons.Headphones
    MainTab.Settings -> MiuixIcons.Glass.GlassSettings
    MainTab.About -> MiuixIcons.Glass.GlassInfo
}
