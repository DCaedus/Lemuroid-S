package com.swordfish.lemuroid.app.shared.game.viewmodel

import android.view.KeyEvent
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.libretrodroid.GLRetroView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.sqrt

/**
 * Lemuroid-S: the number keypad of the ColecoVision, Intellivision and Atari 5200 controllers. The
 * keypad button next to the menu shows and hides it over the game. Each core takes the keys its own
 * way (see [keysFor]); they're sent as they are, whatever the game's button remaps.
 */
class GameViewModelKeypad(
    private val retroGameView: GameViewModelRetroGameView,
    coreID: CoreID,
) {
    sealed interface Action {
        /** A RetroPad button (an Android key code), pressed while the key is. */
        data class Button(
            val keyCode: Int,
        ) : Action

        /** A stick pushed to ([x], [y]) while the key is pressed (libretro directions: y down). */
        data class Stick(
            val source: Int,
            val x: Float,
            val y: Float,
        ) : Action

        /** A key of the core's keyboard (a libretro key code, which is the ASCII value here). */
        data class Keyboard(
            val keyCode: Int,
        ) : Action
    }

    data class Key(
        val label: String,
        val action: Action,
    )

    /** The 12 keys, in rows of 3 (1 2 3 / 4 5 6 / 7 8 9 / bottom row), or null: no keypad. */
    val keys: List<Key>? = keysFor(coreID)

    /** Stick keys held, per stick, in the order they were pressed. */
    private val heldStickKeys = HashMap<Int, MutableList<Action.Stick>>()

    private val shownState = MutableStateFlow(false)
    val shown: StateFlow<Boolean> = shownState

    fun toggle() {
        if (keys != null) shownState.value = !shownState.value
    }

    fun onKey(
        key: Key,
        pressed: Boolean,
    ) {
        val view = retroGameView.retroGameView ?: return
        when (val action = key.action) {
            is Action.Button -> {
                view.sendRawKeyEvent(if (pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, action.keyCode)
            }

            is Action.Stick -> {
                // A stick points one way at a time: the last key pressed on it wins, and letting it
                // go goes back to a key still held on the same stick (centered when none is).
                val held =
                    synchronized(heldStickKeys) {
                        val keys = heldStickKeys.getOrPut(action.source) { mutableListOf() }
                        keys.remove(action)
                        if (pressed) keys.add(action)
                        keys.lastOrNull()
                    }
                view.sendMotionEvent(action.source, held?.x ?: 0f, held?.y ?: 0f)
            }

            is Action.Keyboard -> {
                view.sendKeyboardEvent(pressed, action.keyCode)
            }
        }
    }

    companion object {
        private val DIAGONAL = 1f / sqrt(2f)

        private fun button(
            label: String,
            keyCode: Int,
        ) = Key(label, Action.Button(keyCode))

        private fun stick(
            label: String,
            source: Int,
            x: Float,
            y: Float,
        ) = Key(label, Action.Stick(source, x, y))

        private fun keyboard(
            label: String,
            char: Char,
        ) = Key(label, Action.Keyboard(char.code))

        fun keysFor(coreID: CoreID): List<Key>? =
            when (coreID) {
                // Gearcoleco: the RetroPad buttons, plus the left stick for 9 (up or down) and 0
                // (left or right).
                CoreID.GEARCOLECO -> {
                    listOf(
                        button("1", KeyEvent.KEYCODE_BUTTON_Y),
                        button("2", KeyEvent.KEYCODE_BUTTON_X),
                        button("3", KeyEvent.KEYCODE_BUTTON_L1),
                        button("4", KeyEvent.KEYCODE_BUTTON_R1),
                        button("5", KeyEvent.KEYCODE_BUTTON_L2),
                        button("6", KeyEvent.KEYCODE_BUTTON_R2),
                        button("7", KeyEvent.KEYCODE_BUTTON_THUMBL),
                        button("8", KeyEvent.KEYCODE_BUTTON_THUMBR),
                        stick("9", GLRetroView.MOTION_SOURCE_ANALOG_LEFT, 0f, 1f),
                        button("*", KeyEvent.KEYCODE_BUTTON_START),
                        stick("0", GLRetroView.MOTION_SOURCE_ANALOG_LEFT, 1f, 0f),
                        button("#", KeyEvent.KEYCODE_BUTTON_SELECT),
                    )
                }

                // FreeIntv: its keyboard, the keys 0-9, [ (Clear) and ] (Enter).
                CoreID.FREEINTV -> {
                    listOf(
                        keyboard("1", '1'),
                        keyboard("2", '2'),
                        keyboard("3", '3'),
                        keyboard("4", '4'),
                        keyboard("5", '5'),
                        keyboard("6", '6'),
                        keyboard("7", '7'),
                        keyboard("8", '8'),
                        keyboard("9", '9'),
                        keyboard("CLR", '['),
                        keyboard("0", '0'),
                        keyboard("ENT", ']'),
                    )
                }

                // a5200: the right stick is a keypad around 5 (pushed towards a key presses it), and
                // the RetroPad buttons do 0, 5, * and #.
                CoreID.A5200 -> {
                    val right = GLRetroView.MOTION_SOURCE_ANALOG_RIGHT
                    listOf(
                        stick("1", right, -DIAGONAL, -DIAGONAL),
                        stick("2", right, 0f, -1f),
                        stick("3", right, DIAGONAL, -DIAGONAL),
                        stick("4", right, -1f, 0f),
                        button("5", KeyEvent.KEYCODE_BUTTON_THUMBR),
                        stick("6", right, 1f, 0f),
                        stick("7", right, -DIAGONAL, DIAGONAL),
                        stick("8", right, 0f, 1f),
                        stick("9", right, DIAGONAL, DIAGONAL),
                        button("*", KeyEvent.KEYCODE_BUTTON_Y),
                        button("0", KeyEvent.KEYCODE_BUTTON_R1),
                        button("#", KeyEvent.KEYCODE_BUTTON_X),
                    )
                }

                else -> {
                    null
                }
            }
    }
}
