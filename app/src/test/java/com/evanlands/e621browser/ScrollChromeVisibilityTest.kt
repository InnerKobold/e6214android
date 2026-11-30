package com.evanlands.e621browser

import com.evanlands.e621browser.ui.components.ScrollChromeVisibilityController
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollChromeVisibilityTest {

    @Test
    fun hidesAfterThresholdAndShowsOnSmallUpwardScroll() {
        val controller = ScrollChromeVisibilityController(
            hideThresholdPx = 100f,
            showThresholdPx = 40f
        )

        assertTrue(controller.barsVisible)

        // Small downward jitters shouldn't hide bars
        assertTrue(controller.onVerticalScroll(-30f))
        assertTrue(controller.onVerticalScroll(-40f))

        // Crossing hide threshold hides bars
        assertFalse(controller.onVerticalScroll(-35f))

        // Tiny upward jitter below show threshold stays hidden
        assertFalse(controller.onVerticalScroll(15f))

        // Reversing briefly downward clears the upward accumulator, then upward scroll shows bars
        assertFalse(controller.onVerticalScroll(-10f))
        assertFalse(controller.onVerticalScroll(20f))
        assertTrue(controller.onVerticalScroll(25f))

        // Hiding again then resetVisible restores visibility immediately
        assertFalse(controller.onVerticalScroll(-120f))
        controller.resetVisible()
        assertTrue(controller.barsVisible)
    }
}
