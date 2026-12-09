package com.swordfish.lemuroid.app.shared.library

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.swordfish.lemuroid.lib.library.CoreID

object LibraryIndexScheduler {
    val CORE_UPDATE_WORK_ID: String = CoreUpdateWork::class.java.simpleName
    val LIBRARY_INDEX_WORK_ID: String = LibraryIndexWork::class.java.simpleName

    fun scheduleLibrarySync(applicationContext: Context) {
        // Lemuroid-S: waits for the first-launch setup's Data saver card (see DownloadSettings).
        if (DownloadSettings.isChoicePending(applicationContext)) {
            DownloadSettings.deferScan(applicationContext)
            return
        }
        WorkManager
            .getInstance(applicationContext)
            .beginUniqueWork(
                LIBRARY_INDEX_WORK_ID,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                OneTimeWorkRequestBuilder<LibraryIndexWork>().build(),
            ).enqueue()
    }

    fun scheduleCoreUpdate(applicationContext: Context) {
        if (DownloadSettings.isChoicePending(applicationContext)) return
        WorkManager
            .getInstance(applicationContext)
            .beginUniqueWork(
                CORE_UPDATE_WORK_ID,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                coreWorkRequest(applicationContext, null, DownloadSettings.wifiOnly(applicationContext)),
            ).enqueue()
    }

    /** Lemuroid-S: downloads [cores] now, or once on Wi-Fi when [wifiOnly]. */
    fun scheduleCoreDownload(
        applicationContext: Context,
        cores: List<CoreID>,
        wifiOnly: Boolean,
    ) {
        if (wifiOnly) {
            WorkManager
                .getInstance(applicationContext)
                .beginUniqueWork(
                    CORE_UPDATE_WORK_ID,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    coreWorkRequest(applicationContext, cores, true),
                ).enqueue()
            return
        }
        // Asked for on any connection: it must not wait behind downloads waiting for Wi-Fi. It
        // replaces them and the automatic core update is queued again after it.
        WorkManager
            .getInstance(applicationContext)
            .beginUniqueWork(
                CORE_UPDATE_WORK_ID,
                ExistingWorkPolicy.REPLACE,
                coreWorkRequest(applicationContext, cores, false),
            ).then(coreWorkRequest(applicationContext, null, DownloadSettings.wifiOnly(applicationContext)))
            .enqueue()
    }

    private fun coreWorkRequest(
        applicationContext: Context,
        cores: List<CoreID>?,
        wifiOnly: Boolean,
    ): OneTimeWorkRequest {
        val builder =
            OneTimeWorkRequestBuilder<CoreUpdateWork>()
                .setConstraints(networkConstraints(wifiOnly))
        if (cores !=
            null
        ) {
            builder.setInputData(workDataOf(CoreUpdateWork.KEY_CORES to cores.map { it.name }.toTypedArray()))
        }
        if (wifiOnly) builder.addTag(DownloadSettings.WAITS_FOR_WIFI_TAG)
        return builder.build()
    }

    fun networkConstraints(wifiOnly: Boolean): Constraints =
        Constraints
            .Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

    fun cancelLibrarySync(applicationContext: Context) {
        WorkManager.getInstance(applicationContext).cancelUniqueWork(LIBRARY_INDEX_WORK_ID)
    }

    fun cancelCoreUpdate(applicationContext: Context) {
        WorkManager.getInstance(applicationContext).cancelUniqueWork(CORE_UPDATE_WORK_ID)
    }
}
