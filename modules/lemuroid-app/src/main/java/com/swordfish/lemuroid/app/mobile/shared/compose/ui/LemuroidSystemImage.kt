package com.swordfish.lemuroid.app.mobile.shared.compose.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.swordfish.lemuroid.app.shared.systems.MetaSystemInfo

/**
 * Lemuroid-S: the system's icon (RetroArch's Retrosystem theme, in colour) on a neutral tile that
 * follows the theme, with a soft glow of the system's own colour behind it, so each system stays
 * recognisable by colour without fighting the icon's colours.
 */
@Composable
fun LemuroidSystemImage(system: MetaSystemInfo) {
    val tile = MaterialTheme.colorScheme.surfaceContainerHigh
    val glow = Color(system.metaSystem.color())
    val glowAlpha = if (tile.luminance() > 0.5f) LIGHT_GLOW else DARK_GLOW
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.0f)
                // The glow is wider than the tile: keep it inside (not over the card's text).
                .clipToBounds()
                .drawBehind {
                    drawRect(tile)
                    val center = Offset(size.width / 2f, size.height * 0.55f)
                    val radius = size.minDimension * 0.7f
                    drawCircle(
                        brush = Brush.radialGradient(listOf(glow.copy(alpha = glowAlpha), glow.copy(alpha = 0f)), center, radius),
                        radius = radius,
                        center = center,
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            modifier = Modifier.fillMaxSize(ICON_SIZE),
            painter = painterResource(id = system.metaSystem.imageResId),
            contentDescription = stringResource(id = system.metaSystem.titleResId),
            contentScale = ContentScale.Fit,
        )
    }
}

private const val ICON_SIZE = 0.8f
private const val DARK_GLOW = 0.55f
private const val LIGHT_GLOW = 0.45f
