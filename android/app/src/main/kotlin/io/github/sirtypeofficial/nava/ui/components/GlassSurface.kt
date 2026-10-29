// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import io.github.sirtypeofficial.nava.designsystem.NavaTokens

/** Real backdrop blur needs [android.graphics.RenderEffect], which is API 31. */
internal fun glassBlurSupported(sdkInt: Int): Boolean = sdkInt >= Build.VERSION_CODES.S

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(NavaTokens.Radius.pill),
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable BoxScope.() -> Unit,
) {
    val top = color.copy(alpha = NavaTokens.Glass.gradientTopAlpha)
    val bottom = color.copy(alpha = NavaTokens.Glass.gradientBottomAlpha)
    val blur = if (glassBlurSupported(Build.VERSION.SDK_INT)) {
        Modifier.blur(NavaTokens.Glass.blur)
    } else {
        Modifier
    }
    Box(
        modifier = modifier.shadow(NavaTokens.Elevation.floating, shape, clip = false),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .then(blur)
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .border(
                    NavaTokens.Glass.border,
                    Color.White.copy(alpha = NavaTokens.Glass.borderAlpha),
                    shape,
                ),
        )
        Box(Modifier.clip(shape), content = content)
    }
}
