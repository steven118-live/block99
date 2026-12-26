package com.example.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BOARD_HEIGHT
import com.example.game.BOARD_WIDTH
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.Tetromino
import com.example.ui.theme.BoardBgBottom
import com.example.ui.theme.BoardBgTop
import com.example.ui.theme.BoardBorderInner
import com.example.ui.theme.BoardBorderOuter
import com.example.ui.theme.BoardGridLine
import com.example.ui.theme.DangerRed
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Main 10x20 jewel Tetris playfield with double-glowing cyan-blue border, crisp grid lines,
 * ghost piece, magenta falling sparkle trail, clear flashes, particle bursts, floating popups,
 * and intuitive swipe/tap touch controls directly on the board.
 */
@Composable
fun GameBoardCanvas(
    snapshot: GameSnapshot,
    modifier: Modifier = Modifier,
    onTapRotate: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
) {
    val shakePx = if (snapshot.screenShake > 0f) {
        sin(snapshot.screenShake * 45f) * snapshot.screenShake * 10f
    } else {
        0f
    }
    val outerBorderColor = if (snapshot.isDanger) DangerRed else BoardBorderOuter
    val innerBorderColor = if (snapshot.isDanger) Color(0xFFFF8F96) else BoardBorderInner
    val shape = RoundedCornerShape(10.dp)

    BoxWithConstraints(
        modifier = modifier
            .offset { IntOffset(shakePx.roundToInt(), 0) }
            .aspectRatio(BOARD_WIDTH.toFloat() / BOARD_HEIGHT.toFloat(), matchHeightConstraintsFirst = true)
            .shadow(14.dp, shape, ambientColor = outerBorderColor, spotColor = outerBorderColor)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(BoardBgTop, BoardBgBottom)),
            )
            .border(width = 3.dp, color = outerBorderColor, shape = shape)
            .padding(2.dp)
            .border(width = 1.dp, color = innerBorderColor.copy(alpha = 0.72f), shape = RoundedCornerShape(8.dp))
            .testTag("game_board"),
    ) {
        val boardWidthPx = constraints.maxWidth.toFloat()
        val cellSizePx = (boardWidthPx / BOARD_WIDTH).coerceAtLeast(8f)

        var dragAccumX by remember { mutableFloatStateOf(0f) }
        var dragAccumY by remember { mutableFloatStateOf(0f) }
        var totalDragY by remember { mutableFloatStateOf(0f) }
        var totalDragX by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(snapshot.phase) {
                    if (snapshot.phase == GamePhase.PLAYING) {
                        detectTapGestures { onTapRotate() }
                    }
                }
                .pointerInput(snapshot.phase, cellSizePx) {
                    if (snapshot.phase == GamePhase.PLAYING) {
                        detectDragGestures(
                            onDragStart = {
                                dragAccumX = 0f
                                dragAccumY = 0f
                                totalDragX = 0f
                                totalDragY = 0f
                            },
                            onDragEnd = {
                                // Quick downward flick triggers hard drop!
                                if (totalDragY > cellSizePx * 4.2f && abs(totalDragX) < totalDragY * 0.6f) {
                                    onHardDrop()
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumX += dragAmount.x
                                dragAccumY += dragAmount.y
                                totalDragX += dragAmount.x
                                totalDragY += dragAmount.y

                                val stepX = cellSizePx * 0.88f
                                while (dragAccumX >= stepX) {
                                    dragAccumX -= stepX
                                    onMoveRight()
                                }
                                while (dragAccumX <= -stepX) {
                                    dragAccumX += stepX
                                    onMoveLeft()
                                }

                                val stepY = cellSizePx * 0.85f
                                while (dragAccumY >= stepY) {
                                    dragAccumY -= stepY
                                    onSoftDrop()
                                }
                            },
                        )
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = size.width / BOARD_WIDTH
                val ch = size.height / BOARD_HEIGHT
                val cell = minOf(cw, ch)

                // Subtle grid lines matching reference screenshot
                val gridStroke = 1f
                for (c in 1 until BOARD_WIDTH) {
                    val x = c * cw
                    drawLine(BoardGridLine, Offset(x, 0f), Offset(x, size.height), strokeWidth = gridStroke)
                }
                for (r in 1 until BOARD_HEIGHT) {
                    val y = r * ch
                    drawLine(BoardGridLine, Offset(0f, y), Offset(size.width, y), strokeWidth = gridStroke)
                }

                // Active piece magenta sparkle trail behind blocks
                val active = snapshot.activePiece
                if (active != null && snapshot.clearingRows.isEmpty()) {
                    val activeCells = active.cells()
                    val minCol = activeCells.minOf { it.x }.coerceIn(0, BOARD_WIDTH - 1)
                    val maxCol = activeCells.maxOf { it.x }.coerceIn(0, BOARD_WIDTH - 1)
                    val topRow = activeCells.minOf { it.y }
                    drawActiveTrail(
                        minCol = minCol,
                        maxCol = maxCol,
                        topRow = topRow,
                        cellSize = cell,
                        trailAlpha = snapshot.dropTrailAlpha.coerceAtLeast(0.62f),
                    )
                }

                // Locked jewel cells
                val clearingSet = snapshot.clearingRows.toSet()
                for (r in 0 until BOARD_HEIGHT) {
                    val isClearing = r in clearingSet
                    for (c in 0 until BOARD_WIDTH) {
                        val colorId = snapshot.board[r][c]
                        if (colorId != 0) {
                            val palette = Tetromino.paletteForColorId(colorId)
                            val alpha = if (isClearing) (1f - snapshot.clearFlashProgress * 0.65f) else 1f
                            drawJewelCell(
                                topLeft = Offset(c * cw, r * ch),
                                cellSize = cell,
                                palette = palette,
                                alpha = alpha,
                            )
                        }
                    }
                    if (isClearing) {
                        val flashAlpha = (1f - abs(snapshot.clearFlashProgress - 0.35f) * 1.4f).coerceIn(0f, 1f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = flashAlpha * 0.25f),
                                    Color(0xFF9DF4FF).copy(alpha = flashAlpha * 0.92f),
                                    Color.White.copy(alpha = flashAlpha * 0.95f),
                                    Color(0xFF9DF4FF).copy(alpha = flashAlpha * 0.92f),
                                    Color.White.copy(alpha = flashAlpha * 0.25f),
                                ),
                            ),
                            topLeft = Offset(0f, r * ch),
                            size = Size(size.width, ch),
                        )
                    }
                }

                // Ghost piece outline
                if (active != null && snapshot.clearingRows.isEmpty() && snapshot.ghostY >= active.y) {
                    val ghostCells = active.type.cells(active.rotation)
                    for (pt in ghostCells) {
                        val gx = active.x + pt.x
                        val gy = snapshot.ghostY + pt.y
                        if (gy in 0 until BOARD_HEIGHT && gx in 0 until BOARD_WIDTH) {
                            drawGhostCell(Offset(gx * cw, gy * ch), cell)
                        }
                    }
                }

                // Falling active piece with soft neon glow
                if (active != null && snapshot.clearingRows.isEmpty()) {
                    for (pt in active.cells()) {
                        if (pt.y in 0 until BOARD_HEIGHT && pt.x in 0 until BOARD_WIDTH) {
                            drawJewelCell(
                                topLeft = Offset(pt.x * cw, pt.y * ch),
                                cellSize = cell,
                                palette = active.type.palette,
                                drawBorderGlow = true,
                            )
                        }
                    }
                }

                // Sparkle & line-clear particles
                for (p in snapshot.particles) {
                    val palette = Tetromino.paletteForColorId(p.colorId)
                    val px = p.x * cw
                    val py = p.y * ch
                    val r = (p.size * p.life).coerceAtLeast(1f)
                    if (p.isSparkle) {
                        drawCircle(
                            color = Color.White.copy(alpha = p.life * 0.9f),
                            radius = r,
                            center = Offset(px, py),
                        )
                        drawCircle(
                            color = palette.glow.copy(alpha = p.life * 0.5f),
                            radius = r * 1.9f,
                            center = Offset(px, py),
                        )
                    } else {
                        drawRect(
                            color = palette.lightBevel.copy(alpha = p.life),
                            topLeft = Offset(px - r, py - r),
                            size = Size(r * 2f, r * 2f),
                        )
                    }
                }

                // Level-up neon rim flash
                if (snapshot.levelUpPulse > 0.02f) {
                    drawRect(
                        color = Color(0xFF4EE7FF).copy(alpha = snapshot.levelUpPulse * 0.4f),
                        style = Stroke(width = 10f * snapshot.levelUpPulse),
                    )
                }
            }

            // Floating score/combo/level-up popups
            for (ft in snapshot.floatingTexts) {
                val color = Tetromino.paletteForColorId(ft.colorId).lightBevel
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(
                            y = ((ft.y / BOARD_HEIGHT) * 340).dp.coerceIn(12.dp, 280.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (ft.subText.isNotEmpty()) "${ft.text}\n${ft.subText}" else ft.text,
                        color = color.copy(alpha = ft.life.coerceIn(0f, 1f)),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (16f * ft.scale).sp,
                    )
                }
            }
        }
    }
}
