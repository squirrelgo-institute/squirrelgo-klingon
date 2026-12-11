package com.squirelworks.lsd.klingon

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** How far a horizontal swipe must travel, in dp, to count as previous or next. */
const val SWIPE_NAV_THRESHOLD_DP = 64f

/**
 * Turns a finished horizontal drag of [dx] pixels into a step: -1 for previous
 * (swipe left), +1 for next (swipe right), or 0 when it was too short.
 */
fun swipeNavStep(dx: Float, thresholdPx: Float): Int = when {
    dx <= -thresholdPx -> -1
    dx >= thresholdPx -> 1
    else -> 0
}

/**
 * A horizontal swipe on this content does what the screen's Prev/Next controls do:
 * swipe left goes to the previous item (or back), swipe right to the next. Vertical scrolling
 * is unaffected, and a drag that starts on a child that handles drags itself, such as
 * the writing pad, stays with that child.
 */
fun Modifier.swipePrevNext(enabled: Boolean = true, onStep: (Int) -> Unit): Modifier = composed {
    if (!enabled) return@composed this
    val step by rememberUpdatedState(onStep)
    val threshold = with(LocalDensity.current) { SWIPE_NAV_THRESHOLD_DP.dp.toPx() }
    pointerInput(threshold) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onHorizontalDrag = { change, amount ->
                total += amount
                change.consume()
            },
            onDragEnd = {
                val s = swipeNavStep(total, threshold)
                if (s != 0) step(s)
            },
        )
    }
}

