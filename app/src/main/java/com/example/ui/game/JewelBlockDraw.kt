package com.example.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.theme.GhostFill
import com.example.ui.theme.GhostStroke
import com.example.ui.theme.JewelPalette
import com.example.ui.theme.SparkleGold
import com.example.ui.theme.TrailMagenta
import com.example.ui.theme.TrailPurple
import kotlin.math.roundToInt

private data class JewelTileKey(
    val palette: JewelPalette,
    val cellPx: Int,
    val glow: Boolean,
)

private val jewelTileCache = HashMap<JewelTileKey, ImageBitmap>(32)
private val ghostTileCache = HashMap<Int, ImageBitmap>(8)
private val sharedTileDrawScope = CanvasDrawScope()
private val tileUnitDensity = Density(1f, 1f)
private const val TILE_PAD_PX = 3
private const val MAX_CACHE_ENTRIES = 64

private fun getOrRenderJewelTile(
    palette: JewelPalette,
    cellPx: Int,
    drawBorderGlow: Boolean,
): ImageBitmap {
    val key = JewelTileKey(palette, cellPx, drawBorderGlow)
    jewelTileCache[key]?.let { return it }
    if (jewelTileCache.size >= MAX_CACHE_ENTRIES) {
        jewelTileCache.clear()
    }

    val totalPx = cellPx + TILE_PAD_PX * 2
    val bitmap = ImageBitmap(totalPx, totalPx)
    val canvas = Canvas(bitmap)
    sharedTileDrawScope.draw(
        density = tileUnitDensity,
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = Size(totalPx.toFloat(), totalPx.toFloat()),
    ) {
        drawJewelCellUncached(
            topLeft = Offset(TILE_PAD_PX.toFloat(), TILE_PAD_PX.toFloat()),
            cellSize = cellPx.toFloat(),
            palette = palette,
            alpha = 1f,
            drawBorderGlow = drawBorderGlow,
        )
    }
    jewelTileCache[key] = bitmap
    return bitmap
}

private fun getOrRenderGhostTile(cellPx: Int): ImageBitmap {
    ghostTileCache[cellPx]?.let { return it }
    if (ghostTileCache.size >= 16) {
        ghostTileCache.clear()
    }

    val bitmap = ImageBitmap(cellPx, cellPx)
    val canvas = Canvas(bitmap)
    sharedTileDrawScope.draw(
        density = tileUnitDensity,
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = Size(cellPx.toFloat(), cellPx.toFloat()),
    ) {
        val gap = (cellPx * 0.08f).coerceAtLeast(1.5f)
        val x = gap
        val y = gap
        val s = (cellPx - gap * 2f).coerceAtLeast(2f)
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
    ghostTileCache[cellPx] = bitmap
    return bitmap
}

/**
 * Draws a crisp 3D beveled jewel tetromino cell via a cached [ImageBitmap] tile so rendering
 * an entire 10x20 playfield does zero Path/Brush allocations per frame.
 */
fun DrawScope.drawJewelCell(
    topLeft: Offset,
    cellSize: Float,
    palette: JewelPalette,
    alpha: Float = 1f,
    drawBorderGlow: Boolean = false,
) {
    val cellPx = cellSize.roundToInt().coerceIn(4, 160)
    val tile = getOrRenderJewelTile(palette, cellPx, drawBorderGlow)
    val dstSizePx = cellPx + TILE_PAD_PX * 2
    drawImage(
        image = tile,
        dstOffset = IntOffset(
            x = (topLeft.x - TILE_PAD_PX).roundToInt(),
            y = (topLeft.y - TILE_PAD_PX).roundToInt(),
        ),
        dstSize = IntSize(dstSizePx, dstSizePx),
        alpha = alpha.coerceIn(0f, 1f),
    )
}

private fun DrawScope.drawJewelCellUncached(
    topLeft: Offset,
    cellSize: Float,
    palette: JewelPalette,
    alpha: Float,
    drawBorderGlow: Boolean,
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
 * Draws the hollow glowing cyan-blue ghost landing indicator using a cached bitmap tile.
 */
fun DrawScope.drawGhostCell(topLeft: Offset, cellSize: Float) {
    val cellPx = cellSize.roundToInt().coerceIn(4, 160)
    val tile = getOrRenderGhostTile(cellPx)
    drawImage(
        image = tile,
        dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
        dstSize = IntSize(cellPx, cellPx),
    )
}

/**
 * Draws the glowing magenta-purple vertical speed trail above the falling piece.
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

    // Subtle crisp star sparkles inside the trail without per-frame list allocations
    val width = trailRight - trailLeft
    val whiteStar = Color.White.copy(alpha = 0.65f * trailAlpha)
    val goldStar = SparkleGold.copy(alpha = 0.65f * trailAlpha)
    drawCircle(whiteStar, 2.6f, Offset(trailLeft + width * 0.25f, trailBottom - trailHeight * 0.38f))
    drawCircle(goldStar, 4.2f, Offset(trailLeft + width * 0.68f, trailBottom - trailHeight * 0.18f))
    drawCircle(whiteStar, 2.6f, Offset(trailLeft + width * 0.45f, trailBottom - trailHeight * 0.65f))
    drawCircle(goldStar, 2.6f, Offset(trailLeft + width * 0.80f, trailBottom - trailHeight * 0.52f))
    drawCircle(whiteStar, 2.6f, Offset(trailLeft + width * 0.18f, trailBottom - trailHeight * 0.78f))
}
