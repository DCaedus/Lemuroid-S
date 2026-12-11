package com.swordfish.lemuroid.app.shared.coreoptions

import android.content.Context
import android.util.Base64
import com.swordfish.lemuroid.lib.core.CoreVariable
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import com.swordfish.libretrodroid.Variable
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

/**
 * Lemuroid-S: a core only tells its settings (and their possible values) while it runs. They're kept
 * here when a game starts, so Settings > Core settings can show them without running the core.
 * Until a core has run, they come from assets/core_options_snapshot.json: the values and defaults
 * of the settings Lemuroid-S shows, taken from each core's source.
 */
object CoreOptionsCache {
    private const val KEY_PREFIX = "core_options_cache_"
    private const val SNAPSHOT_ASSET = "core_options_snapshot.json"

    fun save(
        context: Context,
        config: SystemCoreConfig,
        variables: Array<Variable>,
    ) {
        val coreOptions = variables.mapNotNull { runCatching { CoreOption.fromLibretroDroidVariable(it) }.getOrNull() }
        val options =
            (config.exposedSettings + config.exposedAdvancedSettings).mapNotNull { setting ->
                coreOptions.firstOrNull { setting.matches(it.variable.key) }?.let { LemuroidCoreOption(setting, it) }
            }
        if (options.isEmpty()) return

        // Systems sharing a core can expose different settings: keep them all.
        val merged = LinkedHashMap<String, LemuroidCoreOption>()
        loadCached(context, config.coreID).forEach { merged[it.getKey()] = it }
        options.forEach { merged[it.getKey()] = it }

        val bytes =
            ByteArrayOutputStream().also {
                ObjectOutputStream(it).use { out -> out.writeObject(ArrayList(merged.values)) }
            }
        SharedPreferencesHelper
            .getSharedPreferences(context)
            .edit()
            .putString(KEY_PREFIX + config.coreID.coreName, Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP))
            .apply()
    }

    /** The core's settings as it last told them, or else from the bundled snapshot. */
    fun load(
        context: Context,
        coreID: CoreID,
    ): List<LemuroidCoreOption> {
        // The snapshot fills in settings no game has told yet (consoles sharing a core show
        // different ones), in the snapshot's order.
        val merged = LinkedHashMap<String, LemuroidCoreOption>()
        loadSnapshot(context, coreID).forEach { merged[it.getKey()] = it }
        loadCached(context, coreID).forEach { merged[it.getKey()] = it }
        return merged.values.toList()
    }

    private fun loadSnapshot(
        context: Context,
        coreID: CoreID,
    ): List<LemuroidCoreOption> {
        val options =
            runCatching {
                val json =
                    context.assets
                        .open(SNAPSHOT_ASSET)
                        .bufferedReader()
                        .use { it.readText() }
                JSONObject(json).optJSONObject(coreID.name)
            }.getOrNull() ?: return emptyList()
        val configs =
            GameSystem
                .all()
                .flatMap { it.systemCoreConfigs }
                .filter { it.coreID == coreID }
        val overrides = configs.flatMap { it.defaultSettings }.associate { it.key to it.value }
        return configs
            .flatMap { it.exposedSettings + it.exposedAdvancedSettings }
            .distinctBy { it.key }
            .mapNotNull { setting ->
                val option = options.optJSONObject(setting.key) ?: return@mapNotNull null
                val array = option.getJSONArray("values")
                val values = (0 until array.length()).map { array.getString(it) }
                val default = overrides[setting.key]?.takeIf { it in values } ?: option.getString("default")
                LemuroidCoreOption(
                    setting,
                    CoreOption(CoreVariable(setting.key, default), setting.key, values, option.getString("default")),
                )
            }
    }

    /**
     * Lemuroid-S: the values Lemuroid-S sets for [coreID]'s options (over the core's own defaults);
     * [preferred]'s first, then those of the other consoles using the core.
     */
    fun lemuroidDefaults(
        coreID: CoreID,
        preferred: SystemCoreConfig? = null,
    ): Map<String, String> {
        val others =
            GameSystem
                .all()
                .flatMap { it.systemCoreConfigs }
                .filter { it.coreID == coreID }
                .flatMap { it.defaultSettings }
        return (others + preferred?.defaultSettings.orEmpty()).associate { it.key to it.value }
    }

    @Suppress("UNCHECKED_CAST")
    private fun loadCached(
        context: Context,
        coreID: CoreID,
    ): List<LemuroidCoreOption> {
        val encoded =
            SharedPreferencesHelper.getSharedPreferences(context).getString(KEY_PREFIX + coreID.coreName, null)
                ?: return emptyList()
        val cached =
            runCatching {
                ObjectInputStream(ByteArrayInputStream(Base64.decode(encoded, Base64.NO_WRAP))).use {
                    it.readObject() as List<LemuroidCoreOption>
                }
            }.getOrDefault(emptyList())
        // Only the core's values are kept from the cache: names and values come from this version's
        // settings (string IDs change between versions), and settings no longer shown are dropped.
        val settings =
            GameSystem
                .all()
                .flatMap { it.systemCoreConfigs }
                .filter { it.coreID == coreID }
                .flatMap { it.exposedSettings + it.exposedAdvancedSettings }
                .associateBy { it.key }
        return cached.mapNotNull { option -> settings[option.getKey()]?.let { option.withSetting(it) } }
    }
}
