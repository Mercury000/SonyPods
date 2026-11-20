package dev.sonypods.ui.components

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sonypods.protocol.NoiseAdaptiveSensitivity
import dev.sonypods.protocol.NoiseControlMode
import com.mercury.sonypods.R
import top.yukonga.miuix.kmp.basic.Switch
import dev.sonypods.ui.components.AppTabRowWithContour as TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable

private const val ANIM_DURATION = 300
const val AMBIENT_LEVEL_MIN = 1
const val AMBIENT_LEVEL_MAX = 20

/**
 * Sony noise-control switch: Off / Noise Cancelling / Ambient Sound.
 * Ambient sound exposes voice focus and automatic ambient controls.
 * The adjustable ambient level is a separate card below this mode selector.
 */
@Composable
fun AncSwitch(
    ancStatus: NoiseControlMode?,
    onAncModeChange: (NoiseControlMode) -> Unit,
    ambientVoiceMode: Boolean = false,
    onAmbientVoiceModeChange: ((Boolean) -> Unit)? = null,
    autoWindNoiseSupported: Boolean = false,
    windNoiseSupported: Boolean = false,
    windNoiseReductionEnabled: Boolean = false,
    onWindNoiseReductionChange: ((Boolean) -> Unit)? = null,
    noiseAdaptiveSupported: Boolean = false,
    noiseAdaptiveEnabled: Boolean = false,
    onNoiseAdaptiveChange: ((Boolean) -> Unit)? = null,
    noiseAdaptiveSensitivity: NoiseAdaptiveSensitivity = NoiseAdaptiveSensitivity.STANDARD,
    onNoiseAdaptiveSensitivityChange: ((NoiseAdaptiveSensitivity) -> Unit)? = null,
    compact: Boolean = false,
) {
    val tabMinWidth = 0.dp
    val tabMaxWidth = if (compact) 72.dp else 98.dp
    val tabHeight = if (compact) 38.dp else 45.dp
    val tabSpacing = if (compact) 4.dp else 9.dp
    val tabOuterPadding = if (compact) 8.dp else 12.dp
    val bottomPadding = when {
        compact -> 8.dp
        ancStatus == NoiseControlMode.AMBIENT_SOUND && onAmbientVoiceModeChange != null -> 19.dp
        else -> 12.dp
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("noise-control-widget")
            .padding(top = if (compact) 12.dp else 24.dp, bottom = bottomPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(if (compact) 72.dp else 96.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AncButton(
                offIconRes = R.drawable.ic_transparent_off,
                onIconRes = R.drawable.ic_transparent_on,
                label = stringResource(R.string.ambient_sound_title),
                isSelected = ancStatus == NoiseControlMode.AMBIENT_SOUND,
                onClick = { onAncModeChange(NoiseControlMode.AMBIENT_SOUND) },
                modifier = Modifier.weight(1f),
                compact = compact
            )
            AncButton(
                offIconRes = R.drawable.ic_openanc_off,
                onIconRes = R.drawable.ic_openanc_on,
                label = stringResource(R.string.noise_cancellation_title),
                isSelected = ancStatus == NoiseControlMode.NOISE_CANCELLING,
                onClick = { onAncModeChange(NoiseControlMode.NOISE_CANCELLING) },
                modifier = Modifier.weight(1f),
                compact = compact
            )
            AncButton(
                offIconRes = R.drawable.ic_closeanc_off,
                onIconRes = R.drawable.ic_closeanc_on,
                label = stringResource(R.string.off),
                isSelected = ancStatus == NoiseControlMode.OFF || ancStatus == null,
                onClick = { onAncModeChange(NoiseControlMode.OFF) },
                modifier = Modifier.weight(1f),
                compact = compact
            )
        }

        if (ancStatus == NoiseControlMode.NOISE_CANCELLING) {
            // The protocol layer distinguishes V1 AUTO (0x15) vs V2 single-mic (0x16), but the
            // UI shows one unified wind-noise vocabulary.
            if ((autoWindNoiseSupported || windNoiseSupported) && onWindNoiseReductionChange != null) {
                ResponsiveAncTabRow(
                    tabs = listOf(
                        stringResource(R.string.ambient_normal),
                        stringResource(R.string.wind_noise_reduction),
                    ),
                    selectedTabIndex = if (windNoiseReductionEnabled) 1 else 0,
                    onTabSelected = { onWindNoiseReductionChange(it == 1) },
                    compact = compact,
                    minWidth = tabMinWidth,
                    tabMaxWidth = tabMaxWidth,
                    height = tabHeight,
                    itemSpacing = tabSpacing,
                    outerPadding = tabOuterPadding,
                )
            }
        }

        if (ancStatus == NoiseControlMode.AMBIENT_SOUND) {
            if (onAmbientVoiceModeChange != null) {
                AmbientVoiceModeSlider(
                    voiceMode = ambientVoiceMode,
                    onVoiceModeChange = onAmbientVoiceModeChange,
                    compact = compact,
                    modifier = Modifier.padding(top = if (compact) 12.dp else 23.dp, start = tabOuterPadding, end = tabOuterPadding),
                )
            }
            if (noiseAdaptiveSupported && onNoiseAdaptiveChange != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (compact) 8.dp else 16.dp)
                        .padding(horizontal = tabOuterPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.noise_adaptive_title),
                        fontSize = if (compact) 12.sp else 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = noiseAdaptiveEnabled,
                        onCheckedChange = onNoiseAdaptiveChange,
                    )
                }
                if (noiseAdaptiveEnabled && onNoiseAdaptiveSensitivityChange != null) {
                    // Display order standard/high/low mirrors the wire codes
                    // (STANDARD=0, HIGH=1, LOW=2) — do not reorder without a map.
                    val sensitivities = listOf(
                        NoiseAdaptiveSensitivity.STANDARD,
                        NoiseAdaptiveSensitivity.HIGH,
                        NoiseAdaptiveSensitivity.LOW,
                    )
                    Text(
                        text = stringResource(R.string.noise_adaptive_sensitivity_title),
                        fontSize = if (compact) 11.sp else 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .padding(top = if (compact) 6.dp else 10.dp)
                            .padding(horizontal = tabOuterPadding),
                    )
                    ResponsiveAncTabRow(
                        tabs = listOf(
                            stringResource(R.string.noise_adaptive_sensitivity_standard),
                            stringResource(R.string.noise_adaptive_sensitivity_high),
                            stringResource(R.string.noise_adaptive_sensitivity_low),
                        ),
                        selectedTabIndex = sensitivities.indexOf(noiseAdaptiveSensitivity).coerceAtLeast(0),
                        onTabSelected = { onNoiseAdaptiveSensitivityChange(sensitivities[it]) },
                        compact = compact,
                        minWidth = tabMinWidth,
                        tabMaxWidth = tabMaxWidth,
                        height = tabHeight,
                        itemSpacing = tabSpacing,
                        outerPadding = tabOuterPadding,
                        topPadding = if (compact) 4.dp else 8.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResponsiveAncTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    compact: Boolean,
    minWidth: Dp,
    tabMaxWidth: Dp,
    height: Dp,
    itemSpacing: Dp,
    outerPadding: Dp,
    topPadding: Dp = if (compact) 8.dp else 16.dp
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding),
        contentAlignment = Alignment.Center
    ) {
        TabRowWithContour(
            tabs = tabs,
            selectedTabIndex = selectedTabIndex,
            onTabSelected = onTabSelected,
            modifier = Modifier
                .padding(horizontal = outerPadding)
                .fillMaxWidth(if (maxWidth >= 480.dp) 0.8f else 1f),
            minWidth = minWidth,
            maxWidth = tabMaxWidth,
            height = height,
            itemSpacing = itemSpacing
        )
    }
}

@Composable
private fun AncButton(
    offIconRes: Int,
    onIconRes: Int,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val boxSize = if (compact) 40.dp else 60.dp

    val textColor by animateColorAsState(
        targetValue = if (isSelected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onBackground,
        animationSpec = tween(ANIM_DURATION),
        label = "anc_text_color"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .pressable(interactionSource = interactionSource, indication = SinkFeedback())
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Box(
            modifier = Modifier.size(boxSize),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = isSelected,
                animationSpec = tween(ANIM_DURATION),
                label = "anc_icon"
            ) { selected ->
                Box(
                    modifier = Modifier.size(boxSize),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = themedPainterResource(if (selected) onIconRes else offIconRes),
                        contentDescription = label,
                        modifier = Modifier.size(if (selected) boxSize else (if (compact) 32.dp else 48.dp))
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(if (compact) 8.dp else 16.dp))
        Text(
            label,
            fontSize = if (compact) 12.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

/**
 * Loads a drawable resource respecting the app's theme override.
 * Handles both bitmap and vector drawables by rendering via Canvas when needed.
 */
@Composable
private fun themedPainterResource(@androidx.annotation.DrawableRes id: Int): Painter {
    val context = LocalContext.current
    val themeConfig = LocalConfiguration.current
    val sysNightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val themeNightMode = themeConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK

    return if (sysNightMode == themeNightMode) {
        painterResource(id)
    } else {
        val themedResources = remember(context, themeNightMode) {
            context.createConfigurationContext(
                Configuration(context.resources.configuration).apply {
                    uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or themeNightMode
                }
            ).resources
        }
        remember(id, themeNightMode) {
            val drawable = themedResources.getDrawable(id, null)
            if (drawable is BitmapDrawable) {
                BitmapPainter(drawable.bitmap.asImageBitmap())
            } else {
                val bitmap = Bitmap.createBitmap(
                    drawable.intrinsicWidth.coerceAtLeast(1),
                    drawable.intrinsicHeight.coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                BitmapPainter(bitmap.asImageBitmap())
            }
        }
    }
}
