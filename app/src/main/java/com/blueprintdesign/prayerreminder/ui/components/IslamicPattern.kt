package com.blueprintdesign.prayerreminder.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tiled eight-pointed stars (khatam) drawn as thin outlines — the subtle geometric texture
 * of the hero card. Purely decorative, so it has no semantics.
 */
@Composable
fun IslamicPattern(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    alpha: Float = 0.07f,
) {
    Canvas(modifier) {
        val cell = 56.dp.toPx()
        val outer = cell * 0.42f
        val inner = outer * 0.62f
        val stroke = Stroke(width = 1.dp.toPx())
        val tint = color.copy(alpha = alpha)
        val star = Path()
        var y = 0f
        var row = 0
        while (y < size.height + cell) {
            var x = if (row % 2 == 0) 0f else cell / 2
            while (x < size.width + cell) {
                star.reset()
                for (i in 0 until 16) {
                    val r = if (i % 2 == 0) outer else inner
                    val angle = Math.PI / 8 * i
                    val p = Offset(x + (r * cos(angle)).toFloat(), y + (r * sin(angle)).toFloat())
                    if (i == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
                }
                star.close()
                drawPath(star, tint, style = stroke)
                drawCircle(tint, radius = inner * 0.45f, center = Offset(x, y), style = stroke)
                x += cell
            }
            y += cell * 0.866f
            row++
        }
    }
}
