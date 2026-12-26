package com.example.ui.reader

import android.util.LruCache
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.HighlightEntity
import com.example.data.local.MaskEntity
import com.example.data.local.PageNoteEntity
import com.example.data.local.PenStrokeEntity
import com.example.data.local.ShapeEntity
import com.example.data.local.SnippedImageEntity
import com.example.data.local.TextNoteEntity
import com.example.data.local.resolvedSeries
import com.example.data.local.WaveformEntity
import com.example.data.local.deserializeAndRotateStrokePoints
import com.example.data.local.deserializeStrokePoints
import com.example.data.local.normalizeRotationDegrees
import com.example.data.local.normalizeShapeRotationDegrees
import com.example.data.local.rotatePointDisplayToCanonical
import com.example.data.local.toDisplayOrientation
import com.example.data.pdf.PdfWordBox
import com.example.data.pdf.SnappedTextRect
import com.example.data.pdf.snapSelectionToTextBoxes
import com.example.ui.theme.HighlightColor
import com.example.ui.theme.LocalBookReaderColors
import com.example.ui.theme.MaskOpaqueDarkGrey
import com.example.ui.theme.PenColor
import com.example.ui.theme.PenStrokeSize
import com.example.ui.theme.ReaderThemeMode
import com.example.ui.theme.ShapeType
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ShapeDragMode {
    NONE,
    MOVE,
    ROTATE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    START_POINT,
    END_POINT
}

private data class LiveShapeEdit(
    val shapeId: Long,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val rotationDegrees: Float
)

private enum class SnippetDragMode {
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

private data class LiveSnippetEdit(
    val snippetId: Long,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val rotationDegrees: Float
)

private data class DisplayPenStroke(
    val canonical: PenStrokeEntity,
    val points: List<Pair<Float, Float>>,
    val color: Color,
    val strokeWidthNorm: Float
)

private data class CachedPenDraw(
    val path: Path,
    val color: Color,
    val stroke: Stroke
)

private val PageFrameShape = RoundedCornerShape(4.dp)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PdfPageCanvas(
    pageIndex: Int,
    bitmapState: PageBitmapState,
    wordBoxes: List<PdfWordBox> = emptyList(),
    rotationDegrees: Int = 0,
    zoomScaleFlow: StateFlow<Float>,
    knownDisplayAspectRatio: Float? = null,
    defaultAspectRatio: Float = 0.7727f,
    themeMode: ReaderThemeMode,
    toolMode: ReaderToolMode,
    activeHighlightColor: HighlightColor,
    activeShapeType: ShapeType,
    activeShapeColor: PenColor,
    activeWaveformType: WaveformType = WaveformType.SINE,
    activeWaveformAmplitude: Float = 0.85f,
    activeWaveformCycles: Float = 2.0f,
    activeWaveformPhaseDegrees: Float = 0f,
    activeWaveformColor: PenColor = PenColor.COBALT,
    activeWaveformStrokeSize: PenStrokeSize = PenStrokeSize.MEDIUM,
    activeWaveformLineStyle: WaveformLineStyle = WaveformLineStyle.SOLID,
    activeWaveformShowAxes: Boolean = true,
    activePenColor: PenColor,
    activePenSize: PenStrokeSize,
    isPenEraserActive: Boolean,
    annotations: ImmutablePageAnnotations,
    selectedHighlightId: Long?,
    selectedMaskId: Long?,
    selectedShapeId: Long?,
    selectedSnippetId: Long? = null,
    selectedWaveformId: Long? = null,
    isPlaceSnippetMode: Boolean = false,
    viewportTopInWindow: Float = 0f,
    viewportLeftInWindow: Float = 0f,
    viewportHeightPx: Float = 0f,
    viewportWidthPx: Float = 0f,
    getCachedSnippetImage: (String) -> ImageBitmap? = { null },
    loadSnippetImage: suspend (String) -> ImageBitmap? = { null },
    onZoomChanged: (Boolean) -> Unit,
    onZoomScaleChanged: (Float) -> Unit = {},
    onDoubleTapZoom: (Offset?) -> Unit = {},
    onToggleHud: () -> Unit,
    onCreateHighlights: (List<SnappedTextRect>, Long?) -> Unit,
    onSelectHighlight: (HighlightEntity) -> Unit,
    onCreateMasks: (List<SnappedTextRect>) -> Unit,
    onToggleMaskOpacity: (MaskEntity) -> Unit,
    onSelectMask: (MaskEntity?) -> Unit,
    onCreateShape: (startX: Float, startY: Float, endX: Float, endY: Float) -> Unit,
    onSelectShape: (ShapeEntity?) -> Unit,
    onUpdateShapeTransform: (ShapeEntity, Float, Float, Float, Float, Float) -> Unit,
    onCreatePenStroke: (List<Pair<Float, Float>>, Long?) -> Unit,
    onErasePenStroke: (PenStrokeEntity) -> Unit,
    onTapTextLocation: (x: Float, y: Float, snippetId: Long?) -> Unit,
    onTapTextNote: (TextNoteEntity) -> Unit,
    onMoveTextNote: (TextNoteEntity, Float, Float) -> Unit,
    onTapPinLocation: (x: Float, y: Float) -> Unit,
    onTapNotePin: (PageNoteEntity) -> Unit,
    onCaptureSnippet: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onSelectSnippet: (SnippedImageEntity?) -> Unit = {},
    onUpdateSnippetTransform: (SnippedImageEntity, Float, Float, Float, Float, Float) -> Unit = { _, _, _, _, _, _ -> },
    onPlaceSnippetAt: (Float, Float) -> Unit = { _, _ -> },
    onAutoScrollWorkspace: (Float) -> Float = { 0f },
    onScrollWorkspaceDelta: (Float) -> Unit = {},
    onSnippetDroppedAtWindowPos: (SnippedImageEntity, Float, Float, Float, Float, Float, Float, Float) -> Boolean = { _, _, _, _, _, _, _, _ -> false },
    onCreateWaveform: (left: Float, top: Float, right: Float, bottom: Float) -> Unit = { _, _, _, _ -> },
    onSelectWaveform: (WaveformEntity?) -> Unit = {},
    onUpdateWaveformTransform: (WaveformEntity, Float, Float, Float, Float, Float) -> Unit = { _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val normRotation = remember(rotationDegrees) { normalizeRotationDegrees(rotationDegrees) }
    val highlights = annotations.highlights
    val masks = annotations.masks
    val shapes = annotations.shapes
    val penStrokes = annotations.penStrokes
    val textNotes = annotations.textNotes
    val notes = annotations.notes
    val snippedImages = annotations.snippedImages
    val waveforms = annotations.waveforms

    // Zoom & pan are handled once for the whole list by ZoomableListContainer, so pages
    // never scale (and overlap) individually and focal-point zoom stays locked without drift.
    var pageLayoutSize by remember { mutableStateOf(IntSize.Zero) }
    var pageTopLeftInWindow by remember { mutableStateOf(Offset.Zero) }
    var pageLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val dragScope = rememberCoroutineScope()

    val onDoubleTapZoomState = rememberUpdatedState(onDoubleTapZoom)
    val isPlaceSnippetModeState = rememberUpdatedState(isPlaceSnippetMode)
    val viewportTopInWindowState = rememberUpdatedState(viewportTopInWindow)
    val viewportLeftInWindowState = rememberUpdatedState(viewportLeftInWindow)
    val viewportHeightPxState = rememberUpdatedState(viewportHeightPx)
    val viewportWidthPxState = rememberUpdatedState(viewportWidthPx)
    val onPlaceSnippetAtState = rememberUpdatedState(onPlaceSnippetAt)
    val onAutoScrollWorkspaceState = rememberUpdatedState(onAutoScrollWorkspace)
    val onSnippetDroppedAtWindowPosState = rememberUpdatedState(onSnippetDroppedAtWindowPos)

    // Live interactive gesture previews (in display coordinates)
    var dragStartNorm by remember(pageIndex, normRotation) { mutableStateOf<Offset?>(null) }
    var dragCurrentNorm by remember(pageIndex, normRotation) { mutableStateOf<Offset?>(null) }
    val livePenPoints = remember(pageIndex, normRotation) { mutableListOf<Pair<Float, Float>>() }
    var livePenDrawTick by remember(pageIndex, normRotation) { mutableIntStateOf(0) }
    var liveShapeEdit by remember(pageIndex, normRotation) { mutableStateOf<LiveShapeEdit?>(null) }
    var liveSnippetEdit by remember(pageIndex, normRotation) { mutableStateOf<LiveSnippetEdit?>(null) }
    var liveWaveformEdit by remember(pageIndex, normRotation) { mutableStateOf<LiveWaveformEdit?>(null) }
    // Active drag IDs change only on pointerDown / pointerUp so the static annotation layer never redraws during 60fps movement
    var activeEditShapeId by remember(pageIndex, normRotation) { mutableStateOf<Long?>(null) }
    var activeEditSnippetId by remember(pageIndex, normRotation) { mutableStateOf<Long?>(null) }
    var activeEditWaveformId by remember(pageIndex, normRotation) { mutableStateOf<Long?>(null) }

    val displaySnippets = remember(snippedImages, normRotation) {
        snippedImages.map { it to it.toDisplayOrientation(normRotation) }
    }
    val displayWaveforms = remember(waveforms, normRotation) {
        waveforms
            .sortedWith(compareBy<WaveformEntity> { it.zOrder }.thenBy { it.id })
            .map { it to it.toDisplayOrientation(normRotation) }
    }
    val memoizedWaveforms = remember(displayWaveforms) {
        displayWaveforms.map { (canonical, disp) ->
            Triple(canonical, disp, buildMemoizedWaveformSeries(canonical.resolvedSeries()))
        }
    }
    val displayHighlights = remember(highlights, normRotation) {
        highlights.map { it to it.toDisplayOrientation(normRotation) }
    }
    val pageHighlights = remember(displayHighlights) {
        displayHighlights.filter { it.first.snippetId == null }
    }
    val snippetHighlightsById = remember(displayHighlights) {
        displayHighlights.filter { it.first.snippetId != null }.groupBy { it.first.snippetId!! }
    }
    val displayMasks = remember(masks, normRotation) {
        masks.map { it to it.toDisplayOrientation(normRotation) }
    }
    val displayShapes = remember(shapes, normRotation) {
        shapes.map { it to it.toDisplayOrientation(normRotation) }
    }
    val displayPenStrokes = remember(penStrokes, normRotation) {
        penStrokes.map { canonical ->
            val pts = if (canonical.snippetId != null) {
                deserializeStrokePoints(canonical.pointsSerialized)
            } else {
                deserializeAndRotateStrokePoints(canonical.pointsSerialized, normRotation)
            }
            DisplayPenStroke(
                canonical = canonical,
                points = pts,
                color = PenColor.fromKey(canonical.colorKey).color,
                strokeWidthNorm = canonical.strokeWidthNorm
            )
        }
    }
    val pagePenStrokes = remember(displayPenStrokes) {
        displayPenStrokes.filter { it.canonical.snippetId == null }
    }
    val snippetPenStrokesById = remember(displayPenStrokes) {
        displayPenStrokes.filter { it.canonical.snippetId != null }.groupBy { it.canonical.snippetId!! }
    }
    val wordBoxesState = rememberUpdatedState(wordBoxes)
    val displaySnippetsState = rememberUpdatedState(displaySnippets)
    val displayWaveformsState = rememberUpdatedState(displayWaveforms)
    val displayHighlightsState = rememberUpdatedState(pageHighlights)
    val snippetHighlightsByIdState = rememberUpdatedState(snippetHighlightsById)
    val displayMasksState = rememberUpdatedState(displayMasks)
    val displayShapesState = rememberUpdatedState(displayShapes)
    val pagePenStrokesState = rememberUpdatedState(pagePenStrokes)
    val snippetPenStrokesByIdState = rememberUpdatedState(snippetPenStrokesById)
    val selectedMaskIdState = rememberUpdatedState(selectedMaskId)
    val selectedShapeIdState = rememberUpdatedState(selectedShapeId)
    val selectedSnippetIdState = rememberUpdatedState(selectedSnippetId)
    val selectedWaveformIdState = rememberUpdatedState(selectedWaveformId)
    val onCreateWaveformState = rememberUpdatedState(onCreateWaveform)
    val onSelectWaveformState = rememberUpdatedState(onSelectWaveform)
    val onUpdateWaveformTransformState = rememberUpdatedState(onUpdateWaveformTransform)
    var resolvedSnippetImages by remember(pageIndex) { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(displaySnippets) {
        val neededPaths = displaySnippets.map { it.first.imagePath }.toSet()
        if (neededPaths.isEmpty()) {
            if (resolvedSnippetImages.isNotEmpty()) resolvedSnippetImages = emptyMap()
            return@LaunchedEffect
        }
        // Release references to deleted snippets immediately so ImageBitmap memory can be reclaimed
        val pruned = if (resolvedSnippetImages.keys.any { it !in neededPaths }) {
            resolvedSnippetImages.filterKeys { it in neededPaths }
        } else {
            resolvedSnippetImages
        }
        val missing = neededPaths.filter { path ->
            pruned[path] == null && getCachedSnippetImage(path) == null
        }
        if (missing.isEmpty()) {
            if (pruned !== resolvedSnippetImages) resolvedSnippetImages = pruned
            return@LaunchedEffect
        }
        val loaded = HashMap<String, ImageBitmap>(pruned)
        for (path in missing) {
            val bmp = loadSnippetImage(path)
            if (bmp != null) {
                loaded[path] = bmp
            }
        }
        resolvedSnippetImages = loaded
    }
    val strokeDrawCache = remember { HashMap<String, CachedPenDraw>() }
    val cachedPenDraws = remember(pagePenStrokes, pageLayoutSize, normRotation) {
        if (pageLayoutSize.width <= 0 || pageLayoutSize.height <= 0) {
            emptyList()
        } else {
            val w = pageLayoutSize.width.toFloat()
            val h = pageLayoutSize.height.toFloat()
            val minDim = min(w, h)
            val activeKeys = HashSet<String>(pagePenStrokes.size)
            val result = pagePenStrokes.mapNotNull { item ->
                if (item.points.size < 2) {
                    null
                } else {
                    val cacheKey = "${item.canonical.id}|${item.canonical.pointsSerialized}|${pageLayoutSize.width}x${pageLayoutSize.height}|$normRotation"
                    activeKeys.add(cacheKey)
                    strokeDrawCache[cacheKey] ?: run {
                        val path = Path()
                        buildSmoothInkPath(path, item.points, w, h)
                        val strokePx = (item.strokeWidthNorm * minDim).coerceIn(1.5f, 24f)
                        CachedPenDraw(
                            path = path,
                            color = item.color,
                            stroke = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        ).also { strokeDrawCache[cacheKey] = it }
                    }
                }
            }
            if (strokeDrawCache.size > activeKeys.size + 24) {
                strokeDrawCache.keys.retainAll(activeKeys)
            }
            result
        }
    }
    val livePenScratchPath = remember { Path() }
    val staticPenScratchPath = remember { Path() }
    val activeEditScratchPath = remember { Path() }

    // Cleanly reset in-progress canvas drawing state whenever active tool changes (e.g., Eraser -> Pen)
    LaunchedEffect(toolMode) {
        if (livePenPoints.isNotEmpty()) {
            livePenPoints.clear()
        }
        livePenScratchPath.reset()
        livePenDrawTick = 0
        dragStartNorm = null
        dragCurrentNorm = null
    }
    val shapeScratchPath = remember { Path() }
    val waveformScratchPath = remember { Path() }
    val maskDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) }
    val handleDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }
    val displayTextNotes = remember(textNotes, normRotation) {
        textNotes.map { it to it.toDisplayOrientation(normRotation) }
    }
    val pageTextNotes = remember(displayTextNotes) {
        displayTextNotes.filter { it.first.snippetId == null }
    }
    val snippetTextNotesById = remember(displayTextNotes) {
        displayTextNotes.filter { it.first.snippetId != null }.groupBy { it.first.snippetId!! }
    }
    val displayNotes = remember(notes, normRotation) {
        notes.map { it to it.toDisplayOrientation(normRotation) }
    }

    val pageColorFilter = remember(themeMode) {
        if (themeMode == ReaderThemeMode.DARK) {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.831f, 0f, 0f, 0f, 234f,
                        0f, -0.800f, 0f, 0f, 224f,
                        0f, 0f, -0.729f, 0f, 204f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.957f, 0f, 0f, 0f, 0f,
                        0f, 0.925f, 0f, 0f, 0f,
                        0f, 0f, 0.847f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    val effectivePlaceholderAspect = remember(knownDisplayAspectRatio, defaultAspectRatio, normRotation) {
        if (knownDisplayAspectRatio != null) {
            knownDisplayAspectRatio.coerceIn(0.4f, 2.2f)
        } else {
            val base = defaultAspectRatio.coerceIn(0.4f, 2.2f)
            if (normRotation == 90 || normRotation == 270) {
                (1f / base).coerceIn(0.4f, 2.2f)
            } else {
                base
            }
        }
    }

    val density = LocalDensity.current
    val isHorizontalScroll = normRotation == 90 || normRotation == 270
    val pageFrameBaseModifier = if (isHorizontalScroll) {
        Modifier
            .fillMaxHeight()
            .heightIn(max = 780.dp)
            .padding(vertical = 4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .widthIn(max = 780.dp)
            .padding(horizontal = 4.dp)
    }

    Box(
        modifier = modifier
            .then(if (isHorizontalScroll) Modifier.fillMaxHeight() else Modifier.fillMaxWidth())
            .background(palette.canvas),
        contentAlignment = Alignment.Center
    ) {
        when (bitmapState) {
            PageBitmapState.Loading -> {
                Box(
                    modifier = pageFrameBaseModifier
                        .aspectRatio(
                            ratio = effectivePlaceholderAspect,
                            matchHeightConstraintsFirst = isHorizontalScroll
                        )
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.card.copy(alpha = 0.55f))
                        .border(0.5.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.5.dp
                    )
                }
            }

            is PageBitmapState.Error -> {
                Box(
                    modifier = pageFrameBaseModifier
                        .aspectRatio(
                            ratio = effectivePlaceholderAspect,
                            matchHeightConstraintsFirst = isHorizontalScroll
                        )
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.card.copy(alpha = 0.55f))
                        .border(0.5.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bitmapState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }

            is PageBitmapState.Ready,
            is PageBitmapState.BlankPage -> {
                val aspect = when (bitmapState) {
                    is PageBitmapState.Ready -> bitmapState.aspectRatio
                    is PageBitmapState.BlankPage -> bitmapState.aspectRatio
                    else -> effectivePlaceholderAspect
                }.coerceIn(0.4f, 2.2f)

                val activePointerCursor = when (toolMode) {
                    ReaderToolMode.PEN,
                    ReaderToolMode.SNIP,
                    ReaderToolMode.HIGHLIGHT,
                    ReaderToolMode.MASK,
                    ReaderToolMode.SHAPE -> PointerIcon.Crosshair
                    ReaderToolMode.ERASER -> PointerIcon.Hand
                    ReaderToolMode.TEXT -> PointerIcon.Text
                    else -> PointerIcon.Default
                }

                Box(
                    modifier = pageFrameBaseModifier
                        .aspectRatio(
                            ratio = aspect,
                            matchHeightConstraintsFirst = isHorizontalScroll
                        )
                        .onSizeChanged { pageLayoutSize = it }
                        .onGloballyPositioned { coords ->
                            pageLayoutCoordinates = coords
                            pageTopLeftInWindow = coords.positionInWindow()
                        }
                        .border(
                            width = 0.5.dp,
                            color = palette.hairline.copy(alpha = 0.65f),
                            shape = PageFrameShape
                        )
                        .pointerHoverIcon(activePointerCursor)
                        // PDF Snipping region capture, pasted snippet move (with viewport edge auto-scroll & cross-page drop), resize, and rotate
                        .pointerInput(toolMode, pageLayoutSize, normRotation) {
                            val reverseScroll = normRotation == 180 || normRotation == 270
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isPlaceSnippetModeState.value) return@awaitEachGesture
                                val curSelectedSnippetId = selectedSnippetIdState.value
                                val canManipulateSnippet =
                                    toolMode == ReaderToolMode.SNIP ||
                                        (toolMode == ReaderToolMode.READ && curSelectedSnippetId != null)
                                if (!canManipulateSnippet) return@awaitEachGesture
                                if (pageLayoutSize.width <= 0 || pageLayoutSize.height <= 0) return@awaitEachGesture

                                val pageW = pageLayoutSize.width.toFloat()
                                val pageH = pageLayoutSize.height.toFloat()
                                val startNx = (down.position.x / pageW).coerceIn(0f, 1f)
                                val startNy = (down.position.y / pageH).coerceIn(0f, 1f)
                                val curSnippets = displaySnippetsState.value
                                val selectedPair = curSnippets.firstOrNull { it.first.id == curSelectedSnippetId }
                                val handleHitTolPx = 28.dp.toPx()
                                val rotateStemLengthPx = 30.dp.toPx()

                                val dragMode = if (selectedPair != null) {
                                    detectSnippetHandleHit(
                                        snippet = selectedPair.second,
                                        touchPx = down.position.x,
                                        touchPy = down.position.y,
                                        pageW = pageW,
                                        pageH = pageH,
                                        tolPx = handleHitTolPx,
                                        rotateStemLengthPx = rotateStemLengthPx
                                    )
                                } else {
                                    SnippetDragMode.NONE
                                }

                                if (dragMode != SnippetDragMode.NONE && selectedPair != null) {
                                    val canonicalSnippet = selectedPair.first
                                    val dispSnippet = selectedPair.second
                                    down.consume()
                                    var curEdit = LiveSnippetEdit(
                                        snippetId = canonicalSnippet.id,
                                        left = dispSnippet.left,
                                        top = dispSnippet.top,
                                        right = dispSnippet.right,
                                        bottom = dispSnippet.bottom,
                                        rotationDegrees = dispSnippet.rotationDegrees
                                    )
                                    activeEditSnippetId = canonicalSnippet.id
                                    liveSnippetEdit = curEdit
                                    var pendingSnippetEdit = curEdit
                                    var snippetFlushJob: Job? = null
                                    fun scheduleSnippetFrameFlush(next: LiveSnippetEdit) {
                                        pendingSnippetEdit = next
                                        if (snippetFlushJob?.isActive != true) {
                                            snippetFlushJob = dragScope.launch {
                                                withFrameNanos {
                                                    liveSnippetEdit = pendingSnippetEdit
                                                }
                                            }
                                        }
                                    }
                                    var prevNx = startNx
                                    var prevNy = startNy
                                    var latestPointerWindowPos = pageTopLeftInWindow + down.position
                                    var abortedByMultiTouch = false
                                    var isDraggingMove = (dragMode == SnippetDragMode.MOVE)
                                    val edgeZonePx = max(50f, 44.dp.toPx())
                                    val maxScrollSpeedPxPerSec = 680.dp.toPx()

                                    val rotCenterX = (dispSnippet.left + dispSnippet.right) * 0.5f * pageW
                                    val rotCenterY = (dispSnippet.top + dispSnippet.bottom) * 0.5f * pageH
                                    val initialPointerAngle = atan2(
                                        (down.position.y - rotCenterY).toDouble(),
                                        (down.position.x - rotCenterX).toDouble()
                                    )
                                    val initialSnippetRotation = dispSnippet.rotationDegrees

                                    val autoScrollJob = if (dragMode == SnippetDragMode.MOVE) {
                                        dragScope.launch {
                                            var lastFrameNanos = 0L
                                            while (isActive && isDraggingMove) {
                                                withFrameNanos { frameNanos ->
                                                    if (lastFrameNanos == 0L) {
                                                        lastFrameNanos = frameNanos
                                                        return@withFrameNanos
                                                    }
                                                    val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                                                        .coerceIn(0f, 0.05f)
                                                    lastFrameNanos = frameNanos
                                                    if (dtSec <= 0f || !isDraggingMove) return@withFrameNanos

                                                    val scrollScreenDelta = if (isHorizontalScroll) {
                                                        val vpW = viewportWidthPxState.value
                                                        if (vpW <= edgeZonePx * 2f) {
                                                            0f
                                                        } else {
                                                            val relX = latestPointerWindowPos.x - viewportLeftInWindowState.value
                                                            when {
                                                                relX < edgeZonePx -> {
                                                                    val t = ((edgeZonePx - relX) / edgeZonePx).coerceIn(0f, 1f)
                                                                    -(0.22f + 0.78f * t * t) * maxScrollSpeedPxPerSec * dtSec
                                                                }
                                                                relX > vpW - edgeZonePx -> {
                                                                    val t = ((relX - (vpW - edgeZonePx)) / edgeZonePx).coerceIn(0f, 1f)
                                                                    (0.22f + 0.78f * t * t) * maxScrollSpeedPxPerSec * dtSec
                                                                }
                                                                else -> 0f
                                                            }
                                                        }
                                                    } else {
                                                        val vpH = viewportHeightPxState.value
                                                        if (vpH <= edgeZonePx * 2f) {
                                                            0f
                                                        } else {
                                                            val relY = latestPointerWindowPos.y - viewportTopInWindowState.value
                                                            when {
                                                                relY < edgeZonePx -> {
                                                                    val t = ((edgeZonePx - relY) / edgeZonePx).coerceIn(0f, 1f)
                                                                    -(0.22f + 0.78f * t * t) * maxScrollSpeedPxPerSec * dtSec
                                                                }
                                                                relY > vpH - edgeZonePx -> {
                                                                    val t = ((relY - (vpH - edgeZonePx)) / edgeZonePx).coerceIn(0f, 1f)
                                                                    (0.22f + 0.78f * t * t) * maxScrollSpeedPxPerSec * dtSec
                                                                }
                                                                else -> 0f
                                                            }
                                                        }
                                                    }

                                                    if (abs(scrollScreenDelta) > 0.15f) {
                                                        val rawListDelta = if (reverseScroll) -scrollScreenDelta else scrollScreenDelta
                                                        val consumedListDelta = onAutoScrollWorkspaceState.value(rawListDelta)
                                                        val actualScreenShiftPx = if (reverseScroll) -consumedListDelta else consumedListDelta
                                                        if (abs(actualScreenShiftPx) > 0.05f) {
                                                            if (isHorizontalScroll) {
                                                                val dxNormShift = actualScreenShiftPx / pageW
                                                                val wSpan = curEdit.right - curEdit.left
                                                                val nextLeft = (curEdit.left + dxNormShift).coerceIn(-1.6f, 2.6f - wSpan)
                                                                val appliedDx = nextLeft - curEdit.left
                                                                curEdit = curEdit.copy(
                                                                    left = nextLeft,
                                                                    right = nextLeft + wSpan
                                                                )
                                                                prevNx += appliedDx
                                                            } else {
                                                                val dyNormShift = actualScreenShiftPx / pageH
                                                                val hSpan = curEdit.bottom - curEdit.top
                                                                val nextTop = (curEdit.top + dyNormShift).coerceIn(-1.6f, 2.6f - hSpan)
                                                                val appliedDy = nextTop - curEdit.top
                                                                curEdit = curEdit.copy(
                                                                    top = nextTop,
                                                                    bottom = nextTop + hSpan
                                                                )
                                                                prevNy += appliedDy
                                                            }
                                                            pendingSnippetEdit = curEdit
                                                            liveSnippetEdit = curEdit
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        null
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.count { it.pressed } >= 2) {
                                                // Hand off cleanly to two-finger canvas scrolling / pinch-zoom
                                                abortedByMultiTouch = true
                                                break
                                            }
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) break

                                            latestPointerWindowPos = pageTopLeftInWindow + change.position

                                            if (dragMode == SnippetDragMode.ROTATE) {
                                                val curAngle = atan2(
                                                    (change.position.y - rotCenterY).toDouble(),
                                                    (change.position.x - rotCenterX).toDouble()
                                                )
                                                val deltaDeg = Math.toDegrees(curAngle - initialPointerAngle).toFloat()
                                                val rawDeg = normalizeShapeRotationDegrees(initialSnippetRotation + deltaDeg)
                                                curEdit = curEdit.copy(rotationDegrees = snapShapeRotationAngle(rawDeg))
                                            } else {
                                                val nx = if (dragMode == SnippetDragMode.MOVE && isHorizontalScroll) {
                                                    (change.position.x / pageW).coerceIn(-1.6f, 2.6f)
                                                } else {
                                                    (change.position.x / pageW).coerceIn(0f, 1f)
                                                }
                                                val ny = if (dragMode == SnippetDragMode.MOVE && !isHorizontalScroll) {
                                                    (change.position.y / pageH).coerceIn(-1.6f, 2.6f)
                                                } else {
                                                    (change.position.y / pageH).coerceIn(0f, 1f)
                                                }
                                                val dx = nx - prevNx
                                                val dy = ny - prevNy
                                                prevNx = nx
                                                prevNy = ny

                                                val cxPx = (curEdit.left + curEdit.right) * 0.5f * pageW
                                                val cyPx = (curEdit.top + curEdit.bottom) * 0.5f * pageH
                                                val localPosPx = if (dragMode != SnippetDragMode.MOVE && abs(curEdit.rotationDegrees) > 0.01f) {
                                                    rotatePixelPoint(
                                                        px = change.position.x,
                                                        py = change.position.y,
                                                        cx = cxPx,
                                                        cy = cyPx,
                                                        degrees = -curEdit.rotationDegrees
                                                    )
                                                } else {
                                                    change.position
                                                }

                                                val lockRatio = canonicalSnippet.aspectLocked || event.keyboardModifiers.isShiftPressed
                                                curEdit = applySnippetDrag(
                                                    base = curEdit,
                                                    mode = dragMode,
                                                    localPx = localPosPx.x,
                                                    localPy = localPosPx.y,
                                                    dxNorm = dx,
                                                    dyNorm = dy,
                                                    pageW = pageW,
                                                    pageH = pageH,
                                                    aspectRatio = canonicalSnippet.aspectRatio,
                                                    aspectLocked = lockRatio,
                                                    allowVerticalOverflow = (dragMode == SnippetDragMode.MOVE && !isHorizontalScroll),
                                                    allowHorizontalOverflow = (dragMode == SnippetDragMode.MOVE && isHorizontalScroll)
                                                )
                                            }
                                            scheduleSnippetFrameFlush(curEdit)
                                            change.consume()
                                        }
                                    } finally {
                                        isDraggingMove = false
                                        autoScrollJob?.cancel()
                                        snippetFlushJob?.cancel()
                                    }

                                    activeEditSnippetId = null
                                    liveSnippetEdit = null
                                    if (!abortedByMultiTouch) {
                                        val dispCx = (curEdit.left + curEdit.right) * 0.5f
                                        val dispCy = (curEdit.top + curEdit.bottom) * 0.5f
                                        val snippetCenterWindowX = pageTopLeftInWindow.x + dispCx * pageW
                                        val snippetCenterWindowY = pageTopLeftInWindow.y + dispCy * pageH
                                        val handledCrossPage = if (dragMode == SnippetDragMode.MOVE) {
                                            onSnippetDroppedAtWindowPosState.value(
                                                canonicalSnippet,
                                                curEdit.left,
                                                curEdit.top,
                                                curEdit.right,
                                                curEdit.bottom,
                                                curEdit.rotationDegrees,
                                                snippetCenterWindowX,
                                                snippetCenterWindowY
                                            )
                                        } else {
                                            false
                                        }

                                        if (!handledCrossPage) {
                                            val spanW = (curEdit.right - curEdit.left).coerceIn(0.04f, 0.98f)
                                            val spanH = (curEdit.bottom - curEdit.top).coerceIn(0.04f, 0.98f)
                                            val clampedLeft = curEdit.left.coerceIn(0f, (1f - spanW).coerceAtLeast(0f))
                                            val clampedTop = curEdit.top.coerceIn(0f, (1f - spanH).coerceAtLeast(0f))
                                            val finalDispCx = clampedLeft + spanW * 0.5f
                                            val finalDispCy = clampedTop + spanH * 0.5f
                                            val (canonCx, canonCy) = rotatePointDisplayToCanonical(finalDispCx, finalDispCy, normRotation)
                                            val halfW = spanW * 0.5f
                                            val halfH = spanH * 0.5f
                                            val canonRot = normalizeShapeRotationDegrees(curEdit.rotationDegrees - normRotation.toFloat())
                                            onUpdateSnippetTransform(
                                                canonicalSnippet,
                                                (canonCx - halfW).coerceIn(0f, 1f),
                                                (canonCy - halfH).coerceIn(0f, 1f),
                                                (canonCx + halfW).coerceIn(0f, 1f),
                                                (canonCy + halfH).coerceIn(0f, 1f),
                                                canonRot
                                            )
                                        }
                                    }
                                } else if (toolMode == ReaderToolMode.SNIP) {
                                    down.consume()
                                    dragStartNorm = Offset(startNx, startNy)
                                    dragCurrentNorm = Offset(startNx, startNy)
                                    var movedEnough = false

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break

                                        val nx = (change.position.x / pageW).coerceIn(0f, 1f)
                                        val ny = (change.position.y / pageH).coerceIn(0f, 1f)
                                        dragCurrentNorm = Offset(nx, ny)
                                        if (hypot(nx - startNx, ny - startNy) > 0.018f) {
                                            movedEnough = true
                                        }
                                        change.consume()
                                    }

                                    val s = dragStartNorm
                                    val e = dragCurrentNorm
                                    dragStartNorm = null
                                    dragCurrentNorm = null

                                    if (movedEnough && s != null && e != null) {
                                        val left = minOf(s.x, e.x)
                                        val top = minOf(s.y, e.y)
                                        val right = maxOf(s.x, e.x)
                                        val bottom = maxOf(s.y, e.y)
                                        if (right - left >= 0.025f && bottom - top >= 0.025f) {
                                            onCaptureSnippet(left, top, right, bottom)
                                        }
                                    } else {
                                        val hitSnippet = findTopmostSnippetAt(
                                            snippets = curSnippets,
                                            liveEdit = null,
                                            px = down.position.x,
                                            py = down.position.y,
                                            pageW = pageW,
                                            pageH = pageH
                                        )?.first
                                        when {
                                            hitSnippet != null -> onSelectSnippet(hitSnippet)
                                            curSelectedSnippetId != null -> onSelectSnippet(null)
                                        }
                                    }
                                }
                            }
                        }
                        // Shape handle dragging, rotating & moving
                        .pointerInput(toolMode, pageLayoutSize, normRotation) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (down.isConsumed) return@awaitEachGesture
                                val curSelectedShapeId = selectedShapeIdState.value
                                val canManipulateShape =
                                    toolMode == ReaderToolMode.SHAPE ||
                                        (toolMode == ReaderToolMode.READ && curSelectedShapeId != null)
                                if (!canManipulateShape) return@awaitEachGesture
                                if (pageLayoutSize.width <= 0 || pageLayoutSize.height <= 0) return@awaitEachGesture

                                val pageW = pageLayoutSize.width.toFloat()
                                val pageH = pageLayoutSize.height.toFloat()
                                val startNx = (down.position.x / pageW).coerceIn(0f, 1f)
                                val startNy = (down.position.y / pageH).coerceIn(0f, 1f)
                                val curDisplayShapes = displayShapesState.value
                                val selectedPair = curDisplayShapes.firstOrNull { it.first.id == curSelectedShapeId }

                                val handleHitTolPx = 28.dp.toPx()
                                val rotateStemLengthPx = 28.dp.toPx()

                                val dragMode = if (selectedPair != null) {
                                    detectShapeHandleHit(
                                        shape = selectedPair.second,
                                        touchPx = down.position.x,
                                        touchPy = down.position.y,
                                        pageW = pageW,
                                        pageH = pageH,
                                        tolPx = handleHitTolPx,
                                        rotateStemLengthPx = rotateStemLengthPx
                                    )
                                } else {
                                    ShapeDragMode.NONE
                                }

                                if (dragMode != ShapeDragMode.NONE && selectedPair != null) {
                                    val canonicalShape = selectedPair.first
                                    val dispShape = selectedPair.second
                                    down.consume()
                                    var curEdit = LiveShapeEdit(
                                        shapeId = canonicalShape.id,
                                        startX = dispShape.startX,
                                        startY = dispShape.startY,
                                        endX = dispShape.endX,
                                        endY = dispShape.endY,
                                        rotationDegrees = dispShape.rotationDegrees
                                    )
                                    activeEditShapeId = canonicalShape.id
                                    liveShapeEdit = curEdit
                                    var pendingShapeEdit = curEdit
                                    var shapeFlushJob: Job? = null
                                    fun scheduleShapeFrameFlush(next: LiveShapeEdit) {
                                        pendingShapeEdit = next
                                        if (shapeFlushJob?.isActive != true) {
                                            shapeFlushJob = dragScope.launch {
                                                withFrameNanos {
                                                    liveShapeEdit = pendingShapeEdit
                                                }
                                            }
                                        }
                                    }
                                    var prevNx = startNx
                                    var prevNy = startNy
                                    val rotCenterX = (dispShape.startX + dispShape.endX) * 0.5f * pageW
                                    val rotCenterY = (dispShape.startY + dispShape.endY) * 0.5f * pageH
                                    val initialPointerAngle = atan2(
                                        (down.position.y - rotCenterY).toDouble(),
                                        (down.position.x - rotCenterX).toDouble()
                                    )
                                    val initialShapeRotation = dispShape.rotationDegrees

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) break

                                            if (dragMode == ShapeDragMode.ROTATE) {
                                                val curAngle = atan2(
                                                    (change.position.y - rotCenterY).toDouble(),
                                                    (change.position.x - rotCenterX).toDouble()
                                                )
                                                val deltaDeg = Math.toDegrees(curAngle - initialPointerAngle).toFloat()
                                                val rawDeg = normalizeShapeRotationDegrees(initialShapeRotation + deltaDeg)
                                                val snappedDeg = snapShapeRotationAngle(rawDeg)
                                                curEdit = curEdit.copy(rotationDegrees = snappedDeg)
                                            } else {
                                                val nx = (change.position.x / pageW).coerceIn(0f, 1f)
                                                val ny = (change.position.y / pageH).coerceIn(0f, 1f)
                                                val dx = nx - prevNx
                                                val dy = ny - prevNy
                                                prevNx = nx
                                                prevNy = ny

                                                val localPos = if (dragMode != ShapeDragMode.MOVE && abs(curEdit.rotationDegrees) > 0.01f) {
                                                    val cx = (curEdit.startX + curEdit.endX) * 0.5f * pageW
                                                    val cy = (curEdit.startY + curEdit.endY) * 0.5f * pageH
                                                    val unrot = rotatePixelPoint(
                                                        px = change.position.x,
                                                        py = change.position.y,
                                                        cx = cx,
                                                        cy = cy,
                                                        degrees = -curEdit.rotationDegrees
                                                    )
                                                    Offset(
                                                        x = (unrot.x / pageW).coerceIn(0f, 1f),
                                                        y = (unrot.y / pageH).coerceIn(0f, 1f)
                                                    )
                                                } else {
                                                    Offset(nx, ny)
                                                }

                                                curEdit = applyShapeDrag(
                                                    base = curEdit,
                                                    shapeType = ShapeType.fromKey(canonicalShape.shapeType),
                                                    mode = dragMode,
                                                    nx = localPos.x,
                                                    ny = localPos.y,
                                                    dx = dx,
                                                    dy = dy
                                                )
                                            }
                                            scheduleShapeFrameFlush(curEdit)
                                            change.consume()
                                        }
                                    } finally {
                                        shapeFlushJob?.cancel()
                                    }

                                    activeEditShapeId = null
                                    liveShapeEdit = null
                                    val cStart = rotatePointDisplayToCanonical(curEdit.startX, curEdit.startY, normRotation)
                                    val cEnd = rotatePointDisplayToCanonical(curEdit.endX, curEdit.endY, normRotation)
                                    onUpdateShapeTransform(
                                        canonicalShape,
                                        cStart.first,
                                        cStart.second,
                                        cEnd.first,
                                        cEnd.second,
                                        curEdit.rotationDegrees
                                    )
                                } else if (toolMode == ReaderToolMode.SHAPE) {
                                    down.consume()
                                    dragStartNorm = Offset(startNx, startNy)
                                    dragCurrentNorm = Offset(startNx, startNy)
                                    var movedEnough = false

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break

                                        val nx = (change.position.x / pageW).coerceIn(0f, 1f)
                                        val ny = (change.position.y / pageH).coerceIn(0f, 1f)
                                        dragCurrentNorm = Offset(nx, ny)
                                        if (hypot(nx - startNx, ny - startNy) > 0.015f) {
                                            movedEnough = true
                                        }
                                        change.consume()
                                    }

                                    val s = dragStartNorm
                                    val e = dragCurrentNorm
                                    dragStartNorm = null
                                    dragCurrentNorm = null
                                    if (movedEnough && s != null && e != null) {
                                        val cStart = rotatePointDisplayToCanonical(s.x, s.y, normRotation)
                                        val cEnd = rotatePointDisplayToCanonical(e.x, e.y, normRotation)
                                        onCreateShape(cStart.first, cStart.second, cEnd.first, cEnd.second)
                                    } else {
                                        val hit = curDisplayShapes.lastOrNull { (_, disp) ->
                                            isPointNearShape(disp, startNx, startNy, pageW, pageH)
                                        }?.first
                                        onSelectShape(hit)
                                    }
                                }
                            }
                        }
                        // Waveform handle dragging, horizontal/vertical resizing, rotating, moving & drag-to-place
                        .pointerInput(toolMode, pageLayoutSize, normRotation) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (down.isConsumed || isPlaceSnippetModeState.value) return@awaitEachGesture
                                val curSelectedWaveformId = selectedWaveformIdState.value
                                val canManipulateWaveform =
                                    toolMode == ReaderToolMode.WAVEFORM ||
                                        (toolMode == ReaderToolMode.READ && curSelectedWaveformId != null)
                                if (!canManipulateWaveform) return@awaitEachGesture
                                if (pageLayoutSize.width <= 0 || pageLayoutSize.height <= 0) return@awaitEachGesture

                                val pageW = pageLayoutSize.width.toFloat()
                                val pageH = pageLayoutSize.height.toFloat()
                                val startNx = (down.position.x / pageW).coerceIn(0f, 1f)
                                val startNy = (down.position.y / pageH).coerceIn(0f, 1f)
                                val curWaveforms = displayWaveformsState.value
                                val selectedPair = curWaveforms.firstOrNull { it.first.id == curSelectedWaveformId }
                                val handleHitTolPx = 28.dp.toPx()
                                val rotateStemLengthPx = 30.dp.toPx()

                                val dragMode = if (selectedPair != null) {
                                    detectWaveformHandleHit(
                                        waveform = selectedPair.second,
                                        touchPx = down.position.x,
                                        touchPy = down.position.y,
                                        pageW = pageW,
                                        pageH = pageH,
                                        tolPx = handleHitTolPx,
                                        rotateStemLengthPx = rotateStemLengthPx
                                    )
                                } else {
                                    WaveformDragMode.NONE
                                }

                                if (dragMode != WaveformDragMode.NONE && selectedPair != null) {
                                    val canonicalWf = selectedPair.first
                                    val dispWf = selectedPair.second
                                    down.consume()
                                    var curEdit = LiveWaveformEdit(
                                        waveformId = canonicalWf.id,
                                        left = dispWf.left,
                                        top = dispWf.top,
                                        right = dispWf.right,
                                        bottom = dispWf.bottom,
                                        rotationDegrees = dispWf.rotationDegrees
                                    )
                                    activeEditWaveformId = canonicalWf.id
                                    liveWaveformEdit = curEdit
                                    var pendingWfEdit = curEdit
                                    var wfFlushJob: Job? = null
                                    fun scheduleWaveformFrameFlush(next: LiveWaveformEdit) {
                                        pendingWfEdit = next
                                        if (wfFlushJob?.isActive != true) {
                                            wfFlushJob = dragScope.launch {
                                                withFrameNanos {
                                                    liveWaveformEdit = pendingWfEdit
                                                }
                                            }
                                        }
                                    }
                                    var prevNx = startNx
                                    var prevNy = startNy
                                    var abortedByMultiTouch = false
                                    val rotCenterX = (dispWf.left + dispWf.right) * 0.5f * pageW
                                    val rotCenterY = (dispWf.top + dispWf.bottom) * 0.5f * pageH
                                    val initialPointerAngle = atan2(
                                        (down.position.y - rotCenterY).toDouble(),
                                        (down.position.x - rotCenterX).toDouble()
                                    )
                                    val initialRotation = dispWf.rotationDegrees

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.count { it.pressed } >= 2) {
                                                abortedByMultiTouch = true
                                                break
                                            }
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) break

                                            if (dragMode == WaveformDragMode.ROTATE) {
                                                val curAngle = atan2(
                                                    (change.position.y - rotCenterY).toDouble(),
                                                    (change.position.x - rotCenterX).toDouble()
                                                )
                                                val deltaDeg = Math.toDegrees(curAngle - initialPointerAngle).toFloat()
                                                val rawDeg = normalizeShapeRotationDegrees(initialRotation + deltaDeg)
                                                curEdit = curEdit.copy(rotationDegrees = snapShapeRotationAngle(rawDeg))
                                            } else {
                                                val nx = (change.position.x / pageW).coerceIn(0f, 1f)
                                                val ny = (change.position.y / pageH).coerceIn(0f, 1f)
                                                val dx = nx - prevNx
                                                val dy = ny - prevNy
                                                prevNx = nx
                                                prevNy = ny

                                                val localPxOffset = if (dragMode != WaveformDragMode.MOVE && abs(curEdit.rotationDegrees) > 0.01f) {
                                                    val cxPx = (curEdit.left + curEdit.right) * 0.5f * pageW
                                                    val cyPx = (curEdit.top + curEdit.bottom) * 0.5f * pageH
                                                    rotatePixelPoint(
                                                        px = change.position.x,
                                                        py = change.position.y,
                                                        cx = cxPx,
                                                        cy = cyPx,
                                                        degrees = -curEdit.rotationDegrees
                                                    )
                                                } else {
                                                    change.position
                                                }

                                                curEdit = applyWaveformDrag(
                                                    base = curEdit,
                                                    mode = dragMode,
                                                    localPx = localPxOffset.x,
                                                    localPy = localPxOffset.y,
                                                    dxNorm = dx,
                                                    dyNorm = dy,
                                                    pageW = pageW,
                                                    pageH = pageH
                                                )
                                            }
                                            scheduleWaveformFrameFlush(curEdit)
                                            change.consume()
                                        }
                                    } finally {
                                        wfFlushJob?.cancel()
                                    }

                                    activeEditWaveformId = null
                                    liveWaveformEdit = null
                                    if (!abortedByMultiTouch) {
                                        val dispCx = (curEdit.left + curEdit.right) * 0.5f
                                        val dispCy = (curEdit.top + curEdit.bottom) * 0.5f
                                        val halfW = ((curEdit.right - curEdit.left) * 0.5f).coerceAtLeast(0.03f)
                                        val halfH = ((curEdit.bottom - curEdit.top) * 0.5f).coerceAtLeast(0.02f)
                                        val (canonCx, canonCy) = rotatePointDisplayToCanonical(dispCx, dispCy, normRotation)
                                        val canonRot = normalizeShapeRotationDegrees(curEdit.rotationDegrees - normRotation.toFloat())
                                        onUpdateWaveformTransformState.value(
                                            canonicalWf,
                                            (canonCx - halfW).coerceIn(0f, 1f),
                                            (canonCy - halfH).coerceIn(0f, 1f),
                                            (canonCx + halfW).coerceIn(0f, 1f),
                                            (canonCy + halfH).coerceIn(0f, 1f),
                                            canonRot
                                        )
                                    }
                                } else if (toolMode == ReaderToolMode.WAVEFORM) {
                                    down.consume()
                                    dragStartNorm = Offset(startNx, startNy)
                                    dragCurrentNorm = Offset(startNx, startNy)
                                    var movedEnough = false
                                    var abortedByMultiTouch = false

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } >= 2) {
                                            abortedByMultiTouch = true
                                            break
                                        }
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break

                                        val nx = (change.position.x / pageW).coerceIn(0f, 1f)
                                        val ny = (change.position.y / pageH).coerceIn(0f, 1f)
                                        dragCurrentNorm = Offset(nx, ny)
                                        if (hypot(nx - startNx, ny - startNy) > 0.018f) {
                                            movedEnough = true
                                        }
                                        change.consume()
                                    }

                                    val s = dragStartNorm
                                    val e = dragCurrentNorm
                                    dragStartNorm = null
                                    dragCurrentNorm = null
                                    if (!abortedByMultiTouch) {
                                        if (movedEnough && s != null && e != null) {
                                            val dispLeft = minOf(s.x, e.x)
                                            val dispTop = minOf(s.y, e.y)
                                            val dispRight = maxOf(s.x, e.x)
                                            val dispBottom = maxOf(s.y, e.y)
                                            val dispCx = (dispLeft + dispRight) * 0.5f
                                            val dispCy = (dispTop + dispBottom) * 0.5f
                                            val halfW = (dispRight - dispLeft) * 0.5f
                                            val halfH = (dispBottom - dispTop) * 0.5f
                                            val (canonCx, canonCy) = rotatePointDisplayToCanonical(dispCx, dispCy, normRotation)
                                            onCreateWaveformState.value(
                                                (canonCx - halfW).coerceIn(0.01f, 0.99f),
                                                (canonCy - halfH).coerceIn(0.01f, 0.99f),
                                                (canonCx + halfW).coerceIn(0.01f, 0.99f),
                                                (canonCy + halfH).coerceIn(0.01f, 0.99f)
                                            )
                                        } else {
                                            val hit = findTopmostWaveformAt(
                                                waveforms = curWaveforms,
                                                liveEdit = null,
                                                px = down.position.x,
                                                py = down.position.y,
                                                pageW = pageW,
                                                pageH = pageH
                                            )?.first
                                            onSelectWaveformState.value(
                                                if (hit != null && curSelectedWaveformId == hit.id) null else hit
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        // Tap & click handling for READ, TEXT & PIN_NOTE modes
                        .pointerInput(toolMode, pageLayoutSize, normRotation) {
                            if (toolMode == ReaderToolMode.READ ||
                                toolMode == ReaderToolMode.PIN_NOTE ||
                                toolMode == ReaderToolMode.TEXT
                            ) {
                                detectTapGestures(
                                    onDoubleTap = { tapOffset ->
                                        if (toolMode == ReaderToolMode.READ && !isPlaceSnippetModeState.value) {
                                            val windowPos = pageLayoutCoordinates?.localToWindow(tapOffset)
                                            onDoubleTapZoomState.value(windowPos)
                                        }
                                    },
                                    onLongPress = { tapOffset ->
                                        if (toolMode == ReaderToolMode.READ &&
                                            !isPlaceSnippetModeState.value &&
                                            pageLayoutSize.width > 0 &&
                                            pageLayoutSize.height > 0
                                        ) {
                                            val nx = (tapOffset.x / pageLayoutSize.width).coerceIn(0f, 1f)
                                            val ny = (tapOffset.y / pageLayoutSize.height).coerceIn(0f, 1f)
                                            val hitMask = displayMasksState.value.lastOrNull { (_, disp) ->
                                                nx in disp.left..disp.right && ny in disp.top..disp.bottom
                                            }?.first
                                            if (hitMask != null) {
                                                onSelectMask(hitMask)
                                            }
                                        }
                                    },
                                    onTap = { tapOffset ->
                                        if (pageLayoutSize.width <= 0 || pageLayoutSize.height <= 0) return@detectTapGestures
                                        val nx = (tapOffset.x / pageLayoutSize.width).coerceIn(0f, 1f)
                                        val ny = (tapOffset.y / pageLayoutSize.height).coerceIn(0f, 1f)
                                        if (isPlaceSnippetModeState.value) {
                                            onPlaceSnippetAtState.value(nx, ny)
                                            return@detectTapGestures
                                        }
                                        when (toolMode) {
                                            ReaderToolMode.PIN_NOTE -> {
                                                val (cx, cy) = rotatePointDisplayToCanonical(nx, ny, normRotation)
                                                onTapPinLocation(cx, cy)
                                            }
                                            ReaderToolMode.TEXT -> {
                                                val pageW = pageLayoutSize.width.toFloat()
                                                val pageH = pageLayoutSize.height.toFloat()
                                                val hitSnippet = findTopmostSnippetAt(
                                                    snippets = displaySnippetsState.value,
                                                    liveEdit = null,
                                                    px = tapOffset.x,
                                                    py = tapOffset.y,
                                                    pageW = pageW,
                                                    pageH = pageH
                                                )
                                                if (hitSnippet != null) {
                                                    val local = pixelToSnippetLocal(
                                                        snippet = hitSnippet.second,
                                                        liveEdit = null,
                                                        px = tapOffset.x,
                                                        py = tapOffset.y,
                                                        pageW = pageW,
                                                        pageH = pageH
                                                    )
                                                    onTapTextLocation(local.x, local.y, hitSnippet.first.id)
                                                } else {
                                                    val (cx, cy) = rotatePointDisplayToCanonical(nx, ny, normRotation)
                                                    onTapTextLocation(cx, cy, null)
                                                }
                                            }
                                            else -> {
                                                val pageW = pageLayoutSize.width.toFloat()
                                                val pageH = pageLayoutSize.height.toFloat()
                                                val hitMask = displayMasksState.value.lastOrNull { (_, disp) ->
                                                    nx in disp.left..disp.right && ny in disp.top..disp.bottom
                                                }?.first
                                                if (hitMask != null) {
                                                    onToggleMaskOpacity(hitMask)
                                                    return@detectTapGestures
                                                }
                                                val hitShape = displayShapesState.value.lastOrNull { (_, disp) ->
                                                    isPointNearShape(
                                                        shape = disp,
                                                        nx = nx,
                                                        ny = ny,
                                                        pageW = pageW,
                                                        pageH = pageH
                                                    )
                                                }?.first
                                                if (hitShape != null) {
                                                    onSelectShape(
                                                        if (selectedShapeIdState.value == hitShape.id) null else hitShape
                                                    )
                                                    return@detectTapGestures
                                                }
                                                val hitFrontWaveform = findTopmostWaveformAt(
                                                    waveforms = displayWaveformsState.value.filter { it.first.zOrder >= 0 },
                                                    liveEdit = null,
                                                    px = tapOffset.x,
                                                    py = tapOffset.y,
                                                    pageW = pageW,
                                                    pageH = pageH
                                                )?.first
                                                if (hitFrontWaveform != null) {
                                                    onSelectWaveformState.value(
                                                        if (selectedWaveformIdState.value == hitFrontWaveform.id) null else hitFrontWaveform
                                                    )
                                                    return@detectTapGestures
                                                }
                                                val hitSnippetPair = findTopmostSnippetAt(
                                                    snippets = displaySnippetsState.value,
                                                    liveEdit = null,
                                                    px = tapOffset.x,
                                                    py = tapOffset.y,
                                                    pageW = pageW,
                                                    pageH = pageH
                                                )
                                                if (hitSnippetPair != null) {
                                                    val local = pixelToSnippetLocal(
                                                        snippet = hitSnippetPair.second,
                                                        liveEdit = null,
                                                        px = tapOffset.x,
                                                        py = tapOffset.y,
                                                        pageW = pageW,
                                                        pageH = pageH
                                                    )
                                                    val hitGroupedHl = snippetHighlightsByIdState.value[hitSnippetPair.first.id]
                                                        ?.lastOrNull { (_, h) ->
                                                            local.x in h.left..h.right && local.y in h.top..h.bottom
                                                        }?.first
                                                    if (hitGroupedHl != null) {
                                                        onSelectHighlight(hitGroupedHl)
                                                    } else {
                                                        onSelectSnippet(
                                                            if (selectedSnippetIdState.value == hitSnippetPair.first.id) null else hitSnippetPair.first
                                                        )
                                                    }
                                                    return@detectTapGestures
                                                }
                                                val hitBackWaveform = findTopmostWaveformAt(
                                                    waveforms = displayWaveformsState.value.filter { it.first.zOrder < 0 },
                                                    liveEdit = null,
                                                    px = tapOffset.x,
                                                    py = tapOffset.y,
                                                    pageW = pageW,
                                                    pageH = pageH
                                                )?.first
                                                if (hitBackWaveform != null) {
                                                    onSelectWaveformState.value(
                                                        if (selectedWaveformIdState.value == hitBackWaveform.id) null else hitBackWaveform
                                                    )
                                                    return@detectTapGestures
                                                }
                                                val hitHighlight = displayHighlightsState.value.lastOrNull { (_, disp) ->
                                                    nx in disp.left..disp.right && ny in disp.top..disp.bottom
                                                }?.first
                                                if (hitHighlight != null) {
                                                    onSelectHighlight(hitHighlight)
                                                } else if (selectedShapeIdState.value != null) {
                                                    onSelectShape(null)
                                                } else if (selectedSnippetIdState.value != null) {
                                                    onSelectSnippet(null)
                                                } else if (selectedWaveformIdState.value != null) {
                                                    onSelectWaveformState.value(null)
                                                } else if (selectedMaskIdState.value != null) {
                                                    onSelectMask(null)
                                                } else {
                                                    onToggleHud()
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        // Drag-to-highlight in HIGHLIGHT mode (Snap-to-Text on page, or grouped highlight on pasted snippet)
                        .pointerInput(toolMode, pageLayoutSize, normRotation) {
                            if (toolMode == ReaderToolMode.HIGHLIGHT) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    if (pageLayoutSize.width <= 0 || pageLayoutSize.height <= 0) return@awaitEachGesture
                                    val pageW = pageLayoutSize.width.toFloat()
                                    val pageH = pageLayoutSize.height.toFloat()
                                    val targetSnippet = findTopmostSnippetAt(
                                        snippets = displaySnippetsState.value,
                                        liveEdit = null,
                                        px = down.position.x,
                                        py = down.position.y,
                                        pageW = pageW,
                                        pageH = pageH
                                    )
                                    val start = Offset(
                                        x = (down.position.x / pageW).coerceIn(0f, 1f),
                                        y = (down.position.y / pageH).coerceIn(0f, 1f)
                                    )
                                    dragStartNorm = start
                                    dragCurrentNorm = start
                                    var movedEnough = false
                                    down.consume()

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        val nx = (change.position.x / pageW).coerceIn(0f, 1f)
                                        val ny = (change.position.y / pageH).coerceIn(0f, 1f)
                                        dragCurrentNorm = Offset(nx, ny)
                                        if (hypot(nx - start.x, ny - start.y) > 0.008f) {
                                            movedEnough = true
                                        }
                                        change.consume()
                                    }

                                    val s = dragStartNorm
                                    val e = dragCurrentNorm
                                    dragStartNorm = null
                                    dragCurrentNorm = null
                                    if (movedEnough && s != null && e != null) {
                                        if (targetSnippet != null) {
                                            val localStart = pixelToSnippetLocal(
                                                snippet = targetSnippet.second,
                                                liveEdit = null,
                                                px = s.x * pageW,
                                                py = s.y * pageH,
                                                pageW = pageW,
                                                pageH = pageH
                                            )
                                            val localEnd = pixelToSnippetLocal(
                                                snippet = targetSnippet.second,
                                                liveEdit = null,
                                                px = e.x * pageW,
                                                py = e.y * pageH,
                                                pageW = pageW,
                                                pageH = pageH
                                            )
                                            val l = minOf(localStart.x, localEnd.x)
                                            val t = minOf(localStart.y, localEnd.y)
                                            val r = maxOf(localStart.x, localEnd.x)
                                            val b = maxOf(localStart.y, localEnd.y)
                                            if (r - l >= 0.02f && b - t >= 0.02f) {
                                                onCreateHighlights(
                                                    listOf(SnappedTextRect(l, t, r, b)),
                                                    targetSnippet.first.id
                                                )
                                            }
                                        } else {
                                            val c1 = rotatePointDisplayToCanonical(s.x, s.y, normRotation)
                                            val c2 = rotatePointDisplayToCanonical(e.x, e.y, normRotation)
                                            val rawLeft = minOf(c1.first, c2.first)
                                            val rawTop = minOf(c1.second, c2.second)
                                            val rawRight = maxOf(c1.first, c2.first)
                                            val rawBottom = maxOf(c1.second, c2.second)
                                            val curWords = wordBoxesState.value
                                            val hitsWord = curWords.any { w ->
                                                w.right >= rawLeft && w.left <= rawRight &&
                                                    w.bottom >= rawTop && w.top <= rawBottom
                                            }
                                            if (hitsWord || (rawRight - rawLeft >= 0.02f && rawBottom - rawTop >= 0.012f)) {
                                                val snapped = snapSelectionToTextBoxes(
                                                    dragLeft = rawLeft,
                                                    dragTop = rawTop,
                                                    dragRight = rawRight,
                                                    dragBottom = rawBottom,
                                                    words = curWords
                                                )
                                                onCreateHighlights(snapped, null)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // Drag-to-mask (Snap-to-Text on release) or click/long-press existing Mask box in MASK mode
                        .pointerInput(toolMode, pageLayoutSize, normRotation) {
                            if (toolMode == ReaderToolMode.MASK) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    if (pageLayoutSize.width <= 0 || pageLayoutSize.height <= 0) return@awaitEachGesture
                                    val downTimeMs = System.currentTimeMillis()
                                    val start = Offset(
                                        x = (down.position.x / pageLayoutSize.width).coerceIn(0f, 1f),
                                        y = (down.position.y / pageLayoutSize.height).coerceIn(0f, 1f)
                                    )
                                    dragStartNorm = start
                                    dragCurrentNorm = start
                                    var movedEnough = false
                                    down.consume()

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        val nx = (change.position.x / pageLayoutSize.width).coerceIn(0f, 1f)
                                        val ny = (change.position.y / pageLayoutSize.height).coerceIn(0f, 1f)
                                        dragCurrentNorm = Offset(nx, ny)
                                        if (hypot(nx - start.x, ny - start.y) > 0.008f) {
                                            movedEnough = true
                                        }
                                        change.consume()
                                    }

                                    val s = dragStartNorm
                                    val e = dragCurrentNorm
                                    dragStartNorm = null
                                    dragCurrentNorm = null
                                    if (movedEnough && s != null && e != null) {
                                        val c1 = rotatePointDisplayToCanonical(s.x, s.y, normRotation)
                                        val c2 = rotatePointDisplayToCanonical(e.x, e.y, normRotation)
                                        val rawLeft = minOf(c1.first, c2.first)
                                        val rawTop = minOf(c1.second, c2.second)
                                        val rawRight = maxOf(c1.first, c2.first)
                                        val rawBottom = maxOf(c1.second, c2.second)
                                        val curWords = wordBoxesState.value
                                        val hitsWord = curWords.any { w ->
                                            w.right >= rawLeft && w.left <= rawRight &&
                                                w.bottom >= rawTop && w.top <= rawBottom
                                        }
                                        if (hitsWord || (rawRight - rawLeft >= 0.02f && rawBottom - rawTop >= 0.012f)) {
                                            val snapped = snapSelectionToTextBoxes(
                                                dragLeft = rawLeft,
                                                dragTop = rawTop,
                                                dragRight = rawRight,
                                                dragBottom = rawBottom,
                                                words = curWords
                                            )
                                            onCreateMasks(snapped)
                                        }
                                    } else {
                                        val hitMask = displayMasksState.value.lastOrNull { (_, disp) ->
                                            start.x in disp.left..disp.right && start.y in disp.top..disp.bottom
                                        }?.first
                                        if (hitMask != null) {
                                            val elapsedMs = System.currentTimeMillis() - downTimeMs
                                            onSelectMask(hitMask)
                                            if (elapsedMs < viewConfiguration.longPressTimeoutMillis) {
                                                onToggleMaskOpacity(hitMask)
                                            }
                                        } else if (selectedMaskIdState.value != null) {
                                            onSelectMask(null)
                                        }
                                    }
                                }
                            }
                        }
                        // Freehand Pen & Eraser (groups strokes with a pasted snippet if drawn on top of one)
                        .pointerInput(toolMode, pageLayoutSize, normRotation) {
                            if (toolMode == ReaderToolMode.PEN || toolMode == ReaderToolMode.ERASER) {
                                val eraserActive = toolMode == ReaderToolMode.ERASER
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    if (pageLayoutSize.width <= 0 || pageLayoutSize.height <= 0) return@awaitEachGesture
                                    down.consume()

                                    val pageW = pageLayoutSize.width.toFloat()
                                    val pageH = pageLayoutSize.height.toFloat()
                                    val invW = 1f / pageW
                                    val invH = 1f / pageH
                                    val startX = (down.position.x * invW).coerceIn(0f, 1f)
                                    val startY = (down.position.y * invH).coerceIn(0f, 1f)

                                    if (eraserActive) {
                                        val erasedIds = mutableSetOf<Long>()
                                        fun eraseAt(px: Float, py: Float) {
                                            val nx = (px * invW).coerceIn(0f, 1f)
                                            val ny = (py * invH).coerceIn(0f, 1f)
                                            pagePenStrokesState.value.forEach { item ->
                                                if (item.canonical.id !in erasedIds && isPointNearStroke(item.points, nx, ny)) {
                                                    erasedIds.add(item.canonical.id)
                                                    onErasePenStroke(item.canonical)
                                                }
                                            }
                                            displaySnippetsState.value.forEach { (canonSnip, dispSnip) ->
                                                val grouped = snippetPenStrokesByIdState.value[canonSnip.id].orEmpty()
                                                if (grouped.isNotEmpty()) {
                                                    val local = pixelToSnippetLocalUnclamped(dispSnip, null, px, py, pageW, pageH)
                                                    if (local.x in -0.08f..1.08f && local.y in -0.08f..1.08f) {
                                                        grouped.forEach { item ->
                                                            if (item.canonical.id !in erasedIds && isPointNearStroke(item.points, local.x, local.y, 0.055f)) {
                                                                erasedIds.add(item.canonical.id)
                                                                onErasePenStroke(item.canonical)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        eraseAt(down.position.x, down.position.y)
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) break
                                            val historical = change.historical
                                            for (i in 0 until historical.size) {
                                                val hp = historical[i].position
                                                eraseAt(hp.x, hp.y)
                                            }
                                            eraseAt(change.position.x, change.position.y)
                                            change.consume()
                                        }
                                    } else {
                                        val targetSnippet = findTopmostSnippetAt(
                                            snippets = displaySnippetsState.value,
                                            liveEdit = null,
                                            px = down.position.x,
                                            py = down.position.y,
                                            pageW = pageW,
                                            pageH = pageH
                                        )
                                        livePenPoints.clear()
                                        livePenPoints.add(startX to startY)
                                        var smoothX = startX
                                        var smoothY = startY
                                        var lastRawX = startX
                                        var lastRawY = startY
                                        livePenDrawTick++

                                        fun appendPenSample(rawX: Float, rawY: Float): Boolean {
                                            lastRawX = rawX
                                            lastRawY = rawY
                                            smoothX = smoothX * 0.28f + rawX * 0.72f
                                            smoothY = smoothY * 0.28f + rawY * 0.72f
                                            val last = livePenPoints.last()
                                            val dx = smoothX - last.first
                                            val dy = smoothY - last.second
                                            if (dx * dx + dy * dy >= 0.0016f * 0.0016f) {
                                                livePenPoints.add(smoothX to smoothY)
                                                return true
                                            }
                                            return false
                                        }

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) break

                                            var added = false
                                            val historical = change.historical
                                            for (i in 0 until historical.size) {
                                                val hp = historical[i].position
                                                if (appendPenSample((hp.x * invW).coerceIn(0f, 1f), (hp.y * invH).coerceIn(0f, 1f))) {
                                                    added = true
                                                }
                                            }
                                            val nx = (change.position.x * invW).coerceIn(0f, 1f)
                                            val ny = (change.position.y * invH).coerceIn(0f, 1f)
                                            if (appendPenSample(nx, ny)) {
                                                added = true
                                            }
                                            if (added) {
                                                livePenDrawTick++
                                            }
                                            change.consume()
                                        }

                                        val lastPt = livePenPoints.lastOrNull()
                                        if (lastPt != null && (abs(lastRawX - lastPt.first) > 0.0005f || abs(lastRawY - lastPt.second) > 0.0005f)) {
                                            livePenPoints.add(lastRawX to lastRawY)
                                        } else if (livePenPoints.size == 1) {
                                            livePenPoints.add(
                                                (startX + 0.0006f).coerceIn(0f, 1f) to
                                                    (startY + 0.0006f).coerceIn(0f, 1f)
                                            )
                                        }

                                        val finalized = if (livePenPoints.size >= 2) {
                                            if (targetSnippet != null) {
                                                livePenPoints.map { (px, py) ->
                                                    val local = pixelToSnippetLocal(
                                                        snippet = targetSnippet.second,
                                                        liveEdit = null,
                                                        px = px * pageW,
                                                        py = py * pageH,
                                                        pageW = pageW,
                                                        pageH = pageH
                                                    )
                                                    local.x to local.y
                                                }
                                            } else {
                                                livePenPoints.map { (px, py) ->
                                                    rotatePointDisplayToCanonical(px, py, normRotation)
                                                }
                                            }
                                        } else {
                                            emptyList()
                                        }
                                        livePenPoints.clear()
                                        livePenDrawTick++
                                        if (finalized.size >= 2) {
                                            onCreatePenStroke(finalized, targetSnippet?.first?.id)
                                        }
                                    }
                                }
                            }
                        }
                        .testTag("pdf_page_canvas_$pageIndex")
                ) {
                    when (bitmapState) {
                        is PageBitmapState.Ready -> {
                            Image(
                                bitmap = bitmapState.imageBitmap,
                                contentDescription = "Page ${pageIndex + 1}",
                                contentScale = ContentScale.FillBounds,
                                colorFilter = pageColorFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        is PageBitmapState.BlankPage -> {
                            val paperColor = remember(bitmapState.backgroundColorArgb, themeMode) {
                                applyReaderPaperTint(bitmapState.backgroundColorArgb, themeMode)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(paperColor)
                            )
                        }
                        else -> Unit
                    }

                    // Subtle badge on empty blank pages so the user sees it is an added blank sheet
                    val isEmptyBlankPage = bitmapState is PageBitmapState.BlankPage &&
                        highlights.isEmpty() &&
                        masks.isEmpty() &&
                        shapes.isEmpty() &&
                        penStrokes.isEmpty() &&
                        textNotes.isEmpty() &&
                        notes.isEmpty() &&
                        snippedImages.isEmpty() &&
                        waveforms.isEmpty()

                    if (isEmptyBlankPage) {
                        Surface(
                            color = palette.hudScrim.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .border(0.5.dp, palette.hairline, RoundedCornerShape(8.dp))
                                .testTag("blank_page_badge_$pageIndex")
                        ) {
                            Text(
                                text = stringResource(R.string.blank_page_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Static committed annotations layer (isolated from 60fps drag/resize/rotate & live pen strokes)
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val minDim = min(size.width, size.height)
                                val highlightSelectedStroke = Stroke(width = 2.5.dp.toPx())
                                val highlightNoteDotRadius = 4.dp.toPx()
                                val maskDashedStroke = Stroke(width = 1.dp.toPx(), pathEffect = maskDashEffect)
                                val maskSelectedStroke = Stroke(width = 2.dp.toPx())
                                val snippetBorderStroke = Stroke(width = 1.dp.toPx())
                                val snippetShadowOffset = Offset(2.dp.toPx(), 3.dp.toPx())

                                onDrawBehind {
                                    val axisColor = palette.inkMuted.copy(alpha = 0.65f)

                                    // 0. Back-layered Waveforms (zOrder < 0 — memoized series, skips item currently on active drag layer)
                                    memoizedWaveforms.forEach { (canonical, dispWf, memoSeries) ->
                                        if (canonical.zOrder < 0 && canonical.id != activeEditWaveformId) {
                                            val wLeft = dispWf.left * size.width
                                            val wTop = dispWf.top * size.height
                                            val wRight = dispWf.right * size.width
                                            val wBottom = dispWf.bottom * size.height
                                            drawMemoizedWaveformAxisVector(
                                                memoizedSeries = memoSeries,
                                                showAxes = canonical.showAxes,
                                                axisColor = axisColor,
                                                left = wLeft,
                                                top = wTop,
                                                width = (wRight - wLeft).coerceAtLeast(8f),
                                                height = (wBottom - wTop).coerceAtLeast(8f),
                                                strokePxForSeries = { s -> (s.strokeWidthNorm * minDim).coerceIn(1.5f, 18f) },
                                                rotationDegrees = dispWf.rotationDegrees,
                                                scratchPath = waveformScratchPath
                                            )
                                        }
                                    }

                                    // 1. Page-level Saved Highlights
                                    pageHighlights.forEach { (_, h) ->
                                        val hColor = HighlightColor.fromKey(h.colorKey)
                                        val fill = if (palette.isDark) hColor.fillDark else hColor.fillSepia
                                        val stroke = if (palette.isDark) hColor.strokeDark else hColor.strokeSepia
                                        val left = h.left * size.width
                                        val top = h.top * size.height
                                        val rectW = (h.right - h.left) * size.width
                                        val rectH = (h.bottom - h.top) * size.height
                                        drawRect(
                                            color = fill,
                                            topLeft = Offset(left, top),
                                            size = Size(rectW, rectH)
                                        )
                                        if (h.id == selectedHighlightId) {
                                            drawRect(
                                                color = stroke,
                                                topLeft = Offset(left, top),
                                                size = Size(rectW, rectH),
                                                style = highlightSelectedStroke
                                            )
                                        }
                                        if (h.note.isNotBlank()) {
                                            drawCircle(
                                                color = stroke,
                                                radius = highlightNoteDotRadius,
                                                center = Offset(
                                                    x = (left + rectW - highlightNoteDotRadius).coerceAtLeast(left),
                                                    y = (top + highlightNoteDotRadius).coerceAtMost(top + rectH)
                                                )
                                            )
                                        }
                                    }

                                    // 2. Pasted PDF Snipped Images + Grouped Highlights & Pen Strokes (skips actively dragged snippet)
                                    displaySnippets.forEach { (canonical, dispSnippet) ->
                                        if (canonical.id == activeEditSnippetId) return@forEach
                                        val sLeft = dispSnippet.left * size.width
                                        val sTop = dispSnippet.top * size.height
                                        val sRight = dispSnippet.right * size.width
                                        val sBottom = dispSnippet.bottom * size.height
                                        val sW = (sRight - sLeft).coerceAtLeast(8f)
                                        val sH = (sBottom - sTop).coerceAtLeast(8f)
                                        val sRot = dispSnippet.rotationDegrees
                                        val sPivot = Offset((sLeft + sRight) * 0.5f, (sTop + sBottom) * 0.5f)
                                        val img = resolvedSnippetImages[canonical.imagePath]
                                            ?: getCachedSnippetImage(canonical.imagePath)

                                        val drawSnippetContent: DrawScope.() -> Unit = {
                                            drawRect(
                                                color = Color.Black.copy(alpha = if (palette.isDark) 0.32f else 0.14f),
                                                topLeft = Offset(sLeft + snippetShadowOffset.x, sTop + snippetShadowOffset.y),
                                                size = Size(sW, sH)
                                            )
                                            if (img != null) {
                                                drawImage(
                                                    image = img,
                                                    dstOffset = IntOffset(sLeft.roundToInt(), sTop.roundToInt()),
                                                    dstSize = IntSize(sW.roundToInt().coerceAtLeast(1), sH.roundToInt().coerceAtLeast(1)),
                                                    filterQuality = FilterQuality.Medium
                                                )
                                            } else {
                                                drawRect(
                                                    color = palette.card,
                                                    topLeft = Offset(sLeft, sTop),
                                                    size = Size(sW, sH)
                                                )
                                            }
                                            drawRect(
                                                color = palette.hairline.copy(alpha = 0.9f),
                                                topLeft = Offset(sLeft, sTop),
                                                size = Size(sW, sH),
                                                style = snippetBorderStroke
                                            )

                                            snippetHighlightsById[canonical.id].orEmpty().forEach { (_, gh) ->
                                                val hColor = HighlightColor.fromKey(gh.colorKey)
                                                val fill = if (palette.isDark) hColor.fillDark else hColor.fillSepia
                                                val stroke = if (palette.isDark) hColor.strokeDark else hColor.strokeSepia
                                                val hlLeft = sLeft + gh.left * sW
                                                val hlTop = sTop + gh.top * sH
                                                val hlW = (gh.right - gh.left) * sW
                                                val hlH = (gh.bottom - gh.top) * sH
                                                drawRect(
                                                    color = fill,
                                                    topLeft = Offset(hlLeft, hlTop),
                                                    size = Size(hlW, hlH)
                                                )
                                                if (gh.id == selectedHighlightId) {
                                                    drawRect(
                                                        color = stroke,
                                                        topLeft = Offset(hlLeft, hlTop),
                                                        size = Size(hlW, hlH),
                                                        style = highlightSelectedStroke
                                                    )
                                                }
                                            }

                                            val snipMinDim = min(sW, sH)
                                            snippetPenStrokesById[canonical.id].orEmpty().forEach { strokeItem ->
                                                if (strokeItem.points.size >= 2) {
                                                    val strokePx = (strokeItem.strokeWidthNorm * snipMinDim).coerceIn(1.2f, 20f)
                                                    buildSmoothInkPathInRect(
                                                        path = staticPenScratchPath,
                                                        points = strokeItem.points,
                                                        left = sLeft,
                                                        top = sTop,
                                                        width = sW,
                                                        height = sH
                                                    )
                                                    drawPath(
                                                        path = staticPenScratchPath,
                                                        color = strokeItem.color,
                                                        style = Stroke(
                                                            width = strokePx,
                                                            cap = StrokeCap.Round,
                                                            join = StrokeJoin.Round
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        if (abs(sRot) > 0.01f) {
                                            rotate(degrees = sRot, pivot = sPivot, block = drawSnippetContent)
                                        } else {
                                            drawSnippetContent()
                                        }
                                    }

                                    // 3. Saved Shapes (skips shape currently on active drag layer)
                                    displayShapes.forEach { (canonical, dispShape) ->
                                        if (canonical.id == activeEditShapeId) return@forEach
                                        val sx = dispShape.startX * size.width
                                        val sy = dispShape.startY * size.height
                                        val ex = dispShape.endX * size.width
                                        val ey = dispShape.endY * size.height
                                        val sType = ShapeType.fromKey(canonical.shapeType)
                                        val sColor = PenColor.fromKey(canonical.colorKey).color
                                        val strokePx = (canonical.strokeWidthNorm * minDim).coerceIn(2f, 18f)

                                        drawGeometricShape(
                                            shapeType = sType,
                                            start = Offset(sx, sy),
                                            end = Offset(ex, ey),
                                            color = sColor,
                                            strokeWidthPx = strokePx,
                                            scratchPath = shapeScratchPath,
                                            rotationDegrees = dispShape.rotationDegrees
                                        )
                                    }

                                    // 4. Front-layered Waveforms (zOrder >= 0 — memoized series, skips item currently on active drag layer)
                                    memoizedWaveforms.forEach { (canonical, dispWf, memoSeries) ->
                                        if (canonical.zOrder >= 0 && canonical.id != activeEditWaveformId) {
                                            val wLeft = dispWf.left * size.width
                                            val wTop = dispWf.top * size.height
                                            val wRight = dispWf.right * size.width
                                            val wBottom = dispWf.bottom * size.height
                                            drawMemoizedWaveformAxisVector(
                                                memoizedSeries = memoSeries,
                                                showAxes = canonical.showAxes,
                                                axisColor = axisColor,
                                                left = wLeft,
                                                top = wTop,
                                                width = (wRight - wLeft).coerceAtLeast(8f),
                                                height = (wBottom - wTop).coerceAtLeast(8f),
                                                strokePxForSeries = { s -> (s.strokeWidthNorm * minDim).coerceIn(1.5f, 18f) },
                                                rotationDegrees = dispWf.rotationDegrees,
                                                scratchPath = waveformScratchPath
                                            )
                                        }
                                    }

                                    // 5. Page-level Saved Pen Strokes (pre-built cached Paths — never redrawn during live pen stroke)
                                    if (cachedPenDraws.isNotEmpty()) {
                                        cachedPenDraws.forEach { cached ->
                                            drawPath(
                                                path = cached.path,
                                                color = cached.color,
                                                style = cached.stroke
                                            )
                                        }
                                    } else {
                                        pagePenStrokes.forEach { item ->
                                            if (item.points.size >= 2) {
                                                val strokePx = (item.strokeWidthNorm * minDim).coerceIn(1.5f, 24f)
                                                drawPenPath(item.points, item.color, strokePx, staticPenScratchPath)
                                            }
                                        }
                                    }

                                    // 6. Saved Mask Boxes (100% opaque dark grey when covered, 0% opacity when revealed)
                                    displayMasks.forEach { (canonical, dispMask) ->
                                        val left = dispMask.left * size.width
                                        val top = dispMask.top * size.height
                                        val rectSize = Size(
                                            (dispMask.right - dispMask.left) * size.width,
                                            (dispMask.bottom - dispMask.top) * size.height
                                        )
                                        if (!dispMask.isRevealed) {
                                            drawRect(
                                                color = MaskOpaqueDarkGrey,
                                                alpha = 1f,
                                                topLeft = Offset(left, top),
                                                size = rectSize
                                            )
                                        } else {
                                            drawRect(
                                                color = MaskOpaqueDarkGrey.copy(alpha = 0.35f),
                                                topLeft = Offset(left, top),
                                                size = rectSize,
                                                style = maskDashedStroke
                                            )
                                        }
                                        if (canonical.id == selectedMaskId) {
                                            drawRect(
                                                color = palette.accent,
                                                topLeft = Offset(left, top),
                                                size = rectSize,
                                                style = maskSelectedStroke
                                            )
                                        }
                                    }
                                }
                            }
                    )

                    // Isolated high-frequency active transform, selection chrome, live ink & drag-preview top layer
                    // (Invalidates ONLY this lightweight top Canvas draw phase during 60fps drags & pen strokes)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val minDim = min(size.width, size.height)
                        val axisColor = palette.inkMuted.copy(alpha = 0.65f)
                        val handleRadius = 7.dp.toPx()
                        val rotateStemLengthPx = 28.dp.toPx()
                        val snippetRotateStemPx = 30.dp.toPx()
                        val handleOutlineStroke = Stroke(width = 2.5.dp.toPx())
                        val handleDashedStroke = Stroke(width = 1.5.dp.toPx(), pathEffect = handleDashEffect)
                        val snippetBorderStroke = Stroke(width = 1.dp.toPx())
                        val snippetShadowOffset = Offset(2.dp.toPx(), 3.dp.toPx())
                        val highlightSelectedStroke = Stroke(width = 2.5.dp.toPx())

                        // A. Actively dragged/resized/rotated Snipped Image + grouped highlights & strokes
                        val activeSnipEdit = liveSnippetEdit
                        if (activeSnipEdit != null) {
                            val activePair = displaySnippets.firstOrNull { it.first.id == activeSnipEdit.snippetId }
                            if (activePair != null) {
                                val canonical = activePair.first
                                val sLeft = activeSnipEdit.left * size.width
                                val sTop = activeSnipEdit.top * size.height
                                val sRight = activeSnipEdit.right * size.width
                                val sBottom = activeSnipEdit.bottom * size.height
                                val sW = (sRight - sLeft).coerceAtLeast(8f)
                                val sH = (sBottom - sTop).coerceAtLeast(8f)
                                val sRot = activeSnipEdit.rotationDegrees
                                val sPivot = Offset((sLeft + sRight) * 0.5f, (sTop + sBottom) * 0.5f)
                                val img = resolvedSnippetImages[canonical.imagePath]
                                    ?: getCachedSnippetImage(canonical.imagePath)

                                val drawActiveSnippet: DrawScope.() -> Unit = {
                                    drawRect(
                                        color = Color.Black.copy(alpha = if (palette.isDark) 0.34f else 0.16f),
                                        topLeft = Offset(sLeft + snippetShadowOffset.x, sTop + snippetShadowOffset.y),
                                        size = Size(sW, sH)
                                    )
                                    if (img != null) {
                                        drawImage(
                                            image = img,
                                            dstOffset = IntOffset(sLeft.roundToInt(), sTop.roundToInt()),
                                            dstSize = IntSize(sW.roundToInt().coerceAtLeast(1), sH.roundToInt().coerceAtLeast(1)),
                                            filterQuality = FilterQuality.Medium
                                        )
                                    } else {
                                        drawRect(color = palette.card, topLeft = Offset(sLeft, sTop), size = Size(sW, sH))
                                    }
                                    drawRect(
                                        color = palette.hairline.copy(alpha = 0.9f),
                                        topLeft = Offset(sLeft, sTop),
                                        size = Size(sW, sH),
                                        style = snippetBorderStroke
                                    )
                                    snippetHighlightsById[canonical.id].orEmpty().forEach { (_, gh) ->
                                        val hColor = HighlightColor.fromKey(gh.colorKey)
                                        val fill = if (palette.isDark) hColor.fillDark else hColor.fillSepia
                                        val stroke = if (palette.isDark) hColor.strokeDark else hColor.strokeSepia
                                        val hlLeft = sLeft + gh.left * sW
                                        val hlTop = sTop + gh.top * sH
                                        val hlW = (gh.right - gh.left) * sW
                                        val hlH = (gh.bottom - gh.top) * sH
                                        drawRect(color = fill, topLeft = Offset(hlLeft, hlTop), size = Size(hlW, hlH))
                                        if (gh.id == selectedHighlightId) {
                                            drawRect(color = stroke, topLeft = Offset(hlLeft, hlTop), size = Size(hlW, hlH), style = highlightSelectedStroke)
                                        }
                                    }
                                    val snipMinDim = min(sW, sH)
                                    snippetPenStrokesById[canonical.id].orEmpty().forEach { strokeItem ->
                                        if (strokeItem.points.size >= 2) {
                                            val strokePx = (strokeItem.strokeWidthNorm * snipMinDim).coerceIn(1.2f, 20f)
                                            buildSmoothInkPathInRect(
                                                path = activeEditScratchPath,
                                                points = strokeItem.points,
                                                left = sLeft,
                                                top = sTop,
                                                width = sW,
                                                height = sH
                                            )
                                            drawPath(
                                                path = activeEditScratchPath,
                                                color = strokeItem.color,
                                                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                        }
                                    }
                                }
                                if (abs(sRot) > 0.01f) {
                                    rotate(degrees = sRot, pivot = sPivot, block = drawActiveSnippet)
                                } else {
                                    drawActiveSnippet()
                                }
                            }
                        }

                        // B. Actively dragged/resized/rotated Shape
                        val activeShEdit = liveShapeEdit
                        if (activeShEdit != null) {
                            val activePair = displayShapes.firstOrNull { it.first.id == activeShEdit.shapeId }
                            if (activePair != null) {
                                val canonical = activePair.first
                                drawGeometricShape(
                                    shapeType = ShapeType.fromKey(canonical.shapeType),
                                    start = Offset(activeShEdit.startX * size.width, activeShEdit.startY * size.height),
                                    end = Offset(activeShEdit.endX * size.width, activeShEdit.endY * size.height),
                                    color = PenColor.fromKey(canonical.colorKey).color,
                                    strokeWidthPx = (canonical.strokeWidthNorm * minDim).coerceIn(2f, 18f),
                                    scratchPath = activeEditScratchPath,
                                    rotationDegrees = activeShEdit.rotationDegrees
                                )
                            }
                        }

                        // C. Actively dragged/resized/rotated Waveform (uses memoized points — zero trig recomputation)
                        val activeWfEdit = liveWaveformEdit
                        if (activeWfEdit != null) {
                            val activeTriple = memoizedWaveforms.firstOrNull { it.first.id == activeWfEdit.waveformId }
                            if (activeTriple != null) {
                                val canonical = activeTriple.first
                                val wLeft = activeWfEdit.left * size.width
                                val wTop = activeWfEdit.top * size.height
                                val wRight = activeWfEdit.right * size.width
                                val wBottom = activeWfEdit.bottom * size.height
                                drawMemoizedWaveformAxisVector(
                                    memoizedSeries = activeTriple.third,
                                    showAxes = canonical.showAxes,
                                    axisColor = axisColor,
                                    left = wLeft,
                                    top = wTop,
                                    width = (wRight - wLeft).coerceAtLeast(8f),
                                    height = (wBottom - wTop).coerceAtLeast(8f),
                                    strokePxForSeries = { s -> (s.strokeWidthNorm * minDim).coerceIn(1.5f, 18f) },
                                    rotationDegrees = activeWfEdit.rotationDegrees,
                                    scratchPath = activeEditScratchPath
                                )
                            }
                        }

                        // D. Selection Handles for Selected Shape, Snippet & Waveform
                        if (selectedShapeId != null) {
                            val selectedPair = displayShapes.firstOrNull { it.first.id == selectedShapeId }
                            if (selectedPair != null) {
                                val edit = activeShEdit?.takeIf { it.shapeId == selectedShapeId }
                                drawShapeSelectionHandles(
                                    shapeType = ShapeType.fromKey(selectedPair.first.shapeType),
                                    start = Offset((edit?.startX ?: selectedPair.second.startX) * size.width, (edit?.startY ?: selectedPair.second.startY) * size.height),
                                    end = Offset((edit?.endX ?: selectedPair.second.endX) * size.width, (edit?.endY ?: selectedPair.second.endY) * size.height),
                                    rotationDegrees = edit?.rotationDegrees ?: selectedPair.second.rotationDegrees,
                                    accentColor = palette.accent,
                                    fillColor = palette.canvas,
                                    handleRadius = handleRadius,
                                    rotateStemLengthPx = rotateStemLengthPx,
                                    outlineStroke = handleOutlineStroke,
                                    dashedStroke = handleDashedStroke
                                )
                            }
                        }

                        if (selectedSnippetId != null) {
                            val selectedPair = displaySnippets.firstOrNull { it.first.id == selectedSnippetId }
                            if (selectedPair != null) {
                                val edit = activeSnipEdit?.takeIf { it.snippetId == selectedSnippetId }
                                drawSnippetSelectionHandles(
                                    left = (edit?.left ?: selectedPair.second.left) * size.width,
                                    top = (edit?.top ?: selectedPair.second.top) * size.height,
                                    right = (edit?.right ?: selectedPair.second.right) * size.width,
                                    bottom = (edit?.bottom ?: selectedPair.second.bottom) * size.height,
                                    rotationDegrees = edit?.rotationDegrees ?: selectedPair.second.rotationDegrees,
                                    accentColor = palette.accent,
                                    fillColor = palette.canvas,
                                    handleRadius = handleRadius,
                                    rotateStemLengthPx = snippetRotateStemPx,
                                    outlineStroke = handleOutlineStroke,
                                    dashedStroke = handleDashedStroke
                                )
                            }
                        }

                        if (selectedWaveformId != null) {
                            val selectedPair = displayWaveforms.firstOrNull { it.first.id == selectedWaveformId }
                            if (selectedPair != null) {
                                val edit = activeWfEdit?.takeIf { it.waveformId == selectedWaveformId }
                                val wLeft = (edit?.left ?: selectedPair.second.left) * size.width
                                val wTop = (edit?.top ?: selectedPair.second.top) * size.height
                                val wRight = (edit?.right ?: selectedPair.second.right) * size.width
                                val wBottom = (edit?.bottom ?: selectedPair.second.bottom) * size.height
                                drawWaveformSelectionChrome(
                                    left = wLeft,
                                    top = wTop,
                                    width = (wRight - wLeft).coerceAtLeast(8f),
                                    height = (wBottom - wTop).coerceAtLeast(8f),
                                    rotationDegrees = edit?.rotationDegrees ?: selectedPair.second.rotationDegrees,
                                    accentColor = palette.accent,
                                    surfaceColor = palette.canvas,
                                    handleRadius = handleRadius,
                                    rotateStemLengthPx = snippetRotateStemPx,
                                    dashedStroke = handleDashedStroke,
                                    outlineStroke = handleOutlineStroke
                                )
                            }
                        }

                        // E. Live Pen Stroke (isolated on top layer — zero redraw of static committed strokes)
                        if (toolMode == ReaderToolMode.PEN && livePenDrawTick > 0 && livePenPoints.size >= 2) {
                            val strokePx = (activePenSize.normalizedWidth * minDim).coerceIn(1.5f, 24f)
                            drawPenPath(livePenPoints, activePenColor.color, strokePx, livePenScratchPath)
                        }

                        // Live Highlight, Mask, Snip, or Shape Creation Preview
                        val ds = dragStartNorm
                        val de = dragCurrentNorm
                        if (ds != null && de != null) {
                            if (toolMode == ReaderToolMode.SNIP) {
                                val left = minOf(ds.x, de.x) * size.width
                                val top = minOf(ds.y, de.y) * size.height
                                val right = maxOf(ds.x, de.x) * size.width
                                val bottom = maxOf(ds.y, de.y) * size.height
                                val cropW = (right - left).coerceAtLeast(1f)
                                val cropH = (bottom - top).coerceAtLeast(1f)
                                val scrim = Color.Black.copy(alpha = 0.28f)
                                // Dim surrounding region so the exact captured area stands out
                                if (top > 0f) {
                                    drawRect(color = scrim, topLeft = Offset.Zero, size = Size(size.width, top))
                                }
                                if (bottom < size.height) {
                                    drawRect(color = scrim, topLeft = Offset(0f, bottom), size = Size(size.width, size.height - bottom))
                                }
                                if (left > 0f) {
                                    drawRect(color = scrim, topLeft = Offset(0f, top), size = Size(left, cropH))
                                }
                                if (right < size.width) {
                                    drawRect(color = scrim, topLeft = Offset(right, top), size = Size(size.width - right, cropH))
                                }
                                // Crisp crop frame + L-shaped corner brackets
                                drawRect(
                                    color = palette.accent,
                                    topLeft = Offset(left, top),
                                    size = Size(cropW, cropH),
                                    style = Stroke(width = 1.6.dp.toPx(), pathEffect = handleDashEffect)
                                )
                                val bracketLen = min(14.dp.toPx(), min(cropW, cropH) * 0.4f)
                                val bracketStroke = 3.dp.toPx()
                                // TL
                                drawLine(palette.accent, Offset(left, top), Offset(left + bracketLen, top), bracketStroke, StrokeCap.Round)
                                drawLine(palette.accent, Offset(left, top), Offset(left, top + bracketLen), bracketStroke, StrokeCap.Round)
                                // TR
                                drawLine(palette.accent, Offset(right, top), Offset(right - bracketLen, top), bracketStroke, StrokeCap.Round)
                                drawLine(palette.accent, Offset(right, top), Offset(right, top + bracketLen), bracketStroke, StrokeCap.Round)
                                // BL
                                drawLine(palette.accent, Offset(left, bottom), Offset(left + bracketLen, bottom), bracketStroke, StrokeCap.Round)
                                drawLine(palette.accent, Offset(left, bottom), Offset(left, bottom - bracketLen), bracketStroke, StrokeCap.Round)
                                // BR
                                drawLine(palette.accent, Offset(right, bottom), Offset(right - bracketLen, bottom), bracketStroke, StrokeCap.Round)
                                drawLine(palette.accent, Offset(right, bottom), Offset(right, bottom - bracketLen), bracketStroke, StrokeCap.Round)
                            } else if (toolMode == ReaderToolMode.HIGHLIGHT) {
                                val left = minOf(ds.x, de.x) * size.width
                                val top = minOf(ds.y, de.y) * size.height
                                val right = maxOf(ds.x, de.x) * size.width
                                val bottom = maxOf(ds.y, de.y) * size.height
                                val stroke = if (palette.isDark) activeHighlightColor.strokeDark else activeHighlightColor.strokeSepia
                                // Faint temporary selection box during drag before snapping on release
                                drawRect(
                                    color = stroke.copy(alpha = 0.16f),
                                    topLeft = Offset(left, top),
                                    size = Size(right - left, bottom - top)
                                )
                                drawRect(
                                    color = stroke.copy(alpha = 0.55f),
                                    topLeft = Offset(left, top),
                                    size = Size(right - left, bottom - top),
                                    style = Stroke(width = 1.2.dp.toPx())
                                )
                            } else if (toolMode == ReaderToolMode.MASK) {
                                val left = minOf(ds.x, de.x) * size.width
                                val top = minOf(ds.y, de.y) * size.height
                                val right = maxOf(ds.x, de.x) * size.width
                                val bottom = maxOf(ds.y, de.y) * size.height
                                // Faint temporary selection box during drag so underlying words stay visible
                                drawRect(
                                    color = MaskOpaqueDarkGrey.copy(alpha = 0.20f),
                                    topLeft = Offset(left, top),
                                    size = Size(right - left, bottom - top)
                                )
                                drawRect(
                                    color = palette.accent.copy(alpha = 0.65f),
                                    topLeft = Offset(left, top),
                                    size = Size(right - left, bottom - top),
                                    style = Stroke(width = 1.2.dp.toPx())
                                )
                            } else if (toolMode == ReaderToolMode.SHAPE) {
                                drawGeometricShape(
                                    shapeType = activeShapeType,
                                    start = Offset(ds.x * size.width, ds.y * size.height),
                                    end = Offset(de.x * size.width, de.y * size.height),
                                    color = activeShapeColor.color,
                                    strokeWidthPx = (0.0045f * minDim).coerceIn(2f, 18f),
                                    scratchPath = shapeScratchPath
                                )
                            } else if (toolMode == ReaderToolMode.WAVEFORM) {
                                val left = minOf(ds.x, de.x) * size.width
                                val top = minOf(ds.y, de.y) * size.height
                                val right = maxOf(ds.x, de.x) * size.width
                                val bottom = maxOf(ds.y, de.y) * size.height
                                val boxW = (right - left).coerceAtLeast(4f)
                                val boxH = (bottom - top).coerceAtLeast(4f)
                                drawRect(
                                    color = palette.accent.copy(alpha = 0.08f),
                                    topLeft = Offset(left, top),
                                    size = Size(boxW, boxH)
                                )
                                drawRect(
                                    color = palette.accent.copy(alpha = 0.7f),
                                    topLeft = Offset(left, top),
                                    size = Size(boxW, boxH),
                                    style = Stroke(width = 1.2.dp.toPx(), pathEffect = handleDashEffect)
                                )
                                drawWaveformVector(
                                    type = activeWaveformType,
                                    cycles = activeWaveformCycles,
                                    phaseDegrees = activeWaveformPhaseDegrees,
                                    amplitude = activeWaveformAmplitude,
                                    color = activeWaveformColor.color,
                                    strokeWidthPx = (activeWaveformStrokeSize.normalizedWidth * minDim).coerceIn(1.5f, 18f),
                                    lineStyle = activeWaveformLineStyle,
                                    showAxes = activeWaveformShowAxes,
                                    axisColor = palette.inkMuted.copy(alpha = 0.65f),
                                    left = left,
                                    top = top,
                                    width = boxW,
                                    height = boxH,
                                    scratchPath = waveformScratchPath
                                )
                            }
                        }
                    }

                    // Grouped Text Notes attached to pasted snippets (GPU graphicsLayer transform — zero recomposition during 60fps drag/resize/rotate)
                    if (pageLayoutSize.width > 0 && pageLayoutSize.height > 0 && snippetTextNotesById.isNotEmpty()) {
                        displaySnippets.forEach { (canonicalSnippet, dispSnippet) ->
                            val groupedNotes = snippetTextNotesById[canonicalSnippet.id].orEmpty()
                            if (groupedNotes.isNotEmpty()) {
                                val baseLeftPx = dispSnippet.left * pageLayoutSize.width
                                val baseTopPx = dispSnippet.top * pageLayoutSize.height
                                val sWidthPx = ((dispSnippet.right - dispSnippet.left) * pageLayoutSize.width).coerceAtLeast(24f)
                                val sHeightPx = ((dispSnippet.bottom - dispSnippet.top) * pageLayoutSize.height).coerceAtLeast(24f)
                                val baseCx = baseLeftPx + sWidthPx * 0.5f
                                val baseCy = baseTopPx + sHeightPx * 0.5f
                                val sWidthDp = with(density) { sWidthPx.toDp() }
                                val sHeightDp = with(density) { sHeightPx.toDp() }

                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(baseLeftPx.roundToInt(), baseTopPx.roundToInt()) }
                                        .size(width = sWidthDp, height = sHeightDp)
                                        .graphicsLayer {
                                            transformOrigin = TransformOrigin.Center
                                            val edit = liveSnippetEdit?.takeIf { it.snippetId == canonicalSnippet.id }
                                            if (edit != null) {
                                                val editLeft = edit.left * pageLayoutSize.width
                                                val editTop = edit.top * pageLayoutSize.height
                                                val editW = ((edit.right - edit.left) * pageLayoutSize.width).coerceAtLeast(24f)
                                                val editH = ((edit.bottom - edit.top) * pageLayoutSize.height).coerceAtLeast(24f)
                                                translationX = (editLeft + editW * 0.5f) - baseCx
                                                translationY = (editTop + editH * 0.5f) - baseCy
                                                scaleX = (editW / sWidthPx).coerceIn(0.1f, 10f)
                                                scaleY = (editH / sHeightPx).coerceIn(0.1f, 10f)
                                                rotationZ = edit.rotationDegrees
                                            } else {
                                                translationX = 0f
                                                translationY = 0f
                                                scaleX = 1f
                                                scaleY = 1f
                                                rotationZ = dispSnippet.rotationDegrees
                                            }
                                        }
                                ) {
                                    groupedNotes.forEach { (canonicalNote, _) ->
                                        var liveDxPx by remember(canonicalNote.id, canonicalNote.x, canonicalNote.y) {
                                            mutableFloatStateOf(0f)
                                        }
                                        var liveDyPx by remember(canonicalNote.id, canonicalNote.x, canonicalNote.y) {
                                            mutableFloatStateOf(0f)
                                        }
                                        val baseX = canonicalNote.x * sWidthPx
                                        val baseY = canonicalNote.y * sHeightPx
                                        val maxAvailDp = with(density) {
                                            ((1f - canonicalNote.x).coerceAtLeast(0.20f) * sWidthPx).coerceAtLeast(36f).toDp()
                                        }
                                        val fontSp = with(density) {
                                            (pageLayoutSize.height * canonicalNote.fontSizeNorm).coerceIn(10f, 56f).toSp()
                                        }
                                        val inkColor = PenColor.fromKey(canonicalNote.colorKey).color

                                        Box(
                                            modifier = Modifier
                                                .offset {
                                                    IntOffset(
                                                        x = (baseX + liveDxPx).roundToInt()
                                                            .coerceIn(0, (sWidthPx - 24f).roundToInt().coerceAtLeast(0)),
                                                        y = (baseY + liveDyPx).roundToInt()
                                                            .coerceIn(0, (sHeightPx - 24f).roundToInt().coerceAtLeast(0))
                                                    )
                                                }
                                                .widthIn(min = 28.dp, max = maxAvailDp)
                                                .then(
                                                    if (toolMode == ReaderToolMode.TEXT ||
                                                        (toolMode == ReaderToolMode.READ && selectedSnippetId != canonicalSnippet.id)
                                                    ) {
                                                        Modifier.pointerInput(canonicalNote, sWidthPx, sHeightPx, toolMode) {
                                                            awaitEachGesture {
                                                                val down = awaitFirstDown(requireUnconsumed = true)
                                                                down.consume()
                                                                var moved = false
                                                                var totalDx = 0f
                                                                var totalDy = 0f
                                                                while (true) {
                                                                    val event = awaitPointerEvent()
                                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                                        ?: event.changes.firstOrNull()
                                                                    if (change == null || !change.pressed) break
                                                                    val delta = change.position - change.previousPosition
                                                                    totalDx += delta.x
                                                                    totalDy += delta.y
                                                                    if (hypot(totalDx, totalDy) > 10f) {
                                                                        moved = true
                                                                        liveDxPx = totalDx
                                                                        liveDyPx = totalDy
                                                                    }
                                                                    change.consume()
                                                                }
                                                                if (moved && sWidthPx > 1f && sHeightPx > 1f) {
                                                                    val newLx = ((baseX + liveDxPx) / sWidthPx).coerceIn(0.01f, 0.94f)
                                                                    val newLy = ((baseY + liveDyPx) / sHeightPx).coerceIn(0.01f, 0.94f)
                                                                    liveDxPx = 0f
                                                                    liveDyPx = 0f
                                                                    onMoveTextNote(canonicalNote, newLx, newLy)
                                                                } else {
                                                                    liveDxPx = 0f
                                                                    liveDyPx = 0f
                                                                    onTapTextNote(canonicalNote)
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .padding(3.dp)
                                                .testTag("snippet_text_note_${canonicalNote.id}")
                                        ) {
                                            Text(
                                                text = canonicalNote.text,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = fontSp,
                                                    lineHeight = fontSp * 1.32f
                                                ),
                                                color = inkColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Page-level Inline Text Notes overlay (tap to edit, drag to reposition)
                    if (pageLayoutSize.width > 0 && pageLayoutSize.height > 0) {
                        pageTextNotes.forEach { (canonicalNote, dispNote) ->
                            var liveDxPx by remember(dispNote.id, dispNote.x, dispNote.y, normRotation) {
                                mutableFloatStateOf(0f)
                            }
                            var liveDyPx by remember(dispNote.id, dispNote.x, dispNote.y, normRotation) {
                                mutableFloatStateOf(0f)
                            }
                            val baseX = dispNote.x * pageLayoutSize.width
                            val baseY = dispNote.y * pageLayoutSize.height
                            val maxAvailableDp = with(density) {
                                ((1f - dispNote.x).coerceAtLeast(0.18f) * pageLayoutSize.width).toDp()
                            }
                            val fontSp = with(density) {
                                (pageLayoutSize.height * dispNote.fontSizeNorm).coerceIn(11f, 64f).toSp()
                            }
                            val inkColor = PenColor.fromKey(canonicalNote.colorKey).color

                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = (baseX + liveDxPx).roundToInt()
                                                .coerceIn(0, (pageLayoutSize.width - 40).coerceAtLeast(0)),
                                            y = (baseY + liveDyPx).roundToInt()
                                                .coerceIn(0, (pageLayoutSize.height - 40).coerceAtLeast(0))
                                        )
                                    }
                                    .widthIn(min = 36.dp, max = maxAvailableDp)
                                    .then(
                                        if (toolMode == ReaderToolMode.TEXT || toolMode == ReaderToolMode.READ) {
                                            Modifier.pointerInput(canonicalNote, dispNote, pageLayoutSize, toolMode, normRotation) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = true)
                                                    down.consume()
                                                    var moved = false
                                                    var totalDx = 0f
                                                    var totalDy = 0f
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                            ?: event.changes.firstOrNull()
                                                        if (change == null || !change.pressed) break
                                                        val delta = change.position - change.previousPosition
                                                        totalDx += delta.x
                                                        totalDy += delta.y
                                                        if (hypot(totalDx, totalDy) > 10f) {
                                                            moved = true
                                                            liveDxPx = totalDx
                                                            liveDyPx = totalDy
                                                        }
                                                        change.consume()
                                                    }
                                                    if (moved && pageLayoutSize.width > 0 && pageLayoutSize.height > 0) {
                                                        val newNx = ((baseX + liveDxPx) / pageLayoutSize.width).coerceIn(0.02f, 0.88f)
                                                        val newNy = ((baseY + liveDyPx) / pageLayoutSize.height).coerceIn(0.02f, 0.94f)
                                                        liveDxPx = 0f
                                                        liveDyPx = 0f
                                                        val (cx, cy) = rotatePointDisplayToCanonical(newNx, newNy, normRotation)
                                                        onMoveTextNote(canonicalNote, cx, cy)
                                                    } else {
                                                        liveDxPx = 0f
                                                        liveDyPx = 0f
                                                        onTapTextNote(canonicalNote)
                                                    }
                                                }
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(4.dp)
                                    .testTag("page_text_note_${canonicalNote.id}")
                            ) {
                                Text(
                                    text = canonicalNote.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = fontSp,
                                        lineHeight = fontSp * 1.32f
                                    ),
                                    color = inkColor
                                )
                            }
                        }
                    }

                    // Pinned page note badges
                    if (pageLayoutSize.width > 0 && pageLayoutSize.height > 0) {
                        val badgeTouchPx = with(density) { 48.dp.toPx() }
                        displayNotes.forEachIndexed { idx, (canonicalNote, dispNote) ->
                            val centerX = (dispNote.x * pageLayoutSize.width).roundToInt()
                            val centerY = (dispNote.y * pageLayoutSize.height).roundToInt()
                            val offsetX = (centerX - badgeTouchPx / 2f).roundToInt()
                                .coerceIn(0, (pageLayoutSize.width - badgeTouchPx.roundToInt()).coerceAtLeast(0))
                            val offsetY = (centerY - badgeTouchPx / 2f).roundToInt()
                                .coerceIn(0, (pageLayoutSize.height - badgeTouchPx.roundToInt()).coerceAtLeast(0))

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(offsetX, offsetY) }
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onTapNotePin(canonicalNote) }
                                    .semantics {
                                        contentDescription = "Pinned note ${idx + 1}: ${canonicalNote.text}"
                                    }
                                    .testTag("page_note_pin_${canonicalNote.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = palette.pinFill,
                                    shape = CircleShape,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .border(1.5.dp, palette.canvas, CircleShape)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.pinInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildSmoothInkPath(
    path: Path,
    points: List<Pair<Float, Float>>,
    width: Float,
    height: Float
) {
    path.reset()
    if (points.isEmpty()) return
    val p0x = points[0].first * width
    val p0y = points[0].second * height
    path.moveTo(p0x, p0y)
    if (points.size == 1) return
    if (points.size == 2) {
        path.lineTo(points[1].first * width, points[1].second * height)
        return
    }
    var prevX = points[1].first * width
    var prevY = points[1].second * height
    // Halfway to first control point keeps entry tangent natural
    path.lineTo((p0x + prevX) * 0.5f, (p0y + prevY) * 0.5f)
    for (i in 1 until points.size - 1) {
        val cx = points[i].first * width
        val cy = points[i].second * height
        val nx = points[i + 1].first * width
        val ny = points[i + 1].second * height
        path.quadraticTo(cx, cy, (cx + nx) * 0.5f, (cy + ny) * 0.5f)
        prevX = nx
        prevY = ny
    }
    path.lineTo(prevX, prevY)
}

private fun DrawScope.drawPenPath(
    points: List<Pair<Float, Float>>,
    color: Color,
    strokeWidthPx: Float,
    scratchPath: Path
) {
    buildSmoothInkPath(scratchPath, points, size.width, size.height)
    drawPath(
        path = scratchPath,
        color = color,
        alpha = 1f,
        style = Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        ),
        blendMode = BlendMode.SrcOver
    )
}

private fun DrawScope.drawGeometricShape(
    shapeType: ShapeType,
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidthPx: Float,
    scratchPath: Path,
    rotationDegrees: Float = 0f
) {
    val left = min(start.x, end.x)
    val top = min(start.y, end.y)
    val right = max(start.x, end.x)
    val bottom = max(start.y, end.y)
    val width = (right - left).coerceAtLeast(1f)
    val height = (bottom - top).coerceAtLeast(1f)
    val pivot = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f)

    val stroke = Stroke(
        width = strokeWidthPx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

    val drawBody: DrawScope.() -> Unit = {
        when (shapeType) {
            ShapeType.RECTANGLE -> {
                drawRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    style = stroke
                )
            }
            ShapeType.CIRCLE -> {
                drawOval(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    style = stroke
                )
            }
            ShapeType.TRIANGLE -> {
                scratchPath.reset()
                scratchPath.moveTo((left + right) * 0.5f, top)
                scratchPath.lineTo(right, bottom)
                scratchPath.lineTo(left, bottom)
                scratchPath.close()
                drawPath(path = scratchPath, color = color, style = stroke)
            }
            ShapeType.LINE -> {
                drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round
                )
            }
            ShapeType.DASHED_LINE -> {
                drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round,
                    pathEffect = ShapeDashEffectCache.dashedForStrokePx(strokeWidthPx)
                )
            }
            ShapeType.ARROW -> {
                drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round
                )
                val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                val headLen = (strokeWidthPx * 4.2f).coerceIn(14f, 34f).toDouble()
                val wingAngle = Math.toRadians(28.0)
                val w1 = Offset(
                    x = (end.x - headLen * cos(angle - wingAngle)).toFloat(),
                    y = (end.y - headLen * sin(angle - wingAngle)).toFloat()
                )
                val w2 = Offset(
                    x = (end.x - headLen * cos(angle + wingAngle)).toFloat(),
                    y = (end.y - headLen * sin(angle + wingAngle)).toFloat()
                )
                drawLine(color = color, start = end, end = w1, strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
                drawLine(color = color, start = end, end = w2, strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            }
        }
    }

    if (abs(rotationDegrees) > 0.01f) {
        rotate(degrees = rotationDegrees, pivot = pivot, block = drawBody)
    } else {
        drawBody()
    }
}

private object ShapeDashEffectCache {
    private val cache = LruCache<Int, PathEffect>(48)

    fun dashedForStrokePx(strokeWidthPx: Float): PathEffect {
        val bucket = (strokeWidthPx * 4f).roundToInt().coerceIn(4, 128)
        cache.get(bucket)?.let { return it }
        val clampedPx = bucket / 4f
        val dashOn = (clampedPx * 3.0f).coerceIn(8f, 26f)
        val dashOff = (clampedPx * 2.6f).coerceIn(6f, 22f)
        val created = PathEffect.dashPathEffect(floatArrayOf(dashOn, dashOff), 0f)
        cache.put(bucket, created)
        return created
    }
}

private fun shapeRotationHandleLocal(
    shapeType: ShapeType,
    startPx: Offset,
    endPx: Offset,
    stemLengthPx: Float
): Pair<Offset, Offset> {
    return if (shapeType.isLinear) {
        val mid = Offset((startPx.x + endPx.x) * 0.5f, (startPx.y + endPx.y) * 0.5f)
        val vx = endPx.x - startPx.x
        val vy = endPx.y - startPx.y
        val len = hypot(vx, vy)
        val (perpX, perpY) = if (len > 1f) {
            (vy / len) to (-vx / len)
        } else {
            0f to -1f
        }
        mid to Offset(mid.x + perpX * stemLengthPx, mid.y + perpY * stemLengthPx)
    } else {
        val midX = (startPx.x + endPx.x) * 0.5f
        val top = min(startPx.y, endPx.y)
        val stemBase = Offset(midX, top)
        stemBase to Offset(midX, top - stemLengthPx)
    }
}

private fun rotatePixelPoint(
    px: Float,
    py: Float,
    cx: Float,
    cy: Float,
    degrees: Float
): Offset {
    if (abs(degrees) < 0.01f) return Offset(px, py)
    val rad = Math.toRadians(degrees.toDouble())
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val dx = px - cx
    val dy = py - cy
    return Offset(
        x = cx + dx * cosA - dy * sinA,
        y = cy + dx * sinA + dy * cosA
    )
}

private fun snapShapeRotationAngle(degrees: Float): Float {
    val snapThreshold = 3.5f
    val targets = floatArrayOf(0f, 90f, 180f, 270f, 360f)
    for (target in targets) {
        if (abs(degrees - target) <= snapThreshold) {
            return normalizeShapeRotationDegrees(target)
        }
    }
    return degrees
}

private fun DrawScope.drawShapeSelectionHandles(
    shapeType: ShapeType,
    start: Offset,
    end: Offset,
    rotationDegrees: Float,
    accentColor: Color,
    fillColor: Color,
    handleRadius: Float,
    rotateStemLengthPx: Float,
    outlineStroke: Stroke,
    dashedStroke: Stroke
) {
    val pivot = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f)
    val (stemBase, rotateKnob) = shapeRotationHandleLocal(shapeType, start, end, rotateStemLengthPx)

    val drawHandles: DrawScope.() -> Unit = {
        if (shapeType.isLinear) {
            drawCircle(color = fillColor, radius = handleRadius, center = start)
            drawCircle(color = accentColor, radius = handleRadius, center = start, style = outlineStroke)
            drawCircle(color = fillColor, radius = handleRadius, center = end)
            drawCircle(color = accentColor, radius = handleRadius, center = end, style = outlineStroke)
        } else {
            val left = min(start.x, end.x)
            val top = min(start.y, end.y)
            val right = max(start.x, end.x)
            val bottom = max(start.y, end.y)
            drawRect(
                color = accentColor.copy(alpha = 0.85f),
                topLeft = Offset(left, top),
                size = Size((right - left).coerceAtLeast(1f), (bottom - top).coerceAtLeast(1f)),
                style = dashedStroke
            )
            val tl = Offset(left, top)
            val tr = Offset(right, top)
            val bl = Offset(left, bottom)
            val br = Offset(right, bottom)
            drawCircle(color = fillColor, radius = handleRadius, center = tl)
            drawCircle(color = accentColor, radius = handleRadius, center = tl, style = outlineStroke)
            drawCircle(color = fillColor, radius = handleRadius, center = tr)
            drawCircle(color = accentColor, radius = handleRadius, center = tr, style = outlineStroke)
            drawCircle(color = fillColor, radius = handleRadius, center = bl)
            drawCircle(color = accentColor, radius = handleRadius, center = bl, style = outlineStroke)
            drawCircle(color = fillColor, radius = handleRadius, center = br)
            drawCircle(color = accentColor, radius = handleRadius, center = br, style = outlineStroke)
        }

        // Rotation stem + filled accent rotation knob
        drawLine(
            color = accentColor.copy(alpha = 0.9f),
            start = stemBase,
            end = rotateKnob,
            strokeWidth = outlineStroke.width * 0.75f,
            cap = StrokeCap.Round
        )
        val knobRadius = handleRadius * 1.15f
        drawCircle(color = accentColor, radius = knobRadius, center = rotateKnob)
        drawCircle(color = fillColor, radius = knobRadius * 0.42f, center = rotateKnob)
    }

    if (abs(rotationDegrees) > 0.01f) {
        rotate(degrees = rotationDegrees, pivot = pivot, block = drawHandles)
    } else {
        drawHandles()
    }
}

private fun detectShapeHandleHit(
    shape: ShapeEntity,
    touchPx: Float,
    touchPy: Float,
    pageW: Float,
    pageH: Float,
    tolPx: Float,
    rotateStemLengthPx: Float
): ShapeDragMode {
    val startPx = Offset(shape.startX * pageW, shape.startY * pageH)
    val endPx = Offset(shape.endX * pageW, shape.endY * pageH)
    val cx = (startPx.x + endPx.x) * 0.5f
    val cy = (startPx.y + endPx.y) * 0.5f
    val localTouch = rotatePixelPoint(touchPx, touchPy, cx, cy, -shape.rotationDegrees)

    val type = ShapeType.fromKey(shape.shapeType)
    val (_, rotateKnob) = shapeRotationHandleLocal(type, startPx, endPx, rotateStemLengthPx)
    if (hypot(localTouch.x - rotateKnob.x, localTouch.y - rotateKnob.y) <= tolPx * 1.25f) {
        return ShapeDragMode.ROTATE
    }

    if (type.isLinear) {
        if (hypot(localTouch.x - startPx.x, localTouch.y - startPx.y) <= tolPx) {
            return ShapeDragMode.START_POINT
        }
        if (hypot(localTouch.x - endPx.x, localTouch.y - endPx.y) <= tolPx) {
            return ShapeDragMode.END_POINT
        }
        return if (distancePointToSegment(localTouch.x, localTouch.y, startPx.x, startPx.y, endPx.x, endPx.y) <= tolPx) {
            ShapeDragMode.MOVE
        } else {
            ShapeDragMode.NONE
        }
    }

    val left = min(startPx.x, endPx.x)
    val top = min(startPx.y, endPx.y)
    val right = max(startPx.x, endPx.x)
    val bottom = max(startPx.y, endPx.y)

    return when {
        hypot(localTouch.x - left, localTouch.y - top) <= tolPx -> ShapeDragMode.TOP_LEFT
        hypot(localTouch.x - right, localTouch.y - top) <= tolPx -> ShapeDragMode.TOP_RIGHT
        hypot(localTouch.x - left, localTouch.y - bottom) <= tolPx -> ShapeDragMode.BOTTOM_LEFT
        hypot(localTouch.x - right, localTouch.y - bottom) <= tolPx -> ShapeDragMode.BOTTOM_RIGHT
        localTouch.x in left..right && localTouch.y in top..bottom -> ShapeDragMode.MOVE
        else -> ShapeDragMode.NONE
    }
}

private fun applyShapeDrag(
    base: LiveShapeEdit,
    shapeType: ShapeType,
    mode: ShapeDragMode,
    nx: Float,
    ny: Float,
    dx: Float,
    dy: Float
): LiveShapeEdit {
    val minSpan = 0.03f
    if (shapeType.isLinear) {
        return when (mode) {
            ShapeDragMode.START_POINT -> base.copy(startX = nx, startY = ny)
            ShapeDragMode.END_POINT -> base.copy(endX = nx, endY = ny)
            ShapeDragMode.MOVE -> {
                val minX = min(base.startX, base.endX)
                val maxX = max(base.startX, base.endX)
                val minY = min(base.startY, base.endY)
                val maxY = max(base.startY, base.endY)
                val clampedDx = dx.coerceIn(-minX, 1f - maxX)
                val clampedDy = dy.coerceIn(-minY, 1f - maxY)
                base.copy(
                    startX = base.startX + clampedDx,
                    startY = base.startY + clampedDy,
                    endX = base.endX + clampedDx,
                    endY = base.endY + clampedDy
                )
            }
            else -> base
        }
    }

    var left = min(base.startX, base.endX)
    var top = min(base.startY, base.endY)
    var right = max(base.startX, base.endX)
    var bottom = max(base.startY, base.endY)

    when (mode) {
        ShapeDragMode.TOP_LEFT -> {
            left = nx.coerceAtMost(right - minSpan)
            top = ny.coerceAtMost(bottom - minSpan)
        }
        ShapeDragMode.TOP_RIGHT -> {
            right = nx.coerceAtLeast(left + minSpan)
            top = ny.coerceAtMost(bottom - minSpan)
        }
        ShapeDragMode.BOTTOM_LEFT -> {
            left = nx.coerceAtMost(right - minSpan)
            bottom = ny.coerceAtLeast(top + minSpan)
        }
        ShapeDragMode.BOTTOM_RIGHT -> {
            right = nx.coerceAtLeast(left + minSpan)
            bottom = ny.coerceAtLeast(top + minSpan)
        }
        ShapeDragMode.MOVE -> {
            val clampedDx = dx.coerceIn(-left, 1f - right)
            val clampedDy = dy.coerceIn(-top, 1f - bottom)
            left += clampedDx
            right += clampedDx
            top += clampedDy
            bottom += clampedDy
        }
        else -> Unit
    }
    return base.copy(startX = left, startY = top, endX = right, endY = bottom)
}

private fun isPointNearShape(
    shape: ShapeEntity,
    nx: Float,
    ny: Float,
    pageW: Float,
    pageH: Float
): Boolean {
    val startPx = Offset(shape.startX * pageW, shape.startY * pageH)
    val endPx = Offset(shape.endX * pageW, shape.endY * pageH)
    val cx = (startPx.x + endPx.x) * 0.5f
    val cy = (startPx.y + endPx.y) * 0.5f
    val localTouch = rotatePixelPoint(nx * pageW, ny * pageH, cx, cy, -shape.rotationDegrees)
    val localNx = localTouch.x / pageW.coerceAtLeast(1f)
    val localNy = localTouch.y / pageH.coerceAtLeast(1f)

    val type = ShapeType.fromKey(shape.shapeType)
    if (type.isLinear) {
        return distancePointToSegment(localNx, localNy, shape.startX, shape.startY, shape.endX, shape.endY) <= 0.035f
    }
    val left = min(shape.startX, shape.endX) - 0.015f
    val top = min(shape.startY, shape.endY) - 0.015f
    val right = max(shape.startX, shape.endX) + 0.015f
    val bottom = max(shape.startY, shape.endY) + 0.015f
    return localNx in left..right && localNy in top..bottom
}

private fun isPointNearStroke(
    pts: List<Pair<Float, Float>>,
    nx: Float,
    ny: Float,
    threshold: Float = 0.028f
): Boolean {
    if (pts.size < 2) return false
    for (i in 0 until pts.size - 1) {
        val d = distancePointToSegment(
            px = nx,
            py = ny,
            ax = pts[i].first,
            ay = pts[i].second,
            bx = pts[i + 1].first,
            by = pts[i + 1].second
        )
        if (d <= threshold) return true
    }
    return false
}

private fun buildSmoothInkPathInRect(
    path: Path,
    points: List<Pair<Float, Float>>,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    path.reset()
    if (points.isEmpty()) return
    val p0x = left + points[0].first * width
    val p0y = top + points[0].second * height
    path.moveTo(p0x, p0y)
    if (points.size == 1) return
    if (points.size == 2) {
        path.lineTo(left + points[1].first * width, top + points[1].second * height)
        return
    }
    var prevX = left + points[1].first * width
    var prevY = top + points[1].second * height
    path.lineTo((p0x + prevX) * 0.5f, (p0y + prevY) * 0.5f)
    for (i in 1 until points.size - 1) {
        val cx = left + points[i].first * width
        val cy = top + points[i].second * height
        val nx = left + points[i + 1].first * width
        val ny = top + points[i + 1].second * height
        path.quadraticTo(cx, cy, (cx + nx) * 0.5f, (cy + ny) * 0.5f)
        prevX = nx
        prevY = ny
    }
    path.lineTo(prevX, prevY)
}

private fun DrawScope.drawSnippetSelectionHandles(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    rotationDegrees: Float,
    accentColor: Color,
    fillColor: Color,
    handleRadius: Float,
    rotateStemLengthPx: Float,
    outlineStroke: Stroke,
    dashedStroke: Stroke
) {
    val midX = (left + right) * 0.5f
    val midY = (top + bottom) * 0.5f
    val pivot = Offset(midX, midY)
    val stemBase = Offset(midX, top)
    val rotateKnob = Offset(midX, top - rotateStemLengthPx)

    val drawHandles: DrawScope.() -> Unit = {
        drawRect(
            color = accentColor.copy(alpha = 0.9f),
            topLeft = Offset(left, top),
            size = Size((right - left).coerceAtLeast(1f), (bottom - top).coerceAtLeast(1f)),
            style = dashedStroke
        )

        // 4 Edge midpoint resize pill handles
        val edgeBarLen = (handleRadius * 1.6f)
        val edgeBarStroke = outlineStroke.width * 1.45f
        // Top & Bottom edge bars
        drawLine(accentColor, Offset(midX - edgeBarLen, top), Offset(midX + edgeBarLen, top), edgeBarStroke, StrokeCap.Round)
        drawLine(fillColor, Offset(midX - edgeBarLen * 0.7f, top), Offset(midX + edgeBarLen * 0.7f, top), edgeBarStroke * 0.45f, StrokeCap.Round)
        drawLine(accentColor, Offset(midX - edgeBarLen, bottom), Offset(midX + edgeBarLen, bottom), edgeBarStroke, StrokeCap.Round)
        drawLine(fillColor, Offset(midX - edgeBarLen * 0.7f, bottom), Offset(midX + edgeBarLen * 0.7f, bottom), edgeBarStroke * 0.45f, StrokeCap.Round)
        // Left & Right edge bars
        drawLine(accentColor, Offset(left, midY - edgeBarLen), Offset(left, midY + edgeBarLen), edgeBarStroke, StrokeCap.Round)
        drawLine(fillColor, Offset(left, midY - edgeBarLen * 0.7f), Offset(left, midY + edgeBarLen * 0.7f), edgeBarStroke * 0.45f, StrokeCap.Round)
        drawLine(accentColor, Offset(right, midY - edgeBarLen), Offset(right, midY + edgeBarLen), edgeBarStroke, StrokeCap.Round)
        drawLine(fillColor, Offset(right, midY - edgeBarLen * 0.7f), Offset(right, midY + edgeBarLen * 0.7f), edgeBarStroke * 0.45f, StrokeCap.Round)

        // 4 Corner resize circular handles
        val corners = arrayOf(
            Offset(left, top),
            Offset(right, top),
            Offset(left, bottom),
            Offset(right, bottom)
        )
        corners.forEach { corner ->
            drawCircle(color = fillColor, radius = handleRadius, center = corner)
            drawCircle(color = accentColor, radius = handleRadius, center = corner, style = outlineStroke)
        }

        // Top-center rotation stem + accent knob
        drawLine(
            color = accentColor.copy(alpha = 0.92f),
            start = stemBase,
            end = rotateKnob,
            strokeWidth = outlineStroke.width * 0.8f,
            cap = StrokeCap.Round
        )
        val knobRadius = handleRadius * 1.18f
        drawCircle(color = accentColor, radius = knobRadius, center = rotateKnob)
        drawCircle(color = fillColor, radius = knobRadius * 0.42f, center = rotateKnob)
    }

    if (abs(rotationDegrees) > 0.01f) {
        rotate(degrees = rotationDegrees, pivot = pivot, block = drawHandles)
    } else {
        drawHandles()
    }
}

private fun detectSnippetHandleHit(
    snippet: SnippedImageEntity,
    touchPx: Float,
    touchPy: Float,
    pageW: Float,
    pageH: Float,
    tolPx: Float,
    rotateStemLengthPx: Float
): SnippetDragMode {
    val left = snippet.left * pageW
    val top = snippet.top * pageH
    val right = snippet.right * pageW
    val bottom = snippet.bottom * pageH
    val cx = (left + right) * 0.5f
    val cy = (top + bottom) * 0.5f
    val local = rotatePixelPoint(touchPx, touchPy, cx, cy, -snippet.rotationDegrees)

    // 1. Rotation knob above top-center
    val knobX = cx
    val knobY = top - rotateStemLengthPx
    if (hypot(local.x - knobX, local.y - knobY) <= tolPx * 1.3f) {
        return SnippetDragMode.ROTATE
    }

    // 2. Corner resize handles
    if (hypot(local.x - left, local.y - top) <= tolPx) return SnippetDragMode.TOP_LEFT
    if (hypot(local.x - right, local.y - top) <= tolPx) return SnippetDragMode.TOP_RIGHT
    if (hypot(local.x - left, local.y - bottom) <= tolPx) return SnippetDragMode.BOTTOM_LEFT
    if (hypot(local.x - right, local.y - bottom) <= tolPx) return SnippetDragMode.BOTTOM_RIGHT

    // 3. Edge midpoint resize handles
    val edgeTol = tolPx * 0.9f
    if (hypot(local.x - cx, local.y - top) <= edgeTol) return SnippetDragMode.TOP
    if (hypot(local.x - cx, local.y - bottom) <= edgeTol) return SnippetDragMode.BOTTOM
    if (hypot(local.x - left, local.y - cy) <= edgeTol) return SnippetDragMode.LEFT
    if (hypot(local.x - right, local.y - cy) <= edgeTol) return SnippetDragMode.RIGHT

    // 4. Inside bounding box -> Move
    if (local.x in left..right && local.y in top..bottom) {
        return SnippetDragMode.MOVE
    }
    return SnippetDragMode.NONE
}

private fun applySnippetDrag(
    base: LiveSnippetEdit,
    mode: SnippetDragMode,
    localPx: Float,
    localPy: Float,
    dxNorm: Float,
    dyNorm: Float,
    pageW: Float,
    pageH: Float,
    aspectRatio: Float,
    aspectLocked: Boolean,
    allowVerticalOverflow: Boolean = false,
    allowHorizontalOverflow: Boolean = false
): LiveSnippetEdit {
    val safePageW = pageW.coerceAtLeast(1f)
    val safePageH = pageH.coerceAtLeast(1f)
    val safeAspect = aspectRatio.coerceIn(0.15f, 8f)
    val minSpanPx = min(safePageW, safePageH) * 0.06f

    var leftPx = base.left * safePageW
    var topPx = base.top * safePageH
    var rightPx = base.right * safePageW
    var bottomPx = base.bottom * safePageH

    when (mode) {
        SnippetDragMode.MOVE -> {
            val minDx = if (allowHorizontalOverflow) -1.6f - base.left else -base.left
            val maxDx = if (allowHorizontalOverflow) 2.6f - base.right else 1f - base.right
            val minDy = if (allowVerticalOverflow) -1.6f - base.top else -base.top
            val maxDy = if (allowVerticalOverflow) 2.6f - base.bottom else 1f - base.bottom
            val clampedDx = dxNorm.coerceIn(minDx, maxDx)
            val clampedDy = dyNorm.coerceIn(minDy, maxDy)
            return base.copy(
                left = base.left + clampedDx,
                right = base.right + clampedDx,
                top = base.top + clampedDy,
                bottom = base.bottom + clampedDy
            )
        }

        SnippetDragMode.TOP_LEFT -> {
            val anchorX = rightPx
            val anchorY = bottomPx
            var newW = (anchorX - localPx).coerceIn(minSpanPx, anchorX)
            var newH = (anchorY - localPy).coerceIn(minSpanPx, anchorY)
            if (aspectLocked) {
                val targetW = ((newW + newH * safeAspect) * 0.5f).coerceAtLeast(minSpanPx)
                val maxW = min(anchorX, anchorY * safeAspect)
                newW = targetW.coerceAtMost(maxW.coerceAtLeast(minSpanPx))
                newH = (newW / safeAspect).coerceAtLeast(minSpanPx)
            }
            leftPx = anchorX - newW
            topPx = anchorY - newH
        }

        SnippetDragMode.TOP_RIGHT -> {
            val anchorX = leftPx
            val anchorY = bottomPx
            var newW = (localPx - anchorX).coerceIn(minSpanPx, safePageW - anchorX)
            var newH = (anchorY - localPy).coerceIn(minSpanPx, anchorY)
            if (aspectLocked) {
                val targetW = ((newW + newH * safeAspect) * 0.5f).coerceAtLeast(minSpanPx)
                val maxW = min(safePageW - anchorX, anchorY * safeAspect)
                newW = targetW.coerceAtMost(maxW.coerceAtLeast(minSpanPx))
                newH = (newW / safeAspect).coerceAtLeast(minSpanPx)
            }
            rightPx = anchorX + newW
            topPx = anchorY - newH
        }

        SnippetDragMode.BOTTOM_LEFT -> {
            val anchorX = rightPx
            val anchorY = topPx
            var newW = (anchorX - localPx).coerceIn(minSpanPx, anchorX)
            var newH = (localPy - anchorY).coerceIn(minSpanPx, safePageH - anchorY)
            if (aspectLocked) {
                val targetW = ((newW + newH * safeAspect) * 0.5f).coerceAtLeast(minSpanPx)
                val maxW = min(anchorX, (safePageH - anchorY) * safeAspect)
                newW = targetW.coerceAtMost(maxW.coerceAtLeast(minSpanPx))
                newH = (newW / safeAspect).coerceAtLeast(minSpanPx)
            }
            leftPx = anchorX - newW
            bottomPx = anchorY + newH
        }

        SnippetDragMode.BOTTOM_RIGHT -> {
            val anchorX = leftPx
            val anchorY = topPx
            var newW = (localPx - anchorX).coerceIn(minSpanPx, safePageW - anchorX)
            var newH = (localPy - anchorY).coerceIn(minSpanPx, safePageH - anchorY)
            if (aspectLocked) {
                val targetW = ((newW + newH * safeAspect) * 0.5f).coerceAtLeast(minSpanPx)
                val maxW = min(safePageW - anchorX, (safePageH - anchorY) * safeAspect)
                newW = targetW.coerceAtMost(maxW.coerceAtLeast(minSpanPx))
                newH = (newW / safeAspect).coerceAtLeast(minSpanPx)
            }
            rightPx = anchorX + newW
            bottomPx = anchorY + newH
        }

        SnippetDragMode.TOP -> {
            val newTop = localPy.coerceIn(0f, bottomPx - minSpanPx)
            val newH = bottomPx - newTop
            topPx = newTop
            if (aspectLocked) {
                val cx = (leftPx + rightPx) * 0.5f
                val halfW = (newH * safeAspect * 0.5f).coerceIn(minSpanPx * 0.5f, min(cx, safePageW - cx).coerceAtLeast(minSpanPx * 0.5f))
                leftPx = (cx - halfW).coerceIn(0f, safePageW - minSpanPx)
                rightPx = (cx + halfW).coerceIn(leftPx + minSpanPx, safePageW)
            }
        }

        SnippetDragMode.BOTTOM -> {
            val newBottom = localPy.coerceIn(topPx + minSpanPx, safePageH)
            val newH = newBottom - topPx
            bottomPx = newBottom
            if (aspectLocked) {
                val cx = (leftPx + rightPx) * 0.5f
                val halfW = (newH * safeAspect * 0.5f).coerceIn(minSpanPx * 0.5f, min(cx, safePageW - cx).coerceAtLeast(minSpanPx * 0.5f))
                leftPx = (cx - halfW).coerceIn(0f, safePageW - minSpanPx)
                rightPx = (cx + halfW).coerceIn(leftPx + minSpanPx, safePageW)
            }
        }

        SnippetDragMode.LEFT -> {
            val newLeft = localPx.coerceIn(0f, rightPx - minSpanPx)
            val newW = rightPx - newLeft
            leftPx = newLeft
            if (aspectLocked) {
                val cy = (topPx + bottomPx) * 0.5f
                val halfH = (newW / safeAspect * 0.5f).coerceIn(minSpanPx * 0.5f, min(cy, safePageH - cy).coerceAtLeast(minSpanPx * 0.5f))
                topPx = (cy - halfH).coerceIn(0f, safePageH - minSpanPx)
                bottomPx = (cy + halfH).coerceIn(topPx + minSpanPx, safePageH)
            }
        }

        SnippetDragMode.RIGHT -> {
            val newRight = localPx.coerceIn(leftPx + minSpanPx, safePageW)
            val newW = newRight - leftPx
            rightPx = newRight
            if (aspectLocked) {
                val cy = (topPx + bottomPx) * 0.5f
                val halfH = (newW / safeAspect * 0.5f).coerceIn(minSpanPx * 0.5f, min(cy, safePageH - cy).coerceAtLeast(minSpanPx * 0.5f))
                topPx = (cy - halfH).coerceIn(0f, safePageH - minSpanPx)
                bottomPx = (cy + halfH).coerceIn(topPx + minSpanPx, safePageH)
            }
        }

        SnippetDragMode.NONE, SnippetDragMode.ROTATE -> return base
    }

    return base.copy(
        left = (leftPx / safePageW).coerceIn(0f, 1f),
        top = (topPx / safePageH).coerceIn(0f, 1f),
        right = (rightPx / safePageW).coerceIn(0f, 1f),
        bottom = (bottomPx / safePageH).coerceIn(0f, 1f)
    )
}

private fun findTopmostSnippetAt(
    snippets: List<Pair<SnippedImageEntity, SnippedImageEntity>>,
    liveEdit: LiveSnippetEdit?,
    px: Float,
    py: Float,
    pageW: Float,
    pageH: Float
): Pair<SnippedImageEntity, SnippedImageEntity>? {
    if (snippets.isEmpty()) return null
    for (i in snippets.lastIndex downTo 0) {
        val pair = snippets[i]
        val local = pixelToSnippetLocalUnclamped(pair.second, liveEdit?.takeIf { it.snippetId == pair.first.id }, px, py, pageW, pageH)
        if (local.x in 0f..1f && local.y in 0f..1f) {
            return pair
        }
    }
    return null
}

private fun pixelToSnippetLocalUnclamped(
    snippet: SnippedImageEntity,
    liveEdit: LiveSnippetEdit?,
    px: Float,
    py: Float,
    pageW: Float,
    pageH: Float
): Offset {
    val left = (liveEdit?.left ?: snippet.left) * pageW
    val top = (liveEdit?.top ?: snippet.top) * pageH
    val right = (liveEdit?.right ?: snippet.right) * pageW
    val bottom = (liveEdit?.bottom ?: snippet.bottom) * pageH
    val rot = liveEdit?.rotationDegrees ?: snippet.rotationDegrees
    val cx = (left + right) * 0.5f
    val cy = (top + bottom) * 0.5f
    val unrot = rotatePixelPoint(px, py, cx, cy, -rot)
    val w = (right - left).coerceAtLeast(1f)
    val h = (bottom - top).coerceAtLeast(1f)
    return Offset((unrot.x - left) / w, (unrot.y - top) / h)
}

private fun pixelToSnippetLocal(
    snippet: SnippedImageEntity,
    liveEdit: LiveSnippetEdit?,
    px: Float,
    py: Float,
    pageW: Float,
    pageH: Float
): Offset {
    val raw = pixelToSnippetLocalUnclamped(snippet, liveEdit, px, py, pageW, pageH)
    return Offset(raw.x.coerceIn(0f, 1f), raw.y.coerceIn(0f, 1f))
}

private fun distancePointToSegment(
    px: Float,
    py: Float,
    ax: Float,
    ay: Float,
    bx: Float,
    by: Float
): Float {
    val abx = bx - ax
    val aby = by - ay
    val lenSq = abx * abx + aby * aby
    if (lenSq <= 1e-6f) return hypot(px - ax, py - ay)
    val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
    val projX = ax + t * abx
    val projY = ay + t * aby
    return hypot(px - projX, py - projY)
}

private fun applyReaderPaperTint(argb: Int, themeMode: ReaderThemeMode): Color {
    val r = android.graphics.Color.red(argb).toFloat()
    val g = android.graphics.Color.green(argb).toFloat()
    val b = android.graphics.Color.blue(argb).toFloat()
    val (tr, tg, tb) = if (themeMode == ReaderThemeMode.DARK) {
        Triple(
            (-0.831f * r + 234f).coerceIn(0f, 255f),
            (-0.800f * g + 224f).coerceIn(0f, 255f),
            (-0.729f * b + 204f).coerceIn(0f, 255f)
        )
    } else {
        Triple(
            (0.957f * r).coerceIn(0f, 255f),
            (0.925f * g).coerceIn(0f, 255f),
            (0.847f * b).coerceIn(0f, 255f)
        )
    }
    return Color(
        red = tr / 255f,
        green = tg / 255f,
        blue = tb / 255f,
        alpha = 1f
    )
}
