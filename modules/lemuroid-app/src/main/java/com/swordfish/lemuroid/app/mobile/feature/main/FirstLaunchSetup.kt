package com.swordfish.lemuroid.app.mobile.feature.main

import com.swordfish.lemuroid.app.tv.shared.TVHelper
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.THEME_DARK
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.THEME_LIGHT
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.THEME_SYSTEM
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Button
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.settings.general.DownloadsDialog
import com.swordfish.lemuroid.app.mobile.feature.settings.general.ImportSavesDialog
import com.swordfish.lemuroid.app.mobile.feature.settings.general.rememberMainFolderPicker
import com.swordfish.lemuroid.app.mobile.feature.settings.general.useMainRomsFolder
import com.swordfish.lemuroid.app.shared.library.DownloadSettings
import com.swordfish.lemuroid.app.shared.settings.RomsFolder
import com.swordfish.lemuroid.app.shared.settings.StorageFrameworkPickerLauncher
import com.swordfish.lemuroid.app.utils.android.ComposableLifecycle
import com.swordfish.lemuroid.common.displayDetailsSettingsScreen
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import com.swordfish.lemuroid.lib.storage.MainFolder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * First-launch setup: the setup cards (Lemuroid-S folder, ROMs folder, notifications, microphone, Import Saves)
 * on a layer above the app, shown until the user taps Done. Settings > Advanced opens it again.
 */
object FirstLaunchSetup {
    private val visibleState = MutableStateFlow<Boolean?>(null)

    /** Whether the setup layer is shown; read from the preferences the first time. */
    fun visible(context: Context): StateFlow<Boolean?> {
        if (visibleState.value == null) visibleState.value = !isDone(context)
        return visibleState
    }

    private val reviewingState = MutableStateFlow(false)

    /** Lemuroid-S: opened again from Settings: every card shows, done or not, and a Done button closes it. */
    val reviewing: StateFlow<Boolean> = reviewingState

    /** Opens the setup again (Settings > Advanced). */
    fun show() {
        reviewingState.value = true
        visibleState.value = true
    }

    fun finish(context: Context) {
        preferences(context).edit { putBoolean(context.getString(R.string.pref_key_first_launch_setup_done), true) }
        visibleState.value = false
        reviewingState.value = false
    }

    fun isDone(context: Context) =
        preferences(context).getBoolean(context.getString(R.string.pref_key_first_launch_setup_done), false)

    private fun preferences(context: Context) = SharedPreferencesHelper.getSharedPreferences(context)
}

/** Lemuroid-S: the setup's Theme card: the same setting as in Settings > Interface. */
private object ThemeSetup {
    private const val PREF_CHOSEN = "app_theme_chosen"

    fun isChosen(context: Context) =
        SharedPreferencesHelper.getSharedPreferences(context).getBoolean(PREF_CHOSEN, false)

    fun choose(
        context: Context,
        theme: String,
    ) {
        SharedPreferencesHelper.getSharedPreferences(context).edit {
            putString(context.getString(R.string.pref_key_theme), theme)
            putBoolean(PREF_CHOSEN, true)
        }
    }
}

/** Lemuroid-S: the setup's Wallpaper colors card: the same setting as in Settings > Interface. */
private object WallpaperColorsSetup {
    private const val PREF_CHOSEN = "wallpaper_colors_chosen"

    fun isChosen(context: Context) =
        SharedPreferencesHelper.getSharedPreferences(context).getBoolean(PREF_CHOSEN, false)

    fun choose(
        context: Context,
        enabled: Boolean,
    ) {
        SharedPreferencesHelper.getSharedPreferences(context).edit {
            putBoolean(context.getString(R.string.pref_key_wallpaper_colors), enabled)
            putBoolean(PREF_CHOSEN, true)
        }
    }
}

/** Shows [content] with the first-launch setup layer on top of it while that's open. */
@Composable
fun FirstLaunchSetupLayer(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val visible by remember { FirstLaunchSetup.visible(context.applicationContext) }.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        content()
        AnimatedVisibility(
            visible = visible == true,
            enter = fadeIn(tween(SCREEN_FADE_MS)),
            exit = fadeOut(tween(SCREEN_FADE_MS)),
        ) {
            FirstLaunchSetupScreen(onDone = { FirstLaunchSetup.finish(context.applicationContext) })
        }
    }
}

private data class SetupStatus(
    val mainFolder: Boolean = false,
    val romsFolder: Boolean = false,
    val notifications: Boolean = false,
    val microphone: Boolean = false,
    val dataSaver: Boolean = false,
)

private fun readStatus(context: Context) =
    SetupStatus(
        mainFolder = MainFolder(context).isSet(),
        romsFolder = RomsFolder.isSet(context),
        notifications =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
        microphone =
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        dataSaver = DownloadSettings.isChosen(context),
    )

@Composable
internal fun FirstLaunchSetupScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(readStatus(context)) }
    var importStarted by remember { mutableStateOf(false) }
    var importSkipped by remember { mutableStateOf(false) }
    var microphoneSkipped by remember { mutableStateOf(false) }
    var downloadsDone by remember { mutableStateOf(false) }
    // Lemuroid-S: the TV app has its own (dark) look: no Theme or Wallpaper colors cards there.
    val isTV = remember { TVHelper.isTV(context) }
    var themeDone by remember { mutableStateOf(isTV || ThemeSetup.isChosen(context)) }
    var wallpaperColorsDone by remember {
        mutableStateOf(isTV || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || WallpaperColorsSetup.isChosen(context))
    }
    var showDownloads by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    val refresh = { status = readStatus(context) }

    // Lemuroid-S: no scanning or downloading until the Data saver card is answered.
    LaunchedEffect(Unit) { DownloadSettings.holdUntilChosen(context.applicationContext) }

    // Pickers and permission screens are other activities: re-read everything when coming back.
    ComposableLifecycle { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh() }

    val reviewing by FirstLaunchSetup.reviewing.collectAsState()

    // The setup layer covers the app: Back closes the app instead of acting on the screen below
    // (or just the setup, when it was opened again from Settings).
    BackHandler { if (reviewing) onDone() else (context as? Activity)?.finishAffinity() }

    val mainFolderPicker = rememberMainFolderPicker(onChosen = refresh)
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) context.displayDetailsSettingsScreen()
            refresh()
        }
    // The microphone is optional: saying no just closes its card.
    val microphoneLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) microphoneSkipped = true
            refresh()
        }
    if (showDownloads) {
        DownloadsDialog(onDismiss = { showDownloads = false }, onStarted = { downloadsDone = true })
    }
    ImportSavesDialog(
        show = showImportDialog,
        onDismiss = { showImportDialog = false },
        onImportStarted = { importStarted = true },
    )

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    CompositionLocalProvider(LocalShowDoneSetupCards provides reviewing) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.first_launch_setup_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.first_launch_setup_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SetupCard(
                titleId = R.string.settings_title_downloads_wifi_only,
                messageId = R.string.setup_data_saver_message,
                actionId = R.string.data_saver_turn_on,
                done = status.dataSaver,
                onAction = {
                    DownloadSettings.choose(context, wifiOnly = true)
                    refresh()
                },
                secondaryActionId = R.string.data_saver_turn_off,
                onSecondaryAction = {
                    DownloadSettings.choose(context, wifiOnly = false)
                    refresh()
                },
            )
            if (!isTV) SetupCard(
                titleId = R.string.settings_title_theme,
                messageId = R.string.setup_theme_message,
                actionId = R.string.theme_system,
                done = themeDone,
                onAction = {
                    ThemeSetup.choose(context, THEME_SYSTEM)
                    themeDone = true
                },
                secondaryActionId = R.string.theme_dark,
                onSecondaryAction = {
                    ThemeSetup.choose(context, THEME_DARK)
                    themeDone = true
                },
                tertiaryActionId = R.string.theme_light,
                onTertiaryAction = {
                    ThemeSetup.choose(context, THEME_LIGHT)
                    themeDone = true
                },
            )
            // Lemuroid-S: wallpaper colors (Material You) exist from Android 12.
            if (!isTV && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SetupCard(
                    titleId = R.string.settings_title_wallpaper_colors,
                    messageId = R.string.setup_wallpaper_colors_message,
                    actionId = R.string.data_saver_turn_on,
                    done = wallpaperColorsDone,
                    onAction = {
                        WallpaperColorsSetup.choose(context, true)
                        wallpaperColorsDone = true
                    },
                    secondaryActionId = R.string.data_saver_turn_off,
                    onSecondaryAction = {
                        WallpaperColorsSetup.choose(context, false)
                        wallpaperColorsDone = true
                    },
                )
            }
            SetupCard(
                titleId = R.string.main_folder_card_title,
                messageId = R.string.main_folder_card_message,
                actionId = R.string.main_folder_card_action,
                done = status.mainFolder,
                onAction = mainFolderPicker,
            )
            SetupCard(
                titleId = R.string.home_empty_title,
                messageId = R.string.home_empty_message,
                actionId = R.string.home_roms_main_action,
                done = status.romsFolder,
                enabled = status.mainFolder,
                onAction = {
                    scope.launch {
                        useMainRomsFolder(context)
                        refresh()
                    }
                },
                secondaryActionId = R.string.folder_option_custom,
                onSecondaryAction = { StorageFrameworkPickerLauncher.pickFolder(context) },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SetupCard(
                    titleId = R.string.home_notification_title,
                    messageId = R.string.home_notification_message,
                    actionId = R.string.home_notification_action,
                    done = status.notifications,
                    enabled = !status.notifications,
                    onAction = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                )
            }
            SetupCard(
                titleId = R.string.home_microphone_title,
                messageId = R.string.setup_microphone_message,
                actionId = R.string.home_microphone_action,
                done = status.microphone || microphoneSkipped,
                onAction = { microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                secondaryActionId = R.string.first_launch_setup_not_now,
                onSecondaryAction = { microphoneSkipped = true },
            )
            SetupCard(
                titleId = R.string.downloads_title,
                messageId = R.string.downloads_message,
                actionId = R.string.downloads_action,
                done = downloadsDone,
                enabled = status.romsFolder,
                onAction = { showDownloads = true },
                secondaryActionId = R.string.first_launch_setup_not_now,
                onSecondaryAction = { downloadsDone = true },
            )
            SetupCard(
                titleId = R.string.home_import_saves_title,
                messageId = R.string.home_import_saves_message,
                actionId = R.string.home_import_saves_action,
                done = importStarted || importSkipped,
                enabled = status.mainFolder,
                onAction = { showImportDialog = true },
                secondaryActionId = R.string.first_launch_setup_not_now,
                onSecondaryAction = { importSkipped = true },
            )
            if (reviewing) {
                Button(
                    modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp),
                    onClick = onDone,
                ) { Text(stringResource(R.string.first_launch_setup_step_done)) }
            }
        }
    }
    }

    // Lemuroid-S: on first launch there's no Done button: the setup closes by itself once every card
    // is done or dismissed. Opened again from Settings, everything is done already: Done closes it.
    val allDone = status.dataSaver && themeDone && wallpaperColorsDone && status.mainFolder && status.romsFolder && status.notifications &&
        (status.microphone || microphoneSkipped) && downloadsDone && (importStarted || importSkipped)
    LaunchedEffect(allDone, reviewing) {
        if (allDone && !reviewing) {
            delay(CARD_FADE_MS.toLong())
            onDone()
        }
    }
}

private val LocalShowDoneSetupCards = compositionLocalOf { false }

/** A setup card, like the ones Lemuroid shows on its home screen. */
@Composable
private fun SetupCard(
    titleId: Int,
    messageId: Int,
    actionId: Int,
    done: Boolean,
    enabled: Boolean = true,
    onAction: () -> Unit,
    secondaryActionId: Int? = null,
    onSecondaryAction: () -> Unit = { },
    tertiaryActionId: Int? = null,
    onTertiaryAction: () -> Unit = { },
) {
    // Lemuroid-S: a card goes away once its step is done (but stays, marked done, when the setup is
    // opened again from Settings).
    AnimatedVisibility(visible = !done || LocalShowDoneSetupCards.current, enter = fadeIn() + expandVertically(),
        exit = fadeOut(tween(CARD_FADE_MS)) + shrinkVertically(tween(CARD_FADE_MS)),
    ) {
        SetupCardContent(
            titleId, messageId, actionId, done, enabled, onAction, secondaryActionId, onSecondaryAction,
            tertiaryActionId, onTertiaryAction,
        )
    }
}

@Composable
private fun SetupCardContent(
    titleId: Int,
    messageId: Int,
    actionId: Int,
    done: Boolean,
    enabled: Boolean,
    onAction: () -> Unit,
    secondaryActionId: Int?,
    onSecondaryAction: () -> Unit,
    tertiaryActionId: Int? = null,
    onTertiaryAction: () -> Unit = { },
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = stringResource(titleId),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (done) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.first_launch_setup_step_done),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(text = stringResource(messageId), style = MaterialTheme.typography.bodyMedium)
            Row(modifier = Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tertiaryActionId != null) {
                    TextButton(onClick = onTertiaryAction, enabled = enabled) {
                        Text(stringResource(id = tertiaryActionId))
                    }
                }
                if (secondaryActionId != null) {
                    TextButton(onClick = onSecondaryAction, enabled = enabled) {
                        Text(stringResource(id = secondaryActionId))
                    }
                }
                OutlinedButton(onClick = onAction, enabled = enabled) {
                    Text(stringResource(id = actionId))
                }
            }
        }
    }
}

private const val CARD_FADE_MS = 400
