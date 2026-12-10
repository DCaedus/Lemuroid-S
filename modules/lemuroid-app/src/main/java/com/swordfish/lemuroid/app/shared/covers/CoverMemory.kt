package com.swordfish.lemuroid.app.shared.covers

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.ImageRequest
import com.swordfish.lemuroid.lib.library.db.entity.Game

/**
 * Lemuroid-S: remembers where artwork already loaded sits in the image loader's memory, so a cover
 * scrolled back into view is drawn straight away (the loader itself answers a frame or more later,
 * after looking the artwork up on storage). Also loads the artwork of games about to scroll into view.
 */
object CoverMemory {
    private val keys = LruCache<Any, MemoryCache.Key>(KEYS_KEPT)

    fun cached(
        context: Context,
        data: Any?,
    ): Bitmap? {
        data ?: return null
        val key = keys.get(data) ?: return null
        return context.imageLoader.memoryCache
            ?.get(key)
            ?.bitmap
            ?.takeUnless { it.isRecycled }
    }

    fun remember(
        data: Any,
        key: MemoryCache.Key?,
    ) {
        if (key != null) keys.put(data, key)
    }

    /** Loads [games]' artwork into memory in the background (the next ones in a list or grid). */
    fun prefetch(
        context: Context,
        games: List<Game>,
    ) {
        val loader = context.imageLoader
        games.forEach { game ->
            val data = CoverUtils.coverData(context, game) ?: return@forEach
            if (cached(context, data) != null) return@forEach
            val request =
                ImageRequest
                    .Builder(context)
                    .data(data)
                    .size(TV_COVER_SIZE_PX)
                    .setParameter(CoverFallbackInterceptor.PARAM_FADES_ITSELF, true, memoryCacheKey = null)
                    .listener(onSuccess = { _, result -> remember(data, result.memoryCacheKey) })
                    .build()
            loader.enqueue(request)
        }
    }

    private const val KEYS_KEPT = 1000

    /** The size covers are loaded at on TV (and ahead of time), big enough for the list's big cover. */
    const val TV_COVER_SIZE_PX = 384
}
