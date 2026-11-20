package dev.sonypods.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** Observe taps before Slider consumes them, while leaving horizontal drags to Slider. */
internal fun Modifier.sliderTap(enabled: Boolean = true, onTap: (Float, Int) -> Unit): Modifier =
    pointerInput(enabled, onTap) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var moved = false
            var released = false
            while (!released) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                if ((pointer.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                if (!pointer.pressed) {
                    released = true
                    if (!moved) onTap(pointer.position.x, size.width)
                }
                if (event.changes.any { it.id != down.id && it.pressed }) moved = true
            }
        }
    }
