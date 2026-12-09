package com.swordfish.lemuroid.app.tv.folderpicker

import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import androidx.annotation.NonNull
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.leanback.widget.GuidanceStylist
import androidx.leanback.widget.GuidedAction
import com.swordfish.lemuroid.R
import java.io.File

class TVFolderPickerStorageFragment : GuidedStepSupportFragment() {
    @NonNull
    override fun onCreateGuidance(savedInstanceState: Bundle?): GuidanceStylist.Guidance {
        val title = resources.getString(R.string.tv_folder_storage_title)
        val description = resources.getString(R.string.tv_folder_picker_title)
        return GuidanceStylist.Guidance(title, "", description, null)
    }

    override fun onCreateButtonActions(
        actions: MutableList<GuidedAction>,
        savedInstanceState: Bundle?,
    ) {
        super.onCreateButtonActions(actions, savedInstanceState)
        addAction(
            actions,
            ACTION_CANCEL,
            resources.getString(R.string.tv_folder_picker_action_cancel),
            "",
        )
    }

    override fun onCreateActions(
        actions: MutableList<GuidedAction>,
        savedInstanceState: Bundle?,
    ) {
        super.onCreateActions(actions, savedInstanceState)
        val appRoots = runCatching { retrieveStorageRoots() }.getOrNull().orEmpty()
        val storageRoots =
            (appRoots.ifEmpty { listOf(Environment.getExternalStorageDirectory()) } + retrieveRemovableRoots())
                .distinctBy { it.absolutePath }

        val names = runCatching { volumeNames() }.getOrNull().orEmpty()
        storageRoots
            .forEachIndexed { index, file ->
                val storageName =
                    if (index == 0) {
                        resources.getString(R.string.tv_folder_storage_primary)
                    } else {
                        names[file.absolutePath]
                            ?: resources.getString(R.string.tv_folder_storage_secondary, index.toString())
                    }
                addAction(actions, ACTION_NAVIGATE, storageName, file.absolutePath)
            }
    }

    private fun retrieveStorageRoots(): List<File> =
        requireContext()
            .getExternalFilesDirs(null)
            .filterNotNull()
            .map { it.absolutePath }
            .map { File(it.substring(0, it.indexOf("/Android/data/"))) }
            .filter { it.exists() }

    /**
     * Lemuroid-S: USB drives, which Android doesn't count as app storage: every readable volume
     * mounted under /storage (except the device's own storage, already listed).
     */
    private fun retrieveRemovableRoots(): List<File> =
        runCatching {
            File("/storage")
                .listFiles()
                .orEmpty()
                .filter { it.name != "emulated" && it.name != "self" && it.isDirectory && it.canRead() }
                .sortedBy { it.name }
        }.getOrDefault(emptyList())

    /** Lemuroid-S: the names Android gives the storage volumes (e.g. the USB drive's label), by path. */
    private fun volumeNames(): Map<String, String> {
        val context = requireContext()
        val storageManager = context.getSystemService(StorageManager::class.java) ?: return emptyMap()
        return storageManager.storageVolumes
            .mapNotNull { volume ->
                val path = volumePath(volume) ?: return@mapNotNull null
                path to volume.getDescription(context)
            }.toMap()
    }

    private fun volumePath(volume: StorageVolume): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            volume.directory?.absolutePath
        } else {
            runCatching { (volume.javaClass.getMethod("getPathFile").invoke(volume) as File).absolutePath }.getOrNull()
        }

    override fun onGuidedActionClicked(action: GuidedAction) {
        when (action.id) {
            ACTION_CANCEL -> activity?.finish()
            else -> (activity as TVFolderPickerActivity).navigateTo(action.description.toString())
        }
    }

    private fun addAction(
        actions: MutableList<GuidedAction>,
        id: Long,
        title: String,
        desc: String,
    ) {
        actions.add(
            GuidedAction
                .Builder(activity)
                .id(id)
                .title(title)
                .description(desc)
                .build(),
        )
    }

    companion object {
        private const val ACTION_CANCEL = 1L
        private const val ACTION_NAVIGATE = 2L
    }
}
