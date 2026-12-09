package com.swordfish.lemuroid.app.mobile.feature.settings.general

import android.content.Context
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.cheats.CheatsDownloadWork
import com.swordfish.lemuroid.app.shared.covers.CoversDownloadWork
import com.swordfish.lemuroid.app.shared.library.DownloadSettings
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.lib.core.CoreUpdater
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import kotlinx.coroutines.delay

/**
 * Lemuroid-S: "Download resources". Cores, covers and cheats are normally fetched when needed; this
 * downloads them now (optionally only over Wi-Fi), for the games and consoles in the library.
 */
class CoreDownloads(
    private val appContext: Context,
    private val retrogradeDb: RetrogradeDatabase,
    private val coreUpdater: CoreUpdater,
) {
    /**
     * A core, labelled "Nintendo" after the consoles it runs; [inLibrary] when one of those
     * consoles has games in the library.
     */
    data class Choice(
        val coreID: CoreID,
        val label: String,
        val status: CoreUpdater.CoreStatus,
        val inLibrary: Boolean,
    ) {
        val section: Section
            get() =
                when {
                    status.bundled -> Section.INCLUDED
                    status.installed -> Section.DOWNLOADED
                    else -> Section.AVAILABLE
                }
    }

    /** Lemuroid-S: how the list is grouped, in this order. */
    enum class Section(
        val titleId: Int,
    ) {
        AVAILABLE(R.string.downloads_section_available),
        DOWNLOADED(R.string.downloads_section_downloaded),
        INCLUDED(R.string.downloads_section_included),
    }

    /**
     * Every core Lemuroid-S can use, grouped: available for download (those for consoles in the
     * library first), downloaded, included with the app.
     */
    suspend fun choices(): List<Choice> {
        val librarySystems = retrogradeDb.gameDao().selectSystems().toSet()
        // Lemuroid-S: cores this phone can't run (e.g. 3DS on 32-bit phones) aren't offered.
        val byCore =
            GameSystem
                .all()
                .filter { system ->
                    val only = system.systemCoreConfigs.first().supportedOnlyArchitectures
                    only == null ||
                        android.os.Build.SUPPORTED_ABIS
                            .any { it in only }
                }.groupBy { it.systemCoreConfigs.first().coreID }
        val statuses = coreUpdater.coreStatus(appContext, byCore.keys.toList())
        return byCore
            .map { (coreID, coreSystems) ->
                // Lemuroid-S: full console names ("Super Nintendo", not "SNES") for casual players; the
                // core's name only for arcade, where two cores run the same kind of games.
                val names =
                    coreSystems
                        .map {
                            when (it.id) {
                                SystemID.FBNEO, SystemID.MAME2003PLUS -> {
                                    "${appContext.getString(
                                        com.swordfish.lemuroid.lib.R.string.game_system_title_arcade,
                                    )} (${coreID.coreDisplayName})"
                                }

                                else -> {
                                    appContext.getString(it.titleResId)
                                }
                            }
                        }.distinct()
                        .sorted()
                Choice(
                    coreID = coreID,
                    label = names.joinToString(", "),
                    status = statuses[coreID] ?: CoreUpdater.CoreStatus(false, null),
                    inLibrary = coreSystems.any { it.id.dbname in librarySystems },
                )
            }.sortedWith(compareBy<Choice>({ it.section }, { !it.inLibrary }, { it.label.lowercase() }))
    }

    fun start(
        cores: List<CoreID>,
        covers: Boolean,
        cheats: Boolean,
        wifiOnly: Boolean,
    ) {
        if (cores.isNotEmpty()) LibraryIndexScheduler.scheduleCoreDownload(appContext, cores, wifiOnly)
        if (covers) CoversDownloadWork.start(appContext, wifiOnly)
        // Lemuroid-S: cheat files are tiny (most under 10 KB; a whole library is a few MB), so they
        // don't wait for Wi-Fi.
        if (cheats) CheatsDownloadWork.start(appContext, wifiOnly = false)
    }
}

val LocalCoreDownloads = staticCompositionLocalOf<CoreDownloads?> { null }

@Composable
fun DownloadsDialog(
    onDismiss: () -> Unit,
    onStarted: () -> Unit = { },
) {
    val context = LocalContext.current
    val downloads = LocalCoreDownloads.current ?: return
    var choices by remember { mutableStateOf<List<CoreDownloads.Choice>?>(null) }
    val selectedCores = remember { mutableStateListOf<CoreID>() }
    var covers by remember { mutableStateOf(true) }
    var cheats by remember { mutableStateOf(true) }
    var coresExpanded by remember { mutableStateOf(false) }
    var wifiOnly by remember { mutableStateOf(DownloadSettings.wifiOnly(context)) }

    LaunchedEffect(Unit) {
        val loaded = runCatching { downloads.choices() }.getOrDefault(emptyList())
        // Cores for the consoles in the library are ticked; the others can be added.
        selectedCores.addAll(loaded.filter { it.inLibrary && !it.status.installed }.map { it.coreID })
        choices = loaded
        // While open, the list follows downloads finishing in the background.
        while (true) {
            delay(REFRESH_MS)
            val refreshed = runCatching { downloads.choices() }.getOrNull() ?: continue
            selectedCores.removeAll { id -> refreshed.any { it.coreID == id && it.status.installed } }
            choices = refreshed
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.downloads_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    modifier = Modifier.padding(bottom = 8.dp),
                    text = stringResource(R.string.downloads_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
                CheckRow(stringResource(R.string.downloads_covers), null, covers, true) { covers = it }
                CheckRow(stringResource(R.string.downloads_cheats), null, cheats, true) { cheats = it }

                // Lemuroid-S: the cores are one row (all ticked or not); their list opens on request.
                val loaded = choices
                val available = loaded?.filter { !it.status.installed }?.map { it.coreID } ?: emptyList()
                val coresState =
                    when {
                        available.isEmpty() || selectedCores.isEmpty() -> ToggleableState.Off
                        selectedCores.containsAll(available) -> ToggleableState.On
                        else -> ToggleableState.Indeterminate
                    }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { coresExpanded = !coresExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TriStateCheckbox(
                        state = coresState,
                        enabled = available.isNotEmpty(),
                        onClick = {
                            val all = coresState != ToggleableState.On
                            selectedCores.clear()
                            if (all) selectedCores.addAll(available)
                        },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.downloads_cores),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (loaded != null) {
                            Text(
                                text =
                                    if (available.isEmpty()) {
                                        stringResource(R.string.downloads_cores_all_installed)
                                    } else {
                                        stringResource(
                                            R.string.downloads_cores_selected,
                                            selectedCores.size,
                                            available.size,
                                        )
                                    },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        imageVector = if (coresExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription =
                            stringResource(
                                if (coresExpanded) R.string.downloads_hide_cores else R.string.downloads_show_cores,
                            ),
                    )
                }

                AnimatedVisibility(visible = coresExpanded) {
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        when {
                            loaded == null -> {
                                Box(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator()
                                }
                            }

                            else -> {
                                loaded.forEachIndexed { index, choice ->
                                    if (index == 0 || loaded[index - 1].section != choice.section) {
                                        Text(
                                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                            text = stringResource(choice.section.titleId),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    val size = choice.status.sizeBytes
                                    val detail =
                                        when (choice.section) {
                                            CoreDownloads.Section.INCLUDED -> {
                                                null
                                            }

                                            CoreDownloads.Section.DOWNLOADED -> {
                                                stringResource(
                                                    R.string.downloads_core_installed,
                                                )
                                            }

                                            CoreDownloads.Section.AVAILABLE -> {
                                                size?.let {
                                                    Formatter
                                                        .formatShortFileSize(
                                                            context,
                                                            it,
                                                        )
                                                }
                                            }
                                        }
                                    CheckRow(
                                        choice.label,
                                        detail,
                                        choice.coreID in selectedCores || choice.status.installed,
                                        !choice.status.installed,
                                    ) { checked ->
                                        if (checked) {
                                            selectedCores.add(
                                                choice.coreID,
                                            )
                                        } else {
                                            selectedCores.remove(choice.coreID)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                CheckRow(stringResource(R.string.downloads_wifi_only), null, wifiOnly, true) { wifiOnly = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = covers || cheats || selectedCores.isNotEmpty(),
                onClick = {
                    downloads.start(selectedCores.toList(), covers, cheats, wifiOnly)
                    Toast.makeText(context, R.string.downloads_started, Toast.LENGTH_LONG).show()
                    onStarted()
                    onDismiss()
                },
            ) { Text(text = stringResource(R.string.downloads_action)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.cancel)) }
        },
    )
}

private const val REFRESH_MS = 3000L

@Composable
private fun CheckRow(
    label: String,
    detail: String?,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
        Text(
            modifier = Modifier.weight(1f),
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            // Rows that can't be ticked (cores already on the device) are greyed out.
            color =
                if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(
                        alpha = 0.38f,
                    )
                },
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
