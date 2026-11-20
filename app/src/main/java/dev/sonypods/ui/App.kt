package dev.sonypods.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

@Composable
fun App(
    settings: ThemeSettings,
    appLanguage: MutableState<Int> = mutableStateOf(AppLocale.SYSTEM),
    onAppLanguageChange: (Int) -> Unit = {},
    openEarphoneDetailAddress: MutableState<String?> = mutableStateOf(null),
    onExternalDetailRequestConsumed: () -> Unit = {},
) {
    AppLocale.Provider(language = appLanguage.value) {
        AppTheme(settings) {
            MainUI(
                settings = settings,
                appLanguage = appLanguage,
                onAppLanguageChange = onAppLanguageChange,
                openEarphoneDetailAddress = openEarphoneDetailAddress,
                onExternalDetailRequestConsumed = onExternalDetailRequestConsumed,
            )
        }
    }
}
