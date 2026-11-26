// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.designsystem.artworkBackdropBlur
import io.github.sirtypeofficial.nava.designsystem.headerContrast
import io.github.sirtypeofficial.nava.ui.player.rememberArtworkAccent
import io.github.sirtypeofficial.nava.ui.player.rememberArtworkBlur
import io.github.sirtypeofficial.nava.ui.player.rememberArtworkColorsEnabled

/** Dark veil when the title is light, light veil when the title is dark. */
internal fun headerScrim(onTop: Color): Color =
    if (onTop.luminance() > 0.5f) Color.Black.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.28f)

@Composable
fun AdaptiveHeader(
    albumId: Long?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val enabled = rememberArtworkColorsEnabled()
    val raw = rememberArtworkAccent(albumId)
    val accent = if (enabled) raw?.let { Color(it) } else null
    val fraction = rememberArtworkBlur()
    val onTop = headerContrast(
        accent,
        MaterialTheme.colorScheme.background,
        MaterialTheme.colorScheme.onSurface,
    ).onTop
    Box(modifier.fillMaxWidth()) {
        if (accent != null) {
            ArtworkBlurPlate(
                albumId = albumId,
                fraction = fraction,
                scrim = headerScrim(onTop),
                modifier = Modifier.matchParentSize(),
            )
        }
        AccentHeader(accent = accent, content = content)
    }
}

@Composable
internal fun ArtworkBlurPlate(
    albumId: Long?,
    fraction: Float,
    scrim: Color,
    modifier: Modifier = Modifier,
) {
    val radius = artworkBackdropBlur(fraction, Build.VERSION.SDK_INT).dp
    val blur = if (radius > 0.dp) Modifier.blur(radius) else Modifier
    Box(modifier) {
        AlbumArt(
            albumId = albumId,
            contentDescription = null,
            corner = 0.dp,
            target = screenArtworkTarget(),
            modifier = Modifier.matchParentSize().then(blur),
        )
        Box(Modifier.matchParentSize().background(scrim))
    }
}

@Composable
internal fun BoxScope.ArtworkBackdrop(
    albumId: Long?,
    accent: Color?,
    onTop: Color,
    fraction: Float,
) {
    if (accent == null) return
    ArtworkBlurPlate(
        albumId = albumId,
        fraction = fraction,
        scrim = headerScrim(onTop),
        modifier = Modifier.matchParentSize(),
    )
}
