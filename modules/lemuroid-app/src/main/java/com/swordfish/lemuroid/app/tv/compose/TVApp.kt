package com.swordfish.lemuroid.app.tv.compose

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.core.content.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.main.CustomNameDialog
import com.swordfish.lemuroid.app.mobile.feature.main.softCornerLight
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.AppTheme
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidCoverImage
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.LemuroidLayout
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.THEME_LIGHT
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.THEME_SYSTEM
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.rememberStringPreference
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.app.shared.systems.MetaSystemInfo
import com.swordfish.lemuroid.app.tv.home.TVHomeViewModel
import com.swordfish.lemuroid.common.paging.buildFlowPaging
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/**
 * Lemuroid-S: the TV interface, built with Compose. Kept as plain and light as Leanback: a side
 * menu, rows, grids or a list of covers, a coloured focus outline, no animations beyond the cover
 * fade, on the same coloured background as the phone.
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

private class GameCallbacks(
    val onGame: (Game) -> Unit,
    val onOptions: (Game) -> Unit,
)

private val RAIL_WIDTH = 200.dp
private val HOME_CARD_WIDTH = 150.dp
private val LARGE_CARD_WIDTH = 180.dp
private val SMALL_CARD_WIDTH = 120.dp
private val COVER_SHAPE = RoundedCornerShape(12.dp)

@Composable
fun TVApp(
    retrogradeDb: RetrogradeDatabase,
    actions: TVActions,
    busy: Flow<Boolean>,
) {
    // TVs are dark unless the light theme is chosen ("Follow system" is usually light on a TV).
    val themeChoice by rememberStringPreference(stringResource(R.string.pref_key_theme), THEME_SYSTEM)
    AppTheme(darkTheme = themeChoice != THEME_LIGHT) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            TVContent(retrogradeDb, actions, busy)
        }
    }
}

@Composable
private fun TVContent(
    retrogradeDb: RetrogradeDatabase,
    actions: TVActions,
    busy: Flow<Boolean>,
) {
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

    val callbacks =
        remember(actions) { GameCallbacks({ actions.gameInteractor.onGamePlay(it) }, { optionsFor = it }) }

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
                    HomeScreen(home, callbacks, actions) {
                        openSystem = it.name
                        section = TVSection.SYSTEMS
                    }
                }

                TVSection.FAVORITES -> {
                    val scope = rememberCoroutineScope()
                    val games =
                        remember { buildFlowPaging(PAGE_SIZE, scope) { retrogradeDb.gameDao().selectFavorites() } }
                    GamesPage(stringResource(R.string.favorites), TVLayoutKey.FAVORITES, games, callbacks)
                }

                TVSection.SYSTEMS -> {
                    val system = openSystem?.let { name -> MetaSystemID.entries.firstOrNull { it.name == name } }
                    if (system == null) {
                        SystemsScreen(home.metaSystems) { openSystem = it.name }
                    } else {
                        val scope = rememberCoroutineScope()
                        val games =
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
                        GamesPage(
                            stringResource(system.titleResId),
                            TVLayoutKey.SYSTEM_GAMES,
                            games,
                            callbacks,
                            autoFocus = true,
                        )
                    }
                }

                TVSection.SEARCH -> {
                    SearchScreen(retrogradeDb, callbacks)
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

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SideMenu(
    selected: TVSection,
    onSelected: (TVSection) -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    // Pages switch while moving up and down the menu (after a short pause, like Leanback). Only then:
    // when the focus lands here for another reason (a page changing under it), nothing switches.
    var browsing by remember { mutableStateOf(false) }

    Column(
        modifier =
            Modifier
                .width(RAIL_WIDTH)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f))
                .padding(vertical = 32.dp, horizontal = 12.dp)
                .onFocusChanged { if (!it.hasFocus) browsing = false }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        (event.key == Key.DirectionUp || event.key == Key.DirectionDown)
                    ) {
                        browsing = true
                    }
                    false
                }.focusRestorer(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.lemuroid_name),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 12.dp, bottom = 20.dp),
        )
        TVSection.entries.forEach { item ->
            val interaction = remember { MutableInteractionSource() }
            val isFocused by interaction.collectIsFocusedAsState()
            LaunchedEffect(isFocused, browsing) {
                if (isFocused && browsing && item != selected) {
                    delay(SECTION_SWITCH_DELAY_MS)
                    onSelected(item)
                }
            }
            val colors = MaterialTheme.colorScheme
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(if (item == selected) Modifier.focusRequester(firstFocus) else Modifier)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                isFocused -> colors.primary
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
                        isFocused -> colors.onPrimary
                        item == selected -> colors.onPrimaryContainer
                        else -> colors.onBackground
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
    callbacks: GameCallbacks,
    actions: TVActions,
    onSystem: (MetaSystemID) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().focusRestorer(),
        contentPadding = PaddingValues(vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        if (home.recentGames.isNotEmpty()) {
            item("recents") { GameRow(R.string.tv_home_section_recents, home.recentGames, callbacks) }
        }
        if (home.favoritesGames.isNotEmpty()) {
            item("favorites") { GameRow(R.string.favorites, home.favoritesGames, callbacks) }
        }
        if (home.metaSystems.isNotEmpty()) {
            item("systems") {
                RowSection(R.string.title_systems) {
                    LazyRow(
                        modifier = Modifier.focusRestorer(),
                        contentPadding = PaddingValues(horizontal = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(home.metaSystems, key = { it.metaSystem.name }) { system ->
                            SystemCard(system, HOME_CARD_WIDTH) { onSystem(system.metaSystem) }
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
    callbacks: GameCallbacks,
) {
    RowSection(title) {
        LazyRow(
            modifier = Modifier.focusRestorer(),
            contentPadding = PaddingValues(horizontal = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(games, key = { it.id }) { game -> GameCard(game, HOME_CARD_WIDTH, callbacks) }
        }
    }
}

@Composable
private fun RowSection(
    title: Int,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
        content()
    }
}

/**
 * A focusable tile: rounded artwork that gets an outline in the theme colour when focused (cheap to
 * draw: no scaling, shadows or animations), with its texts below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FocusTile(
    width: Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    artwork: @Composable (Modifier) -> Unit,
    texts: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val outline = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent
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
                ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        artwork(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(3.dp, outline, COVER_SHAPE)
                .padding(3.dp)
                .clip(COVER_SHAPE),
        )
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            val textColor = if (focused) MaterialTheme.colorScheme.primary else LocalContentColor.current
            CompositionLocalProvider(LocalContentColor provides textColor) {
                texts()
            }
        }
    }
}

@Composable
private fun GameCard(
    game: Game,
    width: Dp,
    callbacks: GameCallbacks,
    modifier: Modifier = Modifier,
) {
    FocusTile(
        width = width,
        onClick = { callbacks.onGame(game) },
        onLongClick = { callbacks.onOptions(game) },
        modifier = modifier,
        artwork = { LemuroidCoverImage(modifier = it, game = game) },
    ) {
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
    width: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    FocusTile(
        width = width,
        onClick = onClick,
        modifier = modifier,
        artwork = {
            Box(
                modifier = it.background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(system.metaSystem.imageResId),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                )
            }
        },
    ) {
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
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val content = if (focused) colors.onPrimary else colors.onSurface
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(50))
                .background(if (focused) colors.primary else colors.surfaceContainerHigh)
                .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        Text(text = text, color = content, style = MaterialTheme.typography.titleSmall)
    }
}

/** Lemuroid-S: the layout each TV page uses (large tiles, small tiles or a list), remembered per page. */
private enum class TVLayoutKey(
    val preferenceKey: String,
    val default: LemuroidLayout,
) {
    FAVORITES("tv_view_layout_favorites", LemuroidLayout.TILES_LARGE),
    SYSTEM_GAMES("tv_view_layout_system_games", LemuroidLayout.TILES_LARGE),
    SEARCH("tv_view_layout_search", LemuroidLayout.LIST),
}

@Composable
private fun rememberTVLayout(key: TVLayoutKey): LemuroidLayout {
    val context = LocalContext.current
    val preferences = remember { SharedPreferencesHelper.getSharedPreferences(context.applicationContext) }

    fun read(prefs: SharedPreferences) =
        prefs.getString(key.preferenceKey, null)?.let { name -> LemuroidLayout.entries.firstOrNull { it.name == name } }
            ?: key.default
    var layout by remember(key) { mutableStateOf(read(preferences)) }
    DisposableEffect(key) {
        val listener =
            SharedPreferences.OnSharedPreferenceChangeListener { prefs, changed ->
                if (changed == key.preferenceKey) layout = read(prefs)
            }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return layout
}

private fun nextTVLayout(
    context: Context,
    key: TVLayoutKey,
    current: LemuroidLayout,
) {
    val layouts = LemuroidLayout.entries
    val next = layouts[(layouts.indexOf(current) + 1) % layouts.size]
    SharedPreferencesHelper.getSharedPreferences(context.applicationContext).edit {
        putString(key.preferenceKey, next.name)
    }
}

/** A page of games: a header (title and layout button), then the games in the chosen layout. */
@Composable
private fun GamesPage(
    title: String,
    layoutKey: TVLayoutKey,
    gamesFlow: Flow<androidx.paging.PagingData<Game>>,
    callbacks: GameCallbacks,
    autoFocus: Boolean = false,
    header: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val games = gamesFlow.collectAsLazyPagingItems()
    val layout = rememberTVLayout(layoutKey)

    // [autoFocus]: the first game takes the focus once the page has games (a console's games, opened
    // from its tile), so the focus never falls back on the side menu.
    val firstGame = remember { FocusRequester() }
    var focusedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(games.itemCount > 0) {
        if (autoFocus && !focusedOnce && games.itemCount > 0) {
            runCatching { firstGame.requestFocus() }
            focusedOnce = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 28.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (header != null) {
                Box(modifier = Modifier.weight(1f)) { header() }
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ActionChip(stringResource(layout.labelId), icon = layout.icon) { nextTVLayout(context, layoutKey, layout) }
        }
        if (games.itemCount == 0) {
            Text(
                text = stringResource(R.string.empty_view_default),
                modifier = Modifier.padding(32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when (layout) {
            LemuroidLayout.LIST -> GamesList(games, callbacks, firstGame)
            LemuroidLayout.TILES_SMALL -> GamesGrid(games, SMALL_CARD_WIDTH, callbacks, firstGame)
            LemuroidLayout.TILES_LARGE -> GamesGrid(games, LARGE_CARD_WIDTH, callbacks, firstGame)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GamesGrid(
    games: LazyPagingItems<Game>,
    cardWidth: Dp,
    callbacks: GameCallbacks,
    firstGame: FocusRequester,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(cardWidth + 12.dp),
        modifier = Modifier.fillMaxSize().focusRestorer(),
        contentPadding = PaddingValues(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(games.itemCount, key = { index -> games.peek(index)?.id ?: -index }) { index ->
            games[index]?.let { game ->
                GameCard(
                    game,
                    cardWidth,
                    callbacks,
                    if (index == 0) Modifier.focusRequester(firstGame) else Modifier,
                )
            }
        }
    }
}

/**
 * The list layout: names on the left, the focused game's artwork big on the right, which suits a
 * TV's wide screen.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun GamesList(
    games: LazyPagingItems<Game>,
    callbacks: GameCallbacks,
    firstGame: FocusRequester,
) {
    val context = LocalContext.current
    var shown by remember { mutableStateOf<Game?>(null) }
    if (shown == null && games.itemCount > 0) shown = games.peek(0)

    Row(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxHeight().focusRestorer(),
            contentPadding = PaddingValues(start = 24.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(games.itemCount, key = { index -> games.peek(index)?.id ?: -index }) { index ->
                val game = games[index] ?: return@items
                val interaction = remember { MutableInteractionSource() }
                val focused by interaction.collectIsFocusedAsState()
                LaunchedEffect(focused) { if (focused) shown = game }
                val colors = MaterialTheme.colorScheme
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .then(if (index == 0) Modifier.focusRequester(firstGame) else Modifier)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (focused) colors.primary else Color.Transparent)
                            .onPreviewKeyEvent { event ->
                                if (event.key == Key.Menu && event.type == KeyEventType.KeyUp) {
                                    callbacks.onOptions(game)
                                    true
                                } else {
                                    false
                                }
                            }.combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onLongClick = { callbacks.onOptions(game) },
                                onClick = { callbacks.onGame(game) },
                            ).padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = game.displayName(),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (focused) colors.onPrimary else colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = systemName(context, game),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (focused) colors.onPrimary else colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(0.8f).fillMaxHeight().padding(end = 32.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            shown?.let { game ->
                LemuroidCoverImage(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .border(3.dp, MaterialTheme.colorScheme.primary, COVER_SHAPE)
                            .padding(3.dp)
                            .clip(COVER_SHAPE),
                    game = game,
                )
                Text(
                    text = game.displayName(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = systemName(context, game),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun systemName(
    context: Context,
    game: Game,
): String = runCatching { context.getString(GameSystem.findById(game.systemId).titleResId) }.getOrDefault("")

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SystemsScreen(
    systems: List<MetaSystemInfo>,
    onSystem: (MetaSystemID) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.title_systems),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 32.dp, top = 28.dp, bottom = 8.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(LARGE_CARD_WIDTH + 12.dp),
            modifier = Modifier.fillMaxSize().focusRestorer(),
            contentPadding = PaddingValues(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(systems, key = { it.metaSystem.name }) { system ->
                SystemCard(system, LARGE_CARD_WIDTH) { onSystem(system.metaSystem) }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    retrogradeDb: RetrogradeDatabase,
    callbacks: GameCallbacks,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val games =
        remember(query) {
            buildFlowPaging(PAGE_SIZE, scope) { retrogradeDb.gameSearchDao().search(query) }
        }
    GamesPage(stringResource(R.string.title_search), TVLayoutKey.SEARCH, games, callbacks) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.tv_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            modifier = Modifier.width(480.dp),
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
    val context = LocalContext.current
    var renaming by remember { mutableStateOf(false) }
    val coverPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                gameInteractor.onSetCustomCoverUri(game, uri.toString())
                onDismiss()
            }
        }
    if (renaming) {
        CustomNameDialog(
            initialName = game.fileName,
            onDismiss = { renaming = false },
            onConfirm = { name ->
                gameInteractor.onSetCustomName(game, name)
                onDismiss()
            },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(game.displayName(), maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            val firstAction = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { firstAction.requestFocus() } }
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionChip(stringResource(R.string.game_context_menu_resume), Modifier.focusRequester(firstAction)) {
                    gameInteractor.onGamePlay(game)
                    onDismiss()
                }
                ActionChip(stringResource(R.string.game_context_menu_restart)) {
                    gameInteractor.onGameRestart(game)
                    onDismiss()
                }
                val favoriteText =
                    if (game.isFavorite) {
                        R.string.game_context_menu_remove_from_favorites
                    } else {
                        R.string.game_context_menu_add_to_favorites
                    }
                ActionChip(stringResource(favoriteText)) {
                    gameInteractor.onFavoriteToggle(game, !game.isFavorite)
                    onDismiss()
                }
                if (game.customName != null) {
                    ActionChip(stringResource(R.string.game_context_menu_remove_custom_name)) {
                        gameInteractor.onClearCustomName(game)
                        onDismiss()
                    }
                } else {
                    ActionChip(stringResource(R.string.game_context_menu_add_custom_name)) { renaming = true }
                }
                if (game.customCoverUri != null) {
                    ActionChip(stringResource(R.string.game_context_menu_remove_custom_artwork)) {
                        gameInteractor.onClearCustomCoverUri(game)
                        onDismiss()
                    }
                } else {
                    ActionChip(stringResource(R.string.game_context_menu_add_custom_artwork)) {
                        runCatching { coverPicker.launch("image/*") }
                            .onFailure {
                                android.widget.Toast
                                    .makeText(
                                        context,
                                        R.string.tv_no_file_picker,
                                        android.widget.Toast.LENGTH_LONG,
                                    ).show()
                            }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

private const val PAGE_SIZE = 30
private const val SECTION_SWITCH_DELAY_MS = 350L
