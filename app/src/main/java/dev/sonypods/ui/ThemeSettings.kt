package dev.sonypods.ui

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/** One persisted snapshot keeps color selections and dependent navigation options atomic. */
internal data class AppearanceSettings(
    val themeMode: Int = 0,
    val accentMode: Int = 0,
    val floatingBottomBar: Boolean = true,
    val floatingBottomBarStyle: Int = 2,
    val blurBottomBar: Boolean = true,
    val blurTopBar: Boolean = true,
    val glassStyle: Boolean = true,
    val swipeBack: Boolean = false,
    val predictiveBack: Boolean = true,
    val navTransitionStyle: Int = 0,
) {
    fun selectTheme(value: Int): AppearanceSettings {
        val selection = value.coerceIn(0, 5)
        return copy(themeMode = selection % 3, accentMode = selection / 3)
    }

    fun selectFloatingStyle(value: Int): AppearanceSettings {
        val style = value.coerceIn(0, 2)
        return copy(floatingBottomBarStyle = style, floatingBottomBar = floatingBottomBar || style != 0)
    }
}

class ThemeSettings(private val prefs: SharedPreferences) {
    private val snapshot = mutableStateOf(read())
    private fun <T> ui(select: (AppearanceSettings) -> T): State<T> = derivedStateOf { select(snapshot.value) }
    private fun option(supported: IntRange, select: (AppearanceSettings) -> Int) = ui {
        select(it).takeIf { value -> value in supported } ?: 0
    }
    val themeMode = option(0..2) { it.themeMode }
    val accentMode = option(0..1) { it.accentMode }
    val floatingBottomBar = ui { it.floatingBottomBar }
    val floatingBottomBarStyle = option(0..2) { it.floatingBottomBarStyle }
    val blurBottomBar = ui { it.blurBottomBar }
    val blurTopBar = ui { it.blurTopBar }
    val glassStyle = ui { it.glassStyle }
    val swipeBack = ui { it.swipeBack }
    val predictiveBack = ui { it.predictiveBack }
    val navTransitionStyle = option(0..1) { it.navTransitionStyle }

    private fun read(): AppearanceSettings {
        // Apply yktwx's appearance-default migration once; retain every non-default style.
        if (prefs.getInt("appearance_schema_version", 0) < 2) {
            prefs.edit().putInt("appearance_schema_version", 2)
                .putBoolean("floating_bottom_bar", true)
                .putInt("floating_bottom_bar_style", prefs.getInt("floating_bottom_bar_style", 0).let { if (it == 0) 2 else it })
                .putBoolean("glass_style", true)
                .putBoolean("blur_bottom_bar", true)
                .putBoolean("blur_top_bar", true).apply()
        }
        return AppearanceSettings(
            themeMode = prefs.getInt("theme_mode", 0),
            accentMode = prefs.getInt("accent_mode", 0),
            floatingBottomBar = prefs.getBoolean("floating_bottom_bar", true),
            floatingBottomBarStyle = prefs.getInt("floating_bottom_bar_style", 2),
            blurBottomBar = prefs.getBoolean("blur_bottom_bar", true),
            blurTopBar = prefs.getBoolean("blur_top_bar", true),
            glassStyle = prefs.getBoolean("glass_style", true),
            swipeBack = prefs.getBoolean("swipe_back", false),
            predictiveBack = predictiveBackEnabled(prefs),
            navTransitionStyle = prefs.getInt("nav_transition_style", 0),
        )
    }

    internal fun observe(): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> snapshot.value = read() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        snapshot.value = read()
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    private fun change(transform: (AppearanceSettings) -> AppearanceSettings) {
        val value = transform(snapshot.value)
        prefs.edit().putInt("theme_mode", value.themeMode).putInt("accent_mode", value.accentMode)
            .putBoolean("floating_bottom_bar", value.floatingBottomBar)
            .putInt("floating_bottom_bar_style", value.floatingBottomBarStyle)
            .putBoolean("blur_bottom_bar", value.blurBottomBar).putBoolean("blur_top_bar", value.blurTopBar)
            .putBoolean("glass_style", value.glassStyle).putBoolean("swipe_back", value.swipeBack)
            .putBoolean(KEY_PREDICTIVE_BACK, value.predictiveBack)
            .putInt("nav_transition_style", value.navTransitionStyle).apply()
        snapshot.value = value
    }

    fun setThemeSelection(value: Int) = change { it.selectTheme(value) }
    fun setFloating(value: Boolean) = change { it.copy(floatingBottomBar = value) }
    fun setFloatingStyle(value: Int) = change { it.selectFloatingStyle(value) }
    fun setBlurBottom(value: Boolean) = change { it.copy(blurBottomBar = value) }
    fun setBlurTop(value: Boolean) = change { it.copy(blurTopBar = value) }
    fun setGlassStyle(value: Boolean) = change { it.copy(glassStyle = value) }
    fun setSwipeBack(value: Boolean) = change { it.copy(swipeBack = value) }
    fun setPredictiveBack(value: Boolean) = change { it.copy(predictiveBack = value) }
    fun setNavTransitionStyle(value: Int) = change { it.copy(navTransitionStyle = value.coerceIn(0, 1)) }

    companion object {
        private const val KEY_PREDICTIVE_BACK = "predictive_back"

        /** Readable before any activity exists, e.g. from [dev.sonypods.SonyPodsApp]. */
        fun predictiveBackEnabled(prefs: SharedPreferences): Boolean =
            prefs.getBoolean(KEY_PREDICTIVE_BACK, true)
    }
}

/** Activities share live appearance preferences for as long as their content is composed. */
@Composable
fun rememberThemeSettings(prefs: SharedPreferences): ThemeSettings {
    val settings = remember(prefs) { ThemeSettings(prefs) }
    DisposableEffect(settings) { onDispose(settings.observe()) }
    return settings
}
