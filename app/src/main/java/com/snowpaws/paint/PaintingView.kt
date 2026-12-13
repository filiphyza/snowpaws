package com.snowpaws.paint

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Shows the picture and turns touches into paint.
 *
 * One finger paints (locked to the area it first touched). Two fingers zoom and pan; if a
 * second finger (or a palm) arrives mid-stroke, the stroke so far is kept and painting stops.
 */
@SuppressLint("ClickableViewAccessibility")
class PaintingView(context: Context) : View(context) {

    var engine: PaintEngine? = null
        set(value) { field = value; resetZoom(); invalidate() }

    /** Painting sounds; null for silence. */
    var sounds: Sounds? = null

    /** Called after every change to the painting (to refresh undo/redo buttons, autosave...). */
    var onChanged: () -> Unit = {}

    private val base = Matrix()
    private val user = Matrix()
    private val view = Matrix()
    private val inverse = Matrix()
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val pageRect = RectF()
    private val whitePaint = Paint().apply { color = Color.WHITE }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(201, 221, 242); style = Paint.Style.STROKE }

    private var painting = false
    private var pinching = false
    private var pinchStartDist = 0f
    private var pinchStartMid = floatArrayOf(0f, 0f)
    private val pinchStartUser = Matrix()

    init {
        contentDescription = "Coloring page. Touch an area and swipe to color it."
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        resetZoom()
    }

    fun resetZoom() {
        val e = engine ?: return
        if (width == 0 || height == 0) return
        val pad = min(width, height) * 0.03f
        val avail = min(width, height) - pad * 2
        val s = avail / e.size
        base.setScale(s, s)
        base.postTranslate((width - e.size * s) / 2f, (height - e.size * s) / 2f)
        user.reset()
        updateMatrix()
    }

    private fun updateMatrix() {
        view.set(base)
        view.postConcat(user)
        view.invert(inverse)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val e = engine ?: return
        canvas.save()
        canvas.concat(view)
        pageRect.set(0f, 0f, e.size.toFloat(), e.size.toFloat())
        canvas.drawRect(pageRect, whitePaint)
        canvas.drawBitmap(e.paintLayer, 0f, 0f, bitmapPaint)
        canvas.drawBitmap(e.art.lineLayer, 0f, 0f, bitmapPaint)
        // A faint edge shows where the page ends; touches outside it paint nothing.
        edgePaint.strokeWidth = 4f / FloatArray(9).also { view.getValues(it) }[Matrix.MSCALE_X]
        canvas.drawRect(pageRect, edgePaint)
        canvas.restore()
    }

    private fun toPage(x: Float, y: Float): FloatArray {
        val pts = floatArrayOf(x, y)
        inverse.mapPoints(pts)
        return pts
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        val e = engine ?: return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                pinching = false
                val p = toPage(ev.x, ev.y)
                painting = e.begin(p[0], p[1])
                if (painting) sounds?.start(e.tool)
                if (painting && !e.isContinuous) finishStroke(e) // bucket and stamps are one tap
                invalidate()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (ev.pointerCount == 2) {
                    // Keep what was painted before the extra touch.
                    if (painting) finishStroke(e)
                    pinching = true
                    pinchStartDist = dist(ev)
                    pinchStartMid = mid(ev)
                    pinchStartUser.set(user)
                    invalidate()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (pinching && ev.pointerCount >= 2) {
                    val d = dist(ev)
                    val m = mid(ev)
                    user.set(pinchStartUser)
                    val current = FloatArray(9).also { pinchStartUser.getValues(it) }[Matrix.MSCALE_X]
                    val target = (current * d / max(1f, pinchStartDist)).coerceIn(1f, 4f)
                    val k = target / current
                    user.postScale(k, k, pinchStartMid[0], pinchStartMid[1])
                    user.postTranslate(m[0] - pinchStartMid[0], m[1] - pinchStartMid[1])
                    updateMatrix()
                } else if (painting) {
                    for (h in 0 until ev.historySize) {
                        val p = toPage(ev.getHistoricalX(h), ev.getHistoricalY(h))
                        e.move(p[0], p[1])
                    }
                    val p = toPage(ev.x, ev.y)
                    e.move(p[0], p[1])
                    sounds?.moved()
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                if (painting) finishStroke(e)
                pinching = false
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> {
                if (painting) finishStroke(e)
                pinching = false
                invalidate()
            }
        }
        return true
    }

    private fun finishStroke(e: PaintEngine) {
        e.end()
        painting = false
        sounds?.stop()
        onChanged()
    }

    private fun dist(ev: MotionEvent) = hypot(ev.getX(0) - ev.getX(1), ev.getY(0) - ev.getY(1))
    private fun mid(ev: MotionEvent) = floatArrayOf((ev.getX(0) + ev.getX(1)) / 2f, (ev.getY(0) + ev.getY(1)) / 2f)
}
