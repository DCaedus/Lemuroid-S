package com.swordfish.lemuroid.lib.saves

import com.swordfish.lemuroid.common.kotlin.runCatchingWithRetry
import com.swordfish.lemuroid.common.kotlin.writeBytesAtomic
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.saves.migrators.getSavesMigrator
import com.swordfish.lemuroid.lib.storage.DirectoriesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * In-game (battery) saves. They live only in the SAVES folder ([ExternalSavesStorage]): the
 * Lemuroid-S folder (saves/<system>/<rom>.srm) or the ROMs folder. App storage is a fallback used
 * while that folder can't be reached; anything left there moves into the folder on the next access.
 */
class SavesManager(
    private val directoriesManager: DirectoriesManager,
    private val externalSavesStorage: ExternalSavesStorage,
) {
    suspend fun getSaveRAM(
        game: Game,
        systemCoreConfig: SystemCoreConfig,
    ): ByteArray? {
        return withContext(Dispatchers.IO) {
            val result =
                runCatchingWithRetry(FILE_ACCESS_RETRIES) {
                    val save = findSave(game, readData = true)
                    if (save != null && save.data.isNotEmpty()) {
                        save.data
                    } else {
                        val savesMigrator = systemCoreConfig.getSavesMigrator()
                        savesMigrator?.loadPreviousSaveForGame(game, directoriesManager)
                    }
                }
            result.getOrNull()
        }
    }

    suspend fun setSaveRAM(
        game: Game,
        data: ByteArray,
    ) {
        if (data.isEmpty()) return
        withContext(Dispatchers.IO) {
            val fileName = getSaveRAMFileName(game)
            val fallbackFile = getFallbackFile(fileName)
            val savedToFolder =
                ExternalSavesStorage.safely("write save") {
                    val folder = externalSavesStorage.savesFolder(game) ?: return@safely false
                    folder.write(fileName, data)
                    true
                } == true

            if (savedToFolder) {
                fallbackFile.delete()
            } else {
                runCatchingWithRetry(FILE_ACCESS_RETRIES) { fallbackFile.writeBytesAtomic(data) }
            }
        }
    }

    suspend fun getSaveRAMInfo(game: Game): SaveInfo {
        return withContext(Dispatchers.IO) {
            val save = findSave(game, readData = false)
            SaveInfo(save != null, save?.lastModified ?: 0)
        }
    }

    /** Moves [game]'s battery save from app storage into the SAVES folder, if one is left there. */
    suspend fun moveFallbackToFolder(game: Game) {
        withContext(Dispatchers.IO) {
            ExternalSavesStorage.safely("move save") {
                val folder = externalSavesStorage.savesFolder(game) ?: return@safely
                moveFallbackToFolder(getFallbackFile(getSaveRAMFileName(game)), folder)
            }
        }
    }

    /**
     * Finds [game]'s save: in its SAVES folder (also under RetroArch's ".sav" name), then among
     * imported saves at the top of the saves folder, then in app storage. With [readData] false only
     * the date is read.
     */
    private fun findSave(
        game: Game,
        readData: Boolean,
    ): ExternalSavesStorage.ExternalFile? {
        val fileName = getSaveRAMFileName(game)
        val savName = fileName.removeSuffix(".srm") + ".sav"
        val fallbackFile = getFallbackFile(fileName)

        val fromFolder =
            ExternalSavesStorage.safely("read save") {
                val folder = externalSavesStorage.savesFolder(game) ?: return@safely null
                moveFallbackToFolder(fallbackFile, folder)
                listOfNotNull(folder, externalSavesStorage.importedSavesFolder())
                    .firstNotNullOfOrNull { it.find(fileName, readData) ?: it.find(savName, readData) }
            }
        if (fromFolder != null) return fromFolder

        if (!fallbackFile.exists() || fallbackFile.length() == 0L) return null
        val data = if (readData) fallbackFile.readBytes() else ByteArray(0)
        return ExternalSavesStorage.ExternalFile(data, fallbackFile.lastModified())
    }

    private fun ExternalSavesStorage.SaveFolder.find(
        fileName: String,
        readData: Boolean,
    ): ExternalSavesStorage.ExternalFile? {
        val lastModified = lastModifiedTimes()[fileName] ?: return null
        if (!readData) return ExternalSavesStorage.ExternalFile(ByteArray(0), lastModified)
        return read(fileName)?.takeIf { it.data.isNotEmpty() }
    }

    /** Copies [file] into [folder] unless the folder's copy is clearly newer, then deletes [file]. */
    private fun moveFallbackToFolder(
        file: File,
        folder: ExternalSavesStorage.SaveFolder,
    ) {
        if (!file.exists()) return
        if (file.length() > 0) {
            val folderTime = folder.lastModifiedTimes()[file.name]
            // The copy in app storage exists because a write to the folder failed, so it wins unless
            // the folder's copy is clearly newer.
            if (folderTime == null || folderTime <= file.lastModified() + SYNC_TOLERANCE_MS) {
                folder.write(file.name, file.readBytes())
            }
        }
        file.delete()
    }

    /**
     * Lemuroid-S: some cores keep their own save files instead of a battery save: FinalBurn Neo writes
     * each arcade game's settings and high scores (<game>.fs) and memory cards (<game>.memcard) to
     * <app storage>/saves/fbneo. Cores can only write to app storage, so before a game starts its files
     * are copied there from the game's SAVES folder (Lemuroid-S/saves/fbneo), if newer or missing.
     */
    suspend fun restoreCoreFiles(game: Game) {
        val directory = coreFilesDirectory(game) ?: return
        withContext(Dispatchers.IO) {
            ExternalSavesStorage.safely("restore core files") {
                val folder = externalSavesStorage.savesFolder(game) ?: return@safely
                val stem = game.fileName.substringBeforeLast(".")
                val folderTimes = folder.lastModifiedTimes()
                for (extension in CORE_FILE_EXTENSIONS) {
                    val name = "$stem.$extension"
                    val folderTime = folderTimes[name] ?: continue
                    val local = File(directory, name)
                    if (local.exists() && local.lastModified() + SYNC_TOLERANCE_MS >= folderTime) continue
                    val data = folder.read(name)?.data?.takeIf { it.isNotEmpty() } ?: continue
                    directory.mkdirs()
                    local.writeBytesAtomic(data)
                    local.setLastModified(folderTime)
                }
            }
        }
    }

    /**
     * Lemuroid-S: moves the core's own save files (see [restoreCoreFiles]) of [game] from app storage
     * into its SAVES folder, so they live with the other saves (and survive uninstalling). Run after
     * playing (app start, back to the app); the game copies them back when it starts.
     */
    suspend fun moveCoreFilesToFolder(game: Game) {
        val directory = coreFilesDirectory(game) ?: return
        withContext(Dispatchers.IO) {
            ExternalSavesStorage.safely("move core files") {
                val folder = externalSavesStorage.savesFolder(game) ?: return@safely
                val stem = game.fileName.substringBeforeLast(".")
                for (extension in CORE_FILE_EXTENSIONS) {
                    moveFallbackToFolder(File(directory, "$stem.$extension"), folder)
                }
            }
        }
    }

    /** Lemuroid-S: the app storage folder where [game]'s core writes its own save files, if it does. */
    private fun coreFilesDirectory(game: Game): File? =
        CORE_FILE_FOLDERS[game.systemId]?.let { File(directoriesManager.getSavesDirectory(), it) }

    fun saveRAMFileName(game: Game) = getSaveRAMFileName(game)

    private fun getFallbackFile(fileName: String): File = File(directoriesManager.getSavesDirectory(), fileName)

    /** This name should make it compatible with RetroArch so that users can freely sync saves across the two application. */
    private fun getSaveRAMFileName(game: Game) = "${game.fileName.substringBeforeLast(".")}.srm"

    companion object {
        /** Lemuroid-S: system id -> folder (in app storage saves) where its core writes its own save files. */
        val CORE_FILE_FOLDERS = mapOf("fbneo" to "fbneo")
        private val CORE_FILE_EXTENSIONS = listOf("fs", "memcard")
        private const val FILE_ACCESS_RETRIES = 3
        const val SYNC_TOLERANCE_MS = 10_000L
    }
}
