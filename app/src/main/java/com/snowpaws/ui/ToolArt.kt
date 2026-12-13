package com.snowpaws.ui

import android.graphics.BitmapShader
import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import com.snowpaws.paint.MagicKind
import com.snowpaws.paint.MagicTextures
import com.snowpaws.paint.PaintColor
import com.snowpaws.paint.StampShape
import com.snowpaws.paint.Stamps
import com.snowpaws.paint.Tool

private val pathCache = HashMap<String, Path>()
private fun p(d: String): Path = pathCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

private val Metal = Color(0xFFC3CCE0)
private val Wood = Color(0xFFD29A66)

/** Draws [d] filled with [fill] and outlined in navy, in design units. */
private fun DrawScope.shape(d: String, fill: Brush?, outline: Float = 2f) {
    val path = p(d)
    if (fill != null) drawPath(path, fill)
    if (outline > 0f) drawPath(path, Navy, style = Stroke(outline, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Magic textures for small previews; [unitsWide] is how many design units the texture spans. */
private class TextureBrush(private val bmp: android.graphics.Bitmap, private val unitsWide: Float) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val s = BitmapShader(bmp, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP)
        val k = unitsWide / bmp.width
        s.setLocalMatrix(Matrix().apply { setScale(k, k) })
        return s
    }
}

private val swatchCache = HashMap<MagicKind, Brush>()

/** The brush to fill a tool or shelf item with: the plain color, or a continuous magic texture. */
fun brushFor(color: PaintColor): Brush {
    val magic = color.magic ?: return SolidColor(Color(color.color))
    return swatchCache.getOrPut(magic) { TextureBrush(MagicTextures.create(magic, 390, 390, span = 160f), 130f) }
}

/** The big tool buttons in the right-hand panel (48 x 48 design units). */
@Composable
fun ToolIcon(tool: Tool, tint: Brush, modifier: Modifier) {
    Canvas(modifier) {
        val k = size.minDimension / 48f
        scale(k, k, pivot = Offset.Zero) {
            when (tool) {
                Tool.BRUSH -> rotate(40f, pivot = Offset(24f, 24f)) {
                    shape("M21 2 h6 v24 h-6 Z", SolidColor(Wood))
                    shape("M19.5 25 h9 v6 h-9 Z", SolidColor(Metal))
                    shape("M19.5 31 Q24 48 28.5 31 Z", tint)
                }
                Tool.CRAYON -> rotate(40f, pivot = Offset(24f, 24f)) {
                    shape("M18 14 L24 2 L30 14 Z", tint)
                    shape("M18 14 h12 v30 h-12 Z", tint)
                    drawPath(p("M18 20 h12 v16 h-12 Z"), Color.White.copy(alpha = 0.55f))
                }
                Tool.BUCKET -> {
                    shape("M10 18 Q24 0 38 18", null)
                    shape("M10 18 L14 42 H34 L38 18 Z", SolidColor(Metal))
                    shape("M10 18 A14 5 0 1 0 38 18 A14 5 0 1 0 10 18 Z", tint)
                    shape("M38 18 Q44 24 42 32 Q40 36 38 32 Q38 26 36 22 Z", tint)
                }
                Tool.SPRAY -> {
                    shape("M25 16 h8 a5 5 0 0 1 5 5 v18 a5 5 0 0 1 -5 5 h-8 a5 5 0 0 1 -5 -5 v-18 a5 5 0 0 1 5 -5 Z", tint)
                    shape("M23 8 h12 v8 h-12 Z", SolidColor(Metal))
                    shape("M17 10 h6 v4 h-6 Z", SolidColor(Metal))
                    for ((x, y, r) in listOf(Triple(11f, 8f, 2f), Triple(6f, 13f, 1.6f), Triple(11f, 16f, 1.8f), Triple(5f, 20f, 1.4f))) {
                        drawCircle(tint, r, Offset(x, y))
                    }
                }
                Tool.ERASER -> rotate(-35f, pivot = Offset(24f, 24f)) {
                    shape("M6 16 h36 v17 h-36 Z", SolidColor(Color(0xFFFFB3C7)))
                    shape("M6 16 h13 v17 h-13 Z", SolidColor(Color(0xFF9CC2FF)))
                }
                Tool.STAMP -> {
                    shape("M24 3 A6 6 0 1 0 24 15 A6 6 0 1 0 24 3 Z", SolidColor(Wood))
                    shape("M21 14 h6 v9 h-6 Z", SolidColor(Wood))
                    shape("M9 23 h30 v10 h-30 Z", SolidColor(Wood))
                    shape("M7 33 h34 v7 h-34 Z", tint)
                }
            }
        }
    }
}

/** One item of the scrolling color column, drawn as the current tool (130 x 44 design units). */
@Composable
fun ShelfItemArt(tool: Tool, fill: Brush, modifier: Modifier) {
    Canvas(modifier) {
        val k = size.width / 130f
        scale(k, k, pivot = Offset.Zero) {
            when (tool) {
                Tool.BRUSH -> {
                    shape("M4 22 Q14 9 36 13 L36 31 Q14 35 4 22 Z", fill)
                    shape("M36 11 h20 v22 h-20 Z", SolidColor(Metal))
                    shape("M56 14 L118 17 Q127 22 118 27 L56 30 Z", fill)
                    drawLine(Color.White.copy(alpha = 0.55f), Offset(64f, 19f), Offset(110f, 20f), 3f, StrokeCap.Round)
                }
                Tool.SPRAY -> {
                    shape("M3 18 h11 v8 h-11 Z", SolidColor(Metal))
                    shape("M14 11 h20 v22 h-20 Z", SolidColor(Metal))
                    shape("M45 5 h70 a11 11 0 0 1 11 11 v12 a11 11 0 0 1 -11 11 h-70 a11 11 0 0 1 -11 -11 v-12 a11 11 0 0 1 11 -11 Z", fill)
                    drawPath(p("M58 5 h42 v34 h-42 Z"), Color.White.copy(alpha = 0.5f))
                    shape("M58 5 V39 M100 5 V39", null)
                }
                Tool.BUCKET -> {
                    shape("M26 6 H114 L108 40 H32 Z", SolidColor(Color(0xFFE4E9F2)))
                    shape("M28 16 H112 L108 40 H32 Z", fill)
                    shape("M24 3 h92 a4.5 4.5 0 0 1 0 9 h-92 a4.5 4.5 0 0 1 0 -9 Z", SolidColor(Metal))
                    shape("M14 8 Q4 22 30 30", null, 2.5f)
                }
                else -> { // crayon
                    shape("M4 22 L24 9 L24 35 Z", fill)
                    shape("M24 7 h102 v30 h-102 Z", fill)
                    drawPath(p("M44 7 h62 v30 h-62 Z"), Color.White.copy(alpha = 0.5f))
                    shape("M44 7 V37 M106 7 V37", null)
                    drawPath(p("M54 16 H96 M54 28 H96"), Navy.copy(alpha = 0.45f), style = Stroke(1.5f))
                }
            }
        }
    }
}

@Composable
fun EraserSizeArt(index: Int, modifier: Modifier) {
    Canvas(modifier) {
        val k = size.width / 130f
        val w = listOf(36f, 58f, 84f, 116f)[index]
        val h = listOf(12f, 19f, 28f, 40f)[index]
        val x = (130f - w) / 2f
        val y = (44f - h) / 2f
        scale(k, k, pivot = Offset.Zero) {
            shape("M$x $y h$w v$h h-$w Z", SolidColor(Color(0xFFFFB3C7)))
            shape("M$x $y h${w * 0.35f} v$h h-${w * 0.35f} Z", SolidColor(Color(0xFF9CC2FF)))
        }
    }
}

@Composable
fun StampArt(stamp: StampShape, modifier: Modifier) {
    Canvas(modifier) {
        val k = size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            for (part in Stamps.parts.getValue(stamp)) {
                val path = p(part.d)
                part.fill?.let { drawPath(path, Color(it)) }
                part.stroke?.let {
                    drawPath(path, Color(it), style = Stroke(part.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
