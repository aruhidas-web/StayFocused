package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Sepia Palette (#F4ECD8 primary canvas)
val SepiaCanvas = Color(0xFFF4ECD8)
val SepiaSurfaceElevated = Color(0xFFEDE2C8)
val SepiaCard = Color(0xFFE6D9BA)
val SepiaInkPrimary = Color(0xFF2C221E)
val SepiaInkMuted = Color(0xFF6E5D4F)
val SepiaAccentSienna = Color(0xFF9E472A)
val SepiaOnAccent = Color(0xFFFAF5EA)
val SepiaHairline = Color(0xFFD4C3A3)
val SepiaError = Color(0xFFA8382B)

// Dark Obsidian Palette
val DarkCanvas = Color(0xFF161412)
val DarkSurfaceElevated = Color(0xFF211D1A)
val DarkCard = Color(0xFF2A2521)
val DarkInkPrimary = Color(0xFFEAE0CC)
val DarkInkMuted = Color(0xFF9E9382)
val DarkAccentAmber = Color(0xFFD98A4E)
val DarkOnAccent = Color(0xFF1D1610)
val DarkHairline = Color(0xFF38312B)
val DarkError = Color(0xFFE06C5A)

/**
 * 7 editorial highlight ink swatches for PDF region highlighting.
 */
enum class HighlightColor(
    val key: String,
    val label: String,
    val fillSepia: Color,
    val strokeSepia: Color,
    val fillDark: Color,
    val strokeDark: Color,
    val swatch: Color,
    val rgbInt: Triple<Int, Int, Int>
) {
    AMBER(
        key = "AMBER",
        label = "Amber",
        fillSepia = Color(0x5CE5A93B),
        strokeSepia = Color(0xFFB57C14),
        fillDark = Color(0x4DE5A93B),
        strokeDark = Color(0xFFE5A93B),
        swatch = Color(0xFFE5A93B),
        rgbInt = Triple(229, 169, 59)
    ),
    SAGE(
        key = "SAGE",
        label = "Sage",
        fillSepia = Color(0x5C7DA87B),
        strokeSepia = Color(0xFF477545),
        fillDark = Color(0x4D7DA87B),
        strokeDark = Color(0xFF8BBF89),
        swatch = Color(0xFF7DA87B),
        rgbInt = Triple(125, 168, 123)
    ),
    TERRACOTTA(
        key = "TERRACOTTA",
        label = "Terracotta",
        fillSepia = Color(0x5CC97B63),
        strokeSepia = Color(0xFF9E472A),
        fillDark = Color(0x4DC97B63),
        strokeDark = Color(0xFFDF8B72),
        swatch = Color(0xFFC97B63),
        rgbInt = Triple(201, 123, 99)
    ),
    SKY(
        key = "SKY",
        label = "Sky",
        fillSepia = Color(0x5C6EA4C8),
        strokeSepia = Color(0xFF386F94),
        fillDark = Color(0x4D6EA4C8),
        strokeDark = Color(0xFF8AC0E3),
        swatch = Color(0xFF6EA4C8),
        rgbInt = Triple(110, 164, 200)
    ),
    LAVENDER(
        key = "LAVENDER",
        label = "Lavender",
        fillSepia = Color(0x5C9D84B7),
        strokeSepia = Color(0xFF674D85),
        fillDark = Color(0x4D9D84B7),
        strokeDark = Color(0xFFB69ED0),
        swatch = Color(0xFF9D84B7),
        rgbInt = Triple(157, 132, 183)
    ),
    CORAL(
        key = "CORAL",
        label = "Coral",
        fillSepia = Color(0x5CE07A7A),
        strokeSepia = Color(0xFFA84242),
        fillDark = Color(0x4DE07A7A),
        strokeDark = Color(0xFFEC9393),
        swatch = Color(0xFFE07A7A),
        rgbInt = Triple(224, 122, 122)
    ),
    GOLD(
        key = "GOLD",
        label = "Gold",
        fillSepia = Color(0x5CD6BE4B),
        strokeSepia = Color(0xFF917C19),
        fillDark = Color(0x4DD6BE4B),
        strokeDark = Color(0xFFE7D065),
        swatch = Color(0xFFD6BE4B),
        rgbInt = Triple(214, 190, 75)
    );

    companion object {
        fun fromKey(key: String): HighlightColor =
            entries.firstOrNull { it.key == key } ?: AMBER
    }
}

/**
 * 10 distinct ink colors for Pen drawing and Geometric Shapes.
 */
enum class PenColor(
    val key: String,
    val label: String,
    val color: Color,
    val rgbInt: Triple<Int, Int, Int>
) {
    ESPRESSO("ESPRESSO", "Espresso", Color(0xFF2C221E), Triple(44, 34, 30)),
    OBSIDIAN("OBSIDIAN", "Black", Color(0xFF141414), Triple(20, 20, 20)),
    CRIMSON("CRIMSON", "Crimson", Color(0xFFB83B3B), Triple(184, 59, 59)),
    SIENNA("SIENNA", "Sienna", Color(0xFF9E472A), Triple(158, 71, 42)),
    AMBER("AMBER", "Amber", Color(0xFFD98A2B), Triple(217, 138, 43)),
    FOREST("FOREST", "Forest", Color(0xFF3B7A57), Triple(59, 122, 87)),
    COBALT("COBALT", "Cobalt", Color(0xFF2D5F9A), Triple(45, 95, 154)),
    INDIGO("INDIGO", "Indigo", Color(0xFF4B468A), Triple(75, 70, 138)),
    PLUM("PLUM", "Plum", Color(0xFF8B4B7D), Triple(139, 75, 125)),
    CHALK("CHALK", "Chalk", Color(0xFFEAE0CC), Triple(234, 224, 204));

    companion object {
        fun fromKey(key: String): PenColor =
            entries.firstOrNull { it.key == key } ?: ESPRESSO
    }
}

enum class PenStrokeSize(
    val key: String,
    val label: String,
    val normalizedWidth: Float,
    val previewDotDp: Float
) {
    FINE("FINE", "Fine", 0.0026f, 6f),
    MEDIUM("MEDIUM", "Medium", 0.0055f, 10f),
    BOLD("BOLD", "Bold", 0.0105f, 15f)
}

enum class ShapeType(
    val key: String,
    val label: String
) {
    RECTANGLE("RECTANGLE", "Rectangle"),
    CIRCLE("CIRCLE", "Circle"),
    ARROW("ARROW", "Arrow"),
    LINE("LINE", "Line"),
    DASHED_LINE("DASHED_LINE", "Dash Line"),
    TRIANGLE("TRIANGLE", "Triangle");

    val isLinear: Boolean
        get() = this == LINE || this == DASHED_LINE || this == ARROW

    companion object {
        fun fromKey(key: String): ShapeType =
            entries.firstOrNull { it.key == key } ?: RECTANGLE
    }
}

val MaskOpaqueDarkGrey = Color(0xFF383B40)
val MaskOpaqueRgb = Triple(56, 59, 64)

