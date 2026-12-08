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
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.designsystem.GlassRender
import io.github.sirtypeofficial.nava.designsystem.LocalNavaGlass
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.NavaTokens
import io.github.sirtypeofficial.nava.designsystem.glassLayers
import io.github.sirtypeofficial.nava.designsystem.glassRender

/** Real backdrop blur needs [android.graphics.RenderEffect], which is API 31. */
internal fun glassBlurSupported(sdkInt: Int): Boolean = glassRender(sdkInt) == GlassRender.Blur

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassShape = shape ?: RoundedCornerShape(LocalNavaShapes.current.pill)
    val layers = glassLayers(Build.VERSION.SDK_INT, LocalNavaGlass.current)
    val shadow = LocalNavaTokens.current.variants.shadowDp.dp
    val top = color.copy(alpha = layers.gradientTopAlpha)
    val bottom = color.copy(alpha = layers.gradientBottomAlpha)
    val blur = if (layers.render == GlassRender.Blur && layers.blur > 0.dp) {
        Modifier.blur(layers.blur)
    } else {
        Modifier
    }
    Box(
        modifier = if (shadow > 0.dp) modifier.shadow(shadow, glassShape, clip = false) else modifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .clip(glassShape)
                .then(blur)
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .border(
                    NavaTokens.Glass.border,
                    Color.White.copy(alpha = layers.borderAlpha),
                    glassShape,
                ),
        )
        Box(Modifier.clip(glassShape), content = content)
    }
}
