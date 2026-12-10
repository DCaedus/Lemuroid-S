package com.swordfish.lemuroid.app.tv.compose

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.main.softCornerLight
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.AppTheme
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidCoverImage
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.app.shared.systems.MetaSystemInfo
import com.swordfish.lemuroid.app.tv.home.TVHomeViewModel
import com.swordfish.lemuroid.common.paging.buildFlowPaging
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/**
 * Lemuroid-S: the TV interface built with Compose (replacing the Leanback one step by step). Kept as
 * plain and light as Leanback: a side menu, rows and grids of covers, a focus outline, no animations
 * beyond the cover fade, on the same coloured background as the phone.
 */

private enum class TVSection(
    val icon: ImageVector,
    val label: Int,
) {
    HOME(Icons.Filled.Home, R.string.title_home),
    FAVORITES(Icons.Filled.Favorite, R.string.favorites),
    SYSTEMS(Icons.Filled.SportsEsports, R.string.title_systems),
    SEARCH(Icons.Filled.Search, R.string.title_search),
    SETTINGS(Icons.Filled.Settings, R.string.title_settings),
}

/** What the TV screens need from the activity. */
class TVActions(
    val appContext: Context,
    val gameInteractor: GameInteractor,
    val openSettings: () -> Unit,
    val chooseRomsFolder: () -> Unit,
    val useClassicInterface: () -> Unit,
)

private val CARD_WIDTH = 150.dp
private val RAIL_WIDTH = 200.dp
private val CARD_SHAPE = RoundedCornerShape(10.dp)

@Composable
fun TVApp(
    retrogradeDb: RetrogradeDatabase,
    actions: TVActions,
    busy: Flow<Boolean>,
) {
    AppTheme(darkTheme = true) {
        val context = LocalContext.current
        val homeViewModel: TVHomeViewModel =
            viewModel(factory = TVHomeViewModel.Factory(retrogradeDb, context.applicationContext))
        val home by homeViewModel.getViewStates().collectAsState(TVHomeViewModel.HomeViewState())
        val isBusy by busy.collectAsState(false)

        var section by rememberSaveable { mutableStateOf(TVSection.HOME) }
        var openSystem by rememberSaveable { mutableStateOf<String?>(null) }
        var optionsFor by remember { mutableStateOf<Game?>(null) }

        BackHandler(enabled = openSystem != null) { openSystem = null }
        BackHandler(enabled = openSystem == null && section != TVSection.HOME) { section = TVSection.HOME }

        val onGame: (Game) -> Unit = { actions.gameInteractor.onGamePlay(it) }
        val onGameOptions: (Game) -> Unit = { optionsFor = it }

        Row(modifier = Modifier.fillMaxSize().softCornerLight()) {
            SideMenu(
                selected = section,
                onSelected = {
                    if (it != section) openSystem = null
                    section = it
                },
            )
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (section) {
                    TVSection.HOME -> {
                        HomeScreen(home, onGame, onGameOptions, actions) {
                            openSystem = it.name
                            section = TVSection.SYSTEMS
                        }
                    }

                    TVSection.FAVORITES -> {
                        FavoritesScreen(retrogradeDb, onGame, onGameOptions)
                    }

                    TVSection.SYSTEMS -> {
                        val system = openSystem?.let { name -> MetaSystemID.entries.firstOrNull { it.name == name } }
                        if (system == null) {
                            SystemsScreen(home.metaSystems) { openSystem = it.name }
                        } else {
                            SystemGamesScreen(retrogradeDb, system, onGame, onGameOptions)
                        }
                    }

                    TVSection.SEARCH -> {
                        SearchScreen(retrogradeDb, onGame, onGameOptions)
                    }

                    TVSection.SETTINGS -> {
                        SettingsScreen(home, actions)
                    }
                }
                if (isBusy || home.scanInProgress) {
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (home.scanInProgress) {
                            Text(stringResource(R.string.tv_scanning), style = MaterialTheme.typography.labelLarge)
                        }
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
            }
        }

        optionsFor?.let { game ->
            GameOptionsDialog(game, actions.gameInteractor) { optionsFor = null }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SideMenu(
    selected: TVSection,
    onSelected: (TVSection) -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    Column(
        modifier =
            Modifier
                .width(RAIL_WIDTH)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f))
                .padding(vertical = 32.dp, horizontal = 12.dp)
                .focusRestorer(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.lemuroid_name),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 12.dp, bottom = 20.dp),
        )
        TVSection.entries.forEach { item ->
            // Moving through the menu switches the page after a short pause, like Leanback, without
            // building every page on the way down.
            var focused by remember { mutableStateOf(false) }
            LaunchedEffect(focused) {
                if (focused && item != selected) {
                    delay(SECTION_SWITCH_DELAY_MS)
                    onSelected(item)
                }
            }
            val interaction = remember { MutableInteractionSource() }
            val isFocused by interaction.collectIsFocusedAsState()
            LaunchedEffect(isFocused) { focused = isFocused }
            val colors = MaterialTheme.colorScheme
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(if (item == selected) Modifier.focusRequester(firstFocus) else Modifier)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                isFocused -> colors.onSurface
                                item == selected -> colors.primaryContainer
                                else -> Color.Transparent
                            },
                        ).combinedClickable(interactionSource = interaction, indication = null) { onSelected(item) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val content =
                    when {
                        isFocused -> colors.surface
                        item == selected -> colors.onPrimaryContainer
                        else -> colors.onSurface
                    }
                Icon(item.icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
                Text(stringResource(item.label), color = content, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HomeScreen(
    home: TVHomeViewModel.HomeViewState,
    onGame: (Game) -> Unit,
    onGameOptions: (Game) -> Unit,
    actions: TVActions,
    onSystem: (MetaSystemID) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().focusRestorer(),
        contentPadding = PaddingValues(vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        if (home.recentGames.isNotEmpty()) {
            item("recents") { GameRow(R.string.tv_home_section_recents, home.recentGames, onGame, onGameOptions) }
        }
        if (home.favoritesGames.isNotEmpty()) {
            item("favorites") { GameRow(R.string.favorites, home.favoritesGames, onGame, onGameOptions) }
        }
        if (home.metaSystems.isNotEmpty()) {
            item("systems") {
                Section(R.string.title_systems) {
                    LazyRow(
                        modifier = Modifier.focusRestorer(),
                        contentPadding = PaddingValues(horizontal = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(home.metaSystems, key = { it.metaSystem.name }) { system ->
                            SystemCard(system) { onSystem(system.metaSystem) }
                        }
                    }
                }
            }
        }
        if (home.metaSystems.isEmpty() && !home.scanInProgress && !home.indexInProgress) {
            item("empty") {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(stringResource(R.string.tv_library_empty), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ActionChip(stringResource(R.string.tv_choose_roms_folder), onClick = actions.chooseRomsFolder)
                        ActionChip(stringResource(R.string.rescan)) {
                            LibraryIndexScheduler.scheduleLibrarySync(actions.appContext)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GameRow(
    title: Int,
    games: List<Game>,
    onGame: (Game) -> Unit,
    onGameOptions: (Game) -> Unit,
) {
    Section(title) {
        LazyRow(
            modifier = Modifier.focusRestorer(),
            contentPadding = PaddingValues(horizontal = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(games, key = { it.id }) { game -> GameCard(game, onGame, onGameOptions) }
        }
    }
}

@Composable
private fun Section(
    title: Int,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
        content()
    }
}

/** A focusable tile: an outline shows the focus (cheap to draw, no scaling or shadows). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FocusTile(
    modifier: Modifier = Modifier,
    width: Dp = CARD_WIDTH,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(
        modifier =
            modifier
                .width(width)
                .onPreviewKeyEvent { event ->
                    // The remote's Menu key opens the game options, like a long press.
                    if (onLongClick != null && event.key == Key.Menu && event.type == KeyEventType.KeyUp) {
                        onLongClick()
                        true
                    } else {
                        false
                    }
                }.combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onLongClick = onLongClick,
                    onClick = onClick,
                ).border(3.dp, if (focused) MaterialTheme.colorScheme.onSurface else Color.Transparent, CARD_SHAPE)
                .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        content()
    }
}

@Composable
private fun GameCard(
    game: Game,
    onGame: (Game) -> Unit,
    onGameOptions: (Game) -> Unit,
) {
    FocusTile(onClick = { onGame(game) }, onLongClick = { onGameOptions(game) }) {
        LemuroidCoverImage(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(6.dp)),
            game = game,
        )
        Text(
            text = game.displayName(),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SystemCard(
    system: MetaSystemInfo,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    FocusTile(onClick = onClick) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(system.metaSystem.imageResId),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(16.dp),
            )
        }
        Text(
            text = system.getName(context),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.tv_games_count, system.count),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ActionChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        color = if (focused) colors.surface else colors.onSurface,
        style = MaterialTheme.typography.titleSmall,
        modifier =
            modifier
                .clip(RoundedCornerShape(50))
                .background(if (focused) colors.onSurface else colors.surfaceContainerHigh)
                .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 12.dp),
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PagedGameGrid(
    games: LazyPagingItems<Game>,
    onGame: (Game) -> Unit,
    onGameOptions: (Game) -> Unit,
    header: (@Composable () -> Unit)? = null,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        header?.invoke()
        if (games.itemCount == 0) {
            Text(
                text = stringResource(R.string.empty_view_default),
                modifier = Modifier.padding(32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CARD_WIDTH + 16.dp),
            modifier = Modifier.fillMaxSize().focusRestorer(),
            contentPadding = PaddingValues(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(games.itemCount, key = { index -> games.peek(index)?.id ?: -index }) { index ->
                games[index]?.let { GameCard(it, onGame, onGameOptions) }
            }
        }
    }
}

@Composable
private fun FavoritesScreen(
    retrogradeDb: RetrogradeDatabase,
    onGame: (Game) -> Unit,
    onGameOptions: (Game) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val flow = remember { buildFlowPaging(PAGE_SIZE, scope) { retrogradeDb.gameDao().selectFavorites() } }
    PagedGameGrid(flow.collectAsLazyPagingItems(), onGame, onGameOptions)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SystemsScreen(
    systems: List<MetaSystemInfo>,
    onSystem: (MetaSystemID) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(CARD_WIDTH + 16.dp),
        modifier = Modifier.fillMaxSize().focusRestorer(),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(systems, key = { it.metaSystem.name }) { system ->
            SystemCard(system) { onSystem(system.metaSystem) }
        }
    }
}

@Composable
private fun SystemGamesScreen(
    retrogradeDb: RetrogradeDatabase,
    system: MetaSystemID,
    onGame: (Game) -> Unit,
    onGameOptions: (Game) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val flow =
        remember(system) {
            val ids = system.systemIDs.map { it.dbname }
            buildFlowPaging(PAGE_SIZE, scope) {
                if (ids.size == 1) {
                    retrogradeDb.gameDao().selectBySystem(ids[0])
                } else {
                    retrogradeDb.gameDao().selectBySystems(ids)
                }
            }
        }
    PagedGameGrid(flow.collectAsLazyPagingItems(), onGame, onGameOptions) {
        Text(
            text = stringResource(system.titleResId),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 32.dp, top = 32.dp),
        )
    }
}

@Composable
private fun SearchScreen(
    retrogradeDb: RetrogradeDatabase,
    onGame: (Game) -> Unit,
    onGameOptions: (Game) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val flow =
        remember(query) {
            buildFlowPaging(PAGE_SIZE, scope) { retrogradeDb.gameSearchDao().search(query) }
        }
    PagedGameGrid(flow.collectAsLazyPagingItems(), onGame, onGameOptions) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.tv_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            modifier = Modifier.padding(start = 32.dp, top = 32.dp, end = 32.dp).width(480.dp),
        )
    }
}

@Composable
private fun SettingsScreen(
    home: TVHomeViewModel.HomeViewState,
    actions: TVActions,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.title_settings), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        ActionChip(stringResource(R.string.tv_all_settings), onClick = actions.openSettings)
        ActionChip(stringResource(R.string.tv_choose_roms_folder), onClick = actions.chooseRomsFolder)
        if (home.scanInProgress) {
            ActionChip(stringResource(R.string.stop)) {
                LibraryIndexScheduler.cancelLibrarySync(actions.appContext)
            }
        } else {
            ActionChip(stringResource(R.string.rescan)) {
                LibraryIndexScheduler.scheduleLibrarySync(actions.appContext)
            }
        }
        Spacer(Modifier.height(16.dp))
        ActionChip(stringResource(R.string.tv_classic_interface), onClick = actions.useClassicInterface)
        Text(
            text = stringResource(R.string.tv_classic_interface_message),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun GameOptionsDialog(
    game: Game,
    gameInteractor: GameInteractor,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(game.displayName(), maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            val firstAction = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { firstAction.requestFocus() } }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogAction(stringResource(R.string.game_context_menu_resume), Modifier.focusRequester(firstAction)) {
                    gameInteractor.onGamePlay(game)
                    onDismiss()
                }
                DialogAction(stringResource(R.string.game_context_menu_restart)) {
                    gameInteractor.onGameRestart(game)
                    onDismiss()
                }
                val favoriteText =
                    if (game.isFavorite) {
                        R.string.game_context_menu_remove_from_favorites
                    } else {
                        R.string.game_context_menu_add_to_favorites
                    }
                DialogAction(stringResource(favoriteText)) {
                    gameInteractor.onFavoriteToggle(game, !game.isFavorite)
                    onDismiss()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun DialogAction(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ActionChip(text, modifier, onClick)
}

private const val PAGE_SIZE = 30
private const val SECTION_SWITCH_DELAY_MS = 350L
