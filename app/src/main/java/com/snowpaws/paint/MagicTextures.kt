package com.snowpaws.paint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Magic patterns as one continuous picture, never a repeating tile: a smooth color blend
 * with stars, flakes, hearts or paws scattered at random sizes and angles.
 * The paint engine uses a texture as large as the canvas, so every stroke uncovers the
 * same layer and neighbouring strokes always line up.
 */
object MagicTextures {

    /**
     * @param span the size of the design space the shapes are scattered over; a larger span
     *             means more, relatively smaller shapes (use ~100 for swatches, ~240 for the canvas).
     */
    fun create(kind: MagicKind, width: Int, height: Int, span: Float = 100f, seed: Int = 7): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val scale = max(width, height) / span
        c.translate((width - span * scale) / 2f, (height - span * scale) / 2f)
        c.scale(scale, scale)
        val rng = Random(seed)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val density = (span / 100f) * (span / 100f)
        // Twice the shapes, packed closer, so small areas still show the pattern.
        fun n(base: Int) = (base * density * 2f).toInt()
        val s = span

        when (kind) {
            MagicKind.STARS -> {
                linear(c, p, s, intArrayOf(0xFFFF7AA8.toInt(), 0xFFFFC93C.toInt(), 0xFF6EE7B7.toInt(), 0xFF8B9CFF.toInt()))
                for ((x, y) in spread(rng, n(16), 15f, s)) {
                    p.color = if (rng.nextInt(3) == 0) 0xFFFFF7CC.toInt() else 0xFFFFFFFF.toInt()
                    c.drawPath(star(x, y, rng.range(2.5f, 7.5f), rng.range(0f, 72f)), p)
                }
                dots(c, p, rng, n(14), 8f, s, 0xCCFFFFFF.toInt(), 0.6f, 1.3f)
            }
            MagicKind.FROST -> {
                linear(c, p, s, intArrayOf(0xFFE3F5FF.toInt(), 0xFF8FD0FF.toInt(), 0xFFB9A6FF.toInt()))
                p.style = Paint.Style.STROKE
                p.strokeCap = Paint.Cap.ROUND
                p.color = 0xFFFFFFFF.toInt()
                for ((x, y) in spread(rng, n(12), 17f, s)) {
                    val r = rng.range(3f, 8f)
                    p.strokeWidth = max(0.8f, r * 0.18f)
                    val rot = rng.range(0f, 60f)
                    for (i in 0 until 3) {
                        val a = Math.toRadians((rot + i * 60).toDouble())
                        val dx = (r * cos(a)).toFloat()
                        val dy = (r * sin(a)).toFloat()
                        c.drawLine(x - dx, y - dy, x + dx, y + dy, p)
                    }
                }
                p.style = Paint.Style.FILL
                dots(c, p, rng, n(18), 7f, s, 0xD9FFFFFF.toInt(), 0.6f, 1.4f)
            }
            MagicKind.GOLD -> {
                radial(c, p, s, intArrayOf(0xFFFFF3B0.toInt(), 0xFFFFC93C.toInt(), 0xFFD98E0B.toInt()))
                for ((x, y) in spread(rng, n(40), 5f, s)) {
                    p.color = listOf(0xFFFFFFFF, 0xFFFFF7CC, 0xFFE09A12)[rng.nextInt(3)].toInt()
                    c.drawCircle(x, y, rng.range(0.8f, 1.8f), p)
                }
                p.color = 0xFFFFFFFF.toInt()
                for ((x, y) in spread(rng, n(7), 22f, s)) c.drawPath(sparkle(x, y, rng.range(3f, 6f)), p)
            }
            MagicKind.SILVER -> {
                radial(c, p, s, intArrayOf(0xFFFFFFFF.toInt(), 0xFFD3DBEA.toInt(), 0xFF97A3BD.toInt()))
                for ((x, y) in spread(rng, n(36), 5f, s)) {
                    p.color = if (rng.nextInt(3) == 0) 0xFF8A93A8.toInt() else 0xFFFFFFFF.toInt()
                    c.drawCircle(x, y, rng.range(0.8f, 1.7f), p)
                }
                p.color = 0xFFFFFFFF.toInt()
                for ((x, y) in spread(rng, n(7), 22f, s)) c.drawPath(sparkle(x, y, rng.range(3f, 6f)), p)
            }
            MagicKind.AURORA -> {
                linear(c, p, s, intArrayOf(0xFF46C7C0.toInt(), 0xFF3D7FE0.toInt(), 0xFFB04FD9.toInt()))
                val bands = (s / 50f).toInt().coerceAtLeast(2)
                for (b in 0 until bands) {
                    val y0 = s * (b + 0.5f) / bands
                    p.color = if (b % 2 == 0) 0x597CF5C8 else 0x4DF0A6FF
                    val path = Path()
                    path.moveTo(-5f, y0)
                    path.cubicTo(s * 0.25f, y0 - 14f, s * 0.45f, y0 + 14f, s * 0.65f, y0 - 4f)
                    path.cubicTo(s * 0.8f, y0 - 12f, s * 0.92f, y0 - 6f, s + 5f, y0 - 10f)
                    path.lineTo(s + 5f, y0 + 6f)
                    path.cubicTo(s * 0.9f, y0 + 10f, s * 0.8f, y0 + 2f, s * 0.62f, y0 + 14f)
                    path.cubicTo(s * 0.42f, y0 + 28f, s * 0.2f, y0 + 4f, -5f, y0 + 16f)
                    path.close()
                    c.drawPath(path, p)
                }
                p.color = 0xFFFFFFFF.toInt()
                for ((x, y) in spread(rng, n(6), 24f, s)) c.drawPath(sparkle(x, y, rng.range(2.5f, 5f)), p)
                dots(c, p, rng, n(20), 6f, s, 0xCCFFFFFF.toInt(), 0.5f, 1.1f)
            }
            MagicKind.HEARTS -> {
                linear(c, p, s, intArrayOf(0xFFFFD0DE.toInt(), 0xFFFF5C8A.toInt()))
                for ((x, y) in spread(rng, n(14), 16f, s)) {
                    p.color = listOf(0xFFFFFFFF, 0xFFFFE4EC, 0xFFFF8FB1)[rng.nextInt(3)].toInt()
                    c.drawPath(heart(x, y, rng.range(2.5f, 6.5f)), p)
                }
            }
            MagicKind.PAWS -> {
                linear(c, p, s, intArrayOf(0xFFF1E8FF.toInt(), 0xFFB79CFF.toInt()))
                p.color = 0xCC7E5BE0.toInt()
                for ((x, y) in spread(rng, n(10), 20f, s)) {
                    c.save()
                    c.translate(x, y)
                    c.rotate(rng.range(-40f, 40f))
                    val k = rng.range(0.6f, 1.2f)
                    c.scale(k, k)
                    c.drawOval(-3.6f, -0.5f, 3.6f, 5.5f, p)
                    c.drawCircle(-4f, -2f, 1.5f, p)
                    c.drawCircle(-1.4f, -4.6f, 1.5f, p)
                    c.drawCircle(1.4f, -4.6f, 1.5f, p)
                    c.drawCircle(4f, -2f, 1.5f, p)
                    c.restore()
                }
            }
            MagicKind.CANDY -> {
                p.color = 0xFFFFFFFF.toInt()
                c.drawRect(0f, 0f, s, s, p)
                p.color = 0xFFE53950.toInt()
                var o = -s
                while (o < s * 2) {
                    val path = Path()
                    path.moveTo(o, 0f); path.lineTo(o + 11f, 0f); path.lineTo(o + 11f - s, s); path.lineTo(o - s, s); path.close()
                    c.drawPath(path, p)
                    o += 22f
                }
                p.shader = LinearGradient(0f, 0f, 0f, s, intArrayOf(0x59FFFFFF, 0x00FFFFFF, 0x2E7A0F22), null, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, s, s, p)
                p.shader = null
            }
        }
        return bmp
    }

    private fun linear(c: Canvas, p: Paint, s: Float, colors: IntArray) {
        p.shader = LinearGradient(0f, 0f, s, s, colors, null, Shader.TileMode.CLAMP)
        c.drawRect(-1f, -1f, s + 1f, s + 1f, p)
        p.shader = null
    }

    private fun radial(c: Canvas, p: Paint, s: Float, colors: IntArray) {
        p.shader = RadialGradient(s * 0.35f, s * 0.3f, s * 0.9f, colors, null, Shader.TileMode.CLAMP)
        c.drawRect(-1f, -1f, s + 1f, s + 1f, p)
        p.shader = null
    }

    private fun dots(c: Canvas, p: Paint, rng: Random, count: Int, minD: Float, s: Float, color: Int, r0: Float, r1: Float) {
        p.color = color
        for ((x, y) in spread(rng, count, minD, s)) c.drawCircle(x, y, rng.range(r0, r1), p)
    }

    private fun spread(rng: Random, count: Int, minDBase: Float, s: Float): List<Pair<Float, Float>> {
        val minD = minDBase * 0.7f
        // Random points at least minD apart. A grid of minD-sized cells keeps each check to the
        // 3 x 3 neighbouring cells, so even thousands of points are placed quickly.
        val pts = ArrayList<Pair<Float, Float>>()
        val cells = (s / minD).toInt() + 1
        val grid = HashMap<Int, MutableList<Pair<Float, Float>>>()
        var tries = 0
        while (pts.size < count && tries < count * 30) {
            tries++
            val x = rng.range(3f, s - 3f)
            val y = rng.range(3f, s - 3f)
            val cx = (x / minD).toInt()
            val cy = (y / minD).toInt()
            var free = true
            loop@ for (gy in cy - 1..cy + 1) for (gx in cx - 1..cx + 1) {
                val near = grid[gy * cells + gx] ?: continue
                for ((a, b) in near) if ((x - a) * (x - a) + (y - b) * (y - b) <= minD * minD) { free = false; break@loop }
            }
            if (free) {
                val p = x to y
                pts.add(p)
                grid.getOrPut(cy * cells + cx) { ArrayList() }.add(p)
            }
        }
        return pts
    }

    private fun Random.range(a: Float, b: Float) = a + nextFloat() * (b - a)

    fun star(cx: Float, cy: Float, r: Float, rot: Float = 0f): Path {
        val path = Path()
        for (i in 0 until 10) {
            val a = Math.toRadians((rot + i * 36 - 90).toDouble())
            val rr = if (i % 2 == 0) r else r * 0.45f
            val x = cx + (rr * cos(a)).toFloat()
            val y = cy + (rr * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun sparkle(cx: Float, cy: Float, r: Float): Path {
        val k = r * 0.22f
        return Path().apply {
            moveTo(cx, cy - r); lineTo(cx + k, cy - k); lineTo(cx + r, cy); lineTo(cx + k, cy + k)
            lineTo(cx, cy + r); lineTo(cx - k, cy + k); lineTo(cx - r, cy); lineTo(cx - k, cy - k); close()
        }
    }

    fun heart(cx: Float, cy: Float, r: Float): Path = Path().apply {
        moveTo(cx, cy + r)
        cubicTo(cx - r * 1.4f, cy, cx - r * 0.6f, cy - r * 1.1f, cx, cy - r * 0.35f)
        cubicTo(cx + r * 0.6f, cy - r * 1.1f, cx + r * 1.4f, cy, cx, cy + r)
        close()
    }
}
