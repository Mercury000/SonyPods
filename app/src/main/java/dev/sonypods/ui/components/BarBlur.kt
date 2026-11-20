package dev.sonypods.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.utils.overScrollVertical

internal val LocalBottomBarBlurEnabled = staticCompositionLocalOf { false }
internal val LocalTopBarBlurEnabled = staticCompositionLocalOf { false }

/** The glass sampling layer shared by every blurred bar inside the host. */
internal val LocalBarBlurBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** Floating navigation can overlap cards, so its dark foundation needs a higher surface. */
@Composable
internal fun floatingBarColor(): Color = if (isSystemInDarkTheme())
    MiuixTheme.colorScheme.surfaceContainerHighest else MiuixTheme.colorScheme.surfaceContainer

/**
 * Hosts the [LayerBackdrop] the blurred bars sample from. The record layer is whatever
 * [BarBackdropContent] subtree sits inside [content]; bars themselves must stay outside
 * it (Scaffold bar slots are siblings of the content slot, which is why this works).
 *
 * Glass buttons retain their sampling layer independently of bar background blur.
 * RuntimeShader support is required for either treatment.
 */
@Composable
internal fun BarBlurHost(
    bottomBarBlurEnabled: Boolean,
    topBarBlurEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val surfaceColor = MiuixTheme.colorScheme.surface
    val glass = LocalGlassStyle.current
    val backdrop = if ((bottomBarBlurEnabled || topBarBlurEnabled || glass) && isRuntimeShaderSupported()) {
        rememberLayerBackdrop {
            drawRect(surfaceColor)
            drawContent()
        }
    } else {
        null
    }
    CompositionLocalProvider(
        LocalBottomBarBlurEnabled provides bottomBarBlurEnabled,
        LocalTopBarBlurEnabled provides topBarBlurEnabled,
        LocalBarBlurBackdrop provides backdrop,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

/** Match the demo's pageScrollModifiers: elastic motion also drives the top-bar material. */
@Composable
internal fun Modifier.topBarOverscroll(scrollBehavior: ScrollBehavior): Modifier {
    val state = scrollBehavior.state
    val reportOffset: (Float) -> Unit = remember(state) { { state.overscrollOffset = it } }
    return overScrollVertical(onOffsetChanged = reportOffset)
}

/**
 * Drive the native band/shadow from list position, including programmatic scrolls.
 * Past item zero the absolute distance is unavailable; saturate the native 32/48dp
 * ramps instead of reusing accumulated nested-scroll deltas. Elastic offset stays native.
 */
@Composable
internal fun rememberLazyListTopBarOffset(listState: LazyListState?, scrollBehavior: ScrollBehavior): () -> Float {
    val rampDistance = with(LocalDensity.current) { 48.dp.toPx() }
    return remember(listState, scrollBehavior, rampDistance) {
        {
            val distance = listState?.let {
                if (it.firstVisibleItemIndex == 0) it.firstVisibleItemScrollOffset.toFloat()
                else maxOf(rampDistance, it.firstVisibleItemScrollOffset.toFloat())
            } ?: 0f
            -distance + scrollBehavior.state.overscrollOffset
        }
    }
}

/**
 * Marks the layer whose content is recorded into the host backdrop, so the blurred
 * bars sample the page scrolling beneath them instead of their own pixels.
 */
@Composable
internal fun BarBackdropContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalBarBlurBackdrop.current
    Box(
        modifier = modifier.then(
            if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier,
        ),
    ) {
        content()
    }
}

@Composable
internal fun BlurredBar(
    topGradient: Boolean = false,
    visible: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = if (!visible || (topGradient && LocalGlassStyle.current)) Modifier else Modifier.barBlurBackground(
            shape = RectangleShape,
            topGradient = topGradient,
        ),
    ) {
        content()
    }
}

/**
 * Blur background for a bar. When the corresponding blur switch is off or the
 * RuntimeShader path is unavailable, degrades to an opaque surface background.
 */
@Composable
internal fun Modifier.barBlurBackground(
    shape: Shape,
    topGradient: Boolean = false,
    backgroundColor: Color = MiuixTheme.colorScheme.surface,
): Modifier {
    val backdrop = LocalBarBlurBackdrop.current
    val blurEnabled = if (topGradient) LocalTopBarBlurEnabled.current else LocalBottomBarBlurEnabled.current
    val surfaceColor = backgroundColor
    val contentColor = MiuixTheme.colorScheme.onSurface
    return if (blurEnabled && backdrop != null) {
        if (topGradient) {
            progressiveTextureBlur(
                backdrop = backdrop,
                shape = shape,
                blurRadius = BAR_BLUR_RADIUS,
                gradient = TOP_BAR_PROGRESSIVE_BLUR,
                colors = BlurDefaults.blurColors(
                    blendColors = listOf(
                        BlendColorEntry(color = surfaceColor.copy(alpha = TOP_BAR_SURFACE_ALPHA)),
                    ),
                ),
            )
        } else {
            textureBlur(
                backdrop = backdrop,
                shape = shape,
                blurRadius = BAR_BLUR_RADIUS,
                colors = BlurDefaults.blurColors(
                    blendColors = listOf(
                        BlendColorEntry(color = surfaceColor.copy(alpha = BOTTOM_BAR_SURFACE_ALPHA)),
                        BlendColorEntry(color = contentColor.copy(alpha = BAR_GLASS_TINT_ALPHA)),
                    ),
                ),
            )
        }
    } else {
        background(color = surfaceColor, shape = shape)
    }
}

private val TOP_BAR_PROGRESSIVE_BLUR = ProgressiveBlur.Top.copy(
    startFraction = 0.12f,
    endFraction = 1f,
    curve = 1.25f,
)
private const val BAR_BLUR_RADIUS = 16f
private const val TOP_BAR_SURFACE_ALPHA = 0.66f
private const val BOTTOM_BAR_SURFACE_ALPHA = 0.58f
private const val BAR_GLASS_TINT_ALPHA = 0.025f
