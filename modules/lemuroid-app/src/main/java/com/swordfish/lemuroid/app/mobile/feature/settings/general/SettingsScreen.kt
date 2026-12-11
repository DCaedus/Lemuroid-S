package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.main.AppUpdateRequests
import com.swordfish.lemuroid.app.mobile.feature.main.FirstLaunchSetup
import com.swordfish.lemuroid.app.mobile.feature.main.MainRoute
import com.swordfish.lemuroid.app.mobile.feature.main.navigateToRoute
import com.swordfish.lemuroid.app.mobile.feature.settings.SettingsManager
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.APP_COLOR_DEFAULT
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.APP_COLOR_PRESETS
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.APP_COLOR_WALLPAPER
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.APP_COLOR_WALLPAPER_VIVID
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LocalDarkTheme
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.THEME_SYSTEM
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.WarningBox
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.appColorScheme
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.defaultAppColor
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.rememberIsTV
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.wallpaperColorsSupported
import com.swordfish.lemuroid.app.shared.covers.ArtworkType
import com.swordfish.lemuroid.app.shared.library.DownloadSettings
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.app.shared.settings.OrientationSettings
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidCardSettingsGroup
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsList
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsPage
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSlider
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsSwitch
import com.swordfish.lemuroid.app.utils.android.settings.booleanPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.indexPreferenceState
import com.swordfish.lemuroid.app.utils.android.settings.intPreferenceState
import com.swordfish.lemuroid.app.utils.android.stringListResource
import com.swordfish.lemuroid.ext.feature.update.AppUpdater
import com.swordfish.lemuroid.lib.storage.MainFolder

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel,
    navController: NavController,
) {
    val context = LocalContext.current
    val state =
        viewModel.uiState
            .collectAsState(SettingsViewModel.State())
            .value

    val scanInProgress =
        viewModel.directoryScanInProgress
            .collectAsState(false)
            .value

    val indexingInProgress =
        viewModel.indexingInProgress
            .collectAsState(false)
            .value

    LemuroidSettingsPage(modifier = modifier) {
        RomsSettings(
            state = state,
            indexingInProgress = indexingInProgress,
            scanInProgress = scanInProgress,
        )
        InterfaceSettings()
        ArtworkSettings(navController = navController)
        DisplaySettings(navController)
        SoundSettings()
        InputSettings(navController = navController)
        FastForwardSettings(navController)
        SavesSettings(isSaveSyncSupported = state.isSaveSyncSupported, navController = navController)
        DownloadsSettings(navController)
        EmulationSettings(
            indexingInProgress = indexingInProgress,
            navController = navController,
        )
        MiscSettings(navController = navController)
    }
}

/** Lemuroid-S: the emulator cores: their settings and BIOS files. */
@Composable
private fun EmulationSettings(
    indexingInProgress: Boolean,
    navController: NavController,
) {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_emulation)) },
    ) {
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_display_bios_info)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_display_bios_info))
            },
            enabled = !indexingInProgress,
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_BIOS) },
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_core_settings)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_core_settings)) },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_CORES) },
        )
    }
}

/** Lemuroid-S: downloading cores and covers, Data saver and app updates. */
@Composable
private fun DownloadsSettings(navController: NavController) {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_downloads)) },
    ) {
        DownloadsSetting(navController)
        val context = LocalContext.current
        LemuroidSettingsSwitch(
            state = booleanPreferenceState(DownloadSettings.PREF_WIFI_ONLY, DownloadSettings.DEFAULT_WIFI_ONLY),
            title = { Text(text = stringResource(id = R.string.settings_title_downloads_wifi_only)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_downloads_wifi_only)) },
            onCheckedChange = {
                // A core download waiting for Wi-Fi is scheduled again with the new choice.
                LibraryIndexScheduler.cancelCoreUpdate(context.applicationContext)
                LibraryIndexScheduler.scheduleCoreUpdate(context.applicationContext)
            },
        )
        // Lemuroid-S: GitHub version only (Google Play updates the app itself).
        val updater = remember { AppUpdater(context.applicationContext) }
        if (updater.isSupported) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_check_updates)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_check_updates)) },
                onClick = { AppUpdateRequests.manualCheck.tryEmit(Unit) },
            )
            LemuroidSettingsList(
                state =
                    indexPreferenceState(
                        AppUpdater.PREF_FREQUENCY,
                        AppUpdater.DEFAULT_FREQUENCY,
                        stringListResource(R.array.pref_key_update_frequency_values),
                    ),
                title = { Text(text = stringResource(id = R.string.settings_title_update_frequency)) },
                items = stringListResource(R.array.pref_key_update_frequency_display_names),
            )
        }
    }
}

@Composable
private fun MiscSettings(navController: NavController) {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_misc)) },
    ) {
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_advanced_settings)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_advanced_settings))
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_ADVANCED) },
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_about)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_about)) },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_ABOUT) },
        )
    }
}

@Composable
private fun FastForwardSettings(navController: NavController) {
    val audioModeValues = stringListResource(R.array.pref_key_fast_forward_audio_values)
    val audioMode =
        indexPreferenceState(
            R.string.pref_key_fast_forward_audio,
            SettingsManager.DEFAULT_FAST_FORWARD_AUDIO,
            audioModeValues,
        )
    val volume =
        intPreferenceState(
            key = stringResource(id = R.string.pref_key_fast_forward_volume),
            default = SettingsManager.DEFAULT_FAST_FORWARD_VOLUME_STEPS,
        )
    val isLowerVolumeMode = audioModeValues.getOrNull(audioMode.value) == SettingsManager.FAST_FORWARD_AUDIO_LOWER

    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_fast_forward)) },
    ) {
        LemuroidSettingsList(
            state =
                indexPreferenceState(
                    R.string.pref_key_fast_forward_speed,
                    SettingsManager.DEFAULT_FAST_FORWARD_SPEED,
                    stringListResource(R.array.pref_key_fast_forward_speed_values),
                ),
            title = { Text(text = stringResource(id = R.string.settings_title_fast_forward_speed)) },
            items = stringListResource(R.array.pref_key_fast_forward_speed_display_names),
        )
        LemuroidSettingsList(
            state = audioMode,
            title = { Text(text = stringResource(id = R.string.settings_title_fast_forward_audio)) },
            items = stringListResource(R.array.pref_key_fast_forward_audio_display_names),
        )
        if (isLowerVolumeMode) {
            LemuroidSettingsSlider(
                enabled = true,
                state = volume,
                steps = 9,
                valueRange = 0f..10f,
                title = { Text(text = stringResource(R.string.settings_title_fast_forward_volume)) },
                subtitle = {
                    Text(text = stringResource(R.string.settings_description_fast_forward_volume, volume.value * 10))
                },
            )
        }
        // The on-screen button: TVs have no touch controls.
        if (rememberIsTV()) return@LemuroidCardSettingsGroup
        LemuroidSettingsSwitch(
            state = booleanPreferenceState(R.string.pref_key_fast_forward_button, true),
            title = { Text(text = stringResource(id = R.string.settings_title_fast_forward_button)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_fast_forward_button)) },
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_fast_forward_button_per_system)) },
            subtitle = {
                Text(
                    text = stringResource(id = R.string.settings_description_fast_forward_button_per_system),
                )
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_FAST_FORWARD_BUTTON) },
        )
    }
}

/** Lemuroid-S: autosave, importing and syncing saves. */
@Composable
private fun SavesSettings(
    isSaveSyncSupported: Boolean,
    navController: NavController,
) {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_saves)) },
    ) {
        var showAutosaveWarning by remember { mutableStateOf(false) }
        LemuroidSettingsSwitch(
            state = booleanPreferenceState(R.string.pref_key_autosave, true),
            title = { Text(text = stringResource(id = R.string.settings_title_enable_autosave)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_enable_autosave)) },
            onCheckedChange = { if (it) showAutosaveWarning = true },
        )
        if (showAutosaveWarning) {
            AutosaveWarningDialog(onDismiss = { showAutosaveWarning = false })
        }
        LemuroidSettingsList(
            state =
                indexPreferenceState(
                    R.string.pref_key_periodic_autosave_minutes,
                    "30",
                    stringListResource(R.array.pref_key_periodic_autosave_values),
                ),
            title = { Text(text = stringResource(id = R.string.settings_title_periodic_autosave)) },
            items = stringListResource(R.array.pref_key_periodic_autosave_display_names),
        )
        var showImportConfirmation by remember { mutableStateOf(false) }
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_import_saves)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_import_saves)) },
            onClick = { showImportConfirmation = true },
        )
        ImportSavesDialog(
            show = showImportConfirmation,
            onDismiss = { showImportConfirmation = false },
        )
        if (isSaveSyncSupported) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_save_sync)) },
                subtitle = {
                    Text(text = stringResource(id = R.string.settings_description_save_sync))
                },
                onClick = { navController.navigateToRoute(MainRoute.SETTINGS_SAVE_SYNC) },
            )
        }
    }
}

@Composable
private fun ArtworkSettings(navController: NavController) {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_artwork)) },
    ) {
        ArtworkTypeSetting()
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_artwork_per_system)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_artwork_per_system)) },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_ARTWORK) },
        )
        ImportRetroArchCoversSetting()
    }
}

@Composable
internal fun ArtworkTypeSetting() {
    LemuroidSettingsList(
        state =
            indexPreferenceState(
                R.string.pref_key_artwork_type,
                ArtworkType.DEFAULT.prefValue,
                stringListResource(R.array.pref_key_artwork_type_values),
            ),
        title = { Text(text = stringResource(id = R.string.settings_title_artwork_type)) },
        items = stringListResource(R.array.pref_key_artwork_type_display_names),
    )
}

@Composable
private fun InputSettings(navController: NavController) {
    // Lemuroid-S: TVs have no touch controls, vibration or tilt sensor.
    val isTV = rememberIsTV()
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_input)) },
    ) {
        if (!isTV) {
            LemuroidSettingsList(
                state =
                    indexPreferenceState(
                        R.string.pref_key_haptic_feedback_mode,
                        "press",
                        stringListResource(R.array.pref_key_haptic_feedback_mode_values),
                    ),
                title = {
                    Text(text = stringResource(id = R.string.settings_title_enable_touch_feedback))
                },
                items = stringListResource(R.array.pref_key_haptic_feedback_mode_display_names),
            )
        }
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_gamepad_settings)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_gamepad_settings))
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_INPUT_DEVICES) },
        )
        // Lemuroid-S: moved here from Advanced settings.
        val rumbleEnabled = booleanPreferenceState(R.string.pref_key_enable_rumble, false)
        LemuroidSettingsSwitch(
            state = rumbleEnabled,
            title = { Text(text = stringResource(id = R.string.settings_title_enable_rumble)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_enable_rumble)) },
        )
        if (isTV) return@LemuroidCardSettingsGroup
        LemuroidSettingsSwitch(
            enabled = rumbleEnabled.value,
            state = booleanPreferenceState(R.string.pref_key_enable_device_rumble, false),
            title = { Text(text = stringResource(id = R.string.settings_title_enable_device_rumble)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_enable_device_rumble)) },
        )
        LemuroidSettingsSlider(
            state =
                intPreferenceState(
                    key = stringResource(id = R.string.pref_key_tilt_sensitivity_index),
                    default = 6,
                ),
            steps = 10,
            valueRange = 0f..10f,
            enabled = true,
            title = { Text(text = stringResource(R.string.settings_title_tilt_sensitivity)) },
        )
        LemuroidSettingsSwitch(
            state = booleanPreferenceState(R.string.pref_key_turbo_button, true),
            title = { Text(text = stringResource(id = R.string.settings_title_turbo_button)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_turbo_button)) },
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_turbo_button_per_system)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_turbo_button_per_system)) },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_TURBO_BUTTON) },
        )
    }
}

/** Lemuroid-S: the games' volume (the in-game menu's Volume changes the same setting). */
@Composable
private fun SoundSettings() {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_sound)) },
    ) {
        val volume =
            intPreferenceState(
                key = stringResource(id = R.string.pref_key_game_volume),
                default = SettingsManager.DEFAULT_GAME_VOLUME_STEPS,
            )
        LemuroidSettingsSlider(
            enabled = true,
            state = volume,
            steps = 9,
            valueRange = 0f..10f,
            title = { Text(text = stringResource(R.string.settings_title_volume)) },
            subtitle = {
                Text(text = stringResource(R.string.settings_description_fast_forward_volume, volume.value * 10))
            },
        )
    }
}

/** Lemuroid-S: how the app itself looks and opens. */
@Composable
private fun InterfaceSettings() {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_interface)) },
    ) {
        // Lemuroid-S: the TV interface has no portrait mode.
        val isTV = rememberIsTV()
        LemuroidSettingsList(
            state =
                indexPreferenceState(
                    R.string.pref_key_start_screen,
                    "home",
                    stringListResource(R.array.pref_key_start_screen_values),
                ),
            title = { Text(text = stringResource(id = R.string.settings_title_start_screen)) },
            items = stringListResource(R.array.pref_key_start_screen_display_names),
        )
        LemuroidSettingsSwitch(
            state = booleanPreferenceState(R.string.pref_key_open_last_game, false),
            title = { Text(text = stringResource(id = R.string.settings_title_open_last_game)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_open_last_game)) },
        )
        LemuroidSettingsList(
            state =
                indexPreferenceState(
                    R.string.pref_key_theme,
                    THEME_SYSTEM,
                    stringListResource(R.array.pref_key_theme_values),
                ),
            title = { Text(text = stringResource(id = R.string.settings_title_theme)) },
            items = stringListResource(R.array.pref_key_theme_display_names),
        )
        AppColorSetting()
        // Pure black only applies to the dark theme: greyed out while the app is light.
        LemuroidSettingsSwitch(
            enabled = LocalDarkTheme.current,
            state = booleanPreferenceState(R.string.pref_key_pure_black, false),
            title = { Text(text = stringResource(id = R.string.settings_title_pure_black)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_pure_black)) },
        )
        if (!isTV) {
            LemuroidSettingsSwitch(
                state = booleanPreferenceState(R.string.pref_key_menus_portrait, true),
                title = { Text(text = stringResource(id = R.string.settings_title_menus_portrait)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_menus_portrait)) },
            )
        }
        // Lemuroid-S: Android 13+ lets each app have its own language; this opens that page.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val context = LocalContext.current
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_language)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_language)) },
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APP_LOCALE_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            )
        }
    }
}

/**
 * Lemuroid-S: App color: Lemuroid-S's own, the wallpaper's (Android 12+), the wallpaper's more vivid,
 * or a fixed colour. Each choice shows a dot of its colour.
 */
@Composable
private fun AppColorSetting() {
    val context = LocalContext.current
    val dark = LocalDarkTheme.current
    val presetNames = stringListResource(R.array.app_color_preset_names)
    val entries =
        buildList {
            add(APP_COLOR_DEFAULT to stringResource(R.string.app_color_default))
            if (wallpaperColorsSupported()) {
                add(APP_COLOR_WALLPAPER to stringResource(R.string.app_color_wallpaper))
                add(APP_COLOR_WALLPAPER_VIVID to stringResource(R.string.app_color_wallpaper_vivid))
            }
            APP_COLOR_PRESETS.forEachIndexed { i, (value, _) -> add(value to presetNames[i]) }
        }
    val dots = remember(dark) { entries.map { (value, _) -> appColorScheme(context, value, dark).primary } }
    LemuroidSettingsList(
        state = indexPreferenceState(R.string.pref_key_app_color, defaultAppColor(context), entries.map { it.first }),
        title = { Text(text = stringResource(id = R.string.settings_title_app_color)) },
        items = entries.map { it.second },
        itemLeading = { index ->
            Box(modifier = Modifier.size(20.dp).background(dots[index], CircleShape))
        },
    )
}

/** How games are shown: display filter (HD mode included), position on screen. */
@Composable
private fun DisplaySettings(navController: NavController) {
    LemuroidCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_display)) },
    ) {
        val filterValues = stringListResource(R.array.pref_key_shader_filter_values).toList()
        val filter =
            indexPreferenceState(R.string.pref_key_shader_filter, SettingsManager.DEFAULT_SHADER_FILTER, filterValues)
        LemuroidSettingsList(
            state = filter,
            title = { Text(text = stringResource(id = R.string.display_filter)) },
            items = stringListResource(R.array.pref_key_shader_filter_display_names),
            // Lemuroid-S: the same warning as the per-console filters page.
            dialogHeader = { WarningBox(text = stringResource(R.string.video_filter_warning)) },
        )
        // The HD mode quality is used (and can be changed) while HD mode is the chosen filter.
        LemuroidSettingsSlider(
            enabled = filterValues.getOrNull(filter.value) == SettingsManager.HD_FILTER,
            state =
                intPreferenceState(
                    key = stringResource(id = R.string.pref_key_hd_mode_quality),
                    default = SettingsManager.DEFAULT_HD_MODE_QUALITY,
                ),
            steps = 1,
            valueRange = 0f..2f,
            title = { Text(text = stringResource(R.string.settings_title_hd_quality)) },
            valueLabels =
                listOf(
                    stringResource(R.string.settings_hd_quality_low),
                    stringResource(R.string.settings_hd_quality_mid),
                    stringResource(R.string.settings_hd_quality_high),
                ),
        )
        LemuroidSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_video_filter_per_system)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_video_filter_per_system)) },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_VIDEO_FILTER) },
        )
        // Lemuroid-S: on a TV the game is centred, filling the screen.
        if (!rememberIsTV()) {
            LemuroidSettingsList(
                state =
                    indexPreferenceState(
                        R.string.pref_key_viewport_alignment,
                        "center",
                        stringListResource(R.array.pref_key_viewport_alignment_values).toList(),
                    ),
                title = { Text(text = stringResource(id = R.string.settings_title_viewport_alignment)) },
                items = stringListResource(R.array.pref_key_viewport_alignment_display_names),
            )
        }
        // Lemuroid-S: a TV doesn't rotate and has no system bars to hide.
        val isTV = rememberIsTV()
        if (!isTV) {
            LemuroidSettingsList(
                state =
                    indexPreferenceState(
                        R.string.pref_key_game_orientation,
                        OrientationSettings.SYSTEM,
                        stringListResource(R.array.pref_key_game_orientation_values),
                    ),
                title = { Text(text = stringResource(id = R.string.settings_title_game_orientation)) },
                items = stringListResource(R.array.pref_key_game_orientation_display_names),
            )
            LemuroidSettingsSwitch(
                state = booleanPreferenceState(R.string.pref_key_enable_immersive_mode, false),
                title = { Text(text = stringResource(id = R.string.settings_title_immersive_mode)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_description_immersive_mode)) },
            )
        }
        LemuroidSettingsSwitch(
            state = booleanPreferenceState(R.string.pref_key_half_frame_rate, false),
            title = { Text(text = stringResource(id = R.string.settings_title_half_frame_rate)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_half_frame_rate)) },
        )
        LemuroidSettingsSwitch(
            state = booleanPreferenceState(R.string.pref_key_show_framerate, false),
            title = { Text(text = stringResource(id = R.string.settings_title_show_framerate)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_show_framerate)) },
        )
    }
}

@Composable
private fun RomsSettings(
    state: SettingsViewModel.State,
    indexingInProgress: Boolean,
    scanInProgress: Boolean,
) {
    val context = LocalContext.current

    val currentDirectory = state.currentDirectory

    val currentDirectoryName =
        remember(state.currentDirectory) {
            runCatching { MainFolder.displayName(context, Uri.parse(currentDirectory)) }.getOrNull()
        }

    LemuroidCardSettingsGroup(title = { Text(text = stringResource(id = R.string.settings_category_library)) }) {
        RomsFolderSettings(enabled = !indexingInProgress, currentCustomFolderName = currentDirectoryName)
        if (scanInProgress) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.stop)) },
                onClick = { LibraryIndexScheduler.cancelLibrarySync(context) },
            )
        } else {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.rescan)) },
                onClick = { LibraryIndexScheduler.scheduleLibrarySync(context) },
                enabled = !indexingInProgress,
            )
        }
    }
}

/** Lemuroid-S: shown when "Autosave on exit" is turned on. */
@Composable
private fun AutosaveWarningDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.settings_title_enable_autosave)) },
        text = { Text(text = stringResource(id = R.string.autosave_import_warning)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(id = R.string.ok)) }
        },
    )
}

/** Lemuroid-S: opens the "Download resources" page. */
@Composable
private fun DownloadsSetting(navController: NavController) {
    LemuroidSettingsMenuLink(
        title = { Text(text = stringResource(id = R.string.downloads_title)) },
        subtitle = { Text(text = stringResource(id = R.string.downloads_description)) },
        onClick = { navController.navigateToRoute(MainRoute.SETTINGS_DOWNLOADS) },
    )
}
