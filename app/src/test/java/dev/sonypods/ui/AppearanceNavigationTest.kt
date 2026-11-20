package dev.sonypods.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import dev.sonypods.ui.components.AppIconDropdownMenu
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class AppearanceNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun actionMenusSelectAndDismissInBothAppearances() {
        val glass = mutableStateOf(true)
        var selections = 0
        compose.setContent {
            AppTheme(glassStyle = glass.value) {
                Scaffold {
                    AppIconDropdownMenu(DropdownEntry(listOf(
                        DropdownItem(text = "Select device", onClick = { selections++ }),
                    ))) { Text("Actions") }
                }
            }
        }
        for (appearance in listOf(true, false)) {
            compose.runOnIdle { glass.value = appearance }
            compose.onNodeWithText("Actions").performClick()
            compose.onNodeWithText("Select device").assertIsDisplayed().performClick()
            compose.waitForIdle()
            compose.onNodeWithText("Select device").assertDoesNotExist()
        }
        assertEquals(2, selections)
    }

    @Test fun tabNavigationUsesTheReferenceSpringAndGesturePath() {
        lateinit var tabs: MainTabsPagerState
        compose.setContent {
            AppTheme {
                val pager = rememberPagerState(pageCount = { 4 })
                val scope = rememberCoroutineScope()
                tabs = remember { MainTabsPagerState(pager, scope) }
                val fling = PagerDefaults.flingBehavior(pager, snapAnimationSpec = PagerNavigationSpringSpec)
                Column(Modifier.fillMaxSize()) {
                    Button(onClick = { tabs.animateToPage(3) }) { Text("Last tab") }
                    HorizontalPager(state = pager, modifier = Modifier.weight(1f).testTag("pager")
                        .pagerGestureOverride(pager, fling), userScrollEnabled = false,
                        flingBehavior = fling, pageNestedScrollConnection = PagerGestureNestedScrollConnection) { page ->
                        Text("Page $page", Modifier.fillMaxSize())
                    }
                }
            }
        }
        compose.onNodeWithText("Last tab").performClick()
        compose.waitForIdle()
        assertEquals(3, tabs.pagerState.currentPage)
        assertEquals(0f, tabs.pagerState.currentPageOffsetFraction, .001f)
        compose.runOnIdle { tabs.animateToPage(0); tabs.animateToPage(1) }
        compose.waitForIdle()
        assertEquals(1, tabs.selectedPage)
        assertEquals(1, tabs.pagerState.currentPage)
        compose.onNodeWithTag("pager").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(2, tabs.pagerState.currentPage)
    }
}
