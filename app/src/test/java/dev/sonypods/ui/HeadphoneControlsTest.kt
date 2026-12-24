package dev.sonypods.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import dev.sonypods.bridge.SonyStateSnapshot
import dev.sonypods.config.VisibilityConfig
import dev.sonypods.protocol.NoiseControlMode
import dev.sonypods.ui.components.AncSwitch
import dev.sonypods.ui.components.PodStatus
import dev.sonypods.ui.pages.podControlItems
import dev.sonypods.utils.miuiStrongToast.data.BatteryParams
import dev.sonypods.utils.miuiStrongToast.data.PodParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import top.yukonga.miuix.kmp.basic.Card

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HeadphoneControlsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun noiseModeButtonsSwitchAllThreeModes() {
        val mode = mutableStateOf(NoiseControlMode.AMBIENT_SOUND)
        val windReduction = mutableStateOf(false)
        val requests = mutableListOf<NoiseControlMode>()
        compose.setContent {
            AppLocale.Provider(AppLocale.CHINESE) {
                AppTheme(glassStyle = true) {
                    AncSwitch(
                        ancStatus = mode.value,
                        onAncModeChange = { requests += it; mode.value = it },
                        windNoiseSupported = true,
                        windNoiseReductionEnabled = windReduction.value,
                        onWindNoiseReductionChange = { windReduction.value = it },
                    )
                }
            }
        }

        compose.onNodeWithText("降噪").performClick()
        compose.onNodeWithText("抗风噪").performClick()
        compose.runOnIdle { assertTrue(windReduction.value) }
        compose.onNodeWithText("关闭").performClick()
        compose.onNodeWithText("通透").performClick()
        compose.waitForIdle()
        assertEquals(
            listOf(
                NoiseControlMode.NOISE_CANCELLING,
                NoiseControlMode.OFF,
                NoiseControlMode.AMBIENT_SOUND,
            ),
            requests,
        )
    }

    @Test fun voiceAndTransparencyLabelsAndSliderSendOnlyTheChosenMode() {
        val voice = mutableStateOf(false)
        val requests = mutableListOf<Boolean>()
        compose.setContent {
            AppLocale.Provider(AppLocale.CHINESE) {
                AppTheme {
                    AncSwitch(
                        ancStatus = NoiseControlMode.AMBIENT_SOUND,
                        onAncModeChange = {},
                        ambientVoiceMode = voice.value,
                        onAmbientVoiceModeChange = { requests += it; voice.value = it },
                    )
                }
            }
        }

        compose.onNodeWithText("通透模式").assertIsSelected()
        compose.onNodeWithTag("ambient-voice-slider")
            .performTouchInput { click(centerLeft + androidx.compose.ui.geometry.Offset(14f, 0f)) }
        compose.waitForIdle()
        compose.onNodeWithText("人声增强").assertIsSelected()
        assertVoiceThumbPosition(onLeft = true)

        compose.onNodeWithTag("ambient-voice-slider")
            .performTouchInput { click(centerRight - androidx.compose.ui.geometry.Offset(14f, 0f)) }
        compose.waitForIdle()
        compose.onNodeWithText("通透模式").assertIsSelected()
        assertVoiceThumbPosition(onLeft = false)
        assertEquals(listOf(true, false), requests)

        compose.onNodeWithTag("ambient-voice-slider").performTouchInput { click(centerRight) }
        assertEquals("Tapping the selected endpoint must not repeat the command", listOf(true, false), requests)

        requests.clear()
        compose.onNodeWithText("人声增强").performClick().assertIsSelected()
        compose.onNodeWithText("人声增强").performClick()
        assertEquals(listOf(true), requests)

        compose.onNodeWithTag("ambient-voice-slider").performTouchInput { swipeRight() }
        compose.waitForIdle()
        compose.onNodeWithText("通透模式").assertIsSelected()
        assertEquals(listOf(true, false), requests)

        compose.onNodeWithTag("ambient-voice-slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        compose.waitForIdle()
        compose.onNodeWithText("人声增强").assertIsSelected()
        assertEquals(listOf(true, false, true), requests)

        val slider = compose.onNodeWithTag("ambient-voice-track", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val voiceLabel = compose.onNodeWithText("人声增强").fetchSemanticsNode().boundsInRoot
        val transparencyLabel = compose.onNodeWithText("通透模式").fetchSemanticsNode().boundsInRoot
        assertTrue("Both labels belong below the slider", minOf(voiceLabel.top, transparencyLabel.top) >= slider.bottom)
    }

    @Test fun ambientLevelIsIndependentAndSupportsTapDragSemanticsAndDisabledState() {
        val state = mutableStateOf(
            SonyStateSnapshot(
                supportsNoiseControl = true,
                noiseControlMode = NoiseControlMode.AMBIENT_SOUND,
                ambientLevel = 20,
            ),
        )
        val requests = mutableListOf<Int>()
        compose.setContent {
            AppLocale.Provider(AppLocale.CHINESE) {
                AppTheme {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        podControlItems(
                            state.value,
                            SonyDetailActions(
                                onAmbientLevelChange = {
                                    requests += it
                                    state.value = state.value.copy(ambientLevel = it)
                                },
                            ),
                            VisibilityConfig(),
                            28.dp,
                        )
                    }
                }
            }
        }

        val mode = compose.onNodeWithTag("noise-control-widget", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val level = compose.onNodeWithTag("ambient-level-card", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Ambient level is an independent item below the mode selector", level.top >= mode.bottom)

        compose.onNodeWithTag("ambient-level-slider", useUnmergedTree = true)
            .performTouchInput { click(centerLeft) }
        compose.waitForIdle()
        assertEquals(listOf(1), requests)
        compose.onNodeWithTag("ambient-level-slider", useUnmergedTree = true)
            .performTouchInput { click(centerRight) }
        compose.waitForIdle()
        assertEquals(listOf(1, 20), requests)
        compose.onNodeWithTag("ambient-level-slider", useUnmergedTree = true)
            .performTouchInput { click(centerLeft) }
        compose.waitForIdle()
        assertEquals(listOf(1, 20, 1), requests)
        compose.onNodeWithTag("ambient-level-slider", useUnmergedTree = true)
            .performTouchInput { swipeRight() }
        compose.waitForIdle()
        assertEquals(listOf(1, 20, 1, 20), requests)
        compose.onNodeWithTag("ambient-level-slider", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(7.6f) }
        compose.waitForIdle()
        assertEquals(listOf(1, 20, 1, 20, 8), requests)

        compose.runOnIdle {
            state.value = state.value.copy(supportsNoiseAdaptive = true, noiseAdaptiveEnabled = true)
        }
        compose.onNodeWithTag("ambient-level-slider", useUnmergedTree = true).assertIsNotEnabled()
            .performTouchInput { click(centerLeft) }
        assertEquals(listOf(1, 20, 1, 20, 8), requests)

        compose.runOnIdle { state.value = state.value.copy(noiseControlMode = NoiseControlMode.OFF) }
        compose.onNodeWithTag("ambient-level-card").assertDoesNotExist()
    }

    @Test fun batteryUsesCenteredIconPercentAndLabelColumns() {
        val battery = BatteryParams(
            PodParams(18, isConnected = true),
            PodParams(0, isConnected = true),
            PodParams(57, isConnected = true),
        )
        var density = 1f
        compose.setContent {
            AppLocale.Provider(AppLocale.CHINESE) {
                AppTheme {
                    density = LocalDensity.current.density
                    Card { PodStatus(battery) }
                }
            }
        }

        compose.onNodeWithContentDescription("右 0%").assertExists()
        val card = compose.onNodeWithTag("battery-status").fetchSemanticsNode().boundsInRoot
        assertEquals(98f * density, card.height, 1f * density)
        for (slot in listOf("left", "right", "case")) {
            val icon = compose.onNodeWithTag("battery-$slot-icon", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            val level = compose.onNodeWithTag("battery-$slot-level", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            val label = compose.onNodeWithTag("battery-$slot-label", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            assertTrue("Icon, percentage and label use the reference order", icon.bottom <= level.top)
            assertTrue("The label stays below the percentage", level.bottom <= label.top)
            assertEquals("The icon is centred", icon.center.x, level.center.x, 1f)
            assertEquals("The label is centred", level.center.x, label.center.x, 1f)
        }
    }

    private fun assertVoiceThumbPosition(onLeft: Boolean) {
        val bounds = compose.onNodeWithTag("ambient-voice-slider").fetchSemanticsNode().boundsInRoot
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val bluePixels = (bounds.left.toInt() until bounds.right.toInt()).filter { x ->
            val pixel = bitmap.getPixel(x, bounds.center.y.toInt())
            android.graphics.Color.blue(pixel) - android.graphics.Color.red(pixel) > 70
        }
        assertTrue("The selected blue ring must be visible", bluePixels.isNotEmpty())
        assertEquals("A track tap moves the ring to the chosen endpoint", onLeft, bluePixels.average() < bounds.center.x)
    }
}
