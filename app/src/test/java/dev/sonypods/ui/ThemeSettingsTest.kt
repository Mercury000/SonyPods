package dev.sonypods.ui

import android.content.Context
import dev.sonypods.config.ConfigManager
import dev.sonypods.config.LegacyConfigMigrator
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ThemeSettingsTest {
    private val prefs get() = RuntimeEnvironment.getApplication()
        .getSharedPreferences("theme-test", Context.MODE_PRIVATE)

    @Before fun clear() { prefs.edit().clear().commit() }

    @Test fun newInstallsUseEveryReferenceDefault() {
        val settings = ThemeSettings(prefs)
        assertEquals(0, settings.themeMode.value)
        assertEquals(0, settings.accentMode.value)
        assertTrue(settings.floatingBottomBar.value)
        assertEquals(2, settings.floatingBottomBarStyle.value)
        assertTrue(settings.glassStyle.value)
        assertTrue(settings.blurBottomBar.value)
        assertTrue(settings.blurTopBar.value)
        assertFalse(settings.swipeBack.value)
        assertTrue(settings.predictiveBack.value)
        assertEquals(0, settings.navTransitionStyle.value)
    }

    @Test fun oldDefaultsMigrateOnceAndKeepIosColorAndUnrelatedSettings() {
        prefs.edit().putInt("floating_bottom_bar_style", 1).putBoolean("floating_bottom_bar", false)
            .putInt("theme_mode", 2).putInt("accent_mode", 1).putInt("app_language", 2).commit()
        val settings = ThemeSettings(prefs)
        assertTrue(settings.floatingBottomBar.value)
        assertEquals(1, settings.floatingBottomBarStyle.value)
        assertEquals(2, settings.themeMode.value)
        assertEquals(1, settings.accentMode.value)
        assertEquals(2, prefs.getInt("app_language", 0))
        settings.setFloating(false)
        settings.setGlassStyle(false)
        settings.setBlurTop(false)
        settings.setBlurBottom(false)
        val reopened = ThemeSettings(prefs)
        assertFalse(reopened.floatingBottomBar.value)
        assertFalse(reopened.glassStyle.value)
        assertFalse(reopened.blurTopBar.value)
        assertFalse(reopened.blurBottomBar.value)
        assertEquals(1, reopened.floatingBottomBarStyle.value)
    }

    @Test fun allSixThemesAndIndependentGlassAndNavigationChoicesPersist() {
        val settings = ThemeSettings(prefs)
        for (selection in 0..5) {
            settings.setThemeSelection(selection)
            val reopened = ThemeSettings(prefs)
            assertEquals(selection % 3, reopened.themeMode.value)
            assertEquals(selection / 3, reopened.accentMode.value)
        }
        for (style in 1..2) {
            settings.setFloating(false)
            settings.setFloatingStyle(style)
            assertTrue(settings.floatingBottomBar.value)
            settings.setGlassStyle(false)
            val reopened = ThemeSettings(prefs)
            assertEquals(style, reopened.floatingBottomBarStyle.value)
            assertFalse(reopened.glassStyle.value)
        }
        settings.setFloatingStyle(0)
        assertTrue(settings.floatingBottomBar.value)
        settings.setSwipeBack(true)
        settings.setPredictiveBack(false)
        settings.setNavTransitionStyle(1)
        val reopened = ThemeSettings(prefs)
        assertTrue(reopened.swipeBack.value)
        assertFalse(reopened.predictiveBack.value)
        assertEquals(1, reopened.navTransitionStyle.value)
    }

    @Test fun unsupportedOptionsRenderFallbackWithoutBeingOverwrittenByAnotherSwitch() {
        prefs.edit().putInt("appearance_schema_version", 2).putInt("theme_mode", 99)
            .putInt("accent_mode", -1).putInt("floating_bottom_bar_style", 99)
            .putInt("nav_transition_style", 7).commit()
        val settings = ThemeSettings(prefs)
        assertEquals(0, settings.themeMode.value)
        assertEquals(0, settings.accentMode.value)
        assertEquals(0, settings.floatingBottomBarStyle.value)
        assertEquals(0, settings.navTransitionStyle.value)
        settings.setBlurTop(false)
        assertEquals(99, prefs.getInt("theme_mode", 0))
        assertEquals(-1, prefs.getInt("accent_mode", 0))
        assertEquals(99, prefs.getInt("floating_bottom_bar_style", 0))
        assertEquals(7, prefs.getInt("nav_transition_style", 0))
    }

    @Test fun migrationReplacesOnlyDefaultStyleAndPreservesFutureValues() {
        for (oldStyle in listOf(0, 1, 2, 99)) {
            prefs.edit().clear().putInt("floating_bottom_bar_style", oldStyle).commit()
            val settings = ThemeSettings(prefs)
            val migrated = if (oldStyle == 0) 2 else oldStyle
            assertEquals(migrated, prefs.getInt("floating_bottom_bar_style", -1))
            assertEquals(if (migrated == 99) 0 else migrated, settings.floatingBottomBarStyle.value)
            settings.setBlurTop(false)
            assertEquals(migrated, prefs.getInt("floating_bottom_bar_style", -1))
        }
    }

    @Test fun legacyAppearanceMovesBeforeDefaultsMigrationWithoutLosingStyleOrResettingMigratedSwitches() {
        val context = RuntimeEnvironment.getApplication()
        val legacy = context.getSharedPreferences(ConfigManager.PREFS_NAME, Context.MODE_PRIVATE)
        val ui = LegacyConfigMigrator.appOnlyPrefs(context)
        legacy.edit().clear().putInt("floating_bottom_bar_style", 1)
            .putInt("appearance_schema_version", 2).putBoolean("glass_style", false)
            .putBoolean("blur_top_bar", false).putBoolean("swipe_back", true)
            .putInt("nav_transition_style", 1).putInt("accent_mode", 1).commit()
        ui.edit().clear().putInt("accent_mode", 0).commit()
        LegacyConfigMigrator.migrateUiPrefs(context)
        val settings = ThemeSettings(ui)
        assertEquals(1, settings.floatingBottomBarStyle.value)
        assertFalse(settings.glassStyle.value)
        assertFalse(settings.blurTopBar.value)
        assertTrue(settings.swipeBack.value)
        assertEquals(1, settings.navTransitionStyle.value)
        assertEquals(0, settings.accentMode.value)
    }
}
