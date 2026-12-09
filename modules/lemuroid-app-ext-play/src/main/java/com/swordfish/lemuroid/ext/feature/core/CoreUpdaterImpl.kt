package com.swordfish.lemuroid.ext.feature.core

import android.content.Context
import android.util.Log
import com.google.android.play.core.ktx.hasTerminalStatus
import com.google.android.play.core.ktx.requestCancelInstall
import com.google.android.play.core.ktx.requestInstall
import com.google.android.play.core.ktx.requestProgressFlow
import com.google.android.play.core.ktx.requestSessionStates
import com.google.android.play.core.ktx.sessionId
import com.google.android.play.core.splitinstall.SplitInstallManager
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import com.swordfish.lemuroid.common.coroutines.retry
import com.swordfish.lemuroid.lib.core.CoreUpdater
import com.swordfish.lemuroid.lib.core.CoresRelease
import com.swordfish.lemuroid.lib.core.NativeLibraries
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import com.swordfish.lemuroid.lib.storage.DirectoriesManager
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.takeWhile
import retrofit2.Retrofit
import java.io.File
import kotlin.time.Duration.Companion.seconds

class CoreUpdaterImpl(
    private val directoriesManager: DirectoriesManager,
    retrofit: Retrofit,
) : CoreUpdater {
    private val api = retrofit.create(CoreUpdater.CoreManagerApi::class.java)

    override suspend fun downloadCores(
        context: Context,
        coreIDs: List<CoreID>,
    ) {
        // Lemuroid-S: cores shipped inside the app (see lemuroid-included-cores) need no download.
        val includedLibraries = NativeLibraries.names(context)
        val coresToDownload = coreIDs.filter { it.libretroFileName !in includedLibraries }

        val installManager = SplitInstallManagerFactory.create(context)
        val installSession = installCores(installManager, coresToDownload, context)

        try {
            cancelPendingInstalls(installManager, installSession)
        } catch (e: Throwable) {
            log("Error while canceling pending installs: ${e.message}")
        }

        log("downloadCores has terminated")
    }

    // Lemuroid-S: Google Play doesn't say how big a core is before installing it, so the size is
    // the one of the same core in the release (CoresRelease).
    override suspend fun coreStatus(
        context: Context,
        coreIDs: List<CoreID>,
    ): Map<CoreID, CoreUpdater.CoreStatus> {
        val bundled = NativeLibraries.names(context)
        val installedModules = SplitInstallManagerFactory.create(context).installedModules
        val sharedPreferences = SharedPreferencesHelper.getSharedPreferences(context.applicationContext)
        return coreIDs.associateWith {
            val downloaded = computePlayModuleName(it) in installedModules
            val isBundled = !downloaded && it.libretroFileName in bundled
            val assetsReady = CoreID.getAssetManager(it).assetsReady(directoriesManager, sharedPreferences)
            CoreUpdater.CoreStatus(
                (downloaded || isBundled) && assetsReady,
                CoresRelease.downloadSize(NativeLibraries.runtimeAbi(context), it.libretroFileName),
                isBundled,
            )
        }
    }

    private suspend fun installCores(
        installManager: SplitInstallManager,
        coreIDs: List<CoreID>,
        context: Context,
    ): Int? {
        val installSession = requestCoresInstall(installManager, coreIDs)

        if (installSession != null) {
            try {
                waitForCompletion(installSession, installManager)
            } catch (e: Throwable) {
                log("Error while waiting for core install: ${e.message}")
            }
        }

        // Lemuroid-S: also when the core was already installed (a failed or outdated download of its
        // files is retried), and a failure is reported.
        installAssets(context, coreIDs)

        return installSession
    }

    private fun computePlayModuleName(it: CoreID) = "lemuroid_core_${it.coreName}"

    private suspend fun waitForCompletion(
        sessionId: Int,
        installManager: SplitInstallManager,
    ) {
        installManager
            .requestProgressFlow()
            .filter { it.sessionId() == sessionId }
            .onEach { log("Session status for id $sessionId updated to $it") }
            .takeWhile { !it.hasTerminalStatus }
            .catch { log("Error while waitingForCompletion $it") }
            .onCompletion { log("Terminating waitingForCompletion for session: $sessionId") }
            .collect()
    }

    private suspend fun requestCoresInstall(
        installManager: SplitInstallManager,
        coreIDs: List<CoreID>,
    ): Int? {
        val modulesToInstall =
            coreIDs
                .map { computePlayModuleName(it) }
                .filter { it !in installManager.installedModules }

        if (modulesToInstall.isEmpty()) {
            return null
        }

        log("Starting request install for the following modules: $modulesToInstall")

        val result =
            retry(RETRY_ATTEMPTS, RETRY_DELAY) {
                installManager.requestInstall(modulesToInstall)
            }

        return result.getOrNull()
    }

    private suspend fun installAssets(
        context: Context,
        coreIDs: List<CoreID>,
    ) {
        val sharedPreferences = SharedPreferencesHelper.getSharedPreferences(context.applicationContext)
        // One core failing doesn't stop the others; the first error is reported at the end.
        var error: Throwable? = null
        coreIDs.forEach { coreID ->
            runCatching {
                CoreID
                    .getAssetManager(
                        coreID,
                    ).retrieveAssetsIfNeeded(api, directoriesManager, sharedPreferences)
            }.onFailure { if (error == null) error = it }
        }
        error?.let { throw it }
    }

    private suspend fun cancelPendingInstalls(
        installManager: SplitInstallManager,
        currentSession: Int?,
    ) {
        log("Starting cancelPendingInstalls")

        val pending =
            retry(RETRY_ATTEMPTS, RETRY_DELAY) { installManager.requestSessionStates() }
                .getOrNull() ?: return

        pending
            .asFlow()
            .filter { !it.hasTerminalStatus && it.sessionId != currentSession }
            .onEach { cancelPendingInstall(installManager, it.sessionId) }
            .catch { log("Failed to cancel pending installs: ${it.message}") }
            .collect()

        log("Terminating cancelPendingInstalls")
    }

    private suspend fun cancelPendingInstall(
        installManager: SplitInstallManager,
        sessionId: Int,
    ) {
        try {
            installManager.requestCancelInstall(sessionId)
        } catch (e: Throwable) {
            log("Failed to cancel pending install for session: $sessionId")
        }
        log("Terminated cancel for session: $sessionId")
    }

    private fun log(message: String) {
        if (VERBOSE) {
            Log.i(TAG_LOG, message)
        }
    }

    companion object {
        // Sadly dynamic features need to be tested directly on GooglePlay. Let's leave logging on.
        private const val TAG_LOG = "CoreUpdaterImpl"
        private const val VERBOSE = true
        private const val RETRY_ATTEMPTS = 5
        private val RETRY_DELAY = 2.seconds
    }
}
