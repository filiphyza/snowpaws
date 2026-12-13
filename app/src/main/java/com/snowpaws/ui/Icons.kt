package com.snowpaws.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

/** Simple line icons drawn from 24 x 24 path data. */
object Icon {
    const val HOME = "M3 11 L12 4 L21 11 M6 10 V20 H18 V10"
    const val UNDO = "M9 14 L4 9 L9 4 M4 9 H14 A6 6 0 0 1 14 21 H10"
    const val REDO = "M15 14 L20 9 L15 4 M20 9 H10 A6 6 0 0 0 10 21 H14"
    const val TRASH = "M4 7 H20 M9 7 V4 H15 V7 M6 7 L7 20 H17 L18 7"
    const val CHECK = "M5 12 L10 17 L19 7"
    const val PICTURE = "M6 4 H18 A3 3 0 0 1 21 7 V17 A3 3 0 0 1 18 20 H6 A3 3 0 0 1 3 17 V7 A3 3 0 0 1 6 4 Z M21 16 L16 11 L6 20"
    const val STAR = "M12 3 L14.2 9 L20.5 9.2 L15.6 13.1 L17.3 19.3 L12 15.7 L6.7 19.3 L8.4 13.1 L3.5 9.2 L9.8 9 Z"
    const val CHEVRON_DOWN = "M6 9 L12 15 L18 9"
    const val SOUND_ON = "M4 9 H8 L13 5 V19 L8 15 H4 Z M16.5 9 A4 4 0 0 1 16.5 15 M19 6.5 A7.5 7.5 0 0 1 19 17.5"
    const val SOUND_OFF = "M4 9 H8 L13 5 V19 L8 15 H4 Z M16 9.5 L21 14.5 M21 9.5 L16 14.5"
    const val CAMERA = "M4 8 H8 L10 5 H14 L16 8 H20 V19 H4 Z M12 10.5 A3.5 3.5 0 1 0 12 17.5 A3.5 3.5 0 1 0 12 10.5 Z"
    const val PLUS = "M12 5 V19 M5 12 H19"
    const val ZOOM_RESET = "M4 9 V4 H9 M15 4 H20 V9 M20 15 V20 H15 M9 20 H4 V15"
}

private val cache = HashMap<String, Path>()
private fun path(d: String) = cache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

@Composable
fun LineIcon(d: String, color: Color, modifier: Modifier, strokeWidth: Float = 2.6f, fill: Color? = null) {
    Canvas(modifier) {
        val k = size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            if (fill != null) drawPath(path(d), fill)
            drawPath(path(d), color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
