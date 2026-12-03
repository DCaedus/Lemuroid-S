package com.swordfish.lemuroid.app.mobile.feature.gamemenu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.cheats.Cheat
import com.swordfish.lemuroid.app.shared.cheats.CheatFileImport
import com.swordfish.lemuroid.app.shared.cheats.CheatSession
import com.swordfish.lemuroid.app.shared.cheats.CheatStore
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lemuroid-S: the in-game Cheats page. A warning, then one switch per cheat (a cheat with several code
 * lines is one switch), and "Add cheat" for codes typed by the user (which can be deleted). The game's
 * cheats come from its file in Lemuroid-S/cheats, downloaded from libretro's database the first time.
 * Switching a cheat applies it when the menu closes; it stays on until the game is closed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameMenuCheatsScreen(
    game: Game,
    onCheatsChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { CheatStore(context.applicationContext) }

    var cheats by remember { mutableStateOf<List<Cheat>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var enabledKeys by remember { mutableStateOf(CheatSession.enabledKeys()) }

    LaunchedEffect(attempt) {
        failed = false
        cheats = null
        val known = CheatSession.cheats(game.id)
        val result = if (known.isNotEmpty()) CheatStore.Result.Found(known) else withContext(Dispatchers.IO) { store.load(game) }
        when (result) {
            is CheatStore.Result.Found -> {
                CheatSession.setCheats(game.id, result.cheats)
                cheats = result.cheats
            }
            CheatStore.Result.DownloadFailed -> {
                failed = true
                cheats = emptyList()
            }
        }
    }

    fun update(list: List<Cheat>) {
        CheatSession.setCheats(game.id, list)
        cheats = list
        enabledKeys = CheatSession.enabledKeys()
        onCheatsChanged()
    }

    val systemName =
        remember(game.systemId) { runCatching { GameSystem.findById(game.systemId).titleResId }.getOrNull() }
            ?.let { stringResource(it) }
            ?: game.systemId

    // Lemuroid-S: Import reads RetroArch (.cht) and mGBA (.cheats) files; Export writes a .cht file.
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val current = cheats ?: emptyList()
            scope.launch {
                val result =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
                            val imported = CheatFileImport.parse(text)
                            if (imported.isEmpty()) null else store.importCheats(game, imported, current)
                        }.getOrNull()
                    }
                if (result == null) {
                    Toast.makeText(context, R.string.cheats_import_none, Toast.LENGTH_LONG).show()
                } else {
                    update(result.first)
                    Toast.makeText(context, context.getString(R.string.cheats_imported, result.second), Toast.LENGTH_SHORT).show()
                }
            }
        }
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val current = cheats ?: emptyList()
            scope.launch {
                val done =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(store.export(current)) } != null
                        }.getOrDefault(false)
                    }
                Toast.makeText(
                    context,
                    if (done) R.string.cheats_exported else R.string.cheats_export_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
    ) {
        CheatsWarning()

        val loaded = cheats
        when {
            loaded == null ->
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.cheats_loading), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            failed -> {
                Message(stringResource(R.string.cheats_download_failed))
                TextButton(modifier = Modifier.padding(horizontal = 8.dp), onClick = { attempt++ }) {
                    Text(stringResource(R.string.cheats_retry))
                }
            }
            loaded.isEmpty() -> Message(stringResource(R.string.cheats_none))
            else -> {
                loaded.forEach { cheat ->
                    CheatRow(
                        cheat = cheat,
                        enabled = cheat.key in enabledKeys,
                        onToggle = { on ->
                            CheatSession.setEnabled(cheat, on)
                            enabledKeys = CheatSession.enabledKeys()
                            onCheatsChanged()
                        },
                        onDelete =
                            if (cheat.custom) {
                                {
                                    scope.launch {
                                        val updated = withContext(Dispatchers.IO) { store.removeCustom(game, cheat, loaded) }
                                        update(updated)
                                    }
                                }
                            } else {
                                null
                            },
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        // The menu panel is narrow: the buttons wrap onto a second line when they don't fit.
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(enabled = cheats != null, onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.cheats_add))
            }
            OutlinedButton(enabled = cheats != null, onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                Text(stringResource(R.string.cheats_import))
            }
            OutlinedButton(
                enabled = !cheats.isNullOrEmpty(),
                onClick = { exportLauncher.launch(store.exportFileName(game)) },
            ) {
                Text(stringResource(R.string.cheats_export))
            }
        }
        // Lemuroid-S: more cheats on GameHacking.org: the game's page there (found with a search,
        // as the site has no link by game name), where its cheats can be downloaded and imported.
        TextButton(
            modifier = Modifier.padding(horizontal = 8.dp),
            onClick = { openGameHacking(context, game, systemName) },
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.cheats_find_online))
        }
        Text(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            text = stringResource(R.string.cheats_credit),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showAdd) {
        AddCheatDialog(
            onDismiss = { showAdd = false },
            onAdd = { cheat ->
                showAdd = false
                val current = cheats ?: emptyList()
                scope.launch {
                    val updated = withContext(Dispatchers.IO) { store.addCustom(game, cheat, current) }
                    update(updated)
                }
            },
        )
    }
}

@Composable
private fun CheatsWarning() {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.WarningAmber, contentDescription = null)
            Text(text = stringResource(R.string.cheats_warning), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CheatRow(
    cheat: Cheat,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onDelete: (() -> Unit)?,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = enabled, role = Role.Switch, onValueChange = onToggle)
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cheat.description,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val lines = Cheat.codeLines(cheat.code).size
            if (lines > 1) {
                Text(
                    text = stringResource(R.string.cheats_code_lines, lines),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cheats_delete))
            }
        }
        Switch(checked = enabled, onCheckedChange = null, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun AddCheatDialog(
    onDismiss: () -> Unit,
    onAdd: (Cheat) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    val joinedCode = Cheat.codeFromLines(code)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cheats_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.replace("\n", " ") },
                    label = { Text(stringResource(R.string.cheats_add_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(stringResource(R.string.cheats_add_code)) },
                    supportingText = { Text(stringResource(R.string.cheats_add_code_hint)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = joinedCode.isNotEmpty(),
                onClick = { onAdd(Cheat(name.trim().ifEmpty { joinedCode }, joinedCode, custom = true)) },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/**
 * Lemuroid-S: opens [game]'s page on GameHacking.org. The site has no address by game name, so this
 * asks DuckDuckGo for its first GameHacking.org result ("!ducky" goes straight to it), searching for
 * the game's name without tags ("(USA, Europe)"...) and its console.
 */
private fun openGameHacking(
    context: Context,
    game: Game,
    systemName: String,
) {
    val name = game.title.replace(Regex("""\s*[(\[][^)\]]*[)\]]"""), "").trim()
    val query = "!ducky site:gamehacking.org $name $systemName"
    val uri = Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(query))
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(context, R.string.cheats_no_browser, Toast.LENGTH_SHORT).show() }
}
