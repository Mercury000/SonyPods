package dev.sonypods.ui

import android.Manifest
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.mercury.sonypods.R
import dev.sonypods.bridge.SonyBridge
import dev.sonypods.ui.dialogs.AppPickerDialog
import dev.sonypods.ui.pages.TandemDebugPage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import top.yukonga.miuix.kmp.basic.Scaffold

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class InputMigrationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun appSearchKeepsMidTextEditsAndResetsWhenTheDialogReopens() {
        val application = RuntimeEnvironment.getApplication()
        shadowOf(application).grantPermissions("com.android.permission.GET_INSTALLED_APPS")
        val show = mutableStateOf(true)
        val glass = mutableStateOf(false)
        compose.setContent {
            AppTheme(glassStyle = glass.value) {
                Scaffold {
                    AppPickerDialog(show.value, "Select applications", emptySet(),
                        onDismissRequest = { show.value = false }, onConfirm = {})
                }
            }
        }
        val input = compose.onNode(hasSetTextAction())
        input.performTextInput("Sony notes")
        compose.runOnIdle { glass.value = true }
        input.performSemanticsAction(SemanticsActions.SetSelection) { it(4, 4, false) }
        input.performTextInput("Pods")
        input.assertTextEquals("SonyPods notes")
        compose.runOnIdle { show.value = false }
        compose.waitForIdle()
        compose.runOnIdle { show.value = true }
        compose.onNode(hasSetTextAction()).assertTextEquals("")
    }

    @Test fun hexInputUppercasesEditsAndPasteAndSendsThenClearsTheActualDraft() {
        val application = RuntimeEnvironment.getApplication()
        val shadow = shadowOf(application)
        shadow.grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        compose.setContent { AppTheme { TandemDebugPage() } }
        val input = compose.onNode(hasSetTextAction())
        input.performTextInput("ab cd")
        input.performSemanticsAction(SemanticsActions.SetSelection) { it(3, 3, false) }
        input.performTextInput("ef")
        input.assertTextContains("AB EFCD")
        input.performTextReplacement("aB 09ff")
        input.assertTextContains("AB 09FF")
        compose.onNodeWithText(application.getString(R.string.dbg_send)).performClick()
        compose.waitForIdle()
        val command = shadow.broadcastIntents.last {
            it.action == SonyBridge.ACTION_COMMAND &&
                it.getStringExtra(SonyBridge.EXTRA_COMMAND) == SonyBridge.CMD_DEBUG_RAW
        }
        assertEquals("AB 09FF", command.getStringExtra(SonyBridge.EXTRA_STRING))
        assertEquals(SonyBridge.ENGINE_PACKAGE, command.`package`)
        input.performTextInput("cd")
        input.assertTextContains("CD")
        compose.onNodeWithText(application.getString(R.string.dbg_send)).performClick()
        compose.waitForIdle()
        assertEquals("CD", shadow.broadcastIntents.last {
            it.getStringExtra(SonyBridge.EXTRA_COMMAND) == SonyBridge.CMD_DEBUG_RAW
        }.getStringExtra(SonyBridge.EXTRA_STRING))
    }
}
