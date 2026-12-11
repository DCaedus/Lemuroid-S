package com.swordfish.lemuroid.app.mobile.shared.compose.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.swordfish.lemuroid.app.mobile.feature.main.SCREEN_FADE_MS
import com.swordfish.lemuroid.app.shared.covers.CoverFallbackInterceptor
import com.swordfish.lemuroid.app.shared.covers.CoverMemory
import com.swordfish.lemuroid.app.shared.covers.CoverStore
import com.swordfish.lemuroid.app.shared.covers.CoverUtils
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.delay

@Composable
fun LemuroidGameImage(
    modifier: Modifier = Modifier,
    game: Game,
) {
    LemuroidCoverImage(
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(1.0f),
        game = game,
    )
}

/**
 * Lemuroid-S: a game's artwork over its generic tile. Artwork already on the phone shows right
 * away; artwork that had to be downloaded fades in over the tile. Artwork shown before (still in
 * memory) is drawn at once, without waiting for the loader; the generic tile only appears when the
 * artwork takes a moment, so stored artwork doesn't flash the tile first.
 */
@Composable
fun LemuroidCoverImage(
    modifier: Modifier = Modifier,
    game: Game,
    tvBig: Boolean = false,
) {
    val context = LocalContext.current
    val fallbackDrawable = remember(game) { CoverUtils.getFallbackDrawable(game) }
    val fallbackPainter = rememberDrawablePainter(drawable = fallbackDrawable)

    val coversVersion by CoverStore.version.collectAsState()
    val coverData = remember(game, coversVersion) { CoverUtils.coverData(context, game) }
    // Lemuroid-S: on TV every cover is loaded at one size (another for the list's big cover [tvBig]),
    // the one CoverMemory.prefetch loads ahead, so a cover is decoded once and found in memory when it
    // scrolls into view.
    val isTV = rememberIsTV()
    val sizePx = if (isTV) CoverMemory.tvCoverSizePx(context, tvBig) else 0
    val inMemory = remember(coverData, sizePx) { CoverMemory.cached(context, coverData, sizePx)?.asImageBitmap() }
    val painter =
        rememberAsyncImagePainter(
            model =
                ImageRequest
                    .Builder(context)
                    .data(coverData)
                    .setParameter(CoverFallbackInterceptor.PARAM_FADES_ITSELF, true, memoryCacheKey = null)
                    .apply {
                        if (isTV) {
                            size(sizePx)
                            allowRgb565(CoverMemory.tvLightCovers(context, tvBig))
                        }
                    }.build(),
            contentScale = ContentScale.Crop,
        )

    val state = painter.state
    val loaded = state is AsyncImagePainter.State.Success
    val alpha = remember(coverData) { Animatable(if (loaded) 1f else 0f) }
    var showFallback by remember(coverData) { mutableStateOf(coverData == null) }
    LaunchedEffect(coverData) {
        delay(FALLBACK_DELAY_MS)
        showFallback = true
    }
    LaunchedEffect(state) {
        when {
            state is AsyncImagePainter.State.Error -> {
                showFallback = true
                alpha.snapTo(0f)
            }

            state !is AsyncImagePainter.State.Success -> {
                alpha.snapTo(0f)
            }

            else -> {
                coverData?.let { CoverMemory.remember(it, sizePx, state.result.memoryCacheKey) }
                if (state.result.request.parameters
                        .value<Boolean>(CoverFallbackInterceptor.PARAM_DOWNLOADED) == true
                ) {
                    alpha.animateTo(1f, tween(SCREEN_FADE_MS))
                } else {
                    alpha.snapTo(1f)
                }
            }
        }
    }

    Box(modifier = modifier) {
        if (alpha.value < 1f) {
            when {
                inMemory != null -> {
                    Image(
                        bitmap = inMemory,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                showFallback -> {
                    Image(
                        painter = fallbackPainter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Image(
            painter = painter,
            contentDescription = game.displayName(),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value },
        )
    }
}

/** How long stored artwork may take before the generic tile shows instead. */
private const val FALLBACK_DELAY_MS = 150L
