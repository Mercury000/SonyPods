package dev.sonypods.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mercury.sonypods.R
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Keep level adjustment separate from the mode selector and commit once per gesture. */
@Composable
internal fun AmbientLevelCard(
    level: Int?,
    onLevelChange: (Int) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val reported = (level ?: AMBIENT_LEVEL_MAX).coerceIn(AMBIENT_LEVEL_MIN, AMBIENT_LEVEL_MAX)
    var dragging by remember { mutableStateOf(false) }
    var draft by remember { mutableFloatStateOf(reported.toFloat()) }
    val currentReported by rememberUpdatedState(reported)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnLevelChange by rememberUpdatedState(onLevelChange)
    LaunchedEffect(reported, enabled) {
        if (!dragging || !enabled) {
            dragging = false
            draft = reported.toFloat()
        }
    }
    val commit: (Float) -> Unit = remember {
        { value ->
            dragging = false
            val chosen = value.roundToInt().coerceIn(AMBIENT_LEVEL_MIN, AMBIENT_LEVEL_MAX)
            draft = chosen.toFloat()
            if (currentEnabled && chosen != currentReported) currentOnLevelChange(chosen)
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val inset = with(LocalDensity.current) { 14.dp.toPx() }
    val handleTap: (Float, Int) -> Unit = remember(rtl, inset) { { x, width ->
        val fraction = ((x - inset) / (width - 2 * inset).coerceAtLeast(1f)).coerceIn(0f, 1f)
        commit(AMBIENT_LEVEL_MIN + (if (rtl) 1f - fraction else fraction) * (AMBIENT_LEVEL_MAX - AMBIENT_LEVEL_MIN))
    } }
    val scheme = MiuixTheme.colorScheme
    AppCard(
        modifier.fillMaxWidth().testTag("ambient-level-card"),
        insideMargin = PaddingValues(0.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.ambient_level),
                    modifier = Modifier.weight(1f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(draft.roundToInt().toString(), color = if (enabled) scheme.primary else scheme.onSurfaceVariantSummary,
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            if (!enabled) {
                Text(stringResource(R.string.ambient_level_auto_summary), fontSize = 13.sp,
                    color = scheme.onSurfaceVariantSummary, modifier = Modifier.padding(top = 6.dp))
            }
            Box(Modifier.fillMaxWidth().padding(top = 2.dp).height(40.dp).testTag("ambient-level-slider")
                .sliderTap(enabled, handleTap)
                .clearAndSetSemantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(draft, 1f..20f, 18)
                    if (enabled) setProgress { value -> commit(value); true } else disabled()
                }, contentAlignment = Alignment.Center) {
                Slider(value = draft, onValueChange = { dragging = true; draft = it },
                    onValueChangeFinished = { commit(draft) }, enabled = enabled,
                    valueRange = 1f..20f, steps = 18, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
