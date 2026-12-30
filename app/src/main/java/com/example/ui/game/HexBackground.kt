package com.example.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BgDeepBottom
import com.example.ui.theme.BgIndigoTop
import com.example.ui.theme.BgVioletMid
import com.example.ui.theme.HexGridFill
import com.example.ui.theme.HexGridLine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renders the deep purple-indigo hexagonal tech backdrop.
 * Rasterizes the honeycomb grid once per size into an [ImageBitmap] so every frame is a single GPU blit.
 */
@Composable
fun HexTechBackground(
    modifier: Modifier = Modifier,
    intensityPulse: Float = 0f,
    isDanger: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val widthPx = size.width.toInt().coerceAtLeast(1)
                val heightPx = size.height.toInt().coerceAtLeast(1)
                val cachedBg = ImageBitmap(widthPx, heightPx)
                val targetCanvas = Canvas(cachedBg)
                val drawScope = CanvasDrawScope()

                drawScope.draw(
                    density = this,
                    layoutDirection = layoutDirection,
                    canvas = targetCanvas,
                    size = size,
                ) {
                    val w = size.width
                    val h = size.height

                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(BgIndigoTop, BgVioletMid, BgDeepBottom),
                        ),
                    )

                    // Base soft radial glow behind the board area
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x337D2EFF), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.42f),
                            radius = w * 0.9f,
                        ),
                        radius = w * 0.9f,
                        center = Offset(w * 0.5f, h * 0.42f),
                    )

                    // Precompute unit hexagon vertices once
                    val hexR = 38.dp.toPx()
                    val innerR = hexR * 0.94f
                    val hexH = (sqrt(3.0) * hexR).toFloat()
                    val horizStep = hexR * 1.5f
                    val cols = (w / horizStep).toInt() + 3
                    val rows = (h / hexH).toInt() + 3
                    val cosAngles = FloatArray(6) { k -> (innerR * cos((PI / 3.0) * k)).toFloat() }
                    val sinAngles = FloatArray(6) { k -> (innerR * sin((PI / 3.0) * k)).toFloat() }

                    val fillPath = Path()
                    val strokePath = Path()

                    for (col in -1..cols) {
                        val cx = col * horizStep
                        val yOffset = if (col % 2 != 0) hexH * 0.5f else 0f
                        for (row in -1..rows) {
                            val cy = row * hexH + yOffset
                            val seed = ((col * 31 + row * 17) and 7)
                            val target = if (seed == 0 || seed == 3) fillPath else null
                            strokePath.moveTo(cx + cosAngles[0], cy + sinAngles[0])
                            for (k in 1..5) {
                                strokePath.lineTo(cx + cosAngles[k], cy + sinAngles[k])
                            }
                            strokePath.close()
                            if (target != null) {
                                target.moveTo(cx + cosAngles[0], cy + sinAngles[0])
                                for (k in 1..5) {
                                    target.lineTo(cx + cosAngles[k], cy + sinAngles[k])
                                }
                                target.close()
                            }
                        }
                    }

                    drawPath(fillPath, color = HexGridFill)
                    drawPath(strokePath, color = HexGridLine, style = Stroke(width = 1.dp.toPx()))
                }

                val dstSize = IntSize(widthPx, heightPx)
                val dangerBrush = Brush.radialGradient(
                    colors = listOf(Color(0x38FF334B), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.width * 0.9f,
                )

                onDrawBehind {
                    drawImage(image = cachedBg, dstSize = dstSize)
                    if (isDanger) {
                        drawRect(brush = dangerBrush)
                    } else if (intensityPulse > 0.05f) {
                        drawRect(color = Color(0xFF8B3DFF).copy(alpha = intensityPulse * 0.18f))
                    }
                }
            },
    ) {
        content()
    }
}
