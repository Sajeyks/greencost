package io.github.sajeyks.greencost.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.theme.GcPalette

/**
 * The "coin with a slice" mark: a coin with a wedge lifted out, the cut that fees take.
 * Geometry matches the canvas logo (100-unit box, coin r=30 at 50,50, wedge from -90° to -50°).
 */
@Composable
fun LogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    coin: Color = GcPalette.BrandGreen,
    slice: Color = GcPalette.Violet,
    tile: Color? = GcPalette.Ink,
) {
    Canvas(modifier.size(size).semantics { contentDescription = "GreenCost" }) {
        val u = this.size.minDimension / 100f
        if (tile != null) {
            drawRoundRect(tile, size = Size(100 * u, 100 * u), cornerRadius = CornerRadius(24 * u))
        }
        // Coin: 320° arc, leaving the slice gap at the top right.
        val coinPath = Path().apply {
            moveTo(50 * u, 50 * u)
            lineTo(69.28f * u, 27.02f * u)
            arcTo(Rect(Offset(50 * u, 50 * u), 30 * u), startAngleDegrees = -50f, sweepAngleDegrees = 320f, forceMoveTo = false)
            close()
        }
        drawPath(coinPath, coin)
        // Slice: the same wedge, nudged out up-right.
        val sliceCenter = Offset(51.71f * u, 45.3f * u)
        val slicePath = Path().apply {
            moveTo(sliceCenter.x, sliceCenter.y)
            lineTo(51.71f * u, 15.3f * u)
            arcTo(Rect(sliceCenter, 30 * u), startAngleDegrees = -90f, sweepAngleDegrees = 40f, forceMoveTo = false)
            close()
        }
        drawPath(slicePath, slice)
    }
}
