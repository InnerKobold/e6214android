package com.evanlands.e621browser.ui.foldable

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import com.evanlands.e621browser.viewmodel.GridDensity

enum class WindowWidthClass {
    COMPACT,   // < 600dp (Z Fold 8 cover screen)
    MEDIUM,    // 600..839dp (Z Fold 8 unfolded portrait / narrow square)
    EXPANDED   // >= 840dp (Z Fold 8 unfolded landscape / tablet)
}

enum class FoldPosture {
    NORMAL_COMPACT,  // Cover display or narrow single pane
    UNFOLDED_FLAT,   // Unfolded inner display (>= 600dp), flat
    BOOK_MODE,       // Vertical hinge half-opened (dual pane left/right)
    TABLETOP_MODE    // Horizontal hinge half-opened (media top / controls bottom)
}

@Immutable
data class FoldableWindowState(
    val widthClass: WindowWidthClass,
    val posture: FoldPosture,
    val windowWidthDp: Dp,
    val windowHeightDp: Dp,
    val hingeLeftDp: Dp = 0.dp,
    val hingeTopDp: Dp = 0.dp,
    val hingeWidthDp: Dp = 0.dp,
    val hingeHeightDp: Dp = 0.dp,
    val isDualPaneCapable: Boolean = false
) {
    val isCompact: Boolean get() = widthClass == WindowWidthClass.COMPACT
    val isTabletop: Boolean get() = posture == FoldPosture.TABLETOP_MODE
    val isBookMode: Boolean get() = posture == FoldPosture.BOOK_MODE

    fun gridColumns(density: GridDensity, isDualPaneActive: Boolean): Int {
        return when {
            isCompact -> when (density) {
                GridDensity.COMPACT -> 3
                GridDensity.MEDIUM -> 2
                GridDensity.LARGE -> 2
            }
            isDualPaneActive -> when (density) {
                GridDensity.COMPACT -> 3
                GridDensity.MEDIUM -> 2
                GridDensity.LARGE -> 2
            }
            widthClass == WindowWidthClass.MEDIUM -> when (density) {
                GridDensity.COMPACT -> 4
                GridDensity.MEDIUM -> 3
                GridDensity.LARGE -> 2
            }
            else -> when (density) {
                GridDensity.COMPACT -> 5
                GridDensity.MEDIUM -> 4
                GridDensity.LARGE -> 3
            }
        }
    }
}

@Composable
fun rememberFoldableWindowState(activity: Activity): FoldableWindowState {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val widthDp = config.screenWidthDp.dp
    val heightDp = config.screenHeightDp.dp

    val layoutInfo by produceState<WindowLayoutInfo?>(initialValue = null, activity) {
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .collect { value = it }
    }

    val widthClass = when {
        widthDp < 600.dp -> WindowWidthClass.COMPACT
        widthDp < 840.dp -> WindowWidthClass.MEDIUM
        else -> WindowWidthClass.EXPANDED
    }

    val foldingFeature = layoutInfo?.displayFeatures
        ?.filterIsInstance<FoldingFeature>()
        ?.firstOrNull()

    val isBook = foldingFeature != null &&
        foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
        foldingFeature.orientation == FoldingFeature.Orientation.VERTICAL

    val isTabletop = foldingFeature != null &&
        foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
        foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL

    val posture = when {
        isTabletop -> FoldPosture.TABLETOP_MODE
        isBook -> FoldPosture.BOOK_MODE
        widthClass != WindowWidthClass.COMPACT -> FoldPosture.UNFOLDED_FLAT
        else -> FoldPosture.NORMAL_COMPACT
    }

    val hingeBounds = foldingFeature?.bounds
    val hingeLeft = if (hingeBounds != null) with(density) { hingeBounds.left.toDp() } else 0.dp
    val hingeTop = if (hingeBounds != null) with(density) { hingeBounds.top.toDp() } else 0.dp
    val hingeW = if (hingeBounds != null) with(density) { hingeBounds.width().toDp() } else 0.dp
    val hingeH = if (hingeBounds != null) with(density) { hingeBounds.height().toDp() } else 0.dp

    return FoldableWindowState(
        widthClass = widthClass,
        posture = posture,
        windowWidthDp = widthDp,
        windowHeightDp = heightDp,
        hingeLeftDp = hingeLeft,
        hingeTopDp = hingeTop,
        hingeWidthDp = hingeW,
        hingeHeightDp = hingeH,
        isDualPaneCapable = widthClass != WindowWidthClass.COMPACT || isBook
    )
}
