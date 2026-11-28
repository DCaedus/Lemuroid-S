package com.swordfish.lemuroid.app.mobile.feature.gamemenu

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.remember
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.alorma.compose.settings.storage.memory.rememberMemoryBooleanSettingState
import com.alorma.compose.settings.storage.memory.rememberMemoryIntSettingState
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.tilt.TiltConfigurationMenuEntry
import com.swordfish.lemuroid.app.mobile.feature.settings.SettingsManager
import com.swordfish.lemuroid.app.shared.GameMenuContract
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsList
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSwitch
import com.swordfish.lemuroid.app.utils.android.settings.booleanPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.indexPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.intPreferenceState
import com.swordfish.lemuroid.app.utils.android.stringListResource
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import kotlin.reflect.KFunction1

@Composable
fun GameMenuHomeScreen(
    navController: NavController,
    gameMenuRequest: GameMenuActivity.GameMenuRequest,
    onResult: KFunction1<Intent.() -> Unit, Unit>,
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        // Lemuroid-S: grouped as the game (save, load, disk, restart, quit), play (sound, speed), the
        // picture, controls, then the core's own settings.
        if (gameMenuRequest.coreConfig.statesSupported) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.game_menu_save)) },
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_save),
                        contentDescription = stringResource(id = R.string.game_menu_save),
                    )
                },
                onClick = { navController.navigateToRoute(GameMenuRoute.SAVE) },
            )

            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.game_menu_load)) },
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_load),
                        contentDescription = stringResource(id = R.string.game_menu_load),
                    )
                },
                onClick = { navController.navigateToRoute(GameMenuRoute.LOAD) },
            )
        }

        if (gameMenuRequest.numDisks > 1) {
            LemuroidSettingsList(
                title = { Text(text = stringResource(id = R.string.game_menu_change_disk_button)) },
                items = (1..gameMenuRequest.numDisks).map { stringResource(R.string.game_menu_change_disk_disk, it) },
                useSelectedValueAsSubtitle = false,
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_disk),
                        contentDescription = stringResource(id = R.string.game_menu_change_disk_button),
                    )
                },
                state = rememberMemoryIntSettingState(gameMenuRequest.currentDisk),
                onItemSelected = { index, _ ->
                    onResult { putExtra(GameMenuContract.RESULT_CHANGE_DISK, index) }
                },
            )
        }

        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.game_menu_restart)) },
            icon = {
                Icon(
                    painterResource(R.drawable.ic_menu_restart),
                    contentDescription = stringResource(id = R.string.game_menu_restart),
                )
            },
            onClick = {
                onResult { putExtra(GameMenuContract.RESULT_RESET, true) }
            },
        )

        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.game_menu_quit)) },
            icon = {
                Icon(
                    painterResource(R.drawable.ic_menu_quit),
                    contentDescription = stringResource(id = R.string.game_menu_quit),
                )
            },
            onClick = {
                onResult { putExtra(GameMenuContract.RESULT_QUIT, true) }
            },
        )

        MenuGroupDivider()

        LemuroidSettingsSwitch(
            title = { Text(text = stringResource(id = R.string.game_menu_mute_audio)) },
            icon = {
                Icon(
                    painterResource(R.drawable.ic_menu_mute),
                    contentDescription = stringResource(id = R.string.game_menu_mute_audio),
                )
            },
            state = rememberMemoryBooleanSettingState(!gameMenuRequest.audioEnabled),
            onCheckedChange = {
                onResult { putExtra(GameMenuContract.RESULT_ENABLE_AUDIO, !it) }
            },
        )

        if (gameMenuRequest.fastForwardSupported) {
            LemuroidSettingsSwitch(
                title = { Text(text = stringResource(id = R.string.game_menu_fast_forward)) },
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_fast_forward),
                        contentDescription = stringResource(id = R.string.game_menu_fast_forward),
                    )
                },
                state = rememberMemoryBooleanSettingState(gameMenuRequest.fastForwardEnabled),
                onCheckedChange = {
                    onResult { putExtra(GameMenuContract.RESULT_ENABLE_FAST_FORWARD, it) }
                },
            )

            // Picking a speed saves it as the default (same setting as in the main Settings)
            // and turns fast-forward on at that speed.
            val context = LocalContext.current
            val speedKey = stringResource(id = R.string.pref_key_fast_forward_speed)
            val speedValues = stringListResource(R.array.pref_key_fast_forward_speed_values)
            LemuroidSettingsList(
                title = { Text(text = stringResource(id = R.string.game_menu_fast_forward_speed)) },
                items = stringListResource(R.array.pref_key_fast_forward_speed_display_names),
                // Lemuroid-S: no value next to the title: rows stay aligned and leave room for it.
                useSelectedValueAsSubtitle = false,
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_fast_forward),
                        contentDescription = stringResource(id = R.string.game_menu_fast_forward_speed),
                    )
                },
                state =
                    indexPreferenceState(
                        speedKey,
                        SettingsManager.DEFAULT_FAST_FORWARD_SPEED,
                        speedValues,
                    ),
                onItemSelected = { index, _ ->
                    // Save right away: the menu closes immediately after this.
                    SharedPreferencesHelper.getSharedPreferences(context).edit()
                        .putString(speedKey, speedValues[index])
                        .apply()
                    onResult { putExtra(GameMenuContract.RESULT_ENABLE_FAST_FORWARD, true) }
                },
            )
        }

        MenuGroupDivider()

        // Video filter, applied right away. Lemuroid-S: it's this system's own choice (the same one as
        // Settings > Video filter per system); "Default" follows the general Video filter setting.
        val filterContext = LocalContext.current
        val systemFilterKey = SettingsManager.screenFilterSystemKey(filterContext, gameMenuRequest.game.systemId)
        val filterValues = stringListResource(R.array.pref_key_shader_filter_values)
        val filterNames = stringListResource(R.array.pref_key_shader_filter_display_names)
        val globalFilterState =
            indexPreferenceState(R.string.pref_key_shader_filter, SettingsManager.DEFAULT_SHADER_FILTER, filterValues)
        val globalFilterName = filterNames.getOrElse(globalFilterState.value) { filterNames.first() }
        val systemValues = listOf(SettingsManager.SYSTEM_DEFAULT) + filterValues
        val systemNames = listOf(stringResource(R.string.artwork_type_names_default, globalFilterName)) + filterNames
        val filterState = indexPreferenceState(systemFilterKey, SettingsManager.SYSTEM_DEFAULT, systemValues)
        val effectiveFilter =
            systemValues.getOrNull(filterState.value)
                ?.takeIf { it != SettingsManager.SYSTEM_DEFAULT }
                ?: filterValues.getOrNull(globalFilterState.value)
        val hdQualityKey = stringResource(id = R.string.pref_key_hd_mode_quality)
        LemuroidSettingsList(
            title = { Text(text = stringResource(id = R.string.display_filter)) },
            items = systemNames,
            useSelectedValueAsSubtitle = false,
            icon = {
                Icon(
                    painterResource(R.drawable.ic_menu_image),
                    contentDescription = stringResource(id = R.string.display_filter),
                )
            },
            state = filterState,
            onItemSelected = { index, _ ->
                // Save right away: the menu closes immediately after this.
                SharedPreferencesHelper.getSharedPreferences(filterContext).edit()
                    .putString(systemFilterKey, systemValues[index])
                    .apply()
                onResult { putExtra(GameMenuContract.RESULT_SHADER_CHANGED, true) }
            },
        )

        // HD mode quality (same setting as in Settings), usable while HD mode is the filter; its
        // choices open as a page like the other settings.
        LemuroidSettingsList(
            enabled = effectiveFilter == SettingsManager.HD_FILTER,
            state = intPreferenceState(hdQualityKey, SettingsManager.DEFAULT_HD_MODE_QUALITY),
            title = { Text(text = stringResource(R.string.settings_title_hd_quality)) },
            items =
                listOf(
                    stringResource(R.string.settings_hd_quality_low),
                    stringResource(R.string.settings_hd_quality_mid),
                    stringResource(R.string.settings_hd_quality_high),
                ),
            useSelectedValueAsSubtitle = false,
            icon = {
                Icon(
                    imageVector = Icons.Filled.HighQuality,
                    contentDescription = stringResource(R.string.settings_title_hd_quality),
                )
            },
            onItemSelected = { _, _ -> onResult { putExtra(GameMenuContract.RESULT_SHADER_CHANGED, true) } },
        )

        // Screen orientation for all games; portrait/landscape work even with auto-rotate locked.
        val orientationContext = LocalContext.current
        val orientationKey = stringResource(id = R.string.pref_key_game_orientation)
        val orientationValues = stringListResource(R.array.pref_key_game_orientation_values)
        LemuroidSettingsList(
            title = { Text(text = stringResource(id = R.string.game_menu_orientation)) },
            items = stringListResource(R.array.pref_key_game_orientation_display_names),
            // Lemuroid-S: no value under/next to the title, which doesn't fit the one-line menu row.
            useSelectedValueAsSubtitle = false,
            icon = {
                Icon(
                    imageVector = Icons.Filled.ScreenRotation,
                    contentDescription = stringResource(id = R.string.game_menu_orientation),
                )
            },
            state = indexPreferenceState(orientationKey, orientationValues.first(), orientationValues),
            onItemSelected = { index, _ ->
                SharedPreferencesHelper.getSharedPreferences(orientationContext).edit()
                    .putString(orientationKey, orientationValues[index])
                    .apply()
                onResult { putExtra(GameMenuContract.RESULT_ORIENTATION_CHANGED, true) }
            },
        )

        MenuGroupDivider()

        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.game_menu_edit_touch_controls)) },
            icon = {
                Icon(
                    painterResource(R.drawable.ic_menu_controls),
                    contentDescription = stringResource(id = R.string.game_menu_edit_touch_controls),
                )
            },
            onClick = {
                onResult { putExtra(GameMenuContract.RESULT_EDIT_TOUCH_CONTROLS, true) }
            },
        )

        if (gameMenuRequest.allTiltConfigurations.isNotEmpty()) {
            val tiltConfigurationEntries =
                gameMenuRequest.allTiltConfigurations
                    .map { TiltConfigurationMenuEntry.fromTiltConfiguration(it) }

            val selectedIndex =
                gameMenuRequest.allTiltConfigurations
                    .indexOf(gameMenuRequest.currentTiltConfiguration)

            LemuroidSettingsList(
                title = { Text(text = stringResource(id = R.string.game_menu_tilt_sensor)) },
                items = tiltConfigurationEntries.map { stringResource(it.descriptionId) },
                useSelectedValueAsSubtitle = false,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = stringResource(id = R.string.game_menu_tilt_sensor),
                    )
                },
                state = rememberMemoryIntSettingState(selectedIndex),
                onItemSelected = { index, _ ->
                    onResult {
                        putExtra(
                            GameMenuContract.RESULT_CHANGE_TILT_CONFIG,
                            tiltConfigurationEntries[index].configuration,
                        )
                    }
                },
            )
        }

        if (gameMenuRequest.advancedCoreOptions.isNotEmpty() || gameMenuRequest.coreOptions.isNotEmpty()) {
            MenuGroupDivider()
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_core_settings)) },
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_menu_settings),
                        contentDescription = stringResource(id = R.string.settings_title_core_settings),
                    )
                },
                onClick = { navController.navigateToRoute(GameMenuRoute.OPTIONS) },
            )
        }
    }
}

/** Lemuroid-S: a thin line between the menu's groups. */
@Composable
private fun MenuGroupDivider() {
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
}
