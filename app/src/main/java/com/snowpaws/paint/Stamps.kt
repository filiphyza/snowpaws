package com.snowpaws.paint

import android.graphics.Matrix
import android.graphics.Path
import androidx.core.graphics.PathParser

/** Stamp outlines, drawn in a 24 x 24 box and scaled to the stamp size. */
object Stamps {
    val data: Map<StampShape, String> = mapOf(
        StampShape.STAR to "M12 3 L14.2 9 L20.5 9.2 L15.6 13.1 L17.3 19.3 L12 15.7 L6.7 19.3 L8.4 13.1 L3.5 9.2 L9.8 9 Z",
        StampShape.FLAKE to "M12 3 V21 M4.2 7.5 L19.8 16.5 M4.2 16.5 L19.8 7.5 M12 3 L10 5 M12 3 L14 5 M12 21 L10 19 M12 21 L14 19",
        StampShape.HEART to "M12 20 C4 14 3 9 6.5 6.5 C9 5 11 6.5 12 8.5 C13 6.5 15 5 17.5 6.5 C21 9 20 14 12 20 Z",
        StampShape.PAW to "M12 12.4 C8.6 12.4 7 15.6 7.6 17.6 C8.3 19.6 10.4 19 12 19 C13.6 19 15.7 19.6 16.4 17.6 C17 15.6 15.4 12.4 12 12.4 Z M6 9.5 A2 2.4 0 1 0 6 14.3 A2 2.4 0 1 0 6 9.5 Z M9.5 5.4 A2 2.4 0 1 0 9.5 10.2 A2 2.4 0 1 0 9.5 5.4 Z M14.5 5.4 A2 2.4 0 1 0 14.5 10.2 A2 2.4 0 1 0 14.5 5.4 Z M18 9.5 A2 2.4 0 1 0 18 14.3 A2 2.4 0 1 0 18 9.5 Z",
        StampShape.CROWN to "M4 18 L3 7 L8.5 11 L12 4 L15.5 11 L21 7 L20 18 Z",
        StampShape.SPARKLE to "M12 2 L13.6 10.4 L22 12 L13.6 13.6 L12 22 L10.4 13.6 L2 12 L10.4 10.4 Z",
        StampShape.KITTY to "M5 10 L4 3 L10 7 C11.3 6.7 12.7 6.7 14 7 L20 3 L19 10 C20.3 11.3 20.8 12.6 20.8 14 C20.8 18.4 16.9 21.6 12 21.6 C7.1 21.6 3.2 18.4 3.2 14 C3.2 12.6 3.7 11.3 5 10 Z",
    )

    /** The stamp centred on (cx, cy), [size] pixels across. */
    fun path(shape: StampShape, cx: Float, cy: Float, size: Float): Path {
        val p = PathParser.createPathFromPathData(data.getValue(shape))
        val k = size / 24f
        p.transform(Matrix().apply {
            setTranslate(-12f, -12f)
            postScale(k, k)
            postTranslate(cx, cy)
        })
        return p
    }
}
