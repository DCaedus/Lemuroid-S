package com.swordfish.lemuroid.app.shared.storage

import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.lib.storage.MainFolder
import java.io.File
import java.io.FileNotFoundException

/**
 * Lemuroid-S: a "Lemuroid-S" entry in the sidebar of Android's file manager and folder picker
 * (DocumentsUI and file managers built on it), like Dolphin's or RetroArch's. It shows:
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
        val result = MatrixCursor(projection ?: DOCUMENT_PROJECTION)
        when {
            documentId == ROOT_DOCUMENT -> addRoot(result)
            documentId.startsWith(APP_SAVES) -> addFile(result, documentId, appFile(documentId))
            else -> copyRows(resolver.query(treeUri(documentId), DOCUMENT_PROJECTION, null, null, null), result)
        }
        result.setNotificationUri(resolver, changesUri)
        return result
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val result = MatrixCursor(projection ?: DOCUMENT_PROJECTION)
        when {
            parentDocumentId == ROOT_DOCUMENT -> {
                mainFolder()?.let { copyRows(queryChildren(it), result) }
                appSavesFolder()?.let { addFile(result, APP_SAVES, it) }
            }

            parentDocumentId.startsWith(APP_SAVES) -> {
                appFile(parentDocumentId).listFiles()?.sortedBy { it.name.lowercase() }?.forEach {
                    addFile(result, childId(parentDocumentId, it.name), it)
                }
            }

            else -> {
                copyRows(queryChildren(treeUri(parentDocumentId)), result)
            }
        }
        result.setNotificationUri(resolver, changesUri)
        return result
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        if (documentId.startsWith(APP_SAVES)) {
            val file = appFile(documentId)
            if (file.isDirectory) throw FileNotFoundException(documentId)
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
        }
        if (documentId == ROOT_DOCUMENT) throw FileNotFoundException(documentId)
        return resolver.openFileDescriptor(treeUri(documentId), mode, signal)
            ?: throw FileNotFoundException(documentId)
    }

    override fun createDocument(
        parentDocumentId: String,
        mimeType: String,
        displayName: String,
    ): String {
        val id =
            if (parentDocumentId.startsWith(APP_SAVES)) {
                val parent = appFile(parentDocumentId)
                val file = uniqueFile(parent, displayName)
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
                val created =
                    DocumentsContract.createDocument(resolver, parent, mimeType, displayName)
                        ?: throw FileNotFoundException(displayName)
                treeId(created)
            }
        notifyChanged()
        return id
    }

    override fun deleteDocument(documentId: String) {
        when {
            documentId == ROOT_DOCUMENT || documentId == APP_SAVES -> {
                throw UnsupportedOperationException()
            }

            documentId.startsWith(APP_SAVES) -> {
                if (!appFile(documentId).deleteRecursively()) throw FileNotFoundException(documentId)
            }

            else -> {
                if (!DocumentsContract.deleteDocument(resolver, treeUri(documentId))) {
                    throw FileNotFoundException(documentId)
                }
            }
        }
        notifyChanged()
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

                documentId.startsWith(APP_SAVES) -> {
                    val file = appFile(documentId)
                    val target = File(file.parentFile, displayName)
                    if (target.exists() || !file.renameTo(target)) throw FileNotFoundException(displayName)
                    childId(documentId.substringBeforeLast('/'), displayName)
                }

                else -> {
                    val renamed =
                        DocumentsContract.renameDocument(resolver, treeUri(documentId), displayName)
                            ?: throw FileNotFoundException(displayName)
                    treeId(renamed)
                }
            }
        notifyChanged()
        return newId.takeIf { it != documentId }
    }

    private fun notifyChanged() = resolver.notifyChange(changesUri, null, false)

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

    private fun queryChildren(documentUri: Uri): Cursor? =
        resolver.query(
            DocumentsContract.buildChildDocumentsUriUsingTree(
                documentUri,
                DocumentsContract.getDocumentId(documentUri),
            ),
            DOCUMENT_PROJECTION,
            null,
            null,
            null,
        )

    /** Rows from the Lemuroid-S folder's provider, with our ids and only the actions we pass on. */
    private fun copyRows(
        source: Cursor?,
        result: MatrixCursor,
    ) {
        source?.use { cursor ->
            val columns = result.columnNames
            val indexes = columns.map { cursor.getColumnIndex(it) }
            while (cursor.moveToNext()) {
                val row = result.newRow()
                columns.forEachIndexed { i, column ->
                    val index = indexes[i]
                    when {
                        index < 0 -> row.add(null)
                        column == Document.COLUMN_DOCUMENT_ID -> row.add(TREE + cursor.getString(index))
                        column == Document.COLUMN_FLAGS -> row.add(cursor.getInt(index) and PASSED_FLAGS)
                        cursor.getType(index) == Cursor.FIELD_TYPE_INTEGER -> row.add(cursor.getLong(index))
                        else -> row.add(cursor.getString(index))
                    }
                }
            }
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
    ): File {
        val first = File(parent, displayName)
        if (!first.exists()) return first
        val base = displayName.substringBeforeLast('.')
        val extension = displayName.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
        return generateSequence(1) { it + 1 }.map { File(parent, "$base ($it)$extension") }.first { !it.exists() }
    }

    private fun mimeType(file: File): String {
        if (file.isDirectory) return Document.MIME_TYPE_DIR
        val extension = file.extension.lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "application/octet-stream"
    }

    companion object {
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
