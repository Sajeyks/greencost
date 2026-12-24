package io.github.sajeyks.greencost.core.designsystem.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** The app's few line icons (24-unit grid, 2-unit stroke), tinted by the caller. */
object GcIcons {
    val Share: ImageVector = icon("share") {
        moveTo(12f, 3f); lineTo(12f, 15f)
        moveTo(7f, 8f); lineTo(12f, 3f); lineTo(17f, 8f)
        moveTo(5f, 13f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 13f)
    }
    val Close: ImageVector = icon("close") {
        moveTo(6f, 6f); lineTo(18f, 18f)
        moveTo(18f, 6f); lineTo(6f, 18f)
    }
    val Plus: ImageVector = icon("plus") {
        moveTo(12f, 5f); lineTo(12f, 19f)
        moveTo(5f, 12f); lineTo(19f, 12f)
    }
    val Back: ImageVector = icon("back") {
        moveTo(19f, 12f); lineTo(5f, 12f)
        moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
    }
    val Chevron: ImageVector = icon("chevron") {
        moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
    }
    val Wrapped: ImageVector = icon("wrapped") {
        moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
        moveTo(10f, 9f); lineTo(15f, 12f); lineTo(10f, 15f); close()
    }
    val Insights: ImageVector = icon("insights") {
        moveTo(5f, 20f); lineTo(5f, 12f)
        moveTo(12f, 20f); lineTo(12f, 5f)
        moveTo(19f, 20f); lineTo(19f, 9f)
    }
    val Timeline: ImageVector = icon("timeline") {
        moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
        moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
        moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
        moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
    }
    val Settings: ImageVector = icon("settings") {
        moveTo(4f, 7f); lineTo(20f, 7f)
        moveTo(4f, 17f); lineTo(20f, 17f)
        moveTo(9f, 4f); lineTo(9f, 10f)
        moveTo(15f, 14f); lineTo(15f, 20f)
    }
    val Bell: ImageVector = icon("bell") {
        moveTo(6f, 17f); lineTo(6f, 11f); curveTo(6f, 7f, 8.5f, 5f, 12f, 5f); curveTo(15.5f, 5f, 18f, 7f, 18f, 11f); lineTo(18f, 17f)
        moveTo(4f, 17f); lineTo(20f, 17f)
        moveTo(10f, 20f); lineTo(14f, 20f)
    }
    val Bulb: ImageVector = icon("bulb") {
        moveTo(9f, 18f); lineTo(15f, 18f)
        moveTo(10f, 21f); lineTo(14f, 21f)
        moveTo(9f, 15f); curveTo(7f, 13.5f, 6f, 11.5f, 6f, 9.5f); curveTo(6f, 6f, 8.7f, 3f, 12f, 3f); curveTo(15.3f, 3f, 18f, 6f, 18f, 9.5f); curveTo(18f, 11.5f, 17f, 13.5f, 15f, 15f); close()
    }
    val File: ImageVector = icon("file") {
        moveTo(6f, 3f); lineTo(14f, 3f); lineTo(19f, 8f); lineTo(19f, 21f); lineTo(6f, 21f); close()
        moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f)
    }
    val Message: ImageVector = icon("message") {
        moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 16f); lineTo(9f, 16f); lineTo(5f, 20f); lineTo(5f, 16f); lineTo(4f, 16f); close()
    }
    val Shield: ImageVector = icon("shield") {
        moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 11f); curveTo(19f, 15.5f, 16f, 19f, 12f, 21f); curveTo(8f, 19f, 5f, 15.5f, 5f, 11f); lineTo(5f, 6f); close()
        moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15f, 10f)
    }
    val Download: ImageVector = icon("download") {
        moveTo(12f, 4f); lineTo(12f, 16f)
        moveTo(7f, 11f); lineTo(12f, 16f); lineTo(17f, 11f)
        moveTo(5f, 20f); lineTo(19f, 20f)
    }

    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
            .build()
}
