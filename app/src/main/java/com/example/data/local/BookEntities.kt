package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Locale

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val uriString: String,
    val title: String,
    val pageCount: Int,
    val lastReadPage: Int = 0,
    val isBuiltInSample: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val hasBakedAnnotations: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val sourcePageCount: Int = pageCount,
    val defaultPageColorArgb: Int = 0xFFFFFFFF.toInt(),
    val rotationDegrees: Int = 0
)

@Entity(
    tableName = "highlights",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val colorKey: String,
    val note: String = "",
    val snippetId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "page_notes",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class PageNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shapes",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class ShapeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val shapeType: String,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val colorKey: String,
    val strokeWidthNorm: Float = 0.0045f,
    val rotationDegrees: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pen_strokes",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class PenStrokeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val pointsSerialized: String,
    val colorKey: String,
    val strokeWidthNorm: Float,
    val snippetId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "blank_pages",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class BlankPageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val aspectRatio: Float = 0.7727f,
    val widthPt: Float = 612f,
    val heightPt: Float = 792f,
    val backgroundColorArgb: Int = 0xFFFFFFFF.toInt(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "text_notes",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class TextNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val colorKey: String,
    val fontSizeNorm: Float = 0.024f,
    val snippetId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "masks",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class MaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val isRevealed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "snipped_images",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class SnippedImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val imagePath: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val rotationDegrees: Float = 0f,
    val aspectRatio: Float = 1f,
    val aspectLocked: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "waveforms",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["uriString"],
            childColumns = ["bookUri"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookUri"]),
        Index(value = ["bookUri", "pageIndex"])
    ]
)
data class WaveformEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val waveformType: String = "SINE",
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val amplitude: Float = 0.85f,
    val cycles: Float = 2.0f,
    val phaseDegrees: Float = 0f,
    val colorKey: String = "COBALT",
    val strokeWidthNorm: Float = 0.0055f,
    val lineStyle: String = "SOLID",
    val showAxes: Boolean = true,
    val rotationDegrees: Float = 0f,
    val zOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val seriesSerialized: String = ""
)

data class WaveformSeriesSpec(
    val waveformType: String = "SINE",
    val amplitude: Float = 0.85f,
    val cycles: Float = 2.0f,
    val phaseDegrees: Float = 0f,
    val colorKey: String = "COBALT",
    val strokeWidthNorm: Float = 0.0055f,
    val lineStyle: String = "SOLID",
    val isVisible: Boolean = true
) {
    fun clamped(): WaveformSeriesSpec = copy(
        amplitude = if (amplitude.isFinite()) amplitude.coerceIn(0f, 1f) else 0f,
        cycles = if (cycles.isFinite()) cycles.coerceIn(1f, 6f) else 1f,
        phaseDegrees = if (phaseDegrees.isFinite()) phaseDegrees.coerceIn(0f, 360f) else 0f,
        strokeWidthNorm = if (strokeWidthNorm.isFinite()) strokeWidthNorm.coerceIn(0.002f, 0.02f) else 0.0055f
    )
}

fun serializeWaveformSeries(series: List<WaveformSeriesSpec>): String {
    return series.joinToString(separator = ";") { raw ->
        val s = raw.clamped()
        val vis = if (s.isVisible) 1 else 0
        String.format(
            Locale.US,
            "%s|%.4f|%.3f|%.2f|%s|%.5f|%s|%d",
            s.waveformType,
            s.amplitude,
            s.cycles,
            s.phaseDegrees,
            s.colorKey,
            s.strokeWidthNorm,
            s.lineStyle,
            vis
        )
    }
}

fun deserializeWaveformSeries(raw: String): List<WaveformSeriesSpec> {
    if (raw.isBlank()) return emptyList()
    return raw.split(";").mapNotNull { token ->
        val parts = token.split("|")
        if (parts.size < 8) return@mapNotNull null
        val amp = parts[1].toFloatOrNull() ?: return@mapNotNull null
        val cyc = parts[2].toFloatOrNull() ?: return@mapNotNull null
        val phase = parts[3].toFloatOrNull() ?: return@mapNotNull null
        val stroke = parts[5].toFloatOrNull() ?: return@mapNotNull null
        WaveformSeriesSpec(
            waveformType = parts[0].ifBlank { "SINE" },
            amplitude = amp,
            cycles = cyc,
            phaseDegrees = phase,
            colorKey = parts[4].ifBlank { "COBALT" },
            strokeWidthNorm = stroke,
            lineStyle = parts[6].ifBlank { "SOLID" },
            isVisible = parts[7] != "0"
        ).clamped()
    }
}

fun WaveformEntity.resolvedSeries(): List<WaveformSeriesSpec> {
    val parsed = deserializeWaveformSeries(seriesSerialized)
    if (parsed.isNotEmpty()) return parsed
    return listOf(
        WaveformSeriesSpec(
            waveformType = waveformType,
            amplitude = amplitude,
            cycles = cycles,
            phaseDegrees = phaseDegrees,
            colorKey = colorKey,
            strokeWidthNorm = strokeWidthNorm,
            lineStyle = lineStyle,
            isVisible = true
        ).clamped()
    )
}

fun WaveformEntity.withSeries(series: List<WaveformSeriesSpec>): WaveformEntity {
    val cleanSeries = series.map { it.clamped() }.ifEmpty {
        listOf(WaveformSeriesSpec().clamped())
    }
    val primary = cleanSeries.first()
    return copy(
        waveformType = primary.waveformType,
        amplitude = primary.amplitude,
        cycles = primary.cycles,
        phaseDegrees = primary.phaseDegrees,
        colorKey = primary.colorKey,
        strokeWidthNorm = primary.strokeWidthNorm,
        lineStyle = primary.lineStyle,
        seriesSerialized = serializeWaveformSeries(cleanSeries)
    )
}

data class BookWithCounts(
    @Embedded val book: BookEntity,
    val highlightCount: Int,
    val noteCount: Int,
    val shapeCount: Int = 0,
    val penStrokeCount: Int = 0,
    val textNoteCount: Int = 0,
    val maskCount: Int = 0,
    val snippedImageCount: Int = 0,
    val waveformCount: Int = 0
)

fun serializeStrokePoints(points: List<Pair<Float, Float>>): String {
    return points.joinToString(separator = ";") { (x, y) ->
        String.format(Locale.US, "%.4f,%.4f", x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
    }
}

fun deserializeStrokePoints(raw: String): List<Pair<Float, Float>> {
    if (raw.isBlank()) return emptyList()
    return raw.split(";").mapNotNull { token ->
        val parts = token.split(",")
        if (parts.size != 2) return@mapNotNull null
        val x = parts[0].toFloatOrNull()
        val y = parts[1].toFloatOrNull()
        if (x != null && y != null) x to y else null
    }
}

fun deserializeAndRotateStrokePoints(
    raw: String,
    rotationDegrees: Int
): List<Pair<Float, Float>> {
    val pts = deserializeStrokePoints(raw)
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0 || pts.isEmpty()) return pts
    return pts.map { (px, py) -> rotatePointCanonicalToDisplay(px, py, deg) }
}

fun normalizeRotationDegrees(deg: Int): Int {
    val mod = ((deg % 360) + 360) % 360
    return when {
        mod < 45 || mod >= 315 -> 0
        mod < 135 -> 90
        mod < 225 -> 180
        else -> 270
    }
}

fun normalizeShapeRotationDegrees(degrees: Float): Float {
    if (!degrees.isFinite()) return 0f
    val mod = ((degrees % 360f) + 360f) % 360f
    return if (mod >= 359.95f || mod < 0.05f) 0f else mod
}

fun rotatePointCanonicalToDisplay(x: Float, y: Float, rotationDegrees: Int): Pair<Float, Float> {
    val cx = x.coerceIn(0f, 1f)
    val cy = y.coerceIn(0f, 1f)
    return when (normalizeRotationDegrees(rotationDegrees)) {
        90 -> (1f - cy) to cx
        180 -> (1f - cx) to (1f - cy)
        270 -> cy to (1f - cx)
        else -> cx to cy
    }
}

fun rotatePointDisplayToCanonical(x: Float, y: Float, rotationDegrees: Int): Pair<Float, Float> {
    val dx = x.coerceIn(0f, 1f)
    val dy = y.coerceIn(0f, 1f)
    return when (normalizeRotationDegrees(rotationDegrees)) {
        90 -> dy to (1f - dx)
        180 -> (1f - dx) to (1f - dy)
        270 -> (1f - dy) to dx
        else -> dx to dy
    }
}

fun HighlightEntity.toDisplayOrientation(rotationDegrees: Int): HighlightEntity {
    if (snippetId != null) return this
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0) return this
    val p1 = rotatePointCanonicalToDisplay(left, top, deg)
    val p2 = rotatePointCanonicalToDisplay(right, bottom, deg)
    return copy(
        left = minOf(p1.first, p2.first),
        top = minOf(p1.second, p2.second),
        right = maxOf(p1.first, p2.first),
        bottom = maxOf(p1.second, p2.second)
    )
}

fun ShapeEntity.toDisplayOrientation(rotationDegrees: Int): ShapeEntity {
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0) return this
    val p1 = rotatePointCanonicalToDisplay(startX, startY, deg)
    val p2 = rotatePointCanonicalToDisplay(endX, endY, deg)
    return copy(
        startX = p1.first,
        startY = p1.second,
        endX = p2.first,
        endY = p2.second,
        rotationDegrees = normalizeShapeRotationDegrees(this.rotationDegrees)
    )
}

fun PenStrokeEntity.toDisplayOrientation(rotationDegrees: Int): PenStrokeEntity {
    if (snippetId != null) return this
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0) return this
    val pts = deserializeStrokePoints(pointsSerialized)
    if (pts.isEmpty()) return this
    val rotated = pts.map { (px, py) -> rotatePointCanonicalToDisplay(px, py, deg) }
    return copy(pointsSerialized = serializeStrokePoints(rotated))
}

fun TextNoteEntity.toDisplayOrientation(rotationDegrees: Int): TextNoteEntity {
    if (snippetId != null) return this
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0) return this
    val (rx, ry) = rotatePointCanonicalToDisplay(x, y, deg)
    return copy(x = rx, y = ry)
}

fun PageNoteEntity.toDisplayOrientation(rotationDegrees: Int): PageNoteEntity {
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0) return this
    val (rx, ry) = rotatePointCanonicalToDisplay(x, y, deg)
    return copy(x = rx, y = ry)
}

fun MaskEntity.toDisplayOrientation(rotationDegrees: Int): MaskEntity {
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0) return this
    val p1 = rotatePointCanonicalToDisplay(left, top, deg)
    val p2 = rotatePointCanonicalToDisplay(right, bottom, deg)
    return copy(
        left = minOf(p1.first, p2.first),
        top = minOf(p1.second, p2.second),
        right = maxOf(p1.first, p2.first),
        bottom = maxOf(p1.second, p2.second)
    )
}

fun SnippedImageEntity.toDisplayOrientation(rotationDegrees: Int): SnippedImageEntity {
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0) return this
    val cx = (left + right) * 0.5f
    val cy = (top + bottom) * 0.5f
    val (rcx, rcy) = rotatePointCanonicalToDisplay(cx, cy, deg)
    val halfW = (right - left) * 0.5f
    val halfH = (bottom - top) * 0.5f
    return copy(
        left = (rcx - halfW).coerceIn(0f, 1f),
        top = (rcy - halfH).coerceIn(0f, 1f),
        right = (rcx + halfW).coerceIn(0f, 1f),
        bottom = (rcy + halfH).coerceIn(0f, 1f),
        rotationDegrees = normalizeShapeRotationDegrees(this.rotationDegrees + deg.toFloat())
    )
}

fun WaveformEntity.toDisplayOrientation(rotationDegrees: Int): WaveformEntity {
    val deg = normalizeRotationDegrees(rotationDegrees)
    if (deg == 0) return this
    val cx = (left + right) * 0.5f
    val cy = (top + bottom) * 0.5f
    val (rcx, rcy) = rotatePointCanonicalToDisplay(cx, cy, deg)
    val halfW = (right - left) * 0.5f
    val halfH = (bottom - top) * 0.5f
    return copy(
        left = (rcx - halfW).coerceIn(0f, 1f),
        top = (rcy - halfH).coerceIn(0f, 1f),
        right = (rcx + halfW).coerceIn(0f, 1f),
        bottom = (rcy + halfH).coerceIn(0f, 1f),
        rotationDegrees = normalizeShapeRotationDegrees(this.rotationDegrees + deg.toFloat())
    )
}

data class ScrollOrientationConfig(
    val isHorizontal: Boolean,
    val reverseLayout: Boolean
)

fun scrollOrientationForRotation(rotationDegrees: Int): ScrollOrientationConfig {
    return when (normalizeRotationDegrees(rotationDegrees)) {
        90 -> ScrollOrientationConfig(isHorizontal = true, reverseLayout = true)
        180 -> ScrollOrientationConfig(isHorizontal = false, reverseLayout = true)
        270 -> ScrollOrientationConfig(isHorizontal = true, reverseLayout = false)
        else -> ScrollOrientationConfig(isHorizontal = false, reverseLayout = false)
    }
}

