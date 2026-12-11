package com.swordfish.lemuroid.app.shared.cheats

/**
 * Lemuroid-S: reads cheat files picked by the user ("Import" on the Cheats page), in the formats
 * sites like GameHacking.org offer:
 *  - RetroArch / libretro (.cht): see [ChtFile]
 *  - mGBA (.cheats / .cheat): each cheat is a "# Name" line followed by its code lines; lines starting
 *    with "!" ("!disabled", "!PARv3"...) are mGBA's own options, written before the cheat they belong
 *    to, and are skipped (the core detects the code type itself).
 * Plain code lines with no name at all are read as one cheat.
 */
object CheatFileImport {
    fun parse(text: String): List<Cheat> {
        val cleaned = text.removePrefix("\uFEFF")
        if (CHT_MARKER.containsMatchIn(cleaned)) return ChtFile.parse(cleaned)
        return parseMgba(cleaned)
    }

    private fun parseMgba(text: String): List<Cheat> {
        val cheats = ArrayList<Cheat>()
        var name: String? = null
        val lines = ArrayList<String>()

        fun flush() {
            if (lines.isNotEmpty()) {
                val code = lines.joinToString(Cheat.CODE_SEPARATOR)
                cheats.add(Cheat(name?.takeIf { it.isNotEmpty() } ?: code, code))
            }
            lines.clear()
        }

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            when {
                line.isEmpty() || line.startsWith("!") -> {
                    continue
                }

                line.startsWith("#") -> {
                    flush()
                    name = line.removePrefix("#").trim()
                }

                else -> {
                    lines.add(line)
                }
            }
        }
        flush()
        return cheats
    }

    private val CHT_MARKER = Regex("""(?m)^\s*cheat\d+_(code|desc)\s*=""")
}
