package io.github.sajeyks.greencost.feature.wrapped

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/** Small line icons drawn to match the canvas (24-unit box, 2.2 stroke). */
@Composable
internal fun Chevron(color: Color, forward: Boolean) {
    Canvas(Modifier.size(20.dp)) {
        val u = size.minDimension / 24f
        val stroke = 2.2f * u
        val (a, b, c) = if (forward) Triple(9f, 15f, 9f) else Triple(15f, 9f, 15f)
        drawLine(color, Offset(a * u, 6 * u), Offset(b * u, 12 * u), stroke, StrokeCap.Round)
        drawLine(color, Offset(b * u, 12 * u), Offset(c * u, 18 * u), stroke, StrokeCap.Round)
    }
}

@Composable
internal fun CloseGlyph(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val u = size.minDimension / 24f
        val stroke = 2.2f * u
        drawLine(color, Offset(6 * u, 6 * u), Offset(18 * u, 18 * u), stroke, StrokeCap.Round)
        drawLine(color, Offset(18 * u, 6 * u), Offset(6 * u, 18 * u), stroke, StrokeCap.Round)
    }
}
