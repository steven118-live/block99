package com.example.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * Renders the deep purple-indigo hexagonal tech backdrop matching the attached screenshot.
 */
@Composable
fun HexTechBackground(
    modifier: Modifier = Modifier,
    intensityPulse: Float = 0f,
    isDanger: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(BgIndigoTop, BgVioletMid, BgDeepBottom),
                ),
            )

            // Soft radial glow behind the board area
            val glowColor = when {
                isDanger -> Color(0x40FF334B)
                intensityPulse > 0.05f -> Color(0xFF8B3DFF).copy(alpha = 0.22f + intensityPulse * 0.25f)
                else -> Color(0x337D2EFF)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.42f),
                    radius = w * 0.9f,
                ),
                radius = w * 0.9f,
                center = Offset(w * 0.5f, h * 0.42f),
            )

            // Subtle honeycomb hexagons
            val hexR = 38.dp.toPx()
            val hexH = (sqrt(3.0) * hexR).toFloat()
            val horizStep = hexR * 1.5f
            val cols = (w / horizStep).toInt() + 3
            val rows = (h / hexH).toInt() + 3
            val stroke = Stroke(width = 1.dp.toPx())
            val path = Path()

            for (col in -1..cols) {
                val cx = col * horizStep
                val yOffset = if (col % 2 != 0) hexH * 0.5f else 0f
                for (row in -1..rows) {
                    val cy = row * hexH + yOffset
                    val seed = ((col * 31 + row * 17) and 7)
                    path.reset()
                    for (k in 0..5) {
                        val angle = (PI / 3.0) * k
                        val px = cx + (hexR * 0.94f * cos(angle)).toFloat()
                        val py = cy + (hexR * 0.94f * sin(angle)).toFloat()
                        if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    if (seed == 0 || seed == 3) {
                        drawPath(path, color = HexGridFill)
                    }
                    drawPath(path, color = HexGridLine, style = stroke)
                }
            }
        }
        content()
    }
}
