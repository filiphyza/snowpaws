package com.snowpaws.paint

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.snowpaws.R

/**
 * Painting sounds. Brush, crayon, spray and eraser play a soft loop that is loud while the
 * finger moves and fades out when it rests; the bucket and stamps play a one-shot.
 */
class Sounds(context: Context) {
    var enabled = true
        set(value) { field = value; if (!value) stopLoop() }

    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = mapOf(
        Tool.BRUSH to pool.load(context, R.raw.sfx_brush, 1),
        Tool.CRAYON to pool.load(context, R.raw.sfx_crayon, 1),
        Tool.SPRAY to pool.load(context, R.raw.sfx_spray, 1),
        Tool.ERASER to pool.load(context, R.raw.sfx_eraser, 1),
        Tool.BUCKET to pool.load(context, R.raw.sfx_bucket, 1),
        Tool.STAMP to pool.load(context, R.raw.sfx_stamp, 1),
    )
    private val shutterId = pool.load(context, R.raw.sfx_shutter, 1)

    private val handler = Handler(Looper.getMainLooper())
    private var loopStream = 0
    private var volume = 0f
    private var lastMove = 0L

    private val tick = object : Runnable {
        override fun run() {
            if (loopStream == 0) return
            val moving = SystemClock.uptimeMillis() - lastMove < 90
            val target = if (moving) 1f else 0f
            volume += (target - volume) * (if (moving) 0.6f else 0.35f)
            pool.setVolume(loopStream, volume * LOOP_GAIN, volume * LOOP_GAIN)
            handler.postDelayed(this, 30)
        }
    }

    /** A touch landed on an area with [tool]. */
    fun start(tool: Tool) {
        if (!enabled) return
        stopLoop()
        val id = ids.getValue(tool)
        when (tool) {
            Tool.BUCKET, Tool.STAMP -> pool.play(id, 0.9f, 0.9f, 1, 0, 1f)
            else -> {
                volume = 0f
                lastMove = 0L
                loopStream = pool.play(id, 0f, 0f, 1, -1, 1f)
                handler.post(tick)
            }
        }
    }

    /** Camera click when a picture is saved to Photos. */
    fun shutter() {
        if (enabled) pool.play(shutterId, 1f, 1f, 1, 0, 1f)
    }

    /** The finger moved while painting. */
    fun moved() {
        lastMove = SystemClock.uptimeMillis()
    }

    fun stop() = stopLoop()

    private fun stopLoop() {
        handler.removeCallbacks(tick)
        if (loopStream != 0) pool.stop(loopStream)
        loopStream = 0
    }

    fun release() {
        stopLoop()
        pool.release()
    }

    private companion object {
        const val LOOP_GAIN = 0.8f
    }
}
