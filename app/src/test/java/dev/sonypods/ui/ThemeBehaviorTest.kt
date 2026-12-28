package dev.sonypods.ui

import android.content.res.Configuration
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.mercury.sonypods.R
import dev.sonypods.ui.pages.ThemeSettingsPage
import dev.sonypods.ui.components.*
import dev.sonypods.ui.nav.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class ThemeBehaviorTest {
    @get:Rule val compose = createComposeRule()

    @Test fun allColorModesAndGlassChangesKeepConfigurationDraftAndScrollPosition() {
        val mode = mutableStateOf(ColorSchemeMode.System)
        val accent = mutableIntStateOf(0)
        val night = mutableStateOf(false)
        val glass = mutableStateOf(true)
        var configuredDark = false
        var paletteDark = false
        var scrollIndex = -1
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    if (night.value) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalConfiguration provides config) {
                AppTheme(mode.value, accent.intValue, glass.value) {
                    val draft = rememberTextFieldState("Sony")
                    val list = rememberLazyListState()
                    val dark = isSystemInDarkTheme()
                    val darkSurface = MiuixTheme.colorScheme.background.luminance() < .5f
                    SideEffect {
                        configuredDark = dark
                        paletteDark = darkSurface
                        scrollIndex = list.firstVisibleItemIndex
                    }
                    Column(Modifier.fillMaxSize()) {
                        BasicTextField(state = draft, modifier = Modifier.testTag("draft"))
                        LazyColumn(state = list, modifier = Modifier.weight(1f).testTag("list")) {
                            items(40) { Text("Item $it", Modifier.height(48.dp)) }
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("draft").performTextReplacement("Headphones")
        compose.onNodeWithTag("list").performScrollToIndex(8)
        for (systemNight in listOf(false, true)) for (accentMode in 0..1) {
            for (theme in listOf(ColorSchemeMode.Dark, ColorSchemeMode.Light, ColorSchemeMode.System)) {
                compose.runOnIdle {
                    night.value = systemNight; accent.intValue = accentMode; mode.value = theme
                    glass.value = !glass.value
                }
                compose.waitForIdle()
                val expected = when (theme) {
                    ColorSchemeMode.Dark -> true
                    ColorSchemeMode.Light -> false
                    else -> systemNight
                }
                assertEquals(expected, configuredDark)
                assertEquals(expected, paletteDark)
                assertEquals(8, scrollIndex)
                compose.onNodeWithTag("draft").assertTextEquals("Headphones")
            }
        }
    }

    @Test fun bothNativeTransitionStylesOpenAndReturnToTheSameRoot() {
        val style = mutableIntStateOf(0)
        val stack = navBackStackOf(Screen.Main)
        compose.setContent {
            AppTheme {
                NavDisplay(backStack = stack, onBack = { stack.removeLastOrNull() },
                    transition = miuixNavigationTransition(style.intValue),
                    effects = rememberMiuixNavigationEffects(transitionStyle = style.intValue)) {
                    screenEntries(NavSwipeDirection.LeftToRight) { screen ->
                        if (screen == Screen.Main) Button(onClick = { stack.add(Screen.Theme) }) { Text("Open") }
                        else Button(onClick = { stack.removeLastOrNull() }) { Text("Return") }
                    }
                }
            }
        }
        for (transition in 0..1) {
            compose.runOnIdle { style.intValue = transition }
            compose.onNodeWithText("Open").performClick()
            compose.waitForIdle()
            assertEquals(Screen.Theme, stack.lastOrNull())
            compose.onNodeWithText("Return").performClick()
            compose.waitForIdle()
            assertEquals(listOf(Screen.Main), stack.toList())
            compose.onNodeWithText("Open").assertIsDisplayed()
        }
    }

    @Test fun glassTopBarUsesNativeMaterialAndPreservesDisabledActions() {
        compose.setContent {
            AppTheme(glassStyle = true) {
                BarBlurHost(false, true) {
                    Scaffold(topBar = {
                        AppTopAppBar("Theme", actions = {
                            AppIconButton({}, Modifier.testTag("disabled-action"), enabled = false) { Text("Action") }
                        })
                    }) { BarBackdropContent(Modifier.fillMaxSize()) { Text("Content") } }
                }
            }
        }
        compose.onNodeWithTag("glass-top-bar").assertExists()
        compose.onNodeWithTag("disabled-action").assertIsNotEnabled()
    }

    @Test fun themePageControlsApplyChangesAndHideDisabledFloatingStyle() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("theme-page-test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val settings = ThemeSettings(prefs)
        compose.setContent {
            AppTheme(glassStyle = settings.glassStyle.value) {
                Scaffold {
                    ThemeSettingsPage(themeMode = settings.themeMode, accentMode = settings.accentMode,
                        onThemeSelectionChange = settings::setThemeSelection,
                        floatingBottomBar = settings.floatingBottomBar, onFloatingBottomBarChange = settings::setFloating,
                        floatingBottomBarStyle = settings.floatingBottomBarStyle, onFloatingBottomBarStyleChange = settings::setFloatingStyle,
                        glassStyle = settings.glassStyle, onGlassStyleChange = settings::setGlassStyle,
                        blurBottomBar = settings.blurBottomBar, onBlurBottomBarChange = settings::setBlurBottom,
                        blurTopBar = settings.blurTopBar, onBlurTopBarChange = settings::setBlurTop,
                        swipeBack = settings.swipeBack, onSwipeBackChange = settings::setSwipeBack,
                        predictiveBack = settings.predictiveBack, onPredictiveBackChange = settings::setPredictiveBack,
                        navTransitionStyle = settings.navTransitionStyle, onNavTransitionStyleChange = settings::setNavTransitionStyle)
                }
            }
        }
        fun label(id: Int) = context.getString(id)
        compose.onNodeWithText(label(R.string.floating_bottom_bar_style_glass)).assertExists()
        compose.onNodeWithText(label(R.string.theme_mode_title)).performClick()
        compose.onNodeWithText(label(R.string.theme_monet_dark)).performClick()
        compose.waitForIdle()
        assertEquals(2, settings.themeMode.value)
        assertEquals(1, settings.accentMode.value)
        compose.onNodeWithText(label(R.string.floating_bottom_bar)).performClick()
        compose.waitForIdle()
        assertFalse(settings.floatingBottomBar.value)
        compose.onNodeWithText(label(R.string.floating_bottom_bar_style)).assertDoesNotExist()
        compose.onNodeWithText(label(R.string.nav_transition_style)).performScrollTo().performClick()
        compose.onNodeWithText("AOSP").performClick()
        compose.waitForIdle()
        assertEquals(1, settings.navTransitionStyle.value)
        compose.onNodeWithText(label(R.string.predictive_back)).performScrollTo().performClick()
        compose.waitForIdle()
        assertFalse(settings.predictiveBack.value)
    }

    @Test
    @Config(qualifiers = "w1200dp-h800dp")
    fun adaptiveChromeKeepsContentStateWhenSwitchingAllThreeNavigationStyles() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("theme-rail-test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val settings = ThemeSettings(prefs)
        compose.setContent {
            AppTheme {
                MainNavigationHost(settings, MainTab.entries.toList(), MainTab.Module, {}) {
                    val draft = rememberTextFieldState("Sony")
                    BasicTextField(state = draft, modifier = Modifier.testTag("rail-draft"))
                }
            }
        }
        compose.onNodeWithTag("main-glass-navigation-rail").assertExists()
        compose.onNodeWithTag("rail-draft").performTextReplacement("Headphones")
        compose.runOnIdle { settings.setFloatingStyle(0) }
        compose.onNodeWithTag("main-navigation-rail").assertExists()
        compose.onNodeWithTag("rail-draft").assertTextEquals("Headphones")
        compose.runOnIdle { settings.setFloatingStyle(1) }
        compose.onNodeWithTag("main-navigation-rail").assertDoesNotExist()
        compose.onNodeWithTag("main-glass-navigation-rail").assertDoesNotExist()
        compose.onNodeWithTag("rail-draft").assertTextEquals("Headphones")
    }

    @Test fun composedActivityThemesObserveSharedSettingsAndReleaseObserverOnDisposal() {
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("theme-shared-test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val writer = ThemeSettings(prefs)
        val visible = mutableStateOf(true)
        val glassValues = mutableMapOf<Int, Boolean>()
        val darkValues = mutableMapOf<Int, Boolean>()
        val readers = mutableMapOf<Int, ThemeSettings>()
        compose.setContent {
            if (visible.value) {
                Column {
                    repeat(2) { index ->
                        val settings = rememberThemeSettings(prefs)
                        AppTheme(settings) {
                            val glass = LocalGlassStyle.current
                            val dark = isSystemInDarkTheme()
                            val draft = rememberTextFieldState("Sony")
                            SideEffect { readers[index] = settings; glassValues[index] = glass; darkValues[index] = dark }
                            BasicTextField(state = draft, modifier = Modifier.testTag("shared-draft-$index"))
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("shared-draft-1").performTextReplacement("Headphones")
        compose.runOnIdle { writer.setThemeSelection(5); writer.setGlassStyle(false) }
        compose.waitForIdle()
        assertEquals(listOf(false, false), (0..1).map { glassValues[it] })
        assertEquals(listOf(true, true), (0..1).map { darkValues[it] })
        compose.onNodeWithTag("shared-draft-1").assertTextEquals("Headphones")
        compose.runOnIdle { visible.value = false }
        compose.waitForIdle()
        compose.runOnIdle { writer.setGlassStyle(true) }
        compose.waitForIdle()
        assertTrue(readers.values.all { !it.glassStyle.value })
        compose.runOnIdle { visible.value = true }
        compose.waitForIdle()
        assertEquals(listOf(true, true), (0..1).map { glassValues[it] })
    }

    @Test fun shortThemePageScrollDrivesTopBarAndReturnsToUnscrolledState() {
        var list: androidx.compose.foundation.lazy.LazyListState? = null
        lateinit var bar: TopAppBarState
        compose.setContent {
            AppTheme(glassStyle = true) {
                val state = rememberLazyListState()
                val barState = rememberTopAppBarState()
                val scroll = MiuixScrollBehavior(barState)
                SideEffect { list = state; bar = barState }
                BarBlurHost(false, true) {
                    Scaffold(topBar = {
                        AppTopAppBar("Theme", scrollBehavior = scroll,
                            isContentScrolled = state.canScrollBackward)
                    }) { padding ->
                        BarBackdropContent {
                            ThemeSettingsPage(listState = state, contentPadding = padding,
                                modifier = Modifier.topBarOverscroll(scroll).nestedScroll(scroll.nestedScrollConnection))
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("theme-page-list").performTouchInput { swipeUp() }
        compose.waitForIdle()
        val observedList = checkNotNull(list)
        assertTrue(observedList.canScrollBackward)
        assertTrue(bar.collapsedFraction > 0f)
        compose.onNodeWithTag("theme-page-list").performScrollToIndex(0)
        compose.waitForIdle()
        assertFalse(observedList.canScrollBackward)
        assertEquals(0f, bar.collapsedFraction, .01f)
    }
}
