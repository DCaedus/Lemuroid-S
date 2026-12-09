package com.swordfish.lemuroid.app.shared.cheats

/**
 * Lemuroid-S: one cheat, as in RetroArch's .cht files. A cheat with several code lines is still one
 * cheat: its lines are joined with "+" in [code], and the core applies them together.
 */
data class Cheat(
    val description: String,
    val code: String,
    /** Added or imported by the user, rather than from libretro's (RetroArch's) database. */
    val custom: Boolean = false,
    /** Shown at the top of its section. */
    val pinned: Boolean = false,
) {
    /**
     * Identifies the cheat while the game runs, even if the list around it changes. Made once: lists
     * of thousands of cheats look it up all the time.
     */
    val key: String = "$description\u0000$code"

    companion object {
        /** A code typed by the user, one line per code line, as stored in .cht files ("line+line"). */
        fun codeFromLines(text: String): String =
            text
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(CODE_SEPARATOR)

        /** [code]'s lines, for showing it. */
        fun codeLines(code: String): List<String> =
            code.split(CODE_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }

        const val CODE_SEPARATOR = "+"
    }
}
