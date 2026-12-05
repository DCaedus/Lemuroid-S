package com.swordfish.touchinput.radial.layouts

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.Layout
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.layout.Box
import android.content.res.Configuration
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.swordfish.touchinput.radial.LocalLemuroidPadTheme
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import gg.padkit.PadKitScope
import gg.padkit.layouts.radial.LayoutRadial
import gg.padkit.layouts.radial.secondarydials.LayoutRadialSecondaryDialsScope

@Composable
fun PadKitScope.BaseLayoutLeft(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
    primaryDial: @Composable () -> Unit,
    secondaryDials: @Composable LayoutRadialSecondaryDialsScope.() -> Unit,
) {
    SharedSizeLayoutRadial(
        side = DialSizeGroup.Side.LEFT,
        modifier =
            modifier
                .absolutePadding(
                    left = TouchControllerSettingsManager.MAX_MARGINS.dp * settings.marginX,
                    bottom = TouchControllerSettingsManager.MAX_MARGINS.dp * settings.marginY,
                )
                .padding(LocalLemuroidPadTheme.current.padding),
        primaryDial = primaryDial,
        secondaryDials = secondaryDials,
        primaryDialMaxSize = primaryDialMaxSize(settings),
        secondaryDialsBaseRotationInDegrees = settings.rotation * TouchControllerSettingsManager.MAX_ROTATION,
    )
}

@Composable
fun PadKitScope.BaseLayoutRight(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
    primaryDial: @Composable () -> Unit,
    secondaryDials: @Composable LayoutRadialSecondaryDialsScope.() -> Unit,
) {
    SharedSizeLayoutRadial(
        side = DialSizeGroup.Side.RIGHT,
        modifier =
            modifier
                .absolutePadding(
                    right = TouchControllerSettingsManager.MAX_MARGINS.dp * settings.marginX,
                    bottom = TouchControllerSettingsManager.MAX_MARGINS.dp * settings.marginY,
                )
                .padding(LocalLemuroidPadTheme.current.padding),
        primaryDial = primaryDial,
        secondaryDials = secondaryDials,
        primaryDialMaxSize = primaryDialMaxSize(settings),
        secondaryDialsBaseRotationInDegrees = -settings.rotation * TouchControllerSettingsManager.MAX_ROTATION,
    )
}

/**
 * Lemuroid-S: the d-pad and the face buttons get the same size. padkit shrinks a side's main dial
 * until its buttons around it fit, so a side with more around it (an analog stick under the d-pad)
 * came out smaller. Each side reports the biggest dial it could fit, and both use the smaller one.
 */
class DialSizeGroup {
    enum class Side { LEFT, RIGHT }

    private val fits = mutableStateMapOf<Side, Int>()

    fun report(
        side: Side,
        fitPx: Int,
    ) {
        if (fits[side] != fitPx) fits[side] = fitPx
    }

    /** The size both sides use, once both have reported. */
    val sharedPx: Int?
        get() = if (fits.size == Side.entries.size) fits.values.min() else null

    /** How far below each side's dial center its layout goes, in dial sizes. */
    private val below = mutableStateMapOf<Side, Float>()

    fun reportBelow(
        side: Side,
        ratio: Float,
    ) {
        if (below[side]?.let { abs(it - ratio) < 0.001f } != true) below[side] = ratio
    }

    /**
     * Lemuroid-S: space to leave under [side] so both dials' centers line up (both sides sit on the
     * bottom of the screen): the side reaching less far below its dial is raised by the difference.
     */
    fun extraBelowPx(
        side: Side,
        dialPx: Int,
    ): Int {
        if (below.size != Side.entries.size) return 0
        val mine = below[side] ?: return 0
        return ((below.values.max() - mine) * dialPx).roundToInt().coerceAtLeast(0)
    }
}

/** Provided by the game screen around both sides; without it each side keeps its own size. */
val LocalDialSizeGroup = compositionLocalOf<DialSizeGroup?> { null }

@Composable
private fun PadKitScope.SharedSizeLayoutRadial(
    side: DialSizeGroup.Side,
    modifier: Modifier,
    primaryDial: @Composable () -> Unit,
    secondaryDials: @Composable LayoutRadialSecondaryDialsScope.() -> Unit,
    primaryDialMaxSize: Dp,
    secondaryDialsBaseRotationInDegrees: Float,
) {
    val group = LocalDialSizeGroup.current
    val density = LocalDensity.current
    val shared = group?.sharedPx?.let { with(density) { it.toDp() } }
    val maxSize = if (shared != null) minOf(primaryDialMaxSize, shared) else primaryDialMaxSize
    // Size padkit gave the main dial in the last measure.
    val primarySize = remember { intArrayOf(0) }
    val radialCoordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }

    Layout(
        modifier = modifier,
        content = {
            LayoutRadial(
                modifier = Modifier.onPlaced { radialCoordinates[0] = it },
                primaryDial = {
                    Box(
                        modifier =
                            Modifier
                                .layout { measurable, constraints ->
                                    primarySize[0] = constraints.maxWidth
                                    val placeable = measurable.measure(constraints)
                                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                }
                                .onGloballyPositioned { dial ->
                                    val radial = radialCoordinates[0] ?: return@onGloballyPositioned
                                    if (group == null || !radial.isAttached || dial.size.height <= 0) return@onGloballyPositioned
                                    val top = radial.localPositionOf(dial, Offset.Zero).y
                                    val belowCenter = radial.size.height - (top + dial.size.height / 2f)
                                    group.reportBelow(side, belowCenter / dial.size.height)
                                },
                    ) { primaryDial() }
                },
                secondaryDials = secondaryDials,
                primaryDialMaxSize = maxSize,
                secondaryDialsBaseRotationInDegrees = secondaryDialsBaseRotationInDegrees,
            )
        },
    ) { measurables, constraints ->
        val dialBefore = primarySize[0]
        val extra = group?.extraBelowPx(side, dialBefore) ?: 0
        val placeable =
            measurables.first().measure(
                if (constraints.hasBoundedHeight) {
                    constraints.copy(
                        minHeight = (constraints.minHeight - extra).coerceAtLeast(0),
                        maxHeight = (constraints.maxHeight - extra).coerceAtLeast(0),
                    )
                } else {
                    constraints
                },
            )
        val dial = primarySize[0]
        if (group != null && dial > 0 && constraints.hasBoundedWidth && constraints.hasBoundedHeight) {
            // The layout is the dial times a fixed ratio (and the space under it too), so the biggest
            // dial that fits follows from it.
            val extraForDial = group.extraBelowPx(side, dial)
            val fit =
                minOf(
                    constraints.maxWidth * dial / placeable.width.coerceAtLeast(1),
                    constraints.maxHeight * dial / (placeable.height + extraForDial).coerceAtLeast(1),
                )
            group.report(side, fit)
        }
        // The space that lines the dials up goes under the controls.
        layout(placeable.width, placeable.height + extra) { placeable.place(0, 0) }
    }
}

/**
 * Lemuroid-S: portrait has room below the game, so the dials may grow until each side fills half
 * the screen's width (padkit shrinks them to fit).
 */
@Composable
private fun primaryDialMaxSize(settings: TouchControllerSettingsManager.Settings): Dp {
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val base = if (isPortrait) PORTRAIT_DIAL_SIZE else LANDSCAPE_DIAL_SIZE
    return base *
        lerp(
            TouchControllerSettingsManager.MIN_SCALE,
            TouchControllerSettingsManager.MAX_SCALE,
            settings.scale,
        )
}

private val LANDSCAPE_DIAL_SIZE = 160.dp
private val PORTRAIT_DIAL_SIZE = 200.dp
