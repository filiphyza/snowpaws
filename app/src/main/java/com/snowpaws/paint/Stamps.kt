package com.snowpaws.paint

import android.graphics.Matrix
import android.graphics.Path
import androidx.core.graphics.PathParser

/**
 * Stamps are little stickers with their own colors, the same whatever paint is selected.
 * Each is a stack of parts drawn in a 24 x 24 box: [fill] (null = none) and an outline
 * ([stroke], null = none) of [width] box units.
 */
object Stamps {
    class Part(val d: String, val fill: Int?, val stroke: Int? = NAVY, val width: Float = 1.2f)

    private const val NAVY = 0xFF1E2A5A.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    private const val STAR = "M12 3 L14.2 9 L20.5 9.2 L15.6 13.1 L17.3 19.3 L12 15.7 L6.7 19.3 L8.4 13.1 L3.5 9.2 L9.8 9 Z"
    private const val HEART = "M12 20 C4 14 3 9 6.5 6.5 C9 5 11 6.5 12 8.5 C13 6.5 15 5 17.5 6.5 C21 9 20 14 12 20 Z"
    private const val SPARKLE = "M12 2 L13.6 10.4 L22 12 L13.6 13.6 L12 22 L10.4 13.6 L2 12 L10.4 10.4 Z"
    private const val KITTY = "M5 10 L4 3 L10 7 C11.3 6.7 12.7 6.7 14 7 L20 3 L19 10 C20.3 11.3 20.8 12.6 20.8 14 C20.8 18.4 16.9 21.6 12 21.6 C7.1 21.6 3.2 18.4 3.2 14 C3.2 12.6 3.7 11.3 5 10 Z"

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r} $cy A$r $r 0 1 0 ${cx + r} $cy A$r $r 0 1 0 ${cx - r} $cy Z"

    val parts: Map<StampShape, List<Part>> = mapOf(
        StampShape.STAR to listOf(
            Part(STAR, 0xFFFFC93C.toInt()),
            Part("M12 7.6 L13.3 10.6 L16.6 10.7 L14 12.8 L14.9 16 L12 14.1 L9.1 16 L10 12.8 L7.4 10.7 L10.7 10.6 Z", 0xFFFFEB8A.toInt(), null),
            Part(circle(10.4f, 9.6f, 0.9f), WHITE, null),
        ),
        StampShape.FLAKE to listOf(
            Part("M12 3 V21 M4.2 7.5 L19.8 16.5 M4.2 16.5 L19.8 7.5", null, 0xFF3D7FE0.toInt(), 2.6f),
            Part("M12 3 L10 5 M12 3 L14 5 M12 21 L10 19 M12 21 L14 19 M4.2 7.5 L4.6 10.3 M4.2 7.5 L6.8 6.4 M19.8 16.5 L19.4 13.7 M19.8 16.5 L17.2 17.6 M4.2 16.5 L6.8 17.6 M4.2 16.5 L4.6 13.7 M19.8 7.5 L17.2 6.4 M19.8 7.5 L19.4 10.3", null, 0xFF7FC8F8.toInt(), 1.6f),
            Part(circle(12f, 12f, 2.4f), 0xFFDDF3FF.toInt(), 0xFF3D7FE0.toInt(), 1f),
        ),
        StampShape.HEART to listOf(
            Part(HEART, 0xFFFF5C8A.toInt()),
            Part("M12 17 C7 13.2 6.4 10 8.6 8.6 C10.2 7.7 11.4 8.7 12 10 C12.6 8.7 13.8 7.7 15.4 8.6 C17.6 10 17 13.2 12 17 Z", 0xFFFF9BBA.toInt(), null),
            Part(circle(8.4f, 9.6f, 1.1f), WHITE, null),
        ),
        StampShape.PAW to listOf(
            Part("M12 12.4 C8.6 12.4 7 15.6 7.6 17.6 C8.3 19.6 10.4 19 12 19 C13.6 19 15.7 19.6 16.4 17.6 C17 15.6 15.4 12.4 12 12.4 Z", 0xFF9B7BF0.toInt()),
            Part(circle(6f, 11.9f, 2.2f), 0xFF9B7BF0.toInt()),
            Part(circle(9.5f, 7.8f, 2.2f), 0xFF9B7BF0.toInt()),
            Part(circle(14.5f, 7.8f, 2.2f), 0xFF9B7BF0.toInt()),
            Part(circle(18f, 11.9f, 2.2f), 0xFF9B7BF0.toInt()),
            Part("M12 14.2 C10 14.2 9.3 16 9.7 17 C10.2 17.9 11.2 17.5 12 17.5 C12.8 17.5 13.8 17.9 14.3 17 C14.7 16 14 14.2 12 14.2 Z", 0xFFFFB3C7.toInt(), null),
            Part(circle(6f, 12.1f, 1f), 0xFFFFB3C7.toInt(), null),
            Part(circle(9.5f, 8f, 1f), 0xFFFFB3C7.toInt(), null),
            Part(circle(14.5f, 8f, 1f), 0xFFFFB3C7.toInt(), null),
            Part(circle(18f, 12.1f, 1f), 0xFFFFB3C7.toInt(), null),
        ),
        StampShape.CROWN to listOf(
            Part("M4 18 L3 7 L8.5 11 L12 4 L15.5 11 L21 7 L20 18 Z", 0xFFFFC93C.toInt()),
            Part("M4.3 14.6 H19.7 L19.5 18 H4.5 Z", 0xFFF29A1F.toInt(), NAVY, 1f),
            Part(circle(8f, 16.3f, 1.1f), 0xFF3D7FE0.toInt(), null),
            Part(circle(12f, 16.3f, 1.2f), 0xFFE53950.toInt(), null),
            Part(circle(16f, 16.3f, 1.1f), 0xFF2E9E6A.toInt(), null),
            Part(circle(3f, 7f, 1.4f), 0xFFFF7AA8.toInt(), NAVY, 0.9f),
            Part(circle(12f, 4f, 1.5f), 0xFFFF7AA8.toInt(), NAVY, 0.9f),
            Part(circle(21f, 7f, 1.4f), 0xFFFF7AA8.toInt(), NAVY, 0.9f),
        ),
        StampShape.SPARKLE to listOf(
            Part(SPARKLE, 0xFF46C7C0.toInt()),
            Part("M12 6.5 L12.9 11.1 L17.5 12 L12.9 12.9 L12 17.5 L11.1 12.9 L6.5 12 L11.1 11.1 Z", 0xFFB8F0EA.toInt(), null),
            Part("M19 2 L19.7 4.8 L22.5 5.5 L19.7 6.2 L19 9 L18.3 6.2 L15.5 5.5 L18.3 4.8 Z", 0xFFFF7AA8.toInt(), NAVY, 0.9f),
            Part("M5 16 L5.5 18 L7.5 18.5 L5.5 19 L5 21 L4.5 19 L2.5 18.5 L4.5 18 Z", 0xFFFFC93C.toInt(), NAVY, 0.9f),
        ),
        StampShape.KITTY to listOf(
            Part(KITTY, 0xFFFFB070.toInt()),
            Part("M6.2 9.2 L5.6 5.2 L8.8 7.4 Z", 0xFFFFB3C7.toInt(), null),
            Part("M17.8 9.2 L18.4 5.2 L15.2 7.4 Z", 0xFFFFB3C7.toInt(), null),
            Part("M9 17 C9 15.4 10.4 14.6 12 14.6 C13.6 14.6 15 15.4 15 17 C15 18.6 13.6 19.4 12 19.4 C10.4 19.4 9 18.6 9 17 Z", WHITE, null),
            Part(circle(8.8f, 13f, 1.3f), NAVY, null),
            Part(circle(15.2f, 13f, 1.3f), NAVY, null),
            Part("M11 15.3 L13 15.3 L12 16.6 Z", 0xFFFF5C8A.toInt(), null),
        ),
    )

    /** One part centred on (cx, cy), the whole stamp [size] pixels across. */
    fun path(part: Part, cx: Float, cy: Float, size: Float): Path {
        val p = PathParser.createPathFromPathData(part.d)
        val k = size / 24f
        p.transform(Matrix().apply {
            setTranslate(-12f, -12f)
            postScale(k, k)
            postTranslate(cx, cy)
        })
        return p
    }
}
