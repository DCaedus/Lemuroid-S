package com.swordfish.touchinput.radial.layouts.shared

import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.swordfish.touchinput.controller.R
import com.swordfish.touchinput.radial.LocalFastForwardActive
import com.swordfish.touchinput.radial.LocalFastForwardButtonEnabled
import com.swordfish.touchinput.radial.LocalTurboButtonEnabled
import com.swordfish.touchinput.radial.controls.LemuroidControlAnalog
import com.swordfish.touchinput.radial.controls.LemuroidControlButton
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import gg.padkit.PadKitScope
import gg.padkit.ids.Id
import gg.padkit.layouts.radial.secondarydials.LayoutRadialSecondaryDialsScope

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonSelect(position: Int = 0) {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(120f - 30f * position),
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
        modifier = Modifier.radialPosition(60f + 30f * position),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_START),
        icon = R.drawable.button_start,
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonMenu(
    settings: TouchControllerSettingsManager.Settings,
    position: Float = MENU_POSITION,
) {
    LemuroidControlButton(
        modifier = Modifier.radialPosition(position + 2f * settings.rotation * TouchControllerSettingsManager.MAX_ROTATION),
        id = Id.Key(KeyEvent.KEYCODE_BUTTON_MODE),
        icon = R.drawable.button_menu,
    )
}

context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonMenuPlaceholder(
    settings: TouchControllerSettingsManager.Settings,
    turboPosition: Float = TURBO_POSITION_FREE,
    fastForwardPosition: Float = FAST_FORWARD_POSITION,
) {
    val position =
        Modifier.radialPosition(
            fastForwardPosition - 2f * settings.rotation * TouchControllerSettingsManager.MAX_ROTATION,
        )

    // Lemuroid-S: the empty spot mirroring the menu button holds the fast-forward button.
    if (LocalFastForwardButtonEnabled.current) {
        LemuroidControlButton(
            modifier = position,
            id = Id.Key(ComposeTouchLayouts.KEYCODE_FAST_FORWARD),
            icon = R.drawable.button_fast_forward,
            active = LocalFastForwardActive.current,
        )
    } else {
        Box(modifier = position)
    }
    SecondaryButtonTurbo(settings, turboPosition)
}

/**
 * Lemuroid-S: the bottom row. Fast-forward and turbo sit under the d-pad, 35° apart (a little more
 * than neighbouring buttons elsewhere, 30°, so each is easy to hit), at the same height; the menu
 * button sits under the face buttons at that height too, so the three are in a straight line when
 * both sides are aligned.
 */
const val FAST_FORWARD_POSITION = -107.5f

const val TURBO_POSITION_FREE = -72.5f

const val MENU_POSITION = -72.5f

/**
 * Layouts with an analog stick (or C buttons) under a dial: the bottom row moves outwards to make
 * room for it. Turbo and the menu button still share a line.
 */
const val STICK_FAST_FORWARD_POSITION = -150f

const val STICK_TURBO_POSITION = -120f

const val STICK_MENU_POSITION = -60f

/** The mirror of [FAST_FORWARD_POSITION] on the other side, to keep both sides the same height. */
const val FAST_FORWARD_MIRROR_POSITION = -180f - FAST_FORWARD_POSITION

/** Lemuroid-S: hold it and press a button to turn turbo on or off for that button. */
context(padKit: PadKitScope)
@Composable
fun LayoutRadialSecondaryDialsScope.SecondaryButtonTurbo(
    settings: TouchControllerSettingsManager.Settings,
    position: Float = TURBO_POSITION_FREE,
) {
    if (!LocalTurboButtonEnabled.current) return
    LemuroidControlButton(
        modifier =
            Modifier.radialPosition(
                // Bottom spots move against the rotation like the fast-forward button; the top
                // spot turns with the other top buttons.
                if (position < 0f) {
                    position - 2f * settings.rotation * TouchControllerSettingsManager.MAX_ROTATION
                } else {
                    position
                },
            ),
        id = Id.Key(ComposeTouchLayouts.KEYCODE_TURBO),
        icon = R.drawable.button_turbo,
    )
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
        modifier = Modifier.radialPosition(120f - 30f * position),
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
