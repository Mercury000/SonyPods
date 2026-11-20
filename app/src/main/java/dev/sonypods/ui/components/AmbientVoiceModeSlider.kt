package dev.sonypods.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mercury.sonypods.R
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A native Slider with two endpoint choices and a ring over the selected grey dot. */
@Composable
internal fun AmbientVoiceModeSlider(
    voiceMode: Boolean,
    onVoiceModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var dragging by remember { mutableStateOf(false) }
    var value by remember { mutableFloatStateOf(if (voiceMode) 0f else 1f) }
    val currentVoiceMode by rememberUpdatedState(voiceMode)
    val currentOnVoiceModeChange by rememberUpdatedState(onVoiceModeChange)
    LaunchedEffect(voiceMode) {
        if (!dragging) value = if (voiceMode) 0f else 1f
    }
    val voiceSelected = value < 0.5f
    val voiceLabel = stringResource(R.string.ambient_voice_focus)
    val ambientLabel = stringResource(R.string.ambient_transparency_mode)
    val scheme = MiuixTheme.colorScheme
    val dotColor = scheme.sliderKeyPoint
    val accent = scheme.primary
    val labelColor = scheme.onSurfaceVariantSummary
    val thumbCenter = scheme.onPrimary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val trackHeight = SliderDefaults.MinHeight
    val animatedValue by animateFloatAsState(
        targetValue = value,
        animationSpec = if (dragging) spring(dampingRatio = 0.9f, stiffness = 1755f)
            else spring(dampingRatio = 0.96f, stiffness = 322f),
        label = "ambient-mode-thumb",
    )

    val select: (Boolean) -> Unit = remember {
        { voice ->
            dragging = false
            value = if (voice) 0f else 1f
            if (voice != currentVoiceMode) currentOnVoiceModeChange(voice)
        }
    }
    val handleTap: (Float, Int) -> Unit = remember(rtl) { { x, width -> select((x < width / 2f) != rtl) } }

    Column(
        modifier.fillMaxWidth().padding(horizontal = if (compact) 12.dp else 28.dp),
        // Bring labels into the unused space below the track while keeping its 48dp touch area.
        verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else (-7).dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(48.dp).testTag("ambient-voice-slider")
                .sliderTap(onTap = handleTap)
                .clearAndSetSemantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                    stateDescription = if (voiceSelected) voiceLabel else ambientLabel
                    setProgress { target ->
                        select(target.coerceIn(0f, 1f) < 0.5f)
                        true
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Slider(
                value = value,
                onValueChange = {
                    dragging = true
                    value = it
                },
                onValueChangeFinished = {
                    dragging = false
                    select(value < 0.5f)
                },
                height = trackHeight,
                showKeyPoints = true,
                keyPoints = listOf(0f, 1f),
                colors = SliderDefaults.sliderColors(
                    // Keep the native grey track; selection is a ring, not a filled progress bar.
                    foregroundColor = Color.Transparent,
                    thumbColor = accent,
                    keyPointColor = dotColor,
                    keyPointForegroundColor = dotColor,
                ),
                modifier = Modifier.fillMaxWidth().height(trackHeight).testTag("ambient-voice-track").drawWithContent {
                    drawContent()
                    // Native Slider draws the capsule, endpoints and animated blue thumb.
                    // Add only its light center and grey dot to turn the thumb into a ring.
                    val inset = size.height / 2f
                    val fraction = if (rtl) 1f - animatedValue else animatedValue
                    val center = Offset(inset + (size.width - 2 * inset) * fraction.coerceIn(0f, 1f), size.height / 2f)
                    drawCircle(thumbCenter, 5.5.dp.toPx(), center)
                    drawCircle(dotColor, 3.dp.toPx(), center)
                },
            )
        }
        Row(Modifier.fillMaxWidth().selectableGroup().testTag("ambient-voice-labels"),
            horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(true, false).forEach { voice ->
                Box(
                    Modifier.height(24.dp)
                        .selectable(selected = voiceSelected == voice, role = Role.RadioButton, onClick = { select(voice) }),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        text = if (voice) voiceLabel else ambientLabel,
                        color = if (voiceSelected == voice) accent else labelColor,
                        fontSize = if (compact) 12.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
