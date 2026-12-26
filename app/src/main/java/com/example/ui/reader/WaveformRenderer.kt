package com.example.ui.reader

import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.local.WaveformEntity
import com.example.data.local.WaveformSeriesSpec
import com.example.ui.theme.PenColor
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class WaveformType(
    val key: String,
    val label: String,
    val shortLabel: String
) {
    SINE("SINE", "Sine Wave", "Sine"),
    COSINE("COSINE", "Cosine Wave", "Cosine"),
    TRIANGLE("TRIANGLE", "Triangular Wave", "Triangle"),
    SQUARE("SQUARE", "Square Wave", "Square"),
    SAWTOOTH("SAWTOOTH", "Sawtooth Wave", "Sawtooth"),
    HALF_RECTIFIED("HALF_RECTIFIED", "Half-Wave Rectified", "Half-Rect"),
    FULL_RECTIFIED("FULL_RECTIFIED", "Full-Wave Rectified", "Full-Rect");

    companion object {
        fun fromKey(key: String): WaveformType =
            entries.firstOrNull { it.key == key } ?: SINE
    }
}

enum class WaveformLineStyle(
    val key: String,
    val label: String
) {
    SOLID("SOLID", "Solid"),
    DASHED("DASHED", "Dashed");

    companion object {
        fun fromKey(key: String): WaveformLineStyle =
            entries.firstOrNull { it.key == key } ?: SOLID
    }
}

internal enum class WaveformDragMode {
    NONE,
    MOVE,
    ROTATE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    TOP,
    BOTTOM,
    LEFT,
    RIGHT
}

internal data class LiveWaveformEdit(
    val waveformId: Long,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val rotationDegrees: Float
)

const val WAVEFORM_MIN_AMPLITUDE_PCT = 0f
const val WAVEFORM_MAX_AMPLITUDE_PCT = 100f
const val WAVEFORM_MIN_CYCLES = 1.0f
const val WAVEFORM_MAX_CYCLES = 6.0f
const val WAVEFORM_MIN_PHASE_DEG = 0f
const val WAVEFORM_MAX_PHASE_DEG = 360f

fun clampWaveformAmplitudePercent(percent: Float): Float =
    if (percent.isFinite()) percent.coerceIn(WAVEFORM_MIN_AMPLITUDE_PCT, WAVEFORM_MAX_AMPLITUDE_PCT) else 0f

fun clampWaveformAmplitudeNorm(amplitude: Float): Float =
    if (amplitude.isFinite()) amplitude.coerceIn(0f, 1f) else 0f

fun clampWaveformCycles(cycles: Float): Float =
    if (cycles.isFinite()) cycles.coerceIn(WAVEFORM_MIN_CYCLES, WAVEFORM_MAX_CYCLES) else WAVEFORM_MIN_CYCLES

fun clampWaveformPhaseDegrees(phaseDegrees: Float): Float =
    if (phaseDegrees.isFinite()) phaseDegrees.coerceIn(WAVEFORM_MIN_PHASE_DEG, WAVEFORM_MAX_PHASE_DEG) else 0f

fun formatWaveformNumber(value: Float, maxDecimals: Int = 1): String {
    if (!value.isFinite()) return "0"
    if (maxDecimals <= 0) return kotlin.math.round(value).toInt().toString()
    val formatted = String.format(Locale.US, "%.${maxDecimals}f", value)
    return if (formatted.contains('.')) {
        formatted.trimEnd('0').trimEnd('.')
    } else {
        formatted
    }
}

/**
 * Sanitizes live user typing for waveform numeric fields: strips non-numeric characters,
 * allows at most one decimal point when [allowDecimal] is true, and clamps values that exceed [maxValue].
 */
fun sanitizeWaveformNumericText(
    raw: String,
    allowDecimal: Boolean,
    maxValue: Float,
    maxDecimals: Int = 2
): String {
    val sb = StringBuilder()
    var seenDot = false
    var decimalsAfterDot = 0
    for (ch in raw) {
        when {
            ch in '0'..'9' -> {
                if (seenDot) {
                    if (decimalsAfterDot < maxDecimals) {
                        sb.append(ch)
                        decimalsAfterDot++
                    }
                } else {
                    sb.append(ch)
                }
            }
            ch == '.' && allowDecimal && !seenDot -> {
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
                seenDot = true
            }
        }
    }
    val cleaned = sb.toString()
    val parsed = cleaned.toFloatOrNull()
    if (parsed != null && parsed > maxValue) {
        return formatWaveformNumber(maxValue, if (allowDecimal) 1 else 0)
    }
    return cleaned
}

/**
 * Evaluates a waveform at normalized horizontal progress [u] in [0, 1].
 * Returns a vertical value in [-1, 1] scaled by [amplitude] in [0.0, 1.0],
 * where +1 is upward (top of the box) and -1 is downward (bottom of the box).
 */
fun evaluateWaveformValue(
    type: WaveformType,
    u: Float,
    cycles: Float,
    phaseDegrees: Float,
    amplitude: Float
): Float {
    val safeCycles = clampWaveformCycles(cycles)
    val safeAmp = clampWaveformAmplitudeNorm(amplitude)
    val safePhase = clampWaveformPhaseDegrees(phaseDegrees)
    val phaseCycles = safePhase / 360.0
    val rawCycle = u.toDouble() * safeCycles.toDouble() + phaseCycles
    val frac = ((rawCycle % 1.0) + 1.0) % 1.0
    val theta = rawCycle * 2.0 * PI

    val unitY = when (type) {
        WaveformType.SINE -> sin(theta)
        WaveformType.COSINE -> cos(theta)
        WaveformType.TRIANGLE -> when {
            frac < 0.25 -> 4.0 * frac
            frac < 0.75 -> 2.0 - 4.0 * frac
            else -> 4.0 * frac - 4.0
        }
        WaveformType.SQUARE -> if (frac < 0.5) 1.0 else -1.0
        WaveformType.SAWTOOTH -> 2.0 * frac - 1.0
        WaveformType.HALF_RECTIFIED -> max(0.0, sin(theta))
        WaveformType.FULL_RECTIFIED -> abs(sin(theta))
    }
    return (unitY * safeAmp.toDouble()).toFloat().coerceIn(-1f, 1f)
}

private data class WaveformSampleCacheKey(
    val type: WaveformType,
    val cyclesQ: Int,
    val phaseQ: Int,
    val ampQ: Int,
    val smoothSamples: Int
)

/**
 * Bounded LRU memoization cache of packed normalized waveform coordinates ([x0, y0, x1, y1, ...]).
 * Eliminates repeated trig evaluation and Pair/ArrayList boxing across 60fps draw passes.
 */
private object WaveformPointsCache {
    private val cache = LruCache<WaveformSampleCacheKey, FloatArray>(192)

    fun getOrCompute(
        type: WaveformType,
        cycles: Float,
        phaseDegrees: Float,
        amplitude: Float,
        smoothSamples: Int
    ): FloatArray {
        val safeCycles = clampWaveformCycles(cycles)
        val safeAmp = clampWaveformAmplitudeNorm(amplitude)
        val safePhase = clampWaveformPhaseDegrees(phaseDegrees)
        val key = WaveformSampleCacheKey(
            type = type,
            cyclesQ = (safeCycles * 1000f).roundToInt(),
            phaseQ = (safePhase * 100f).roundToInt(),
            ampQ = (safeAmp * 10000f).roundToInt(),
            smoothSamples = smoothSamples
        )
        cache.get(key)?.let { return it }
        val computed = computePackedWaveformPoints(type, safeCycles, safePhase, safeAmp, smoothSamples)
        cache.put(key, computed)
        return computed
    }
}

private object WaveformDashEffectCache {
    private val cache = LruCache<Int, PathEffect>(48)

    fun dashedForStrokePx(strokeWidthPx: Float): PathEffect {
        val bucket = (strokeWidthPx * 4f).roundToInt().coerceIn(4, 128)
        cache.get(bucket)?.let { return it }
        val clampedPx = bucket / 4f
        val dashOn = (clampedPx * 3.2f).coerceIn(6f, 22f)
        val dashOff = (clampedPx * 2.1f).coerceIn(4f, 14f)
        val created = PathEffect.dashPathEffect(floatArrayOf(dashOn, dashOff), 0f)
        cache.put(bucket, created)
        return created
    }
}

/**
 * Adaptive point count that keeps curved waveforms crisp without emitting excessive vertices.
 */
fun recommendedWaveformSampleCount(cycles: Float): Int {
    val safeCycles = clampWaveformCycles(cycles)
    return (safeCycles * 28f).roundToInt().coerceIn(72, 144)
}

private fun computePackedWaveformPoints(
    type: WaveformType,
    safeCycles: Float,
    safePhase: Float,
    safeAmp: Float,
    smoothSamples: Int
): FloatArray {
    val phaseCycles = safePhase / 360.0
    val verticalMargin = 0.08f
    val halfSpanY = 0.5f - verticalMargin

    fun toBoxY(unitScaled: Float): Float = (0.5f - unitScaled * halfSpanY).coerceIn(0.02f, 0.98f)

    return when (type) {
        WaveformType.SQUARE -> {
            val eps = 1e-4f
            val startT = phaseCycles
            val endT = safeCycles.toDouble() + phaseCycles
            val transitions = ArrayList<Float>(16)
            var k = ceil(startT * 2.0).toInt()
            val maxK = floor(endT * 2.0).toInt()
            while (k <= maxK) {
                val u = ((k * 0.5 - phaseCycles) / safeCycles.toDouble()).toFloat()
                if (u in 0.0002f..0.9998f) transitions.add(u)
                k++
            }
            val out = FloatArray((2 + transitions.size * 2) * 2)
            var idx = 0
            out[idx++] = 0f
            out[idx++] = toBoxY(evaluateWaveformValue(type, 0f, safeCycles, safePhase, safeAmp))
            for (i in 0 until transitions.size) {
                val u = transitions[i]
                val beforeY = toBoxY(evaluateWaveformValue(type, (u - eps).coerceAtLeast(0f), safeCycles, safePhase, safeAmp))
                val afterY = toBoxY(evaluateWaveformValue(type, (u + eps).coerceAtMost(1f), safeCycles, safePhase, safeAmp))
                out[idx++] = u
                out[idx++] = beforeY
                out[idx++] = u
                out[idx++] = afterY
            }
            out[idx++] = 1f
            out[idx] = toBoxY(evaluateWaveformValue(type, 1f - eps, safeCycles, safePhase, safeAmp))
            out
        }

        WaveformType.SAWTOOTH -> {
            val eps = 1e-4f
            val startT = phaseCycles
            val endT = safeCycles.toDouble() + phaseCycles
            val transitions = ArrayList<Float>(12)
            var k = ceil(startT).toInt()
            val maxK = floor(endT).toInt()
            while (k <= maxK) {
                val u = ((k.toDouble() - phaseCycles) / safeCycles.toDouble()).toFloat()
                if (u in 0.0002f..0.9998f) transitions.add(u)
                k++
            }
            val out = FloatArray((2 + transitions.size * 2) * 2)
            var idx = 0
            out[idx++] = 0f
            out[idx++] = toBoxY(evaluateWaveformValue(type, 0f, safeCycles, safePhase, safeAmp))
            for (i in 0 until transitions.size) {
                val u = transitions[i]
                val beforeY = toBoxY(evaluateWaveformValue(type, (u - eps).coerceAtLeast(0f), safeCycles, safePhase, safeAmp))
                val afterY = toBoxY(evaluateWaveformValue(type, (u + eps).coerceAtMost(1f), safeCycles, safePhase, safeAmp))
                out[idx++] = u
                out[idx++] = beforeY
                out[idx++] = u
                out[idx++] = afterY
            }
            out[idx++] = 1f
            out[idx] = toBoxY(evaluateWaveformValue(type, 1f - eps, safeCycles, safePhase, safeAmp))
            out
        }

        WaveformType.TRIANGLE -> {
            val startT = phaseCycles
            val endT = safeCycles.toDouble() + phaseCycles
            val uList = ArrayList<Float>(32)
            uList.add(0f)
            var k = ceil(startT * 4.0).toInt()
            val maxK = floor(endT * 4.0).toInt()
            while (k <= maxK) {
                val u = ((k * 0.25 - phaseCycles) / safeCycles.toDouble()).toFloat()
                if (u in 0.0002f..0.9998f) uList.add(u)
                k++
            }
            uList.add(1f)
            val out = FloatArray(uList.size * 2)
            var idx = 0
            for (i in 0 until uList.size) {
                val u = uList[i]
                out[idx++] = u
                out[idx++] = toBoxY(evaluateWaveformValue(type, u, safeCycles, safePhase, safeAmp))
            }
            out
        }

        WaveformType.SINE,
        WaveformType.COSINE,
        WaveformType.HALF_RECTIFIED,
        WaveformType.FULL_RECTIFIED -> {
            val count = max(48, smoothSamples)
            val out = FloatArray((count + 1) * 2)
            val invCount = 1f / count.toFloat()
            var idx = 0
            for (i in 0..count) {
                val u = i * invCount
                out[idx++] = u
                out[idx++] = toBoxY(evaluateWaveformValue(type, u, safeCycles, safePhase, safeAmp))
            }
            out
        }
    }
}

/**
 * Returns a cached packed [FloatArray] of interleaved normalized coordinates `[x0, y0, x1, y1, ...]`.
 */
fun sampleWaveformPackedPoints(
    type: WaveformType,
    cycles: Float,
    phaseDegrees: Float,
    amplitude: Float,
    smoothSamples: Int = recommendedWaveformSampleCount(cycles)
): FloatArray = WaveformPointsCache.getOrCompute(type, cycles, phaseDegrees, amplitude, smoothSamples)

/**
 * Generates high-precision normalized vector coordinates (x in [0, 1], y in [0, 1] where 0 is top
 * and 1 is bottom, 0.5 is the X-axis centerline) for crisp rendering on Compose Canvas and PDF vector export.
 */
fun sampleWaveformNormalizedPoints(
    type: WaveformType,
    cycles: Float,
    phaseDegrees: Float,
    amplitude: Float,
    smoothSamples: Int = recommendedWaveformSampleCount(cycles)
): List<Pair<Float, Float>> {
    val packed = sampleWaveformPackedPoints(type, cycles, phaseDegrees, amplitude, smoothSamples)
    val pointCount = packed.size / 2
    val list = ArrayList<Pair<Float, Float>>(pointCount)
    var i = 0
    while (i < packed.size) {
        list.add(packed[i] to packed[i + 1])
        i += 2
    }
    return list
}

internal data class MemoizedWaveformSeries(
    val spec: WaveformSeriesSpec,
    val color: Color,
    val lineStyle: WaveformLineStyle,
    val packedPoints: FloatArray
)

internal fun buildMemoizedWaveformSeries(
    series: List<WaveformSeriesSpec>,
    smoothSamples: Int? = null
): List<MemoizedWaveformSeries> {
    if (series.isEmpty()) return emptyList()
    val result = ArrayList<MemoizedWaveformSeries>(series.size)
    for (i in 0 until series.size) {
        val wave = series[i]
        val type = WaveformType.fromKey(wave.waveformType)
        val samples = smoothSamples ?: recommendedWaveformSampleCount(wave.cycles)
        result.add(
            MemoizedWaveformSeries(
                spec = wave,
                color = resolveWaveformColor(wave.colorKey),
                lineStyle = WaveformLineStyle.fromKey(wave.lineStyle),
                packedPoints = sampleWaveformPackedPoints(
                    type = type,
                    cycles = wave.cycles,
                    phaseDegrees = wave.phaseDegrees,
                    amplitude = wave.amplitude,
                    smoothSamples = samples
                )
            )
        )
    }
    return result
}

/**
 * Draws a crisp vector waveform inside the given box on a Jetpack Compose [DrawScope].
 */
fun DrawScope.drawWaveformVector(
    type: WaveformType,
    cycles: Float,
    phaseDegrees: Float,
    amplitude: Float,
    color: Color,
    strokeWidthPx: Float,
    lineStyle: WaveformLineStyle,
    showAxes: Boolean,
    axisColor: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    rotationDegrees: Float = 0f,
    scratchPath: Path = Path(),
    smoothSamples: Int = recommendedWaveformSampleCount(cycles)
) {
    val safeW = width.coerceAtLeast(4f)
    val safeH = height.coerceAtLeast(4f)
    val pivot = Offset(left + safeW * 0.5f, top + safeH * 0.5f)

    val drawBlock: DrawScope.() -> Unit = {
        val padX = (safeW * 0.04f).coerceIn(2f, 14f)
        val innerLeft = left + padX
        val innerRight = left + safeW - padX
        val innerW = (innerRight - innerLeft).coerceAtLeast(2f)
        val centerY = top + safeH * 0.5f

        if (showAxes) {
            val axisStrokePx = max(1f, strokeWidthPx * 0.42f).coerceAtMost(2.2f)
            val arrowLen = min(safeW, safeH).coerceAtLeast(24f) * 0.055f
            val arrowLenClamped = arrowLen.coerceIn(4f, 10f)

            // X-axis (horizontal centerline)
            drawLine(
                color = axisColor,
                start = Offset(left + 2f, centerY),
                end = Offset(left + safeW - 2f, centerY),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )
            // X-axis arrowhead (right)
            drawLine(
                color = axisColor,
                start = Offset(left + safeW - 2f, centerY),
                end = Offset(left + safeW - 2f - arrowLenClamped, centerY - arrowLenClamped * 0.55f),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = axisColor,
                start = Offset(left + safeW - 2f, centerY),
                end = Offset(left + safeW - 2f - arrowLenClamped, centerY + arrowLenClamped * 0.55f),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )

            // Y-axis (left reference origin)
            val yAxisX = innerLeft
            drawLine(
                color = axisColor,
                start = Offset(yAxisX, top + 2f),
                end = Offset(yAxisX, top + safeH - 2f),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )
            // Y-axis arrowhead (top)
            drawLine(
                color = axisColor,
                start = Offset(yAxisX, top + 2f),
                end = Offset(yAxisX - arrowLenClamped * 0.55f, top + 2f + arrowLenClamped),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = axisColor,
                start = Offset(yAxisX, top + 2f),
                end = Offset(yAxisX + arrowLenClamped * 0.55f, top + 2f + arrowLenClamped),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )

            // Subtle cycle tick marks along X-axis
            val safeCycles = clampWaveformCycles(cycles)
            val tickCount = safeCycles.toInt().coerceAtLeast(1)
            val tickHalfH = (safeH * 0.032f).coerceIn(2.5f, 6f)
            for (i in 1..tickCount) {
                val fracX = i.toFloat() / safeCycles
                if (fracX <= 0.99f) {
                    val tx = innerLeft + fracX * innerW
                    drawLine(
                        color = axisColor.copy(alpha = axisColor.alpha * 0.75f),
                        start = Offset(tx, centerY - tickHalfH),
                        end = Offset(tx, centerY + tickHalfH),
                        strokeWidth = axisStrokePx,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Amplitude +A / -A tick marks on Y-axis
            val ampOffsetPx = safeH * (0.5f - 0.08f) * clampWaveformAmplitudeNorm(amplitude)
            if (ampOffsetPx >= 1.5f) {
                val yTickHalfW = (safeW * 0.018f).coerceIn(2.5f, 5.5f)
                drawLine(
                    color = axisColor.copy(alpha = axisColor.alpha * 0.75f),
                    start = Offset(yAxisX - yTickHalfW, centerY - ampOffsetPx),
                    end = Offset(yAxisX + yTickHalfW, centerY - ampOffsetPx),
                    strokeWidth = axisStrokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = axisColor.copy(alpha = axisColor.alpha * 0.75f),
                    start = Offset(yAxisX - yTickHalfW, centerY + ampOffsetPx),
                    end = Offset(yAxisX + yTickHalfW, centerY + ampOffsetPx),
                    strokeWidth = axisStrokePx,
                    cap = StrokeCap.Round
                )
            }
        }

        // Vector waveform path (served from LRU packed-float memoization cache)
        val pts = sampleWaveformPackedPoints(
            type = type,
            cycles = cycles,
            phaseDegrees = phaseDegrees,
            amplitude = amplitude,
            smoothSamples = smoothSamples
        )
        if (pts.size >= 4) {
            scratchPath.reset()
            scratchPath.moveTo(innerLeft + pts[0] * innerW, top + pts[1] * safeH)
            var i = 2
            while (i < pts.size) {
                scratchPath.lineTo(innerLeft + pts[i] * innerW, top + pts[i + 1] * safeH)
                i += 2
            }
            val dashEffect = if (lineStyle == WaveformLineStyle.DASHED) {
                WaveformDashEffectCache.dashedForStrokePx(strokeWidthPx)
            } else {
                null
            }
            drawPath(
                path = scratchPath,
                color = color,
                style = Stroke(
                    width = strokeWidthPx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = dashEffect
                )
            )
        }
    }

    if (abs(rotationDegrees) > 0.01f) {
        rotate(degrees = rotationDegrees, pivot = pivot, block = drawBlock)
    } else {
        drawBlock()
    }
}

/**
 * Draws a shared X-Y coordinate axis with one or more overlaid vector waveforms inside a unified
 * transformable bounding box. All waves scale, move, resize, and rotate together cleanly.
 */
fun DrawScope.drawWaveformAxisVector(
    series: List<WaveformSeriesSpec>,
    showAxes: Boolean,
    axisColor: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    strokePxForSeries: (WaveformSeriesSpec) -> Float,
    rotationDegrees: Float = 0f,
    scratchPath: Path = Path(),
    smoothSamples: Int? = null
) {
    drawMemoizedWaveformAxisVector(
        memoizedSeries = buildMemoizedWaveformSeries(series, smoothSamples),
        showAxes = showAxes,
        axisColor = axisColor,
        left = left,
        top = top,
        width = width,
        height = height,
        strokePxForSeries = strokePxForSeries,
        rotationDegrees = rotationDegrees,
        scratchPath = scratchPath
    )
}

internal fun DrawScope.drawMemoizedWaveformAxisVector(
    memoizedSeries: List<MemoizedWaveformSeries>,
    showAxes: Boolean,
    axisColor: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    strokePxForSeries: (WaveformSeriesSpec) -> Float,
    rotationDegrees: Float = 0f,
    scratchPath: Path = Path()
) {
    val safeW = width.coerceAtLeast(4f)
    val safeH = height.coerceAtLeast(4f)
    val pivot = Offset(left + safeW * 0.5f, top + safeH * 0.5f)

    val drawBlock: DrawScope.() -> Unit = {
        val padX = (safeW * 0.04f).coerceIn(2f, 14f)
        val innerLeft = left + padX
        val innerRight = left + safeW - padX
        val innerW = (innerRight - innerLeft).coerceAtLeast(2f)
        val centerY = top + safeH * 0.5f

        if (showAxes) {
            var hasVisible = false
            var maxStroke = 0f
            var maxCycles = 0f
            var maxAmpRaw = 0f
            for (i in 0 until memoizedSeries.size) {
                val s = memoizedSeries[i].spec
                if (s.isVisible) {
                    hasVisible = true
                    maxStroke = max(maxStroke, strokePxForSeries(s))
                    maxCycles = max(maxCycles, s.cycles)
                    maxAmpRaw = max(maxAmpRaw, s.amplitude)
                }
            }
            if (!hasVisible) {
                for (i in 0 until memoizedSeries.size) {
                    val s = memoizedSeries[i].spec
                    maxStroke = max(maxStroke, strokePxForSeries(s))
                    maxCycles = max(maxCycles, s.cycles)
                    maxAmpRaw = max(maxAmpRaw, s.amplitude)
                }
            }
            val axisStrokePx = max(1f, (if (maxStroke > 0f) maxStroke else 2.4f) * 0.42f).coerceAtMost(2.2f)
            val arrowLenClamped = (min(safeW, safeH).coerceAtLeast(24f) * 0.055f).coerceIn(4f, 10f)
            val tickColor = axisColor.copy(alpha = axisColor.alpha * 0.75f)

            // X-axis (horizontal centerline)
            drawLine(
                color = axisColor,
                start = Offset(left + 2f, centerY),
                end = Offset(left + safeW - 2f, centerY),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = axisColor,
                start = Offset(left + safeW - 2f, centerY),
                end = Offset(left + safeW - 2f - arrowLenClamped, centerY - arrowLenClamped * 0.55f),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = axisColor,
                start = Offset(left + safeW - 2f, centerY),
                end = Offset(left + safeW - 2f - arrowLenClamped, centerY + arrowLenClamped * 0.55f),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )

            // Y-axis (left reference origin)
            val yAxisX = innerLeft
            drawLine(
                color = axisColor,
                start = Offset(yAxisX, top + 2f),
                end = Offset(yAxisX, top + safeH - 2f),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = axisColor,
                start = Offset(yAxisX, top + 2f),
                end = Offset(yAxisX - arrowLenClamped * 0.55f, top + 2f + arrowLenClamped),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = axisColor,
                start = Offset(yAxisX, top + 2f),
                end = Offset(yAxisX + arrowLenClamped * 0.55f, top + 2f + arrowLenClamped),
                strokeWidth = axisStrokePx,
                cap = StrokeCap.Round
            )

            // Cycle ticks along X-axis
            val axisCycles = clampWaveformCycles(if (maxCycles > 0f) maxCycles else 2f)
            val tickCount = axisCycles.toInt().coerceAtLeast(1)
            val tickHalfH = (safeH * 0.032f).coerceIn(2.5f, 6f)
            for (i in 1..tickCount) {
                val fracX = i.toFloat() / axisCycles
                if (fracX <= 0.99f) {
                    val tx = innerLeft + fracX * innerW
                    drawLine(
                        color = tickColor,
                        start = Offset(tx, centerY - tickHalfH),
                        end = Offset(tx, centerY + tickHalfH),
                        strokeWidth = axisStrokePx,
                        cap = StrokeCap.Round
                    )
                }
            }

            // +A / -A amplitude ticks on Y-axis
            val maxAmp = clampWaveformAmplitudeNorm(if (maxAmpRaw > 0f) maxAmpRaw else 0.85f)
            val ampOffsetPx = safeH * (0.5f - 0.08f) * maxAmp
            if (ampOffsetPx >= 1.5f) {
                val yTickHalfW = (safeW * 0.018f).coerceIn(2.5f, 5.5f)
                drawLine(
                    color = tickColor,
                    start = Offset(yAxisX - yTickHalfW, centerY - ampOffsetPx),
                    end = Offset(yAxisX + yTickHalfW, centerY - ampOffsetPx),
                    strokeWidth = axisStrokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tickColor,
                    start = Offset(yAxisX - yTickHalfW, centerY + ampOffsetPx),
                    end = Offset(yAxisX + yTickHalfW, centerY + ampOffsetPx),
                    strokeWidth = axisStrokePx,
                    cap = StrokeCap.Round
                )
            }
        }

        // Draw every visible memoized waveform series overlaid on the exact same X-Y frame
        for (sIdx in 0 until memoizedSeries.size) {
            val item = memoizedSeries[sIdx]
            if (!item.spec.isVisible) continue
            val pts = item.packedPoints
            if (pts.size >= 4) {
                scratchPath.reset()
                scratchPath.moveTo(innerLeft + pts[0] * innerW, top + pts[1] * safeH)
                var i = 2
                while (i < pts.size) {
                    scratchPath.lineTo(innerLeft + pts[i] * innerW, top + pts[i + 1] * safeH)
                    i += 2
                }
                val strokeWidthPx = strokePxForSeries(item.spec)
                val dashEffect = if (item.lineStyle == WaveformLineStyle.DASHED) {
                    WaveformDashEffectCache.dashedForStrokePx(strokeWidthPx)
                } else {
                    null
                }
                drawPath(
                    path = scratchPath,
                    color = item.color,
                    style = Stroke(
                        width = strokeWidthPx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = dashEffect
                    )
                )
            }
        }
    }

    if (abs(rotationDegrees) > 0.01f) {
        rotate(degrees = rotationDegrees, pivot = pivot, block = drawBlock)
    } else {
        drawBlock()
    }
}

/**
 * Draws selection bounding box, 8 resize handles (corners + edges), and top rotation handle
 * for a selected placed waveform.
 */
internal fun DrawScope.drawWaveformSelectionChrome(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    rotationDegrees: Float,
    accentColor: Color,
    surfaceColor: Color,
    handleRadius: Float,
    rotateStemLengthPx: Float,
    dashedStroke: Stroke,
    outlineStroke: Stroke
) {
    val right = left + width
    val bottom = top + height
    val cx = (left + right) * 0.5f
    val cy = (top + bottom) * 0.5f
    val pivot = Offset(cx, cy)

    val drawChrome: DrawScope.() -> Unit = {
        drawRect(
            color = accentColor.copy(alpha = 0.05f),
            topLeft = Offset(left, top),
            size = Size(width, height)
        )
        drawRect(
            color = accentColor,
            topLeft = Offset(left, top),
            size = Size(width, height),
            style = dashedStroke
        )
        // Rotation stem & top handle
        val stemStart = Offset(cx, top)
        val rotHandle = Offset(cx, top - rotateStemLengthPx)
        drawLine(
            color = accentColor,
            start = stemStart,
            end = rotHandle,
            strokeWidth = outlineStroke.width
        )
        drawCircle(color = accentColor, radius = handleRadius * 1.15f, center = rotHandle)
        drawCircle(color = surfaceColor, radius = handleRadius * 0.48f, center = rotHandle)

        // 4 corner handles + 4 edge mid-handles (allow free horizontal & vertical stretching)
        val handles = listOf(
            Offset(left, top),
            Offset(right, top),
            Offset(left, bottom),
            Offset(right, bottom),
            Offset(cx, top),
            Offset(cx, bottom),
            Offset(left, cy),
            Offset(right, cy)
        )
        handles.forEachIndexed { idx, pt ->
            val r = if (idx < 4) handleRadius else handleRadius * 0.82f
            drawCircle(color = surfaceColor, radius = r, center = pt)
            drawCircle(color = accentColor, radius = r, center = pt, style = outlineStroke)
        }
    }

    if (abs(rotationDegrees) > 0.01f) {
        rotate(degrees = rotationDegrees, pivot = pivot, block = drawChrome)
    } else {
        drawChrome()
    }
}

private fun rotatePointAround(px: Float, py: Float, cx: Float, cy: Float, degrees: Float): Offset {
    if (abs(degrees) < 0.01f) return Offset(px, py)
    val rad = Math.toRadians(degrees.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    val dx = px - cx
    val dy = py - cy
    return Offset(
        x = cx + dx * c - dy * s,
        y = cy + dx * s + dy * c
    )
}

internal fun findTopmostWaveformAt(
    waveforms: List<Pair<WaveformEntity, WaveformEntity>>,
    liveEdit: LiveWaveformEdit?,
    px: Float,
    py: Float,
    pageW: Float,
    pageH: Float,
    hitPadPx: Float = 14f
): Pair<WaveformEntity, WaveformEntity>? {
    // Sorted by zOrder ASC, id ASC -> iterate reversed so topmost layered wave hits first
    for (i in waveforms.lastIndex downTo 0) {
        val pair = waveforms[i]
        val w = pair.second
        val edit = liveEdit?.takeIf { it.waveformId == pair.first.id }
        val left = (edit?.left ?: w.left) * pageW
        val top = (edit?.top ?: w.top) * pageH
        val right = (edit?.right ?: w.right) * pageW
        val bottom = (edit?.bottom ?: w.bottom) * pageH
        val rot = edit?.rotationDegrees ?: w.rotationDegrees
        val cx = (left + right) * 0.5f
        val cy = (top + bottom) * 0.5f
        val local = rotatePointAround(px, py, cx, cy, -rot)
        if (local.x in (left - hitPadPx)..(right + hitPadPx) &&
            local.y in (top - hitPadPx)..(bottom + hitPadPx)
        ) {
            return pair
        }
    }
    return null
}

internal fun detectWaveformHandleHit(
    waveform: WaveformEntity,
    touchPx: Float,
    touchPy: Float,
    pageW: Float,
    pageH: Float,
    tolPx: Float,
    rotateStemLengthPx: Float
): WaveformDragMode {
    val left = waveform.left * pageW
    val top = waveform.top * pageH
    val right = waveform.right * pageW
    val bottom = waveform.bottom * pageH
    val cx = (left + right) * 0.5f
    val cy = (top + bottom) * 0.5f
    val local = rotatePointAround(touchPx, touchPy, cx, cy, -waveform.rotationDegrees)

    // 1. Rotation handle above top-center
    val rotX = cx
    val rotY = top - rotateStemLengthPx
    if (hypot(local.x - rotX, local.y - rotY) <= tolPx * 1.15f) {
        return WaveformDragMode.ROTATE
    }
    // 2. Corner handles
    if (hypot(local.x - left, local.y - top) <= tolPx) return WaveformDragMode.TOP_LEFT
    if (hypot(local.x - right, local.y - top) <= tolPx) return WaveformDragMode.TOP_RIGHT
    if (hypot(local.x - left, local.y - bottom) <= tolPx) return WaveformDragMode.BOTTOM_LEFT
    if (hypot(local.x - right, local.y - bottom) <= tolPx) return WaveformDragMode.BOTTOM_RIGHT
    // 3. Edge mid-handles (free horizontal / vertical stretch)
    if (hypot(local.x - cx, local.y - top) <= tolPx) return WaveformDragMode.TOP
    if (hypot(local.x - cx, local.y - bottom) <= tolPx) return WaveformDragMode.BOTTOM
    if (hypot(local.x - left, local.y - cy) <= tolPx) return WaveformDragMode.LEFT
    if (hypot(local.x - right, local.y - cy) <= tolPx) return WaveformDragMode.RIGHT
    // 4. Inside bounding box -> Move
    if (local.x in left..right && local.y in top..bottom) {
        return WaveformDragMode.MOVE
    }
    return WaveformDragMode.NONE
}

internal fun applyWaveformDrag(
    base: LiveWaveformEdit,
    mode: WaveformDragMode,
    localPx: Float,
    localPy: Float,
    dxNorm: Float,
    dyNorm: Float,
    pageW: Float,
    pageH: Float
): LiveWaveformEdit {
    val safePageW = pageW.coerceAtLeast(1f)
    val safePageH = pageH.coerceAtLeast(1f)
    val minSpanW = safePageW * 0.08f
    val minSpanH = safePageH * 0.05f

    var leftPx = base.left * safePageW
    var topPx = base.top * safePageH
    var rightPx = base.right * safePageW
    var bottomPx = base.bottom * safePageH

    when (mode) {
        WaveformDragMode.MOVE -> {
            val clampedDx = dxNorm.coerceIn(-base.left, 1f - base.right)
            val clampedDy = dyNorm.coerceIn(-base.top, 1f - base.bottom)
            return base.copy(
                left = base.left + clampedDx,
                right = base.right + clampedDx,
                top = base.top + clampedDy,
                bottom = base.bottom + clampedDy
            )
        }
        WaveformDragMode.TOP_LEFT -> {
            leftPx = localPx.coerceIn(0f, rightPx - minSpanW)
            topPx = localPy.coerceIn(0f, bottomPx - minSpanH)
        }
        WaveformDragMode.TOP_RIGHT -> {
            rightPx = localPx.coerceIn(leftPx + minSpanW, safePageW)
            topPx = localPy.coerceIn(0f, bottomPx - minSpanH)
        }
        WaveformDragMode.BOTTOM_LEFT -> {
            leftPx = localPx.coerceIn(0f, rightPx - minSpanW)
            bottomPx = localPy.coerceIn(topPx + minSpanH, safePageH)
        }
        WaveformDragMode.BOTTOM_RIGHT -> {
            rightPx = localPx.coerceIn(leftPx + minSpanW, safePageW)
            bottomPx = localPy.coerceIn(topPx + minSpanH, safePageH)
        }
        WaveformDragMode.TOP -> {
            topPx = localPy.coerceIn(0f, bottomPx - minSpanH)
        }
        WaveformDragMode.BOTTOM -> {
            bottomPx = localPy.coerceIn(topPx + minSpanH, safePageH)
        }
        WaveformDragMode.LEFT -> {
            leftPx = localPx.coerceIn(0f, rightPx - minSpanW)
        }
        WaveformDragMode.RIGHT -> {
            rightPx = localPx.coerceIn(leftPx + minSpanW, safePageW)
        }
        WaveformDragMode.ROTATE,
        WaveformDragMode.NONE -> return base
    }

    return base.copy(
        left = (leftPx / safePageW).coerceIn(0f, 1f),
        top = (topPx / safePageH).coerceIn(0f, 1f),
        right = (rightPx / safePageW).coerceIn(0f, 1f),
        bottom = (bottomPx / safePageH).coerceIn(0f, 1f)
    )
}

internal fun resolveWaveformColor(colorKey: String): Color = PenColor.fromKey(colorKey).color
