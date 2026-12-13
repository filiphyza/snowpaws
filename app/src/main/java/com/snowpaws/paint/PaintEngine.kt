package com.snowpaws.paint

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Holds the paint layer and applies tools to it.
 *
 * The rule kids rely on: the first touch picks one area ([LineArt.regionAt]); until the finger
 * lifts, everything a tool draws is clipped to that area's mask, however far the finger slides.
 */
class PaintEngine(val art: LineArt) {
    val size = art.size
    val paintLayer: Bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(paintLayer)

    var tool = Tool.CRAYON
    var color: PaintColor = Palette.byId("m-frost")
        set(value) { field = value; magicShader = null }
    var sizeIndex = Palette.DEFAULT_SIZE
    var stamp = StampShape.STAR

    /** The area being painted by the current touch, or null between touches. */
    var activeMask: LineArt.RegionMask? = null
        private set

    private var lastX = 0f
    private var lastY = 0f
    private var magicShader: Shader? = null
    private var magicKindLoaded: MagicKind? = null
    private var magicBitmap: Bitmap? = null
    private val grain: Bitmap = makeGrain()
    private val rng = Random(42)

    private val dstIn = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val dstOut = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }

    private val undo = ArrayDeque<Snapshot>()
    private val redo = ArrayDeque<Snapshot>()
    private var pending: Snapshot? = null
    private var changedThisStroke = false

    /** False for tools that act once per tap (bucket, stamps). */
    val isContinuous get() = tool != Tool.BUCKET && tool != Tool.STAMP

    val canUndo get() = undo.isNotEmpty()
    val canRedo get() = redo.isNotEmpty()

    private val width get() = Palette.sizes[sizeIndex] * size / 1600f

    // ---------------------------------------------------------------- touch lifecycle

    /** Returns true when the touch landed on a paintable area. */
    fun begin(x: Float, y: Float): Boolean {
        val region = art.regionAt(x, y)
        if (region < 0) return false
        val mask = art.maskFor(region)
        activeMask = mask
        pending = Snapshot.capture(paintLayer, mask.rect)
        changedThisStroke = false
        lastX = x
        lastY = y
        when (tool) {
            Tool.BUCKET -> clipped { c -> c.drawRect(RectF(mask.rect), fillPaint()) }
            Tool.STAMP -> drawStamp(x, y)
            Tool.SPRAY -> spray(x, y, x, y)
            else -> segment(x, y, x + 0.01f, y)
        }
        return true
    }

    fun move(x: Float, y: Float) {
        if (activeMask == null) return
        when (tool) {
            Tool.BUCKET, Tool.STAMP -> return
            Tool.SPRAY -> spray(lastX, lastY, x, y)
            else -> segment(lastX, lastY, x, y)
        }
        lastX = x
        lastY = y
    }

    fun end() {
        val snap = pending
        if (snap != null && changedThisStroke) {
            undo.addLast(snap)
            trimUndo()
            redo.forEach { it.bitmap.recycle() }
            redo.clear()
        } else snap?.bitmap?.recycle()
        pending = null
        activeMask = null
    }

    /** Throws away the current stroke, e.g. when a second finger starts a pinch-zoom. */
    fun cancel() {
        pending?.let { it.restore(paintLayer); it.bitmap.recycle() }
        pending = null
        activeMask = null
    }

    /** Keeps undo history within [MAX_UNDO] steps and about [MAX_UNDO_BYTES] of memory. */
    private fun trimUndo() {
        while (undo.size > 1 && (undo.size > MAX_UNDO || undo.sumOf { it.bitmap.byteCount.toLong() } > MAX_UNDO_BYTES)) {
            undo.removeFirst().bitmap.recycle()
        }
    }

    fun undo() {
        val s = undo.removeLastOrNull() ?: return
        redo.addLast(Snapshot.capture(paintLayer, s.rect))
        s.restore(paintLayer)
        s.bitmap.recycle()
    }

    fun redo() {
        val s = redo.removeLastOrNull() ?: return
        undo.addLast(Snapshot.capture(paintLayer, s.rect))
        s.restore(paintLayer)
        s.bitmap.recycle()
    }

    fun clearAll() {
        val all = Rect(0, 0, size, size)
        undo.addLast(Snapshot.capture(paintLayer, all))
        trimUndo()
        paintLayer.eraseColor(0)
    }

    fun loadLayer(saved: Bitmap) {
        paintLayer.eraseColor(0)
        canvas.drawBitmap(saved, null, Rect(0, 0, size, size), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    // ---------------------------------------------------------------- tools

    private fun segment(x0: Float, y0: Float, x1: Float, y1: Float) {
        val w = width
        val p = when (tool) {
            Tool.ERASER -> Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt() }
            Tool.CRAYON -> crayonPaint()
            else -> fillPaint()
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = w
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        val bounds = Rect(
            (min(x0, x1) - w).toInt(), (min(y0, y1) - w).toInt(),
            (max(x0, x1) + w).toInt() + 1, (max(y0, y1) + w).toInt() + 1,
        )
        clipped(bounds, erase = tool == Tool.ERASER) { c -> c.drawLine(x0, y0, x1, y1, p) }
    }

    private fun spray(x0: Float, y0: Float, x1: Float, y1: Float) {
        val r = width * 1.4f
        val dist = hypot(x1 - x0, y1 - y0)
        val count = (14 + dist * 0.9f).toInt()
        val p = fillPaint().apply { alpha = 210 }
        val bounds = Rect(
            (min(x0, x1) - r).toInt(), (min(y0, y1) - r).toInt(),
            (max(x0, x1) + r).toInt() + 1, (max(y0, y1) + r).toInt() + 1,
        )
        clipped(bounds) { c ->
            repeat(count) {
                val t = rng.nextFloat()
                val cx = x0 + (x1 - x0) * t
                val cy = y0 + (y1 - y0) * t
                // denser in the middle, like a real spray
                val rr = r * sqrt(rng.nextFloat()) * rng.nextFloat().coerceAtLeast(0.35f)
                val a = rng.nextFloat() * 6.2832f
                val dot = (1.2f + rng.nextFloat() * 2.6f) * size / 1600f
                c.drawCircle(cx + rr * kotlin.math.cos(a), cy + rr * kotlin.math.sin(a), dot, p)
            }
        }
    }

    /** Stamps are stickers with their own colors; the selected paint does not change them. */
    private fun drawStamp(x: Float, y: Float) {
        val s = width * 1.6f + 70f * size / 1600f
        val parts = Stamps.parts.getValue(stamp)
        val k = s / 24f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        val bounds = Rect((x - s).toInt(), (y - s).toInt(), (x + s).toInt() + 1, (y + s).toInt() + 1)
        clipped(bounds) { c ->
            for (part in parts) {
                val path = Stamps.path(part, x, y, s)
                part.fill?.let { fill.color = it; c.drawPath(path, fill) }
                part.stroke?.let { line.color = it; line.strokeWidth = part.width * k; c.drawPath(path, line) }
            }
        }
    }

    /**
     * Draws [draw] into an offscreen layer limited to the active area, keeps only the pixels
     * inside the area's mask, then merges the result into the paint layer.
     */
    private fun clipped(area: Rect? = null, erase: Boolean = false, draw: (Canvas) -> Unit) {
        val mask = activeMask ?: return
        val r = Rect(mask.rect)
        if (area != null && !r.intersect(area)) return
        val sc = canvas.saveLayer(RectF(r), if (erase) dstOut else null)
        canvas.clipRect(r)
        draw(canvas)
        // Draw the mask as a shader over the whole rectangle. (Drawing an ALPHA_8 bitmap directly
        // uses it as anti-alias coverage, which leaves pixels outside the area untouched.)
        val shader = BitmapShader(mask.bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        shader.setLocalMatrix(Matrix().apply { setTranslate(mask.rect.left.toFloat(), mask.rect.top.toFloat()) })
        dstIn.shader = shader
        canvas.drawRect(RectF(r), dstIn)
        dstIn.shader = null
        canvas.restoreToCount(sc)
        changedThisStroke = true
    }

    private fun fillPaint(): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val magic = color.magic
        if (magic != null) p.shader = magicShaderFor(magic) else p.color = color.color
        return p
    }

    private fun crayonPaint(): Paint {
        val base: Shader = color.magic?.let { magicShaderFor(it) }
            ?: LinearGradient(0f, 0f, 1f, 0f, color.color, color.color, Shader.TileMode.CLAMP)
        val grainShader = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = ComposeShader(base, grainShader, PorterDuff.Mode.DST_IN)
        }
    }

    private fun magicShaderFor(kind: MagicKind): Shader {
        magicShader?.let { if (magicKindLoaded == kind) return it }
        if (magicKindLoaded != kind || magicBitmap == null) {
            magicBitmap?.recycle()
            // Full resolution so the small shapes stay crisp. A span of 520 design units gives
            // shapes small and close enough that even an ear or a window shows the pattern.
            magicBitmap = MagicTextures.create(kind, size, size, span = PATTERN_SPAN)
            magicKindLoaded = kind
        }
        val shader = BitmapShader(magicBitmap!!, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        magicShader = shader
        return shader
    }

    /** Waxy grain: mostly opaque with small see-through specks. */
    private fun makeGrain(): Bitmap {
        val n = 96
        val r = Random(3)
        val px = IntArray(n * n) {
            val v = r.nextFloat()
            val a = when {
                v < 0.10f -> 40
                v < 0.22f -> 150
                else -> 235 + r.nextInt(21)
            }
            (a shl 24) or 0x000000
        }
        return Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888)
    }

    private class Snapshot(val rect: Rect, val bitmap: Bitmap) {
        fun restore(target: Bitmap) {
            val c = Canvas(target)
            c.save()
            c.clipRect(rect)
            c.drawColor(0, PorterDuff.Mode.CLEAR)
            c.drawBitmap(bitmap, rect.left.toFloat(), rect.top.toFloat(), null)
            c.restore()
        }

        companion object {
            fun capture(src: Bitmap, rect: Rect): Snapshot =
                Snapshot(Rect(rect), Bitmap.createBitmap(src, rect.left, rect.top, rect.width(), rect.height()))
        }
    }

    companion object {
        private const val MAX_UNDO = 25
        private const val PATTERN_SPAN = 520f
        private const val MAX_UNDO_BYTES = 80L * 1024 * 1024
    }
}
