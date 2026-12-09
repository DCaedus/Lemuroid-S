package com.swordfish.lemuroid.app.shared.cheats

import android.content.Context
import java.util.Locale

/**
 * Lemuroid-S: the names of libretro's cheat files (libretro-database, cht/<system>/<name>.cht), shipped
 * with the app (assets/cheats-index.txt, made by scripts/cheats/make-index.py), so a game's cheats can
 * be found without listing the server. Cheat files are named after the games, like covers, but not
 * always exactly ("(USA)" vs "(USA, Europe)", "(Action Replay)"...): when there's no exact match, files
 * of the same game in the same region are used, merged.
 */
object CheatIndex {
    @Volatile
    private var index: Map<String, List<String>>? = null

    private val TAGS = Regex("""\s*[(\[][^)\]]*[)\]]""")
    private val NOT_ALPHANUMERIC = Regex("[^a-z0-9]")
    private val TAG_CONTENT = Regex("""[(\[]([^)\]]*)[)\]]""")

    /** The cheat files to use for a game called [gameName] on [systemFolder] (libretro's name). */
    fun match(
        context: Context,
        systemFolder: String,
        gameName: String,
    ): List<String> {
        val names = load(context)[systemFolder] ?: return emptyList()
        if (gameName in names) return listOf(gameName)

        val base = baseName(gameName)
        if (base.isEmpty()) return emptyList()
        val candidates = names.filter { baseName(it) == base }
        if (candidates.isEmpty()) return emptyList()

        val regions = regions(gameName)
        val scored = candidates.map { it to score(regions, regions(it)) }
        val best = scored.maxOf { it.second }
        return scored.filter { it.second == best }.map { it.first }.take(MAX_FILES)
    }

    /** Same region scores best, then files with no region (or "World"); other regions last. */
    private fun score(
        game: Set<String>,
        file: Set<String>,
    ): Int =
        when {
            game.isNotEmpty() && file.any { it in game } -> 2
            file.isEmpty() || WORLD in file || game.isEmpty() -> 1
            else -> 0
        }

    private fun baseName(name: String): String =
        name
            .replace(TAGS, "")
            .lowercase(Locale.ROOT)
            .replace("&", "and")
            .replace(NOT_ALPHANUMERIC, "")

    private fun regions(name: String): Set<String> =
        TAG_CONTENT
            .findAll(name)
            .flatMap { it.groupValues[1].split(',') }
            .mapNotNull { REGIONS[it.trim().lowercase(Locale.ROOT)] }
            .toSet()

    private fun load(context: Context): Map<String, List<String>> {
        index?.let { return it }
        synchronized(this) {
            index?.let { return it }
            val result = HashMap<String, MutableList<String>>()
            var current: MutableList<String>? = null
            runCatching {
                context.applicationContext.assets.open(ASSET).bufferedReader().useLines { lines ->
                    for (line in lines) {
                        if (line.startsWith("#")) {
                            current = result.getOrPut(line.substring(1)) { ArrayList() }
                        } else if (line.isNotBlank()) {
                            current?.add(line)
                        }
                    }
                }
            }
            return result.also { index = it }
        }
    }

    private const val ASSET = "cheats-index.txt"
    private const val MAX_FILES = 4
    private const val WORLD = "world"

    private val REGIONS =
        mapOf(
            "usa" to "usa",
            "us" to "usa",
            "u" to "usa",
            "ntsc-u" to "usa",
            "europe" to "europe",
            "eu" to "europe",
            "eur" to "europe",
            "e" to "europe",
            "pal" to "europe",
            "uk" to "europe",
            "germany" to "europe",
            "france" to "europe",
            "spain" to "europe",
            "italy" to "europe",
            "g" to "europe",
            "f" to "europe",
            "s" to "europe",
            "i" to "europe",
            "japan" to "japan",
            "jp" to "japan",
            "jpn" to "japan",
            "j" to "japan",
            "ntsc-j" to "japan",
            "korea" to "korea",
            "k" to "korea",
            "asia" to "asia",
            "china" to "china",
            "brazil" to "brazil",
            "australia" to "europe",
            "world" to WORLD,
        )
}
