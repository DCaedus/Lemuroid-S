package com.swordfish.lemuroid.app.shared.storage

import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.database.CursorWrapper
import android.database.MatrixCursor
import android.database.MergeCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.lib.storage.DocumentFolder
import com.swordfish.lemuroid.lib.storage.MainFolder
import java.io.File
import java.io.FileNotFoundException

/**
 * Lemuroid-S: a "Lemuroid-S" entry in the sidebar of Android's file manager and file picker
 * (DocumentsUI and file managers built on it), like Dolphin's or RetroArch's. Not offered when picking a
 * whole folder (no FLAG_SUPPORTS_IS_CHILD), so it can't be chosen as the ROMs or Lemuroid-S folder itself.
 * It shows:
 *
 *  - the user's Lemuroid-S folder, wherever it was picked (internal storage, SD card, USB): nothing is
 *    copied, every request is passed on to that folder with the access Lemuroid-S already has;
 *  - "App saves": saves the cores write themselves in app storage (PSP, 3DS, DOS, and saves kept
 *    there while the Lemuroid-S folder couldn't be reached), hidden by Android 11+ otherwise.
 *
 * Cores, the game database and other app files are not shown. Protected by MANAGE_DOCUMENTS, which
 * only the system holds: other apps reach it only through files the user picks.
 */
class LemuroidDocumentsProvider : DocumentsProvider() {
    override fun onCreate(): Boolean = true

    private val appContext get() = requireNotNull(context)
    private val resolver get() = appContext.contentResolver
    private val authority get() = "${appContext.packageName}.documents"

    /** Any listing shown: one uri, so a change anywhere refreshes the open folder. */
    private val changesUri get() = DocumentsContract.buildRootsUri(authority)

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val result = MatrixCursor(projection ?: ROOT_PROJECTION)
        result.newRow().apply {
            add(Root.COLUMN_ROOT_ID, ROOT_ID)
            add(Root.COLUMN_DOCUMENT_ID, ROOT_DOCUMENT)
            add(Root.COLUMN_TITLE, MainFolder.FOLDER_NAME)
            add(Root.COLUMN_ICON, R.mipmap.lemuroid_launcher)
            add(Root.COLUMN_FLAGS, Root.FLAG_SUPPORTS_CREATE)
        }
        return result
    }

    override fun queryDocument(
        documentId: String,
        projection: Array<out String>?,
    ): Cursor {
        val columns = projection ?: DOCUMENT_PROJECTION
        val result = MatrixCursor(columns)
        result.setNotificationUri(resolver, changesUri)
        when {
            documentId == ROOT_DOCUMENT -> {
                addRoot(result)
            }

            isAppSaves(documentId) -> {
                addFile(result, documentId, appFile(documentId))
            }

            else -> {
                val document =
                    tree { treeCursor(resolver.query(treeUri(documentId), columns, null, null, null), columns) }
                // Gone (or its storage provider died): "not found", as the contract expects.
                if (document == null || document.count == 0) {
                    document?.close()
                    throw FileNotFoundException(documentId)
                }
                return MergeCursor(arrayOf(document, result))
            }
        }
        return result
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val columns = projection ?: DOCUMENT_PROJECTION
        val result = MatrixCursor(columns)
        // Our own changes refresh every listing; the Lemuroid-S folder's provider adds its own (e.g. a
        // copy into the folder finishing), as its cursor stays open inside the merged one.
        result.setNotificationUri(resolver, changesUri)
        val folder: Cursor? =
            when {
                parentDocumentId == ROOT_DOCUMENT -> {
                    appSavesFolder()?.let { addFile(result, APP_SAVES, it) }
                    mainFolder()?.let { main ->
                        runCatching { tree { treeCursor(queryChildren(main, columns), columns) } }.getOrNull()
                    }
                }

                isAppSaves(parentDocumentId) -> {
                    appFile(parentDocumentId).listFiles()?.sortedBy { it.name.lowercase() }?.forEach {
                        addFile(result, childId(parentDocumentId, it.name), it)
                    }
                    null
                }

                else -> {
                    tree { treeCursor(queryChildren(treeUri(parentDocumentId), columns), columns) }
                }
            }
        return if (folder == null) result else MergeCursor(arrayOf(folder, result))
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        if (isAppSaves(documentId)) {
            val file = appFile(documentId)
            if (file.isDirectory) throw FileNotFoundException(documentId)
            val accessMode = ParcelFileDescriptor.parseMode(mode)
            if (!mode.contains('w')) return ParcelFileDescriptor.open(file, accessMode)
            // Written files: the open listing shows the new size and date once the copy is done.
            return ParcelFileDescriptor.open(file, accessMode, Handler(Looper.getMainLooper())) { notifyChanged() }
        }
        if (documentId == ROOT_DOCUMENT) throw FileNotFoundException(documentId)
        return tree {
            resolver.openFileDescriptor(treeUri(documentId), mode, signal) ?: throw FileNotFoundException(documentId)
        }
    }

    override fun createDocument(
        parentDocumentId: String,
        mimeType: String,
        displayName: String,
    ): String {
        val id =
            if (isAppSaves(parentDocumentId)) {
                val parent = appFile(parentDocumentId)
                val isDirectory = mimeType == Document.MIME_TYPE_DIR
                val file = uniqueFile(parent, withExtension(safeName(displayName), mimeType, isDirectory), isDirectory)
                checkInside(file)
                val created = if (mimeType == Document.MIME_TYPE_DIR) file.mkdir() else file.createNewFile()
                if (!created) throw FileNotFoundException(displayName)
                childId(parentDocumentId, file.name)
            } else {
                val parent =
                    if (parentDocumentId == ROOT_DOCUMENT) {
                        mainFolder() ?: throw FileNotFoundException(parentDocumentId)
                    } else {
                        treeUri(parentDocumentId)
                    }
                tree {
                    val created =
                        DocumentsContract.createDocument(resolver, parent, mimeType, displayName)
                            ?: throw FileNotFoundException(displayName)
                    treeId(created)
                }
            }
        notifyChanged()
        return id
    }

    override fun deleteDocument(documentId: String) {
        when {
            documentId == ROOT_DOCUMENT || documentId == APP_SAVES -> {
                throw UnsupportedOperationException()
            }

            isAppSaves(documentId) -> {
                val file = appFile(documentId)
                if (isAppSavesFolder(file)) throw UnsupportedOperationException()
                val deleted =
                    try {
                        file.deleteRecursively()
                    } finally {
                        notifyChanged() // also after a partial delete of a folder
                    }
                if (!deleted) throw IllegalStateException("Not everything in $documentId could be deleted")
            }

            else -> {
                tree {
                    if (!DocumentsContract.deleteDocument(resolver, treeUri(documentId))) {
                        throw FileNotFoundException(documentId)
                    }
                }
                folderChanged()
            }
        }
    }

    override fun renameDocument(
        documentId: String,
        displayName: String,
    ): String? {
        val newId =
            when {
                documentId == ROOT_DOCUMENT || documentId == APP_SAVES -> {
                    throw UnsupportedOperationException()
                }

                isAppSaves(documentId) -> {
                    val file = appFile(documentId)
                    if (isAppSavesFolder(file)) throw UnsupportedOperationException()
                    val name = safeName(displayName)
                    val target = File(file.parentFile, name)
                    checkInside(target)
                    val caseOnly = name != file.name && name.equals(file.name, ignoreCase = true)
                    val renamed =
                        when {
                            // App storage ignores case: "game.srm" -> "Game.srm" goes through a temporary name.
                            caseOnly -> renameCaseOnly(file, target)

                            target.exists() -> false

                            else -> file.renameTo(target)
                        }
                    if (!renamed) throw FileNotFoundException(displayName)
                    notifyChanged()
                    childId(documentId.substringBeforeLast('/'), name)
                }

                else -> {
                    val renamedId =
                        tree {
                            val uri = treeUri(documentId)
                            val oldName = MainFolder.displayName(appContext, uri)
                            val renamed = DocumentsContract.renameDocument(resolver, uri, displayName)
                            val newName = if (renamed == null) MainFolder.displayName(appContext, uri) else null
                            when {
                                renamed != null -> treeId(renamed)

                                // Null is also "renamed, same id" (and a failure on Android 9 and older); the
                                // storage may have adjusted the name (e.g. ':' on SD cards), so any change counts.
                                newName != null && newName != oldName -> documentId

                                else -> throw FileNotFoundException(displayName)
                            }
                        }
                    folderChanged()
                    renamedId
                }
            }
        return newId.takeIf { it != documentId }
    }

    private fun notifyChanged() = resolver.notifyChange(changesUri, null, false)

    /** After a delete or rename in the Lemuroid-S folder: the app's remembered subfolders may be gone. */
    private fun folderChanged() {
        DocumentFolder.clearKnownFolders()
        notifyChanged()
    }

    /**
     * Runs a request to the Lemuroid-S folder's provider. Lost access or a moved folder shows up there
     * as SecurityException or IllegalArgumentException: passed on as "not found", which apps expect.
     */
    private inline fun <T> tree(block: () -> T): T =
        try {
            block()
        } catch (e: SecurityException) {
            throw FileNotFoundException(e.message)
        } catch (e: IllegalArgumentException) {
            throw FileNotFoundException(e.message)
        } catch (e: IllegalStateException) {
            throw FileNotFoundException(e.message)
        }

    /** A file name for App saves: no folder separators or other paths, which could leave the folder. */
    private fun safeName(displayName: String): String {
        val name = displayName.replace('/', '_').replace('\u0000', '_').trim()
        if (name.isEmpty() || name == "." || name == "..") throw FileNotFoundException(displayName)
        return name
    }

    /** The App saves folder itself (also as "app-saves/." or "app-saves/PSP/.."), never deleted or renamed. */
    private fun isAppSavesFolder(file: File) = file.canonicalPath == appSavesFolder()?.canonicalPath

    private fun isAppSaves(documentId: String) = documentId == APP_SAVES || documentId.startsWith("$APP_SAVES/")

    /** Through a temporary name; put back if the second step fails. */
    private fun renameCaseOnly(
        file: File,
        target: File,
    ): Boolean {
        val temp = File(file.parentFile, "${file.name}.rename")
        if (temp.exists() || !file.renameTo(temp)) return false
        if (temp.renameTo(target)) return true
        temp.renameTo(file)
        return false
    }

    /** "notes" created as text/plain becomes "notes.txt", so it opens by type later (as Android's own storage). */
    private fun withExtension(
        name: String,
        mimeType: String,
        isDirectory: Boolean,
    ): String {
        if (isDirectory || name.substringAfterLast('.', "").isNotEmpty()) return name
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: return name
        return "$name.$extension"
    }

    private fun checkInside(file: File) {
        val base = appSavesFolder() ?: throw FileNotFoundException(file.name)
        if (!file.canonicalPath.startsWith(base.canonicalPath + "/")) throw FileNotFoundException(file.name)
    }

    /** The Lemuroid-S folder's document uri, or null when it isn't set or can't be reached. */
    private fun mainFolder(): Uri? {
        val main = MainFolder(appContext)
        if (main.checkAccess() != MainFolder.Access.OK) return null
        return main.getRoot()?.uri
    }

    /** A document of the Lemuroid-S folder, through the tree Lemuroid-S has access to. */
    private fun treeUri(documentId: String): Uri {
        if (!documentId.startsWith(TREE)) throw FileNotFoundException(documentId)
        // No access check here (one query less per file): a folder that can't be reached fails anyway.
        val main = MainFolder(appContext).getRoot()?.uri ?: throw FileNotFoundException(documentId)
        return DocumentsContract.buildDocumentUriUsingTree(main, documentId.removePrefix(TREE))
    }

    private fun treeId(uri: Uri) = TREE + DocumentsContract.getDocumentId(uri)

    private fun queryChildren(
        documentUri: Uri,
        columns: Array<out String>,
    ): Cursor? =
        resolver.query(
            DocumentsContract.buildChildDocumentsUriUsingTree(
                documentUri,
                DocumentsContract.getDocumentId(documentUri),
            ),
            columns,
            null,
            null,
            null,
        )

    /**
     * The Lemuroid-S folder's provider rows with our ids and only the actions we pass on. Kept open (not
     * copied) so its own change notifications still reach the listing. Copied when its columns aren't
     * the ones asked for, as the merged cursor needs the same columns on both sides.
     */
    private fun treeCursor(
        source: Cursor?,
        columns: Array<out String>,
    ): Cursor? {
        if (source == null) return null
        if (source.columnNames.contentEquals(columns)) return TreeCursor(source)
        val copy = MatrixCursor(columns)
        TreeCursor(source).use { cursor ->
            val indexes = columns.map { cursor.getColumnIndex(it) }
            while (cursor.moveToNext()) {
                val row = copy.newRow()
                indexes.forEach { index ->
                    when {
                        index < 0 -> row.add(null)
                        cursor.getType(index) == Cursor.FIELD_TYPE_INTEGER -> row.add(cursor.getLong(index))
                        else -> row.add(cursor.getString(index))
                    }
                }
            }
        }
        return copy
    }

    private class TreeCursor(
        cursor: Cursor,
    ) : CursorWrapper(cursor) {
        private val idIndex = cursor.getColumnIndex(Document.COLUMN_DOCUMENT_ID)
        private val flagsIndex = cursor.getColumnIndex(Document.COLUMN_FLAGS)

        override fun getString(columnIndex: Int): String? =
            if (columnIndex == idIndex) TREE + super.getString(columnIndex) else super.getString(columnIndex)

        override fun getInt(columnIndex: Int): Int =
            if (columnIndex == flagsIndex) super.getInt(columnIndex) and PASSED_FLAGS else super.getInt(columnIndex)

        override fun getLong(columnIndex: Int): Long =
            if (columnIndex == flagsIndex) {
                super.getLong(columnIndex) and PASSED_FLAGS.toLong()
            } else {
                super.getLong(columnIndex)
            }
    }

    private fun addRoot(result: MatrixCursor) {
        result.newRow().apply {
            add(Document.COLUMN_DOCUMENT_ID, ROOT_DOCUMENT)
            add(Document.COLUMN_DISPLAY_NAME, MainFolder.FOLDER_NAME)
            add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
            add(Document.COLUMN_FLAGS, if (mainFolder() != null) Document.FLAG_DIR_SUPPORTS_CREATE else 0)
            add(Document.COLUMN_SIZE, null)
            add(Document.COLUMN_LAST_MODIFIED, null)
        }
    }

    private fun addFile(
        result: MatrixCursor,
        documentId: String,
        file: File,
    ) {
        val isRoot = documentId == APP_SAVES
        val flags =
            when {
                file.isDirectory && isRoot -> Document.FLAG_DIR_SUPPORTS_CREATE
                file.isDirectory -> Document.FLAG_DIR_SUPPORTS_CREATE or EDIT_FLAGS
                else -> Document.FLAG_SUPPORTS_WRITE or EDIT_FLAGS
            }
        result.newRow().apply {
            add(Document.COLUMN_DOCUMENT_ID, documentId)
            add(
                Document.COLUMN_DISPLAY_NAME,
                if (isRoot) appContext.getString(R.string.documents_app_saves) else file.name,
            )
            add(Document.COLUMN_MIME_TYPE, mimeType(file))
            add(Document.COLUMN_FLAGS, flags)
            add(Document.COLUMN_SIZE, if (file.isDirectory) null else file.length())
            add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
        }
    }

    private fun appSavesFolder(): File? =
        appContext
            .getExternalFilesDir(null)
            ?.let { File(it, "saves") }
            ?.apply { mkdirs() }
            ?.takeIf { it.isDirectory }

    /** The file of an "App saves" id, never outside the App saves folder. */
    private fun appFile(documentId: String): File {
        val base = appSavesFolder() ?: throw FileNotFoundException(documentId)
        val relative = documentId.removePrefix(APP_SAVES).removePrefix("/")
        val file = if (relative.isEmpty()) base else File(base, relative)
        val basePath = base.canonicalPath
        val path = file.canonicalPath
        if (path != basePath && !path.startsWith("$basePath/")) throw FileNotFoundException(documentId)
        if (!file.exists()) throw FileNotFoundException(documentId)
        return file
    }

    private fun childId(
        parentId: String,
        name: String,
    ) = "$parentId/$name"

    private fun uniqueFile(
        parent: File,
        displayName: String,
        isDirectory: Boolean,
    ): File {
        val first = File(parent, displayName)
        if (!first.exists()) return first
        // "Game.srm" -> "Game (1).srm"; folders and ".nomedia"-like names get the number at the end.
        val dot = if (isDirectory) -1 else displayName.lastIndexOf('.')
        val base = if (dot > 0) displayName.substring(0, dot) else displayName
        val extension = if (dot > 0) displayName.substring(dot) else ""
        return generateSequence(1) { it + 1 }.map { File(parent, "$base ($it)$extension") }.first { !it.exists() }
    }

    private fun mimeType(file: File): String {
        if (file.isDirectory) return Document.MIME_TYPE_DIR
        val extension = file.extension.lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "application/octet-stream"
    }

    companion object {
        /**
         * For the game process: forget its remembered Lemuroid-S subfolders when something changes through
         * the file manager entry (e.g. saves/gba deleted or renamed), so the next save finds them again.
         */
        fun watchFolderChanges(context: Context) {
            val uri = DocumentsContract.buildRootsUri("${context.packageName}.documents")
            val observer =
                object : ContentObserver(null) {
                    override fun onChange(selfChange: Boolean) = DocumentFolder.clearKnownFolders()
                }
            runCatching { context.contentResolver.registerContentObserver(uri, true, observer) }
        }

        private const val ROOT_ID = "lemuroid-s"
        private const val ROOT_DOCUMENT = "root"
        private const val APP_SAVES = "app-saves"
        private const val TREE = "tree:"

        private const val EDIT_FLAGS = Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME
        private const val PASSED_FLAGS =
            Document.FLAG_SUPPORTS_WRITE or Document.FLAG_DIR_SUPPORTS_CREATE or EDIT_FLAGS

        private val ROOT_PROJECTION =
            arrayOf(
                Root.COLUMN_ROOT_ID,
                Root.COLUMN_DOCUMENT_ID,
                Root.COLUMN_TITLE,
                Root.COLUMN_ICON,
                Root.COLUMN_FLAGS,
            )

        private val DOCUMENT_PROJECTION =
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
                Document.COLUMN_FLAGS,
                Document.COLUMN_SIZE,
                Document.COLUMN_LAST_MODIFIED,
            )
    }
}
