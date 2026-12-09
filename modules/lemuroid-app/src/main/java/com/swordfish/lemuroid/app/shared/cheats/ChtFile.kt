package com.swordfish.lemuroid.app.shared.cheats

/**
 * Lemuroid-S: reads and writes RetroArch's cheat files (.cht):
 *
 *   cheats = 2
 *   cheat0_desc = "Infinite lives"
 *   cheat0_code = "00A1B2C3+00000063"
 *   cheat0_enable = false
 *
 * Cheats are always written turned off: Lemuroid-S starts every game with all cheats off. Cheats the
 * user added are marked with "cheatN_lemuroids_custom = true" and pinned ones with
 * "cheatN_lemuroids_pinned = true", which RetroArch ignores. RetroArch's
 * memory-search cheats (an address instead of a code) aren't supported and are skipped.
 */
object ChtFile {
    private val LINE = Regex("""^\s*([A-Za-z0-9_]+)\s*=\s*(.*?)\s*$""")
    private val CHEAT_KEY = Regex("""^cheat(\d+)_([a-z_]+)$""")

    fun parse(text: String): List<Cheat> {
        val values = HashMap<Int, HashMap<String, String>>()
        for (line in text.lineSequence()) {
            val match = LINE.matchEntire(line) ?: continue
            val (key, rawValue) = match.destructured
            val cheatKey = CHEAT_KEY.matchEntire(key) ?: continue
            val index = cheatKey.groupValues[1].toIntOrNull() ?: continue
            values.getOrPut(index) { HashMap() }[cheatKey.groupValues[2]] = unquote(rawValue)
        }
        return values.keys.sorted().mapNotNull { index ->
            val fields = values.getValue(index)
            val code = fields["code"]?.trim().orEmpty()
            if (code.isEmpty()) return@mapNotNull null
            Cheat(
                description = fields["desc"]?.trim()?.takeIf { it.isNotEmpty() } ?: code,
                code = code,
                custom = fields[CUSTOM_KEY] == "true",
                pinned = fields[PINNED_KEY] == "true",
            )
        }
    }

    fun write(cheats: List<Cheat>): String =
        buildString {
            append("cheats = ").append(cheats.size).append("\n\n")
            cheats.forEachIndexed { index, cheat ->
                append("cheat")
                    .append(index)
                    .append("_desc = ")
                    .append(quote(cheat.description))
                    .append('\n')
                append("cheat")
                    .append(index)
                    .append("_code = ")
                    .append(quote(cheat.code))
                    .append('\n')
                append("cheat").append(index).append("_enable = false\n")
                if (cheat.custom) {
                    append("cheat")
                        .append(index)
                        .append('_')
                        .append(CUSTOM_KEY)
                        .append(" = true\n")
                }
                if (cheat.pinned) {
                    append("cheat")
                        .append(index)
                        .append('_')
                        .append(PINNED_KEY)
                        .append(" = true\n")
                }
                append('\n')
            }
        }

    private fun unquote(value: String): String {
        val trimmed = value.trim()
        val inner =
            if (trimmed.length >= 2 && trimmed.startsWith('"') && trimmed.endsWith('"')) {
                trimmed.substring(1, trimmed.length - 1)
            } else {
                trimmed
            }
        // Backslash escapes: \" is a quote, \\ a backslash.
        return ESCAPE.replace(inner) { it.groupValues[1] }
    }

    private fun quote(value: String): String =
        "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\""

    private val ESCAPE = Regex("""\\([\\"])""")

    private const val CUSTOM_KEY = "lemuroids_custom"
    private const val PINNED_KEY = "lemuroids_pinned"
}
