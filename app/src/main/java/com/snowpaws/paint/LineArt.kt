package com.snowpaws.paint

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import com.caverock.androidsvg.SVG
import com.snowpaws.data.Picture
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min

/**
 * A coloring page prepared for painting.
 *
 * - [lineLayer]: the outlines on a transparent background, drawn on top of the paint.
 * - [labels]: for each pixel, the id of the paintable area it belongs to, or -1 for outline pixels.
 *
 * Works for any black-and-white line art, SVG or PNG: areas are found by flood fill,
 * so new pictures need no hand-made region data.
 */
class LineArt private constructor(
    val size: Int,
    val lineLayer: Bitmap,
    private val labels: IntArray,
    val regionCount: Int,
    private val bounds: Array<Rect>,
) {
    private val maskCache = LinkedHashMap<Int, RegionMask>(8, 0.75f, true)

    fun labelAt(x: Int, y: Int): Int =
        if (x < 0 || y < 0 || x >= size || y >= size) -1 else labels[y * size + x]

    /** The area under (x, y); on an outline, the nearest area within [searchRadius] pixels. */
    fun regionAt(x: Float, y: Float, searchRadius: Int = size / 40): Int {
        val cx = x.toInt()
        val cy = y.toInt()
        val direct = labelAt(cx, cy)
        if (direct >= 0) return direct
        for (r in 1..searchRadius) {
            var best = -1
            var bestD = Int.MAX_VALUE
            for (dy in -r..r) {
                for (dx in -r..r) {
                    if (max(kotlin.math.abs(dx), kotlin.math.abs(dy)) != r) continue
                    val l = labelAt(cx + dx, cy + dy)
                    if (l >= 0) {
                        val d = dx * dx + dy * dy
                        if (d < bestD) { bestD = d; best = l }
                    }
                }
            }
            if (best >= 0) return best
        }
        return -1
    }

    fun boundsOf(region: Int): Rect = bounds[region]

    /**
     * Alpha mask of one area, grown 2px into the neighbouring outline pixels so the paint
     * tucks under the anti-aliased line edges and never leaves a white halo.
     */
    fun maskFor(region: Int): RegionMask {
        maskCache[region]?.let { return it }
        val b = bounds[region]
        val grow = 2
        val left = max(0, b.left - grow)
        val top = max(0, b.top - grow)
        val right = min(size, b.right + grow)
        val bottom = min(size, b.bottom + grow)
        val w = right - left
        val h = bottom - top
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
        val stride = bmp.rowBytes
        val bytes = ByteArray(stride * h)
        for (y in top until bottom) {
            val row = y * size
            val outRow = (y - top) * stride
            for (x in left until right) {
                val l = labels[row + x]
                val inside = if (l == region) {
                    true
                } else if (l == -1) {
                    nearRegion(x, y, region, grow)
                } else false
                if (inside) bytes[outRow + (x - left)] = 0xFF.toByte()
            }
        }
        bmp.copyPixelsFromBuffer(ByteBuffer.wrap(bytes))
        val mask = RegionMask(region, bmp, Rect(left, top, right, bottom))
        maskCache[region] = mask
        if (maskCache.size > 8) {
            val eldest = maskCache.entries.iterator().next()
            maskCache.remove(eldest.key)
        }
        return mask
    }

    private fun nearRegion(x: Int, y: Int, region: Int, r: Int): Boolean {
        for (dy in -r..r) for (dx in -r..r) {
            if (labelAt(x + dx, y + dy) == region) return true
        }
        return false
    }

    class RegionMask(val region: Int, val bitmap: Bitmap, val rect: Rect)

    companion object {
        /** Pixels darker than this count as outline. */
        private const val LINE_LUMINANCE = 150

        fun load(context: Context, picture: Picture, size: Int): LineArt {
            val source = renderSource(context, picture, size)
            return analyze(source, size)
        }

        /** The picture drawn black-on-white at [size] x [size]. */
        fun renderSource(context: Context, picture: Picture, size: Int): Bitmap {
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.WHITE)
            if (picture.file.endsWith(".svg", ignoreCase = true)) {
                val svg = context.assets.open(picture.file).use { SVG.getFromInputStream(it) }
                // Scale the picture's viewBox to fill the square, whatever size the file declares.
                svg.setDocumentWidth("100%")
                svg.setDocumentHeight("100%")
                svg.renderToCanvas(canvas, RectF(0f, 0f, size.toFloat(), size.toFloat()))
            } else {
                // Asset path, or an absolute path for pictures added from the tablet's photos.
                val src = if (picture.file.startsWith("/")) BitmapFactory.decodeFile(picture.file)
                else context.assets.open(picture.file).use { BitmapFactory.decodeStream(it) }
                val scale = min(size.toFloat() / src.width, size.toFloat() / src.height)
                val w = src.width * scale
                val h = src.height * scale
                val dst = RectF((size - w) / 2f, (size - h) / 2f, (size + w) / 2f, (size + h) / 2f)
                canvas.drawBitmap(src, null, dst, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                src.recycle()
            }
            return bmp
        }

        private fun analyze(source: Bitmap, size: Int): LineArt {
            val n = size * size
            val px = IntArray(n)
            source.getPixels(px, 0, size, 0, 0, size, size)

            // 1. Line flags, and the outline layer built in the same array
            //    (dark pixels kept, light pixels transparent) and written back into [source].
            val labels = IntArray(n)
            for (i in 0 until n) {
                val c = px[i]
                val lum = (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
                labels[i] = if (lum < LINE_LUMINANCE) -1 else -2 // -2 = not yet labelled
                val a = (235 - lum) * 255 / 160
                px[i] = if (a <= 0) 0 else (minOf(a, 255) shl 24) or (c and 0x00FFFFFF)
            }
            source.setPixels(px, 0, size, 0, 0, size, size)
            val lineLayer = source

            // 2. Flood-fill every light area.
            val minArea = n / 3000
            var stack = IntArray(4096)
            val areaList = ArrayList<IntArray>() // left, top, right, bottom, area
            var next = 0
            // Scanline fill: each step labels a whole horizontal run, then seeds the rows above and below.
            for (start in 0 until n) {
                if (labels[start] != -2) continue
                val id = next++
                var sp = 0
                stack[sp++] = start
                var l = size; var t = size; var rr = 0; var bb = 0; var area = 0
                while (sp > 0) {
                    val p = stack[--sp]
                    if (labels[p] != -2) continue
                    val y = p / size
                    val row = y * size
                    var x0 = p - row
                    var x1 = x0
                    while (x0 > 0 && labels[row + x0 - 1] == -2) x0--
                    while (x1 < size - 1 && labels[row + x1 + 1] == -2) x1++
                    java.util.Arrays.fill(labels, row + x0, row + x1 + 1, id)
                    area += x1 - x0 + 1
                    if (x0 < l) l = x0
                    if (x1 > rr) rr = x1
                    if (y < t) t = y
                    if (y > bb) bb = y
                    for (dir in 0..1) {
                        val ny = if (dir == 0) y - 1 else y + 1
                        if (ny < 0 || ny >= size) continue
                        val nrow = ny * size
                        var inRun = false
                        for (x in x0..x1) {
                            val free = labels[nrow + x] == -2
                            if (free && !inRun) {
                                if (sp == stack.size) stack = stack.copyOf(stack.size * 2)
                                stack[sp++] = nrow + x
                            }
                            inRun = free
                        }
                    }
                }
                areaList.add(intArrayOf(l, t, rr + 1, bb + 1, area))
            }

            // 3. Specks too small to paint become outline; the rest get compact ids.
            val remap = IntArray(next) { -1 }
            val bounds = ArrayList<Rect>()
            for (id in 0 until next) {
                val a = areaList[id]
                if (a[4] >= minArea) {
                    remap[id] = bounds.size
                    bounds.add(Rect(a[0], a[1], a[2], a[3]))
                }
            }
            for (i in 0 until n) {
                val l = labels[i]
                if (l >= 0) labels[i] = remap[l]
            }
            return LineArt(size, lineLayer, labels, bounds.size, bounds.toTypedArray())
        }
    }
}
