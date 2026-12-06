package com.swordfish.lemuroid.lib.storage

import android.content.Context
import android.os.StatFs
import android.system.ErrnoException
import android.system.OsConstants

/**
 * Lemuroid-S: whether a download failed, or would fail, because the device is out of storage, so the
 * user can be told to free some space instead of getting a generic error.
 */
object LowStorage {
    /** Below this much free space, downloads are considered to have no room. */
    private const val MIN_FREE_BYTES = 50L * 1024 * 1024

    /** Free bytes on the storage holding the app's files (also where shared storage lives). */
    fun freeBytes(context: Context): Long =
        runCatching { StatFs(context.filesDir.path).availableBytes }.getOrDefault(Long.MAX_VALUE)

    /** Whether there's too little free space for [neededBytes] more. */
    fun isLow(
        context: Context,
        neededBytes: Long = 0,
    ): Boolean = freeBytes(context) < neededBytes + MIN_FREE_BYTES

    /** Whether [error], or what caused it, is the storage running out. */
    fun isCause(error: Throwable?): Boolean =
        generateSequence(error) { it.cause }.take(10).any { e ->
            (e is ErrnoException && e.errno == OsConstants.ENOSPC) ||
                e.message?.let { "ENOSPC" in it || "No space left" in it } == true
        }

    /**
     * Whether a download failed for lack of storage: by its [error], or by how little space is left.
     * With another error (e.g. the network), only when there's really no room left, not merely little.
     */
    fun explains(
        context: Context,
        error: Throwable?,
        neededBytes: Long = 0,
    ): Boolean {
        if (isCause(error)) return true
        if (error == null) return isLow(context, neededBytes)
        return freeBytes(context) < neededBytes + NO_ROOM_BYTES
    }

    /** Free space below which nothing can be saved any more. */
    private const val NO_ROOM_BYTES = 10L * 1024 * 1024
}
