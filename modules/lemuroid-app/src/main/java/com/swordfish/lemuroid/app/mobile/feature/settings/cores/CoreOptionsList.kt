package com.swordfish.lemuroid.app.mobile.feature.settings.cores

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.alorma.compose.settings.storage.base.SettingValueState
import android.content.Context
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.settings.SettingsManager
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.app.shared.coreoptions.CoreOptionsPreferenceHelper
import com.swordfish.lemuroid.app.shared.coreoptions.DSUsername
import com.swordfish.lemuroid.app.shared.coreoptions.LemuroidCoreOption
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsList
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSwitch
import com.swordfish.lemuroid.app.utils.android.settings.booleanPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.indexPreferenceState
import com.swordfish.lemuroid.lib.core.CoreVariablesManager
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper

/**
 * Lemuroid-S: a core's settings, in sections (a line between them), then "Reset to defaults".
 * Holding a setting offers to reset it. The defaults are Lemuroid-S's ([lemuroidDefaults]), else
 * the core's own. Used by the in-game menu and by Settings > Core settings.
 */
@Composable
fun CoreOptionsList(
    coreID: CoreID,
    options: List<LemuroidCoreOption>,
    lemuroidDefaults: Map<String, String>,
) {
    val context = LocalContext.current
    // Bumped by "Reset to defaults": every setting then goes back to its default.
    var resetAll by remember { mutableIntStateOf(0) }
    var confirmResetAll by rememberSaveable { mutableStateOf(false) }

    val sections = remember(options) { options.groupBy { it.getSection() }.toSortedMap().values.toList() }
    sections.forEachIndexed { index, section ->
        if (index > 0) SectionDivider()
        section.forEach { CoreOptionRow(coreID, it, lemuroidDefaults, resetAll) }
    }
    if (coreID == CoreID.MELONDS) {
        if (sections.isNotEmpty()) SectionDivider()
        DSUsernameRow(resetAll)
    }

    SectionDivider()
    LemuroidSettingsMenuLink(
        title = { Text(text = stringResource(R.string.core_settings_reset_all)) },
        onClick = { confirmResetAll = true },
    )

    if (confirmResetAll) {
        ResetDialog(
            message = context.getString(R.string.core_settings_reset_all_message, coreID.coreDisplayName),
            onDismiss = { confirmResetAll = false },
            onConfirm = {
                confirmResetAll = false
                resetAll++
            },
        )
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
}

@Composable
private fun CoreOptionRow(
    coreID: CoreID,
    option: LemuroidCoreOption,
    lemuroidDefaults: Map<String, String>,
    resetAll: Int,
) {
    val context = LocalContext.current
    val key = CoreVariablesManager.computeSharedPreferenceKey(option.getKey(), coreID.coreName)
    val default = remember(option, lemuroidDefaults) { option.getDefaultValue(lemuroidDefaults) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    // Systems whose video filter is made for the native resolution, once it's raised.
    var filterSystems by remember { mutableStateOf<List<GameSystem>>(emptyList()) }

    val state: SettingValueState<*>
    val description = remember(option) { option.getDescription(context) }
    // A setting with a description (a warning) is a list, so it's read before choosing.
    if (description == null && option.getEntriesValues().toSet() == CoreOptionsPreferenceHelper.BOOLEAN_SET) {
        val booleanState = booleanPreferenceState(key, default == "enabled")
        state = booleanState
        LemuroidSettingsSwitch(
            state = booleanState,
            title = { Text(text = option.getDisplayName(context)) },
            onLongClick = { confirmReset = true },
        )
    } else {
        val indexState = indexPreferenceState(key, default, option.getEntriesValues())
        state = indexState
        LemuroidSettingsList(
            title = { Text(text = option.getDisplayName(context)) },
            items = option.getEntries(context),
            state = indexState,
            subtitle = description?.let { { Text(text = it) } },
            onLongClick = { confirmReset = true },
            onItemSelected = { index, _ ->
                if (option.raisesResolution() && index > 0) {
                    filterSystems = ResolutionFilter.systemsToAsk(context, coreID)
                }
            },
        )
    }

    if (filterSystems.isNotEmpty()) {
        ResolutionFilterDialog(filterSystems) { filterSystems = emptyList() }
    }

    val reset = {
        state.reset()
        // A per-game option has no single default: without a choice, each game keeps its own.
        if (option.isPerGame()) {
            SharedPreferencesHelper.getSharedPreferences(context).edit { remove(key) }
        }
    }

    LaunchedEffect(resetAll) {
        if (resetAll > 0) reset()
    }

    if (confirmReset) {
        ResetDialog(
            message = stringResource(R.string.core_settings_reset_one_message),
            onDismiss = { confirmReset = false },
            onConfirm = {
                confirmReset = false
                reset()
            },
        )
    }
}

/**
 * Lemuroid-S: the video filters Auto (CRT or LCD effects) and HD (a pixel-art upscaler) are made
 * for the native resolution. When it's raised, the user picks Smooth or Sharp instead.
 */
private object ResolutionFilter {
    private val NATIVE_FILTERS = setOf("auto", SettingsManager.HD_FILTER)

    fun systemsToAsk(
        context: Context,
        coreID: CoreID,
    ): List<GameSystem> {
        val preferences = SharedPreferencesHelper.getSharedPreferences(context)
        val general =
            preferences.getString(context.getString(R.string.pref_key_shader_filter), SettingsManager.DEFAULT_SHADER_FILTER)
        return GameSystem.all()
            .filter { system -> system.systemCoreConfigs.any { it.coreID == coreID } }
            .filter { system ->
                val own =
                    preferences.getString(
                        SettingsManager.screenFilterSystemKey(context, system.id.dbname),
                        SettingsManager.SYSTEM_DEFAULT,
                    )
                (if (own == SettingsManager.SYSTEM_DEFAULT) general else own) in NATIVE_FILTERS
            }
    }

    fun set(
        context: Context,
        systems: List<GameSystem>,
        filter: String,
    ) {
        SharedPreferencesHelper.getSharedPreferences(context).edit {
            systems.forEach { putString(SettingsManager.screenFilterSystemKey(context, it.id.dbname), filter) }
        }
    }
}

@Composable
private fun ResolutionFilterDialog(
    systems: List<GameSystem>,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val names = systems.joinToString(", ") { context.getString(it.shortTitleResId) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(text = stringResource(R.string.display_filter)) },
        text = { Text(text = stringResource(R.string.video_filter_resolution_message, names)) },
        confirmButton = {
            TextButton(onClick = {
                ResolutionFilter.set(context, systems, "smooth")
                onDone()
            }) { Text(text = stringResource(R.string.shader_filter_names_smooth)) }
        },
        dismissButton = {
            TextButton(onClick = {
                ResolutionFilter.set(context, systems, "sharp")
                onDone()
            }) { Text(text = stringResource(R.string.shader_filter_names_sharp)) }
        },
    )
}

@Composable
private fun DSUsernameRow(resetAll: Int) {
    val context = LocalContext.current
    var username by remember { mutableStateOf(DSUsername.get(context)) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(resetAll) {
        if (resetAll > 0) {
            DSUsername.set(context, "")
            username = ""
        }
    }

    LemuroidSettingsMenuLink(
        title = { Text(text = stringResource(R.string.core_settings_ds_username)) },
        subtitle = { Text(text = username.ifEmpty { stringResource(R.string.core_settings_ds_username_none) }) },
        onLongClick = { confirmReset = true },
        onClick = { editing = true },
    )

    if (editing) {
        var text by rememberSaveable { mutableStateOf(username) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(text = stringResource(R.string.core_settings_ds_username)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(DSUsername.MAX_LENGTH) },
                    singleLine = true,
                    supportingText = { Text(text = stringResource(R.string.core_settings_ds_username_description)) },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    DSUsername.set(context, text)
                    username = DSUsername.get(context)
                    editing = false
                }) { Text(text = stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text(text = stringResource(R.string.cancel)) }
            },
        )
    }

    if (confirmReset) {
        ResetDialog(
            message = stringResource(R.string.core_settings_reset_one_message),
            onDismiss = { confirmReset = false },
            onConfirm = {
                confirmReset = false
                DSUsername.set(context, "")
                username = ""
            },
        )
    }
}

@Composable
private fun ResetDialog(
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(text = stringResource(R.string.core_settings_reset)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.cancel)) }
        },
    )
}
