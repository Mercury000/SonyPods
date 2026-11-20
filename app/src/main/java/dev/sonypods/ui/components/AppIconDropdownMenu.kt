package dev.sonypods.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.glassPopupAnchorValue
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.PopupLayout

/** Headphone action menus share the settings dropdown's material and root overlay lifetime. */
@Composable
internal fun AppIconDropdownMenu(entry: DropdownEntry, content: @Composable () -> Unit) {
    val glass = LocalGlassStyle.current
    val backdrop = LocalAppearanceBackdrop.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val mounted = remember { mutableStateOf(expanded) }
    val anchor = rememberGlassPopupAnchor()
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val haptic = LocalHapticFeedback.current
    val currentEntry by rememberUpdatedState(entry)
    if (!glass) {
        OverlayIconDropdownMenu(entry = entry, content = content)
    } else {
        Box(Modifier.onGloballyPositioned { bounds = it.boundsInWindow() }) {
            AppIconButton(onClick = {
                expanded = !expanded
                if (expanded) {
                    mounted.value = true
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                }
            }, enabled = entry.enabled && entry.items.isNotEmpty()) {
                Box(Modifier.glassPopupAnchorValue(anchor)) { content() }
            }
        }
    }
    LaunchedEffect(entry.enabled) { if (!entry.enabled) expanded = false }
    if (glass && mounted.value) {
        val hostVisible = remember { mutableStateOf(true) }
        PopupLayout(visible = hostVisible, enableWindowDim = false, enableBackHandler = false,
            enterTransition = EnterTransition.None, exitTransition = ExitTransition.None,
            renderInRootScaffold = true) {
            Box(Modifier.fillMaxSize()) {
                GlassDropdownPopup(show = expanded, onDismissRequest = { expanded = false },
                    anchorBounds = bounds, backdrop = backdrop, anchor = anchor) {
                    val currentExpanded by rememberUpdatedState(expanded)
                    DisposableEffect(Unit) {
                        onDispose { if (!currentExpanded) mounted.value = false }
                    }
                    currentEntry.items.forEach { item ->
                        GlassPopupItem(text = item.text, selected = item.selected, enabled = item.enabled,
                            summary = item.summary, onClick = {
                                expanded = false
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                item.onClick?.invoke()
                            })
                    }
                }
            }
        }
    }
}
