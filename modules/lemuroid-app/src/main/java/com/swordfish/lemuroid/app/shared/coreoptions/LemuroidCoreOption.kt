package com.swordfish.lemuroid.app.shared.coreoptions

import android.content.Context
import com.swordfish.lemuroid.lib.library.ExposedSetting
import java.io.Serializable

data class LemuroidCoreOption(
    private val exposedSetting: ExposedSetting,
    private val coreOption: CoreOption,
) : Serializable {
    fun getKey(): String {
        return exposedSetting.key
    }

    fun getDisplayName(context: Context): String {
        return context.getString(exposedSetting.titleId)
    }

    fun getEntries(context: Context): List<String> {
        if (exposedSetting.values.isEmpty()) {
            return offeredCoreValues().map { value -> value.replaceFirstChar { it.uppercaseChar() } }
        }

        return getCorrectExposedSettings().map { context.getString(it.titleId) }
    }

    fun getEntriesValues(): List<String> {
        if (exposedSetting.values.isEmpty()) {
            return offeredCoreValues()
        }

        return getCorrectExposedSettings().map { it.key }
    }

    fun getCurrentValue(): String {
        return coreOption.variable.value
    }

    /** Lemuroid-S: the core's values, without percentages above [ExposedSetting.maxPercent]. */
    private fun offeredCoreValues(): List<String> {
        val max = exposedSetting.maxPercent ?: return coreOption.optionValues
        return coreOption.optionValues.filter { value ->
            value.removeSuffix("%").trim().toIntOrNull()?.let { it <= max } ?: true
        }
    }

    /** Lemuroid-S: shown with the choices (e.g. a warning), if any. */
    fun getDescription(context: Context): String? = exposedSetting.descriptionId?.let { context.getString(it) }

    /** Lemuroid-S: groups settings in the menus. */
    fun getSection(): Int = exposedSetting.section

    /** Lemuroid-S: a per-game option (named after the game by the core), see [ExposedSetting.GAME]. */
    fun isPerGame(): Boolean = exposedSetting.isPerGame

    /**
     * Lemuroid-S: the value a reset goes back to: the one Lemuroid-S sets ([lemuroidDefaults]),
     * otherwise the core's own default.
     */
    fun getDefaultValue(lemuroidDefaults: Map<String, String>): String {
        val values = getEntriesValues()
        return lemuroidDefaults[getKey()]?.takeIf { it in values }
            ?: coreOption.coreDefault?.takeIf { it in values }
            ?: values.first()
    }

    fun getCurrentIndex(): Int {
        return maxOf(getEntriesValues().indexOf(getCurrentValue()), 0)
    }

    private fun getCorrectExposedSettings(): List<ExposedSetting.Value> {
        return exposedSetting.values
            .filter { it.key in coreOption.optionValues }
    }
}
