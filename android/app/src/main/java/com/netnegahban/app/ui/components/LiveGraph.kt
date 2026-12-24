package com.netnegahban.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.netnegahban.app.ui.theme.LocalWeakPhoneMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Shared live strip graph; values are pre-scaled by the caller (never measurement logic). */
@Composable
fun LiveGraph(history: List<Float>, modifier: Modifier = Modifier) {
    val weak = LocalWeakPhoneMode.current
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val points = remember(history, weak) {
        if (!weak || history.size <= 60) {
            history
        } else {
            val step = (history.size - 1) / 59f
            (0 until 60).map { i -> history[(i * step).toInt().coerceIn(0, history.lastIndex)] }
        }
    }
    val path = remember { Path() }
    val fill = remember { Path() }
    Canvas(modifier = modifier) {
        if (points.size < 2) {
            drawLine(
                color = lineColor.copy(alpha = 0.25f),
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = 2.dp.toPx(),
            )
            return@Canvas
        }
        val max = points.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
        val stepX = size.width / (points.size - 1)
        path.reset()
        fill.reset()
        points.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - (value / max).coerceIn(0f, 1f) * (size.height - 6.dp.toPx()) - 3.dp.toPx()
            if (index == 0) {
                path.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()
        if (!weak) {
            drawPath(fill, fillColor)
        }
        drawPath(path, lineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}
