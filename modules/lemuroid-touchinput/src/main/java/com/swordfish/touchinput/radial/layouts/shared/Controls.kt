package com.swordfish.touchinput.radial.layouts.shared

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.swordfish.touchinput.controller.R
import com.swordfish.touchinput.radial.LocalFastForwardActive
import com.swordfish.touchinput.radial.LocalFastForwardButtonEnabled
import com.swordfish.touchinput.radial.LocalTurboButtonEnabled
import com.swordfish.touchinput.radial.controls.LemuroidControlAnalog
import com.swordfish.touchinput.radial.controls.LemuroidControlButton
import com.swordfish.touchinput.radial.controls.LemuroidFunctionButton
import com.swordfish.touchinput.radial.layouts.SystemButtonScale
import gg.padkit.PadKitScope
import gg.padkit.ids.Id
import gg.padkit.layouts.radial.secondarydials.LayoutRadialSecondaryDialsScope

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonSelect(position: Int = 0) {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(120f - 30f * position).radialScale(SystemButtonScale),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_SELECT),
        icon = R.drawable.button_select,
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonL1() {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(90f),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_L1),
        label = "L1",
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonL2() {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(120f),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_L2),
        label = "L2",
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonR1() {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(90f),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_R1),
        label = "R1",
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonR2() {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(60f),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_R2),
        label = "R2",
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonL() {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(120f),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_L1),
        label = "L",
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonR() {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(60f),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_R1),
        label = "R",
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonStart(position: Int = 0) {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(60f + 30f * position).radialScale(SystemButtonScale),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_START),
        icon = R.drawable.button_start,
    )
}

/**
 * Lemuroid-S: the function buttons (fast-forward, turbo, the menu and the like) aren't game buttons:
 * they sit in a row at the bottom edge of the screen, outside the circles (see BaseLayoutLeft and
 * BaseLayoutRight), fast-forward and turbo in the left corner, the menu in the right one.
 */
@Composable
fun PadKitScope.FunctionButtonMenu() {
    LemuroidFunctionButton(id = Id.Key(KeyEvent.KEYCODE_BUTTON_MODE), icon = R.drawable.button_menu)
}

/** Fast-forward then turbo, each when it's turned on. */
@Composable
fun PadKitScope.FunctionButtonsSpeed() {
    if (LocalFastForwardButtonEnabled.current) {
        LemuroidFunctionButton(
            id = Id.Key(ComposeTouchLayouts.KEYCODE_FAST_FORWARD),
            icon = R.drawable.button_fast_forward,
            active = LocalFastForwardActive.current,
        )
    }
    // Hold it and press a button to turn turbo on or off for that button.
    if (LocalTurboButtonEnabled.current) {
        LemuroidFunctionButton(id = Id.Key(ComposeTouchLayouts.KEYCODE_TURBO), icon = R.drawable.button_turbo)
    }
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryAnalogLeft() {
    padKit.LemuroidControlAnalog(
        modifier =
            Modifier
                .radialPosition(-80f)
                .radialScale(2.0f),
        id = Id.ContinuousDirection(ComposeTouchLayouts.MOTION_SOURCE_LEFT_STICK),
        analogPressId = Id.Key(KeyEvent.KEYCODE_BUTTON_THUMBL),
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryAnalogRight() {
    padKit.LemuroidControlAnalog(
        modifier =
            Modifier
                .radialPosition(+80f - 180f)
                .radialScale(2.0f),
        id = Id.ContinuousDirection(ComposeTouchLayouts.MOTION_SOURCE_RIGHT_STICK),
        analogPressId = Id.Key(KeyEvent.KEYCODE_BUTTON_THUMBR),
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonCoin(position: Int = 0) {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(120f - 30f * position).radialScale(SystemButtonScale),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_SELECT),
        icon = R.drawable.button_coin,
    )
}

object ComposeTouchLayouts {
    const val MOTION_SOURCE_DPAD = 0
    const val MOTION_SOURCE_LEFT_STICK = 1
    const val MOTION_SOURCE_RIGHT_STICK = 2
    const val MOTION_SOURCE_DPAD_AND_LEFT_STICK = 3
    const val MOTION_SOURCE_RIGHT_DPAD = 4

    /** Key sent by the on-screen fast-forward button. It's handled by the app and never sent to the core. */
    const val KEYCODE_FAST_FORWARD = KeyEvent.KEYCODE_MEDIA_FAST_FORWARD

    /** Key sent by the on-screen turbo button. It's handled by the app and never sent to the core. */
    const val KEYCODE_TURBO = KeyEvent.KEYCODE_BUTTON_16
}
