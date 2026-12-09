package com.swordfish.lemuroid.app.shared.input

import android.content.Context
import android.view.KeyEvent
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.storage.MainFolder
import timber.log.Timber

/**
 * Lemuroid-S: per-game button remaps, read from RetroArch's remap files (.rmp), named like
 * RetroArch's: <core name>/<game file name without extension>.rmp, e.g. "FinalBurn Neo/mslug3.rmp".
 *  1. Lemuroid-S/remaps/<core>/<game>.rmp: the user's own (e.g. copied from RetroArch's
 *     config/remaps folder)
 *  2. the app's own (assets/remaps), e.g. the Metal Slug games' layout
 *
 * Only RetroPad buttons are read ("input_playerN_btn_X = id"): the button X of player N sends the
 * RetroPad button id instead (-1: nothing). There's no screen for editing them.
 */
object ButtonRemaps {
    fun load(
        context: Context,
        game: Game,
        coreID: CoreID,
    ): Map<Int, Map<Int, Int?>> {
        val gameName = game.fileName.substringBeforeLast('.')
        val text =
            coreFolderNames(coreID).firstNotNullOfOrNull { core ->
                readUserFile(context, core, gameName) ?: readAppFile(context, core, gameName)
            } ?: return emptyMap()
        return parse(text).also { if (it.isNotEmpty()) Timber.i("Button remaps for ${game.fileName}: $it") }
    }

    fun parse(text: String): Map<Int, Map<Int, Int?>> {
        val result = HashMap<Int, HashMap<Int, Int?>>()
        for (match in LINE.findAll(text)) {
            val port = match.groupValues[1].toInt() - 1
            val source = BUTTON_KEYS[match.groupValues[2]] ?: continue
            val targetId = match.groupValues[3].toIntOrNull() ?: continue
            val target = if (targetId < 0) null else RETROPAD_KEYS.getOrNull(targetId) ?: continue
            if (target == source || port < 0) continue
            result.getOrPut(port) { HashMap() }[source] = target
        }
        return result
    }

    private fun readUserFile(
        context: Context,
        core: String,
        gameName: String,
    ): String? =
        runCatching {
            MainFolder(
                context,
            ).folder(REMAPS_FOLDER, core, create = false)?.read("$gameName.rmp")?.toString(Charsets.UTF_8)
        }.getOrNull()

    private fun readAppFile(
        context: Context,
        core: String,
        gameName: String,
    ): String? =
        runCatching {
            context.assets
                .open("$REMAPS_FOLDER/$core/$gameName.rmp")
                .bufferedReader()
                .use { it.readText() }
        }.getOrNull()

    /** RetroArch names remap folders after the core's library name; the display name as a fallback. */
    private fun coreFolderNames(coreID: CoreID): List<String> =
        listOfNotNull(RETROARCH_CORE_NAMES[coreID], coreID.coreDisplayName).distinct()

    private const val REMAPS_FOLDER = "remaps"

    private val LINE = Regex("""(?m)^\s*input_player(\d+)_btn_([a-z0-9]+)\s*=\s*"?(-?\d+)"?""")

    /** RetroPad button ids (libretro's RETRO_DEVICE_ID_JOYPAD_*) as the key codes LibretroDroid reads. */
    private val RETROPAD_KEYS =
        listOf(
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_BUTTON_SELECT,
            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_BUTTON_R2,
            KeyEvent.KEYCODE_BUTTON_THUMBL,
            KeyEvent.KEYCODE_BUTTON_THUMBR,
        )

    private val BUTTON_KEYS =
        mapOf(
            "b" to KeyEvent.KEYCODE_BUTTON_B,
            "y" to KeyEvent.KEYCODE_BUTTON_Y,
            "select" to KeyEvent.KEYCODE_BUTTON_SELECT,
            "start" to KeyEvent.KEYCODE_BUTTON_START,
            "up" to KeyEvent.KEYCODE_DPAD_UP,
            "down" to KeyEvent.KEYCODE_DPAD_DOWN,
            "left" to KeyEvent.KEYCODE_DPAD_LEFT,
            "right" to KeyEvent.KEYCODE_DPAD_RIGHT,
            "a" to KeyEvent.KEYCODE_BUTTON_A,
            "x" to KeyEvent.KEYCODE_BUTTON_X,
            "l" to KeyEvent.KEYCODE_BUTTON_L1,
            "r" to KeyEvent.KEYCODE_BUTTON_R1,
            "l2" to KeyEvent.KEYCODE_BUTTON_L2,
            "r2" to KeyEvent.KEYCODE_BUTTON_R2,
            "l3" to KeyEvent.KEYCODE_BUTTON_THUMBL,
            "r3" to KeyEvent.KEYCODE_BUTTON_THUMBR,
        )

    private val RETROARCH_CORE_NAMES =
        mapOf(
            CoreID.FBNEO to "FinalBurn Neo",
            CoreID.MAME2003PLUS to "MAME 2003-Plus",
            CoreID.SNES9X to "Snes9x",
            CoreID.FCEUMM to "FCEUmm",
            CoreID.GENESIS_PLUS_GX to "Genesis Plus GX",
            CoreID.GAMBATTE to "Gambatte",
            CoreID.MGBA to "mGBA",
            CoreID.MUPEN64_PLUS_NEXT to "Mupen64Plus-Next",
            CoreID.PCSX_REARMED to "PCSX-ReARMed",
            CoreID.PPSSPP to "PPSSPP",
            CoreID.MELONDS to "melonDS DS",
            CoreID.STELLA to "Stella",
            CoreID.PICODRIVE to "PicoDrive",
            CoreID.FLYCAST to "Flycast",
        )
}
