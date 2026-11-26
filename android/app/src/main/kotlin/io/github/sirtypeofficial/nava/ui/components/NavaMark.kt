// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * In-app mark. Same three bars and upper arc as the launcher, colored from the active tokens.
 * Viewport is the 108dp launcher canvas, drawn at 24dp unless [modifier] says otherwise.
 */
@Composable
fun NavaMark(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val accent = MaterialTheme.colorScheme.tertiary
    val image = remember(primary, secondary, accent) { navaMarkImage(primary, secondary, accent) }
    Icon(
        imageVector = image,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = Color.Unspecified,
    )
}

internal fun navaMarkImage(primary: Color, secondary: Color, accent: Color): ImageVector =
    ImageVector.Builder(
        name = "NavaMark",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 108f,
        viewportHeight = 108f,
    ).apply {
        path(fill = SolidColor(accent)) { capsule(36f, 50f, 8f, 26f) }
        path(fill = SolidColor(primary)) { capsule(50f, 36f, 8f, 40f) }
        path(fill = SolidColor(secondary)) { capsule(64f, 56f, 8f, 20f) }
        path(
            stroke = SolidColor(accent.copy(alpha = 0.7f)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
        ) {
            // Upper arc: center (54, 52), radius 18, 210° to 330° (Android angles).
            moveTo(38.41f, 43f)
            arcTo(
                horizontalEllipseRadius = 18f,
                verticalEllipseRadius = 18f,
                theta = 0f,
                isMoreThanHalf = false,
                isPositiveArc = true,
                x1 = 69.59f,
                y1 = 43f,
            )
        }
    }.build()

/** Capsule with round caps. [top] is the top of the cap, not the straight section. */
private fun PathBuilder.capsule(x: Float, top: Float, width: Float, height: Float) {
    val right = x + width
    val bottom = top + height
    val radius = width / 2f
    moveTo(x, top + radius)
    arcTo(radius, radius, 0f, false, true, right, top + radius)
    lineTo(right, bottom - radius)
    arcTo(radius, radius, 0f, false, true, x, bottom - radius)
    close()
}
