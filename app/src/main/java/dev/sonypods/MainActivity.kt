package dev.sonypods

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.content.ContextCompat
import dev.sonypods.config.LegacyConfigMigrator
import dev.sonypods.ui.App
import dev.sonypods.ui.AppLocale
import dev.sonypods.ui.rememberThemeSettings
import dev.sonypods.utils.miuiStrongToast.data.SonyPodsAction

class MainActivity : ComponentActivity() {
    private val openEarphoneDetailAddress = mutableStateOf<String?>(null)

    // uiMode is self-handled in android:configChanges, so a system dark-mode toggle no
    // longer recreates the activity — and the fresh Configuration is not guaranteed to
    // reach Compose's LocalConfiguration on every ROM. onConfigurationChanged() IS
    // guaranteed, so feed the new config into the composition from here to restyle
    // in place instead of freezing on the state captured at entry.
    private val latestConfig = mutableStateOf<Configuration?>(null)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        latestConfig.value = Configuration(newConfig)
    }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            // Permissions only gate the UI; the engine runs in the bluetooth process.
        }

    override fun attachBaseContext(newBase: Context) {
        AppLocale.rememberDeviceLocale(newBase)
        val language = newBase.getSharedPreferences(LegacyConfigMigrator.UI_PREFS_NAME, Context.MODE_PRIVATE)
            .getInt("app_language", AppLocale.SYSTEM)
        super.attachBaseContext(AppLocale.apply(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleNavigationIntent(intent)

        val requiredPermissions = arrayOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.POST_NOTIFICATIONS,
        )
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }

        setContent {
            // Always wrap (never branch) so the subtree keeps its composition slot and
            // remembered state across config changes.
            val effectiveConfig = latestConfig.value ?: LocalConfiguration.current
            CompositionLocalProvider(LocalConfiguration provides effectiveConfig) {
                val prefs = remember { getSharedPreferences(LegacyConfigMigrator.UI_PREFS_NAME, Context.MODE_PRIVATE) }
                val settings = rememberThemeSettings(prefs)
                val appLanguage = remember { mutableStateOf(prefs.getInt("app_language", AppLocale.SYSTEM)) }
                val systemDark = isSystemInDarkTheme()
                val darkMode = when (settings.themeMode.value) {
                    1 -> false
                    2 -> true
                    else -> systemDark
                }

                DisposableEffect(darkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkMode },
                        navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkMode },
                    )

                    window.isNavigationBarContrastEnforced = false

                    onDispose {}
                }

                App(
                    settings = settings,
                    appLanguage = appLanguage,
                    onAppLanguageChange = {
                        appLanguage.value = it
                        prefs.edit().putInt("app_language", it).apply()
                    },
                    openEarphoneDetailAddress = openEarphoneDetailAddress,
                    onExternalDetailRequestConsumed = { openEarphoneDetailAddress.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: Intent?) {
        if (intent?.action != SonyPodsAction.ACTION_OPEN_EARPHONE_DETAIL) return
        openEarphoneDetailAddress.value = intent.getStringExtra(SonyPodsAction.EXTRA_TARGET_DEVICE_ADDRESS)
    }
}
