package com.snowpaws.paint

enum class Tool(val label: String) {
    BRUSH("Brush"), CRAYON("Crayon"), BUCKET("Paint bucket"),
    SPRAY("Spray can"), ERASER("Eraser"), STAMP("Stamps")
}

enum class MagicKind(val label: String, val tint: Int) {
    STARS("Rainbow stars", 0xFFFF7AA8.toInt()),
    FROST("Snowflake frost", 0xFF7FC8F8.toInt()),
    GOLD("Golden glitter", 0xFFFFC93C.toInt()),
    SILVER("Silver sparkle", 0xFFC9D3E6.toInt()),
    AURORA("Aurora sky", 0xFF46C7C0.toInt()),
    HEARTS("Candy hearts", 0xFFFF8FB1.toInt()),
    PAWS("Kitty paws", 0xFFB79CFF.toInt()),
    CANDY("Candy cane", 0xFFE53950.toInt()),
}

/** A paint: a plain color, or a magic pattern ([magic] non-null, [color] is its representative tint). */
data class PaintColor(val id: String, val name: String, val color: Int, val magic: MagicKind? = null)

enum class StampShape(val label: String) {
    STAR("Star"), FLAKE("Snowflake"), HEART("Heart"), PAW("Paw print"),
    CROWN("Crown"), SPARKLE("Sparkle"), KITTY("Kitten face")
}

object Palette {
    val magic: List<PaintColor> = MagicKind.entries.map { PaintColor("m-" + it.name.lowercase(), it.label, it.tint, it) }

    /** Ordered around the color wheel, then skin tones and browns, then greys. */
    val plain: List<PaintColor> = listOf(
        "8E1B2C" to "Maroon", "C21E3A" to "Crimson", "E53950" to "Red", "FF6B6B" to "Coral",
        "FF8FA3" to "Salmon pink", "FF7AA8" to "Pink", "FFB3C7" to "Light pink", "FFD6E3" to "Blush",
        "D64FB0" to "Magenta", "A8327E" to "Plum",
        "E2C8FF" to "Lavender", "B79CFF" to "Lilac", "8B4FD9" to "Purple", "5B2A9E" to "Dark purple",
        "DDEFFF" to "Frost", "BDE7FF" to "Pale blue", "7FC8F8" to "Ice blue", "4FA8F0" to "Sky blue",
        "3D7FE0" to "Blue", "2449B8" to "Royal blue", "1E3A8A" to "Navy",
        "B8F0EA" to "Mint ice", "46C7C0" to "Turquoise", "1E9E9E" to "Teal", "0F6B6B" to "Deep teal",
        "C8F07A" to "Lime", "8DD65C" to "Light green", "4CB050" to "Grass green", "2E9E6A" to "Green",
        "1E6B45" to "Forest green", "8FA65A" to "Olive",
        "FFF6BF" to "Cream", "FFF09A" to "Lemon", "FFE14D" to "Yellow", "FFC93C" to "Sunflower",
        "FFB070" to "Apricot", "FF8A3D" to "Orange", "F06A1E" to "Tangerine", "C84E14" to "Rust",
        "FFE6D6" to "Peach", "F5C9A6" to "Sand", "E8B48A" to "Tan", "C48A5C" to "Caramel",
        "A0663A" to "Brown", "6B4226" to "Chocolate", "3E2A1C" to "Dark brown",
        "FFFFFF" to "White", "E4E9F2" to "Cloud", "C3CCE0" to "Silver", "8A93A8" to "Grey",
        "3B4256" to "Charcoal", "111111" to "Black",
    ).map { (hex, name) -> PaintColor("#$hex", name, (0xFF000000 or hex.toLong(16)).toInt()) }

    val all: List<PaintColor> = magic + plain

    fun byId(id: String): PaintColor = all.firstOrNull { it.id == id } ?: plain[16]

    /** Line widths in canvas pixels for a 1600px canvas: thin, medium, thick, huge. */
    val sizes = floatArrayOf(18f, 36f, 64f, 110f)

    /** Starts on thick: big strokes fill areas quickly. */
    const val DEFAULT_SIZE = 2
}
