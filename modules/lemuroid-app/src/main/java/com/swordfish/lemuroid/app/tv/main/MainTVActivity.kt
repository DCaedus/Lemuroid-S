package com.swordfish.lemuroid.app.tv.main

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.main.FirstLaunchSetup
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import com.swordfish.lemuroid.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.shared.game.BaseGameActivity
import com.swordfish.lemuroid.app.shared.game.GameLaunchHost
import com.swordfish.lemuroid.app.shared.game.GameLauncher
import com.swordfish.lemuroid.app.shared.main.BusyActivity
import com.swordfish.lemuroid.app.shared.main.GameLaunchTaskHandler
import com.swordfish.lemuroid.app.tv.channel.ChannelUpdateWork
import com.swordfish.lemuroid.app.tv.compose.TVActions
import com.swordfish.lemuroid.app.tv.compose.TVApp
import com.swordfish.lemuroid.app.tv.favorites.TVFavoritesFragment
import com.swordfish.lemuroid.app.tv.games.TVGamesFragment
import com.swordfish.lemuroid.app.tv.home.TVHomeFragment
import com.swordfish.lemuroid.app.tv.search.TVSearchFragment
import com.swordfish.lemuroid.app.tv.setup.TVSetupActivity
import com.swordfish.lemuroid.app.tv.shared.BaseTVActivity
import com.swordfish.lemuroid.app.tv.shared.TVHelper
import com.swordfish.lemuroid.app.tv.shared.TVUpdateDialogs
import com.swordfish.lemuroid.common.coroutines.launchOnState
import com.swordfish.lemuroid.common.coroutines.safeCollect
import com.swordfish.lemuroid.common.coroutines.safeLaunch
import com.swordfish.lemuroid.lib.injection.PerActivity
import com.swordfish.lemuroid.lib.injection.PerFragment
import com.swordfish.lemuroid.lib.library.covers.CustomCoverManager
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.savesync.SaveSyncManager
import dagger.Provides
import dagger.android.ContributesAndroidInjector
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@OptIn(DelicateCoroutinesApi::class)
class MainTVActivity :
    BaseTVActivity(),
    BusyActivity,
    GameLaunchHost {
    @Inject
    lateinit var gameLaunchTaskHandler: GameLaunchTaskHandler

    @Inject
    lateinit var gameInteractor: GameInteractor

    @Inject
    lateinit var retrogradeDb: RetrogradeDatabase

    @Inject
    lateinit var saveSyncManager: SaveSyncManager

    var mainViewModel: MainTVViewModel? = null

    override fun activity(): Activity = this

    override fun isBusy(): Boolean = mainViewModel?.inProgress?.value ?: false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val factory = MainTVViewModel.Factory(applicationContext)
        val viewModel = ViewModelProvider(this, factory).get(MainTVViewModel::class.java)
        mainViewModel = viewModel

        // Lemuroid-S: the new (Compose) TV interface, or the classic Leanback one (see TVHelper).
        if (TVHelper.useNewInterface(this)) {
            val actions =
                TVActions(
                    appContext = applicationContext,
                    gameInteractor = gameInteractor,
                    openSettings = { MainActivity.startTVSettings(this, it) },
                    saveSyncManager = saveSyncManager,
                    chooseRomsFolder = { TVHelper.launchRomsFolderPicker(this) },
                    useClassicInterface = {
                        TVHelper.setNewInterface(this, false)
                        recreate()
                    },
                )
            setContent { TVApp(retrogradeDb, actions, viewModel.inProgress) }
        } else {
            setContentView(R.layout.activity_tv_main)
            launchOnState(Lifecycle.State.CREATED) {
                viewModel.inProgress.safeCollect {
                    findViewById<View>(R.id.tv_loading).isVisible = it
                }
            }
        }

        ensureLegacyStoragePermissionsIfNeeded()
        TVUpdateDialogs.attach(this)

        // Lemuroid-S: first launch on a TV opens the TV setup.
        if (savedInstanceState == null && !FirstLaunchSetup.isDone(applicationContext)) {
            TVSetupActivity.start(this)
        }
        if (savedInstanceState == null) openLastGameIfAsked()
    }

    /** Lemuroid-S: "Open last game on start" (Settings > Interface), as on phones. */
    private fun openLastGameIfAsked() {
        if (intent?.action != Intent.ACTION_MAIN) return
        if (!FirstLaunchSetup.isDone(applicationContext)) return
        val enabled =
            com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
                .getSharedPreferences(applicationContext)
                .getBoolean(getString(R.string.pref_key_open_last_game), false)
        if (!enabled) return
        lifecycleScope.launch {
            val game =
                withContext(Dispatchers.IO) { retrogradeDb.gameDao().asyncSelectFirstRecents(1).firstOrNull() }
            if (game != null) gameInteractor.onGamePlay(game)
        }
    }

    // Lemuroid-S: the game screen's result through the activity result API (was onActivityResult).
    private val gameLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            onGameFinished(result.resultCode, result.data)
        }

    override fun launchGameActivity(intent: Intent) = gameLauncher.launch(intent)

    private fun onGameFinished(
        resultCode: Int,
        data: Intent?,
    ) {
        GlobalScope.safeLaunch {
            gameLaunchTaskHandler.handleGameFinish(false, this@MainTVActivity, resultCode, data)
            ChannelUpdateWork.enqueue(applicationContext)
        }
    }

    private fun ensureLegacyStoragePermissionsIfNeeded() {
        // Lemuroid-S: only Android 10 and older read a ROMs folder with the storage permission; newer
        // TVs without a folder picker use the app's own folder, which needs no permission.
        if (TVHelper.isSAFSupported(this) || Build.VERSION.SDK_INT > Build.VERSION_CODES.Q || hasLegacyPermissions()) {
            return
        }

        val requestPermission = ActivityResultContracts.RequestPermission()
        val requestPermissionLauncher =
            registerForActivityResult(requestPermission) { isGranted ->
                if (!isGranted) {
                    finish()
                }
            }
        requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private fun hasLegacyPermissions(): Boolean {
        val result = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
        return result == PackageManager.PERMISSION_GRANTED
    }

    @dagger.Module
    abstract class Module {
        @PerFragment
        @ContributesAndroidInjector(modules = [TVHomeFragment.Module::class])
        abstract fun tvHomeFragment(): TVHomeFragment

        @PerFragment
        @ContributesAndroidInjector(modules = [TVGamesFragment.Module::class])
        abstract fun tvGamesFragment(): TVGamesFragment

        @PerFragment
        @ContributesAndroidInjector(modules = [TVSearchFragment.Module::class])
        abstract fun tvSearchFragment(): TVSearchFragment

        @PerFragment
        @ContributesAndroidInjector(modules = [TVFavoritesFragment.Module::class])
        abstract fun tvFavoritesFragment(): TVFavoritesFragment

        @dagger.Module
        companion object {
            @Provides
            @PerActivity
            @JvmStatic
            fun gameInteractor(
                activity: MainTVActivity,
                retrogradeDb: RetrogradeDatabase,
                shortcutsGenerator: ShortcutsGenerator,
                gameLauncher: GameLauncher,
                customCoverManager: CustomCoverManager,
            ) = GameInteractor(activity, retrogradeDb, true, shortcutsGenerator, gameLauncher, customCoverManager)
        }
    }
}
