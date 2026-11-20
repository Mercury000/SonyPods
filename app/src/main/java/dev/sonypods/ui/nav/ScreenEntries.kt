package dev.sonypods.ui.nav

import androidx.compose.runtime.Composable
import dev.sonypods.ui.Screen
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

internal fun NavEntryBuilder.screenEntries(swipe: NavSwipeDirection, content: @Composable (Screen) -> Unit) {
    entry<Screen.Main>(swipeDismiss = swipe, content = content)
    entry<Screen.References>(swipeDismiss = swipe, content = content)
    entry<Screen.Theme>(swipeDismiss = swipe, content = content)
    entry<Screen.TandemDebug>(swipeDismiss = swipe, content = content)
    entry<Screen.Visibility>(swipeDismiss = swipe, content = content)
    entry<Screen.EarphoneMoreSettings>(swipeDismiss = swipe, content = content)
    entry<Screen.EarphoneGestureOperations>(swipeDismiss = swipe, content = content)
    entry<Screen.EarphoneMultipointSettings>(swipeDismiss = swipe, content = content)
    entry<Screen.EarphoneEqDetail>(swipeDismiss = swipe, content = content)
}
