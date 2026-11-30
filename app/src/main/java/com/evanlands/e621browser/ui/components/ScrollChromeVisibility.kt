package com.evanlands.e621browser.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Hysteresis controller that hides chrome bars after sustained downward scrolling
 * and reveals them again after a smaller upward scroll gesture.
 */
class ScrollChromeVisibilityController(
    private val hideThresholdPx: Float,
    private val showThresholdPx: Float
) {
    var barsVisible: Boolean = true
        private set

    private var accumulatedDeltaY: Float = 0f

    fun resetVisible() {
        accumulatedDeltaY = 0f
        barsVisible = true
    }

    fun onVerticalScroll(deltaY: Float): Boolean {
        if (deltaY == 0f) return barsVisible

        if (deltaY < 0f) {
            if (accumulatedDeltaY > 0f) accumulatedDeltaY = 0f
            accumulatedDeltaY = (accumulatedDeltaY + deltaY).coerceAtLeast(-hideThresholdPx)
            if (barsVisible && accumulatedDeltaY <= -hideThresholdPx) {
                barsVisible = false
            }
        } else {
            if (accumulatedDeltaY < 0f) accumulatedDeltaY = 0f
            accumulatedDeltaY = (accumulatedDeltaY + deltaY).coerceAtMost(showThresholdPx)
            if (!barsVisible && accumulatedDeltaY >= showThresholdPx) {
                barsVisible = true
            }
        }
        return barsVisible
    }
}

@Stable
class ChromeScrollState(
    private val controller: ScrollChromeVisibilityController
) {
    var barsVisible by mutableStateOf(controller.barsVisible)
        private set

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            val deltaY = when {
                consumed.y != 0f -> consumed.y
                available.y > 0f -> available.y
                else -> 0f
            }
            if (deltaY != 0f) {
                val nextVisible = controller.onVerticalScroll(deltaY)
                if (barsVisible != nextVisible) {
                    barsVisible = nextVisible
                }
            }
            return Offset.Zero
        }
    }

    fun showBars() {
        controller.resetVisible()
        barsVisible = true
    }
}

@Composable
fun rememberChromeScrollState(
    hideThresholdDp: Dp = 44.dp,
    showThresholdDp: Dp = 24.dp
): ChromeScrollState {
    val density = LocalDensity.current
    val hidePx = with(density) { hideThresholdDp.toPx() }
    val showPx = with(density) { showThresholdDp.toPx() }
    return remember(hidePx, showPx) {
        ChromeScrollState(
            ScrollChromeVisibilityController(
                hideThresholdPx = hidePx,
                showThresholdPx = showPx
            )
        )
    }
}
