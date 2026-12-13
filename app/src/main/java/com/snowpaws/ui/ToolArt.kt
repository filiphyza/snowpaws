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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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

/** A faint edge so white and very light paints still show on the light shelf. */
private val Edge = Navy.copy(alpha = 0.22f)

private const val CRAYON_WAVE = "M12 22 C30 6 46 38 65 22 S100 6 118 22"
private const val BRUSH_SWOOSH = "M5 25 C16 4 44 2 62 12 C80 22 100 20 126 5 C120 32 98 43 72 39 C50 35 32 29 16 39 C7 44 1 35 5 25 Z"

/** Spray dots: denser in the middle, like a real spray (fixed, so they never jump around). */
private val sprayDots: List<Triple<Float, Float, Float>> = run {
    val r = java.util.Random(5)
    val dots = ArrayList<Triple<Float, Float, Float>>()
    while (dots.size < 650) {
        val x = (65 + r.nextGaussian() * 23).toFloat()
        val y = (22 + r.nextGaussian() * 7).toFloat()
        val far = ((x - 65) / 23f).let { it * it } + ((y - 22) / 7f).let { it * it }
        // fine mist: small dots, a bit bigger towards the middle
        val radius = (0.45f + r.nextFloat() * 1.0f) * (if (far < 1f) 1.25f else 0.85f)
        if (x in 4f..126f && y in 3f..41f) dots.add(Triple(x, y, radius))
    }
    dots
}

/**
 * One item of the scrolling color column (130 x 44 design units): a big sample of what the
 * current tool paints, so the color itself is easy to see.
 */
@Composable
fun ShelfItemArt(tool: Tool, fill: Brush, modifier: Modifier) {
    Canvas(modifier) {
        val k = size.width / 130f
        scale(k, k, pivot = Offset.Zero) {
            when (tool) {
                Tool.BRUSH -> { // smooth, glossy swoosh
                    val path = p(BRUSH_SWOOSH)
                    drawPath(path, fill)
                    drawPath(path, Edge, style = Stroke(1.4f, join = StrokeJoin.Round))
                    drawPath(p("M18 20 C36 10 54 13 68 20 C84 27 100 24 114 15"), Color.White.copy(alpha = 0.45f),
                        style = Stroke(3f, cap = StrokeCap.Round))
                }
                Tool.SPRAY -> { // misty core under a cloud of fine dots
                    drawOval(Navy.copy(alpha = 0.05f), Offset(22f, 9f), Size(86f, 26f)) // keeps white visible
                    for (i in 0 until 7) { // stacked faint ovals fade softly towards the edge
                        val w = 92f - i * 9f
                        val h = 27f - i * 2.6f
                        drawOval(fill, Offset(65f - w / 2, 22f - h / 2), Size(w, h), alpha = 0.12f)
                    }
                    for ((x, y, r) in sprayDots) drawCircle(fill, r, Offset(x, y))
                }
                Tool.BUCKET -> { // plain swatch
                    val path = p("M14 6 h102 a6 6 0 0 1 6 6 v20 a6 6 0 0 1 -6 6 h-102 a6 6 0 0 1 -6 -6 v-20 a6 6 0 0 1 6 -6 Z")
                    drawPath(path, fill)
                    drawPath(path, Edge, style = Stroke(1.4f))
                }
                else -> { // crayon: thick waxy wave with streaks
                    val path = p(CRAYON_WAVE)
                    drawPath(path, Edge, style = Stroke(27f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, fill, style = Stroke(25f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    for ((i, dy) in listOf(-8f, -2f, 5f, 10f).withIndex()) {
                        translate(0f, dy) {
                            drawPath(path, Color.White.copy(alpha = 0.32f), style = Stroke(1.6f, cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f + i * 2, 5f + i), i * 4f)))
                        }
                    }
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
