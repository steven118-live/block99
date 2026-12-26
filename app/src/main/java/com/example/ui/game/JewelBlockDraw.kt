package com.example.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.GhostFill
import com.example.ui.theme.GhostStroke
import com.example.ui.theme.JewelPalette
import com.example.ui.theme.SparkleGold
import com.example.ui.theme.TrailMagenta
import com.example.ui.theme.TrailPurple

/**
 * Draws a crisp 3D beveled jewel tetromino cell closely matching the attached reference image:
 * bright top highlight, sunlit left facet, deeper right facet, dark bottom bevel, and glossy center face.
 */
fun DrawScope.drawJewelCell(
    topLeft: Offset,
    cellSize: Float,
    palette: JewelPalette,
    alpha: Float = 1f,
    drawBorderGlow: Boolean = false,
) {
    val gap = (cellSize * 0.045f).coerceAtLeast(1f)
    val x = topLeft.x + gap
    val y = topLeft.y + gap
    val s = (cellSize - gap * 2f).coerceAtLeast(2f)
    val bevel = s * 0.21f
    val ix = x + bevel
    val iy = y + bevel
    val isize = s - bevel * 2f

    if (drawBorderGlow) {
        drawRoundRect(
            color = palette.glow.copy(alpha = 0.28f * alpha),
            topLeft = Offset(x - 2f, y - 2f),
            size = Size(s + 4f, s + 4f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }

    // Dark outer hairline seam
    drawRect(
        color = palette.darkBevel.copy(alpha = 0.9f * alpha),
        topLeft = Offset(x - 0.5f, y - 0.5f),
        size = Size(s + 1f, s + 1f),
    )

    // Top trapezoid (brightest highlight)
    val topPath = Path().apply {
        moveTo(x, y)
        lineTo(x + s, y)
        lineTo(ix + isize, iy)
        lineTo(ix, iy)
        close()
    }
    drawPath(topPath, color = palette.lightBevel.copy(alpha = alpha))

    // Left trapezoid (soft highlight)
    val leftPath = Path().apply {
        moveTo(x, y)
        lineTo(ix, iy)
        lineTo(ix, iy + isize)
        lineTo(x, y + s)
        close()
    }
    drawPath(leftPath, color = palette.leftBevel.copy(alpha = alpha))

    // Right trapezoid (mid shadow)
    val rightPath = Path().apply {
        moveTo(x + s, y)
        lineTo(x + s, y + s)
        lineTo(ix + isize, iy + isize)
        lineTo(ix + isize, iy)
        close()
    }
    drawPath(rightPath, color = palette.rightBevel.copy(alpha = alpha))

    // Bottom trapezoid (deep shadow)
    val bottomPath = Path().apply {
        moveTo(x, y + s)
        lineTo(ix, iy + isize)
        lineTo(ix + isize, iy + isize)
        lineTo(x + s, y + s)
        close()
    }
    drawPath(bottomPath, color = palette.darkBevel.copy(alpha = alpha))

    // Inner saturated crystal face with diagonal gloss
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                palette.base.copy(alpha = alpha),
                palette.innerFace.copy(alpha = alpha),
                palette.rightBevel.copy(alpha = 0.95f * alpha),
            ),
            start = Offset(ix, iy),
            end = Offset(ix + isize, iy + isize),
        ),
        topLeft = Offset(ix, iy),
        size = Size(isize, isize),
    )

    // Crisp subtle white inner top-left specular line
    drawLine(
        color = Color.White.copy(alpha = 0.55f * alpha),
        start = Offset(x + 1.5f, y + 1.5f),
        end = Offset(x + s - 1.5f, y + 1.5f),
        strokeWidth = 1.2f,
    )
    drawLine(
        color = Color.White.copy(alpha = 0.35f * alpha),
        start = Offset(x + 1.5f, y + 1.5f),
        end = Offset(x + 1.5f, y + s - 1.5f),
        strokeWidth = 1f,
    )
}

/**
 * Draws the hollow glowing cyan-blue ghost landing indicator matching the bottom center of the screenshot.
 */
fun DrawScope.drawGhostCell(topLeft: Offset, cellSize: Float) {
    val gap = (cellSize * 0.08f).coerceAtLeast(1.5f)
    val x = topLeft.x + gap
    val y = topLeft.y + gap
    val s = (cellSize - gap * 2f).coerceAtLeast(2f)
    val inset = s * 0.22f

    drawRoundRect(
        color = GhostFill,
        topLeft = Offset(x, y),
        size = Size(s, s),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = GhostStroke.copy(alpha = 0.85f),
        topLeft = Offset(x, y),
        size = Size(s, s),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(width = 1.6f),
    )
    drawRect(
        color = GhostStroke.copy(alpha = 0.52f),
        topLeft = Offset(x + inset, y + inset),
        size = Size(s - inset * 2f, s - inset * 2f),
        style = Stroke(width = 1.1f),
    )
}

/**
 * Draws the glowing magenta-purple vertical speed trail above the falling piece just like the screenshot.
 */
fun DrawScope.drawActiveTrail(
    minCol: Int,
    maxCol: Int,
    topRow: Int,
    cellSize: Float,
    trailAlpha: Float,
) {
    if (topRow <= 0 || trailAlpha <= 0.05f) return
    val trailLeft = minCol * cellSize + cellSize * 0.08f
    val trailRight = (maxCol + 1) * cellSize - cellSize * 0.08f
    val trailBottom = topRow * cellSize
    val trailHeight = (cellSize * 3.4f).coerceAtMost(trailBottom)
    val trailTop = trailBottom - trailHeight

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                TrailPurple.copy(alpha = 0.35f * trailAlpha),
                TrailMagenta.copy(alpha = 0.58f * trailAlpha),
            ),
            startY = trailTop,
            endY = trailBottom,
        ),
        topLeft = Offset(trailLeft, trailTop),
        size = Size(trailRight - trailLeft, trailHeight),
    )

    // Subtle crisp star sparkles inside the trail
    val width = trailRight - trailLeft
    val stars = listOf(
        Offset(trailLeft + width * 0.25f, trailBottom - trailHeight * 0.38f),
        Offset(trailLeft + width * 0.68f, trailBottom - trailHeight * 0.18f),
        Offset(trailLeft + width * 0.45f, trailBottom - trailHeight * 0.65f),
        Offset(trailLeft + width * 0.80f, trailBottom - trailHeight * 0.52f),
        Offset(trailLeft + width * 0.18f, trailBottom - trailHeight * 0.78f),
    )
    stars.forEachIndexed { idx, pos ->
        val r = if (idx == 1) 4.2f else 2.6f
        val starColor = if (idx % 2 == 0) Color.White else SparkleGold
        drawCircle(
            color = starColor.copy(alpha = 0.65f * trailAlpha),
            radius = r,
            center = pos,
        )
    }
}
